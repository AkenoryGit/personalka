"""Read-only public release fingerprint; excludes mutable download count."""
import hashlib,json,os,pathlib,re,subprocess,tempfile
repo=os.environ.get("GITHUB_REPOSITORY","AkenoryGit/personalka")
assert repo=="AkenoryGit/personalka"
def gh(*args):return subprocess.check_output(["gh",*args],text=True)
release=json.loads(gh("api",f"repos/{repo}/releases/tags/latest-build"))
tag=json.loads(gh("api",f"repos/{repo}/git/ref/tags/latest-build"))["object"]
keys=("id","tag_name","target_commitish","name","body","created_at","published_at","prerelease","draft")
metadata={k:release[k] for k in keys}
metadata["tag_object"]=tag
assets=[]
with tempfile.TemporaryDirectory() as work:
    subprocess.run(["gh","release","download","latest-build","--repo",repo,"--dir",work],check=True)
    for a in sorted(release["assets"],key=lambda x:x["name"]):
        name=a["name"]
        assert pathlib.Path(name).name==name
        p=pathlib.Path(work)/name
        assert p.is_file() and p.stat().st_size==a["size"]
        sha=hashlib.sha256(p.read_bytes()).hexdigest()
        assets.append({k:a.get(k) for k in ("id","name","size","label","content_type","created_at","updated_at","digest")}|{"sha256":sha})
    assert {"personalka.apk","personalka-watch.apk","personalka-import.jar","personalka-server.jar"} <= {a["name"] for a in assets}
metadata["assets"]=assets
print("MOBILE_RELEASE_FINGERPRINT="+hashlib.sha256(json.dumps(metadata,sort_keys=True,ensure_ascii=False,separators=(",",":")).encode()).hexdigest())
m=re.search(r"Сборка (\d+)",release["body"]);assert m
print("MOBILE_BUILD="+m.group(1))
for a in assets:print(f"MOBILE_ASSET={a['name']} id={a['id']} bytes={a['size']} sha256={a['sha256']}")
