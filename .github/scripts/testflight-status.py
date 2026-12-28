"""Что сейчас в TestFlight (шаг 5.59): последние сборки и как они доходят до людей. Только чтение.

Репозиторий открытый, журнал запуска видят все: имена, почты и ссылки не печатаются — только вид группы, числа и признаки.
У внутренней группы новая сборка появляется сама («Автоматическое распространение»), внешней сборку нужно добавить,
и первую сборку каждой версии проверяет Apple.

Запуск: python3 testflight-status.py  (ASC_KEY_ID, ASC_ISSUER_ID, ASC_KEY_P8 — в окружении).
"""
import json
import os
import time
import urllib.parse
import urllib.request

import jwt

API = "https://api.appstoreconnect.apple.com/v1"
BUNDLE = "com.akenory.personalka"


def token() -> str:
    now = int(time.time())
    payload = {"iss": os.environ["ASC_ISSUER_ID"], "iat": now, "exp": now + 600, "aud": "appstoreconnect-v1"}
    return jwt.encode(payload, os.environ["ASC_KEY_P8"].strip() + "\n", algorithm="ES256", headers={"kid": os.environ["ASC_KEY_ID"], "typ": "JWT"})


def get(path: str, auth: str, **query) -> dict:
    url = f"{API}/{path}" + ("?" + urllib.parse.urlencode(query) if query else "")
    with urllib.request.urlopen(urllib.request.Request(url, headers={"Authorization": f"Bearer {auth}"}), timeout=30) as r:
        return json.load(r)


def count(answer: dict) -> int:
    return answer.get("meta", {}).get("paging", {}).get("total", len(answer.get("data", [])))


def main() -> None:
    auth = token()
    app = get("apps", auth, **{"filter[bundleId]": BUNDLE})["data"][0]["id"]
    builds = get("builds", auth, **{
        "filter[app]": app, "sort": "-uploadedDate", "limit": 5, "include": "buildBetaDetail,preReleaseVersion",
        "fields[builds]": "version,uploadedDate,expirationDate,expired,processingState,buildBetaDetail,preReleaseVersion",
    })
    linked = {(i["type"], i["id"]): i["attributes"] for i in builds.get("included", [])}
    print("Сборки, новые сверху:")
    numbers = {}
    for b in builds["data"]:
        a = b["attributes"]
        detail = linked.get(("buildBetaDetails", (b["relationships"]["buildBetaDetail"].get("data") or {}).get("id")), {})
        version = linked.get(("preReleaseVersions", (b["relationships"]["preReleaseVersion"].get("data") or {}).get("id")), {})
        numbers[b["id"]] = a["version"]
        print(f"  {version.get('version')} ({a['version']}) · загружена {a['uploadedDate'][:16]} · действует до {(a['expirationDate'] or '')[:10]}"
              f" · {a['processingState']} · внутри: {detail.get('internalBuildState')} · снаружи: {detail.get('externalBuildState')}")
    groups = get("betaGroups", auth, **{"filter[app]": app, "limit": 50})["data"]
    print(f"Групп: {len(groups)}")
    for i, g in enumerate(groups, 1):
        a = g["attributes"]
        people = count(get(f"betaGroups/{g['id']}/relationships/betaTesters", auth, limit=1))
        has = [b["attributes"]["version"] for b in get(f"betaGroups/{g['id']}/builds", auth, limit=200, **{"fields[builds]": "version"})["data"]]
        last = max(has, key=lambda v: int(v) if v.isdigit() else 0, default="нет")
        print(f"  группа {i}: {'внутренняя' if a.get('isInternalGroup') else 'внешняя'} · людей {people} · все сборки сами: {a.get('hasAccessToAllBuilds')}"
              f" · вход по ссылке: {a.get('publicLinkEnabled')} · сборок {len(has)}, последняя {last}")


if __name__ == "__main__":
    main()
