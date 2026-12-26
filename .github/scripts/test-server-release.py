import hashlib,os,pathlib,subprocess,tempfile,zipfile
root=pathlib.Path(__file__).resolve().parents[2]
script=root/".github/scripts/server-release.sh"
# Exact mobile update path and unchanged publish body; only marker exclusion is new.
old=subprocess.check_output(["git","show","556d674c92c5916c23c1a97270ffe7164378c280:.github/workflows/build.yml"],text=True)
new=(root/".github/workflows/build.yml").read_text()
ios=(root/".github/workflows/ios.yml").read_text()
old_publish=old[old.index('      - name: «Последняя сборка» в релизах'):]
assert old_publish.replace("github.event_name == 'push'","github.event_name == 'push' && !contains(github.event.head_commit.message, '[server-only]')",1).strip() in new
assert "if: github.event_name != 'push' || !contains(github.event.head_commit.message, '[server-only]')" in ios
rules=(root/"shared/domain/src/commonMain/kotlin/com/akenory/personalka/domain/about/AboutRules.kt").read_text()
assert "/releases/tags/latest-build" in rules and "/releases/download/latest-build/personalka.apk" in rules
with tempfile.TemporaryDirectory() as work:
    w=pathlib.Path(work); sub=w/"server/build/libs";sub.mkdir(parents=True)
    jar=sub/"personalka-server.jar"
    with zipfile.ZipFile(jar,"w") as z:z.writestr("META-INF/MANIFEST.MF","Implementation-Version: 0.1.123\n")
    sha=hashlib.sha256(jar.read_bytes()).hexdigest()
    (w/"checksum").write_text(sha+"  personalka-server.jar\n")
    fake=w/"gh";fake.write_text("""#!/usr/bin/env python3
import os,sys,pathlib,shutil
a=sys.argv[1:];w=pathlib.Path(os.environ['FAKE_WORK'])
with (w/'calls').open('a') as f:f.write(' '.join(a[:3])+'\\n')
assert a[0]=='release'
if a[1]=='view':
    if os.environ.get('MISSING')=='1' and a[2]=='server-build':sys.exit(1)
    print(os.environ['TARGET'])
elif a[1]=='delete':assert a[2]=='server-build'
elif a[1]=='create':
    assert a[2]=='server-build' and '--latest=false' in a
    assert [pathlib.Path(p).name for p in a[3:5]]==['personalka-server.jar','personalka-server.jar.sha256']
    assert '--target' in a and a[a.index('--target')+1]==os.environ['TARGET']
elif a[1]=='download':
    out=a[a.index('--pattern')+1]
    if out.endswith('.sha256'):
        shutil.copyfile(w/'checksum',out)
        if os.environ.get('CORRUPT')=='1':pathlib.Path(out).write_text('0'*64+'  personalka-server.jar\\n')
    else:shutil.copyfile(w/'server/build/libs/personalka-server.jar',out)
else:raise AssertionError(a)
""");fake.chmod(0o755)
    subprocess.run(["git","init","-q"],cwd=w,check=True)
    subprocess.run(["git","-c","user.name=Fixture","-c","user.email=fixture@example.test","commit","--allow-empty","-qm","fixture"],cwd=w,check=True)
    target=subprocess.check_output(["git","rev-parse","HEAD"],cwd=w,text=True).strip()
    env=os.environ|{"PATH":str(w)+":"+os.environ["PATH"],"FAKE_WORK":str(w),"TARGET":target,"GITHUB_REF":"refs/heads/main","GITHUB_EVENT_NAME":"push","GITHUB_SHA":target,"GITHUB_RUN_NUMBER":"123","GITHUB_ENV":str(w/"env")}
    def run(args,ok=True,extra={}):
        p=subprocess.run(["bash",str(script),*args],cwd=w,env=env|extra,capture_output=True,text=True)
        assert (p.returncode==0)==ok,(args,p.stdout,p.stderr)
    run(["publish"])
    assert "latest-build" not in (w/"calls").read_text()
    run(["fetch",target,"123"])
    run(["fetch","0"*40,"123"],False)
    run(["fetch",target,"124"],False)
    run(["fetch",target,"123"],False,{"CORRUPT":"1"})
    run(["fetch",target,"123"],False,{"MISSING":"1"})
    run(["fetch","","","allow-legacy"],True,{"MISSING":"1"})
    run(["publish"],False,{"GITHUB_REF":"refs/heads/release/test"})
print("PASS: server-only publication/selection mock, exact SHA/version/checksum, no fallback on deploy, old mobile body/URL preserved, iPhone push skip")
