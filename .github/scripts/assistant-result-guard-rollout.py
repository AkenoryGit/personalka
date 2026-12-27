"""Synthetic result-inactive rollback only. Never run old 763 against any result guard evidence."""
import base64, datetime, hashlib, json, os, pathlib, ssl, subprocess, sys, urllib.request

assert os.environ.get("GITHUB_ACTIONS")=="true" and os.environ.get("GITHUB_REF")=="refs/heads/feature/assistant-competition-result-create"
assert os.environ["PGDATABASE"]=="trener" and os.environ["TRENER_DB_URL"]=="jdbc:postgresql://127.0.0.1:5432/trener"
origin = "https://assistant.example.test"
A = "0193a1b2-0000-7000-8000-00000000000a"
B = "0193a1b2-0000-7000-8000-00000000000b"
state_file = pathlib.Path(os.environ["RUNNER_TEMP"]) / "assistant-result-rollback-state"
ca = pathlib.Path(os.environ["RUNNER_TEMP"]) / "assistant-runtime.crt"
opener = urllib.request.build_opener(urllib.request.ProxyHandler({}), urllib.request.HTTPSHandler(context=ssl.create_default_context(cafile=str(ca))))

def sql(query):
    r = subprocess.run(["sudo","-n","-u","postgres","psql","-X","-d","trener","-v","ON_ERROR_STOP=1","-Atq","-c",query],check=True,capture_output=True,text=True)
    return r.stdout.strip()

def hashtext(text):
    return hashlib.sha256(text.encode("utf-8")).hexdigest()

def key():
    return base64.urlsafe_b64encode(os.urandom(32)).decode().rstrip("=")

def http(path, token=None, cookie=None, body=None, installation=None, secret=None):
    headers = {}
    if token: headers["Authorization"] = "Bearer " + token
    if cookie: headers["Cookie"] = "assistant_device=" + cookie
    if installation: headers["X-Personalka-Installation"] = installation
    if secret: headers["X-Personalka-Installation-Secret"] = secret
    raw = None
    if body is not None:
        raw = json.dumps(body).encode()
        headers["Content-Type"] = "application/json"
    req = urllib.request.Request(origin+path,data=raw,headers=headers)
    with opener.open(req,timeout=12) as res:
        assert res.status == 200
        return res.read().decode()

def empty_result_protection():
    assert sql("SELECT count(*) FROM owner_protected_row_proof WHERE entity='result'")=="0"
    assert sql("SELECT count(*) FROM owner_sync_reserved_row WHERE entity='result'")=="0"
    assert sql("SELECT count(*) FROM owner_protected_ordinary_receipt_proof WHERE entity='result'")=="0"
    # Exact old source claims move:<id> and diary:<id>; recognized historical leases are preserved.
    assert sql("SELECT count(*) FROM assistant_execution_lease_proof l WHERE NOT EXISTS (SELECT 1 FROM assistant_move_write_intent m WHERE m.coach_id=l.coach_id AND l.command_id=('move:'||m.command_id)) AND NOT EXISTS (SELECT 1 FROM assistant_diary_wire_proof_intent d WHERE d.coach_id=l.coach_id AND l.command_id=('diary:'||d.command_id))")=="0"
    if sql("SELECT to_regclass('public.owner_result_reservation_proof') IS NOT NULL")=="t":
        for table in ("owner_result_reservation_proof","assistant_result_create_intent","assistant_result_device_ready_proof"):
            assert sql("SELECT count(*) FROM "+table)=="0"
        assert sql("SELECT count(*) FROM assistant_grant WHERE result_competition_create")=="0"

def digest(where=""):
    return sql("SELECT md5(string_agg(to_jsonb(sync_row)::text,',' ORDER BY owner,entity,id)) FROM sync_row "+where)

def recovery_digest():
    expr=[]
    for table in ("owner_protected_row_proof","owner_sync_reserved_row","assistant_installation_proof",
                  "assistant_enrollment_request","owner_sync_fence","owner_protected_cohort_proof","owner_protected_device_ready_proof",
                  "assistant_move_write_intent","assistant_diary_wire_proof_intent","assistant_execution_lease_proof"):
        expr.append(f"coalesce((SELECT string_agg(to_jsonb(t)::text,',' ORDER BY to_jsonb(t)::text) FROM {table} t),'')")
    expr.append("coalesce((SELECT string_agg((to_jsonb(t)-'result_competition_create')::text,',' ORDER BY coach_id) FROM assistant_grant t),'')")
    return sql("SELECT md5("+ "||".join(expr)+")")

def row(who,day,version,updated,plan,start_override=None):
    local_id="synthetic-"+who
    start=start_override or day+("T12:15" if who=="a" else "T17:45")
    return {"id":local_id,"coachId":"fixture-local","scope":"COACH","start":start,"durationMin":50,"status":"PLANNED","plan":plan,"version":version,"updatedAt":updated,"deletedAt":None}

