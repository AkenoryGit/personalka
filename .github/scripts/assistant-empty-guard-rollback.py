"""Synthetic pre-activation rollback only. Never run old server binary against protected rows."""
import base64, datetime, hashlib, json, os, pathlib, ssl, subprocess, sys, urllib.request

assert os.environ["PGDATABASE"] == "assistant_pre_activation_rollback_test"
assert os.environ["TRENER_DB_URL"] == "jdbc:postgresql://127.0.0.1:5432/assistant_pre_activation_rollback_test"
assert os.environ["PGUSER"] == "assistant_fixture"
origin = "https://assistant.example.test"
A = "0193a1b2-0000-7000-8000-00000000000a"
B = "0193a1b2-0000-7000-8000-00000000000b"
state_file = pathlib.Path(os.environ["RUNNER_TEMP"]) / "assistant-empty-rollback-state"
ca = pathlib.Path(os.environ["RUNNER_TEMP"]) / "assistant-runtime.crt"
opener = urllib.request.build_opener(urllib.request.ProxyHandler({}), urllib.request.HTTPSHandler(context=ssl.create_default_context(cafile=str(ca))))

def sql(query):
    r = subprocess.run(["psql","-X","-v","ON_ERROR_STOP=1","-Atq","-c",query],check=True,capture_output=True,text=True)
    return r.stdout.strip()

def hashtext(text):
    return hashlib.sha256(text.encode("utf-8")).hexdigest()

def key():
    return base64.urlsafe_b64encode(os.urandom(32)).decode().rstrip("=")

def http(path, token=None, cookie=None, body=None):
    headers = {}
    if token: headers["Authorization"] = "Bearer " + token
    if cookie: headers["Cookie"] = "assistant_device=" + cookie
    raw = None
    if body is not None:
        raw = json.dumps(body).encode()
        headers["Content-Type"] = "application/json"
    req = urllib.request.Request(origin+path,data=raw,headers=headers)
    with opener.open(req,timeout=12) as res:
        assert res.status == 200
        return res.read().decode()

def empty_protection():
    for table in ("owner_protected_row_proof","owner_sync_reserved_row","assistant_execution_lease_proof",
                  "assistant_move_write_intent","assistant_diary_wire_proof_intent","owner_protected_ordinary_receipt_proof",
                  "owner_sync_fence","assistant_installation_proof","owner_protected_cohort_proof","assistant_enrollment_request"):
        assert sql("SELECT count(*) FROM "+table) == "0"

def digest(where=""):
    return sql("SELECT md5(string_agg(to_jsonb(sync_row)::text,',' ORDER BY owner,entity,id)) FROM sync_row "+where)

def change(token,who,day,version,updated,plan):
    local_id="synthetic-"+who
    start=day+("T12:15" if who=="a" else "T17:45")
    row={"id":local_id,"start":start,"durationMin":50,"status":"PLANNED","plan":plan,"version":version,"updatedAt":updated}
    payload={"schema_version":30,"device_id":"synthetic-"+who,"changes":[{"entity":"training","id":local_id,
        "version":version,"updated_at":updated,"deleted_at":None,"data":row}]}
    result=json.loads(http("/api/v1/sync/push",token=token,body=payload))
    assert result["results"][0]["status"] == "accepted"

def read_checks(state):
    for who in ("a","b"):
        page=json.loads(http("/api/v1/sync/pull?since=0&schema_version=30",token=state[who]))
        assert [x["id"] for x in page["changes"] if x["entity"]=="training"] == ["synthetic-"+who]
        assert all("protected_epoch" not in x for x in page["changes"])
    html=http("/assistant?from="+state["day"]+"&to="+state["day"],cookie=state["cookie"])
    assert "Расписание: только чтение" in html and "12:15" in html and "17:45" not in html
    assert "Перенести тренировку" not in html and "Записать дневник проведённой тренировки" not in html
    assert sql("SELECT count(*) FROM assistant_grant WHERE enabled AND schedule_read AND NOT schedule_move_write AND NOT diary_read AND NOT diary_create") == "1"
    assert sql("SELECT count(*) FROM assistant_device_session") == "1"

if sys.argv[1]=="seed":
    assert sql("SELECT count(*) FROM coach") == "0"
    empty_protection()
    state={"a":key(),"b":key(),"cookie":key(),"day":(datetime.datetime.now(datetime.timezone.utc)+datetime.timedelta(hours=5)).date().isoformat(),
           "updated":int(datetime.datetime.now(datetime.timezone.utc).timestamp()*1000)}
    for owner,email,who in ((A,"a@example.test","a"),(B,"b@example.test","b")):
        sql(f"INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES ('{owner}','{email}','Synthetic','fixture',now());"
            f"INSERT INTO coach_feature (coach_id,feature) VALUES ('{owner}','server_copy') ON CONFLICT DO NOTHING;"
            f"INSERT INTO coach_session (coach_id,token_hash,device_name,expires_at) VALUES ('{owner}',decode('{hashtext(state[who])}','hex'),'Synthetic',now()+interval '1 day')")
    cookie_hash=hashtext("assistant-device:"+A+"\x00a@example.test\x00"+state["cookie"])
    sql(f"INSERT INTO assistant_grant(coach_id,enabled,schedule_read,revision) VALUES ('{A}',true,true,1);"
        f"INSERT INTO assistant_device_session(coach_id,token_hash,issued_at,expires_at) VALUES ('{A}',decode('{cookie_hash}','hex'),now(),now()+interval '1 day')")
    change(state["a"],"a",state["day"],1,state["updated"],"Synthetic owner row")
    change(state["b"],"b",state["day"],1,state["updated"],"Synthetic colleague row")
    read_checks(state);empty_protection()
    state["digest"]=digest();state["b_digest"]=digest("WHERE owner='"+B+"'")
    fd=os.open(state_file,os.O_WRONLY|os.O_CREAT|os.O_EXCL,0o600)
    with os.fdopen(fd,"w") as w: json.dump(state,w)
    print("PASS: synthetic current schema26 guard empty, ordinary own rows/read grant verified")
elif sys.argv[1]=="verify-old":
    empty_protection()
    with state_file.open() as r: state=json.load(r)
    assert digest()==state["digest"]
    read_checks(state)
    assert digest()==state["digest"]
    change(state["a"],"a",state["day"],2,state["updated"]+1000,"Synthetic old binary accepted")
    assert digest("WHERE owner='"+B+"'")==state["b_digest"]
    assert sql("SELECT count(*) FROM sync_row WHERE owner='"+A+"' AND version=2 AND data->>'plan'='Synthetic old binary accepted'")=="1"
    empty_protection()
    state_file.unlink()
    print("PASS: actual old 647-source server jar on forward schema26 with zero protected evidence, same read cookie/grant/row digest, ordinary A update accepted and B unchanged")
else:
    raise SystemExit("invalid test phase")