def change(token,who,day,version,updated,plan,expected="accepted",start_override=None):
    r=row(who,day,version,updated,plan,start_override)
    payload={"schema_version":30,"device_id":"synthetic-"+who,"changes":[{"entity":"training","id":r["id"],
        "version":version,"updated_at":updated,"deleted_at":None,"data":r}]}
    result=json.loads(http("/api/v1/sync/push",token=token,body=payload))
    assert result["results"][0]["status"] == expected
    return result["results"][0].get("seq")

def read_checks(state):
    for who in ("a","b"):
        page=json.loads(http("/api/v1/sync/pull?since=0&schema_version=30",token=state[who]))
        train=[x for x in page["changes"] if x["entity"]=="training"]
        assert [x["id"] for x in train] == ["synthetic-"+who]
        assert train[0].get("protected_epoch")==("fixture-epoch" if who=="a" else None)
    html=http("/assistant?from="+state["day"]+"&to="+state["day"],cookie=state["cookie"])
    assert "Расписание: только чтение" in html and "12:15" in html and "17:45" not in html
    assert "Перенести тренировку" in html and "Записать дневник проведённой тренировки" in html
    assert "/assistant/move-write-proof" in html and "/assistant/diary-proof" in html
    # Actual old and current production browser entrypoints, not a test-injected route.
    assert "Перен" in http("/assistant/move-write-proof",cookie=state["cookie"])
    assert "дневник" in http("/assistant/diary-proof",cookie=state["cookie"]).lower()
    assert sql("SELECT count(*) FROM assistant_grant WHERE enabled AND schedule_read AND schedule_move_write AND diary_read AND diary_create") == "1"
    assert sql("SELECT count(*) FROM assistant_device_session") == "1"

def get_state():
    with state_file.open() as r: return json.load(r)

if sys.argv[1]=="seed":
    assert sql("SELECT count(*) FROM coach") == "0"
    empty_result_protection()
    state={"a":key(),"b":key(),"cookie":key(),"secret":key(),"installation":"0193a1b2-0000-7000-8000-0000000000cc","day":(datetime.datetime.now(datetime.timezone.utc)+datetime.timedelta(hours=5)).date().isoformat(),
           "updated":int(datetime.datetime.now(datetime.timezone.utc).timestamp()*1000)-5000}
    for owner,email,who in ((A,"a@example.test","a"),(B,"b@example.test","b")):
        sql(f"INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES ('{owner}','{email}','Synthetic','fixture',now());"
            f"INSERT INTO coach_feature (coach_id,feature) VALUES ('{owner}','server_copy') ON CONFLICT DO NOTHING;"
            f"INSERT INTO coach_session (coach_id,token_hash,device_name,expires_at) VALUES ('{owner}',decode('{hashtext(state[who])}','hex'),'Synthetic',now()+interval '1 day')")
    cookie_hash=hashtext("assistant-device:"+A+"\x00a@example.test\x00"+state["cookie"])
    sql(f"INSERT INTO assistant_grant(coach_id,enabled,schedule_read,schedule_move_write,diary_read,diary_create,revision) VALUES ('{A}',true,true,true,true,true,4);"
        f"INSERT INTO assistant_device_session(coach_id,token_hash,issued_at,expires_at) VALUES ('{A}',decode('{cookie_hash}','hex'),now(),now()+interval '1 day')")
    state["source_seq"]=change(state["a"],"a",state["day"],1,state["updated"],"Synthetic owner row",start_override=state["day"]+"T12:00")
    state["base_seq"]=change(state["a"],"a",state["day"],2,state["updated"]+1000,"Synthetic owner row")
    change(state["b"],"b",state["day"],1,state["updated"],"Synthetic colleague row")
    session=sql(f"SELECT id FROM coach_session WHERE coach_id='{A}'")
    request=sql(f"INSERT INTO assistant_enrollment_request(coach_id,session_id,reviewed_at,bound_at) VALUES ('{A}',{session},now(),now()) RETURNING request_id")
    assert request and state["base_seq"]>0
    sql(f"INSERT INTO assistant_installation_proof(coach_id,installation_id,session_id,secret_hash,capability,device_id,request_id) VALUES ('{A}','{state['installation']}',{session},decode('{hashtext(state['secret'])}','hex'),'protected_v1','synthetic-a','{request}');"
        f"INSERT INTO owner_protected_cohort_proof(coach_id,epoch,state,selected_session_id,selected_installation_id,selected_device_id,activated_at) VALUES ('{A}','fixture-epoch','ACTIVE',{session},'{state['installation']}','synthetic-a',now());"
        f"INSERT INTO owner_protected_device_ready_proof(coach_id,session_id,installation_id,device_id,epoch,cursor,baseline_hash,report_id) VALUES ('{A}',{session},'{state['installation']}','synthetic-a','fixture-epoch',{state['base_seq']},decode(repeat('00',32),'hex'),'0193a1b2-0000-7000-8000-0000000000ff');"
        f"INSERT INTO owner_sync_fence(coach_id,epoch) VALUES ('{A}','fixture-epoch');"
        f"INSERT INTO owner_protected_row_proof(coach_id,entity,row_id,epoch,initial_seq) VALUES ('{A}','training','synthetic-a','fixture-epoch',{state['source_seq']})")
    # Historical acknowledged move evidence in exactly the old 763 table/lease shape. The fixture
    # already contains the prior and canonical training revisions; this is not a real typed command.
    issued=state["updated"]; canonical=issued+1000; command="fixture-old-move-command"
    sql(f"INSERT INTO assistant_move_write_intent(command_id,coach_id,epoch,grant_revision,session_hash,preview_hash,mobile_session_id,device_id,local_coach_id,training_id,source_seq,source_version,source_updated_at,old_start,new_start,duration_min,type_id,location_id,deps_stamp,issued_at,expires_at,state,canonical_seq,canonical_version,canonical_updated_at,submitted_updated_at) VALUES ('{command}','{A}','fixture-epoch',4,decode(repeat('00',32),'hex'),decode(repeat('11',32),'hex'),{session},'synthetic-a','fixture-local','synthetic-a',{state['source_seq']},1,{issued},'{state['day']}T12:00','{state['day']}T12:15',50,'fixture-type','fixture-place','fixture-deps',{issued},{issued+300000},'ACKNOWLEDGED',{state['base_seq']},2,{canonical},{canonical});"
        f"INSERT INTO assistant_execution_lease_proof(coach_id,command_id,installation_id,epoch,acknowledged) VALUES ('{A}','move:{command}','{state['installation']}',1,true)")
    assert sql("SELECT count(*) FROM assistant_execution_lease_proof WHERE acknowledged")=="1"
    # Existing manual competition result is ordinary and deliberately NOT in new result protection tables.
    result={"id":"old-result","coachId":"fixture-local","clientId":"old-client","date":state["day"],"style":"FREESTYLE","distanceM":25,"poolM":25,"kind":"COMPETITION","timeCs":2150,"version":1,"updatedAt":state["updated"],"deletedAt":None}
    response=json.loads(http("/api/v1/sync/push",token=state["a"],body={"schema_version":30,"device_id":"synthetic-a","changes":[{"entity":"result","id":"old-result","version":1,"updated_at":state["updated"],"deleted_at":None,"data":result}]}))
    assert response["results"][0]["status"]=="accepted"
    empty_result_protection()
    change(state["a"],"a",state["day"],3,state["updated"]+2000,"Legacy attempt",expected="protected_conflict")
    state["digest"]=digest();state["b_digest"]=digest("WHERE owner='"+B+"'");state["recovery"]=recovery_digest()
    state["result_digest"]=digest("WHERE owner='"+A+"' AND entity='result'")
    fd=os.open(state_file,os.O_WRONLY|os.O_CREAT|os.O_EXCL,0o600)
    with os.fdopen(fd,"w") as w: json.dump(state,w)
    print("PASS: synthetic 763/schema26 protected training and ordinary result seeded")
elif sys.argv[1]=="verify-seed":
    state=get_state();empty_result_protection()
    assert digest()==state["digest"] and recovery_digest()==state["recovery"]
    read_checks(state)
    print("PASS: actual 763/schema26 scoped read/move/diary and old protection")
elif sys.argv[1] in ("verify-current","verify-old"):
    empty_result_protection()
    state=get_state()
    assert digest()==state["digest"] and recovery_digest()==state["recovery"]
    read_checks(state)
    assert digest()==state["digest"] and recovery_digest()==state["recovery"]
    if sys.argv[1]=="verify-current":
        change(state["a"],"a",state["day"],3,state["updated"]+2000,"Legacy attempt",expected="protected_conflict")
        assert digest()==state["digest"]
        print("PASS: current schema28 preserved existing scoped grants, ordinary rows and training guard, zero result evidence")
    else:
        change(state["a"],"a",state["day"],3,state["updated"]+2000,"Legacy attempt",expected="protected_conflict")
        data=row("a",state["day"],3,state["updated"]+2000,"Synthetic old binary CAS")
        body={"schema_version":30,"device_id":"synthetic-a","capability":"protected_ordinary_cas_v1","epoch":"fixture-epoch",
              "operation_id":"fixture-old-cas-763","entity":"training","id":"synthetic-a","base_seq":state["base_seq"],
              "version":3,"updated_at":data["updatedAt"],"data":data}
        receipt=json.loads(http("/api/v1/sync/protected-cas-proof/write",token=state["a"],body=body,installation=state["installation"],secret=state["secret"]))
        assert receipt["status"]=="accepted" and receipt["seq"]>state["base_seq"]
        assert digest("WHERE owner='"+B+"'")==state["b_digest"]
        assert digest("WHERE owner='"+A+"' AND entity='result'")==state["result_digest"]
        assert sql("SELECT count(*) FROM sync_row WHERE owner='"+A+"' AND version=3 AND data->>'plan'='Synthetic old binary CAS'")=="1"
        assert recovery_digest()==state["recovery"]
        empty_result_protection()
        state_file.unlink()
        print("PASS: exact 763-source jar on forward schema28 preserved old scoped access/protection, ordinary protected CAS accepted, other owner and old result unchanged")
else:
    raise SystemExit("invalid test phase")
