"""TestFlight: что там сейчас и выпуск новой сборки людям (шаг 5.59).

  python3 testflight.py status
      Последние сборки и как они доходят до людей. Только чтение.
  python3 testflight.py release --version 0.1.0 --build 903 [--dry]
      Сборку, только что выгруженную из main, открыть внешним тестировщикам. Одной выгрузки мало: сборки 529 и 533 так и
      остались лежать, людям они не пришли. Поэтому: дождаться обработки у Apple, написать «Что проверить»
      (.github/testflight.txt), включить уведомление, отправить на проверку, добавить во внешние группы.
      С --dry ничего не меняет, только печатает, что сделал бы; без номера — с последней сборкой. Запускать повторно
      можно: сделанное пропускается.

Репозиторий открытый, журнал запуска видят все: имена, почты и ссылки не печатаются — только вид группы, числа и признаки.
Ключ — ASC_KEY_ID, ASC_ISSUER_ID, ASC_KEY_P8 в окружении. Проверка без Apple — test-testflight.py.
"""
import argparse
import json
import os
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

import jwt

API = os.environ.get("ASC_API", "https://api.appstoreconnect.apple.com/v1")
BUNDLE = "com.akenory.personalka"
WHAT_TO_TEST = Path(__file__).resolve().parents[1] / "testflight.txt"

# Обработка у Apple — обычно 10–30 минут; ответ на отправку, если Apple просит «повторить позже», — ещё до получаса.
PAUSE = float(os.environ.get("ASC_PAUSE", 60))
PROCESSING = 75
SUBMIT = 6
SETTLE = 10

STATES = {
    "READY_FOR_BETA_SUBMISSION": "на проверку не отправлена",
    "WAITING_FOR_BETA_REVIEW": "ждёт проверки Apple",
    "IN_BETA_REVIEW": "Apple проверяет",
    "BETA_APPROVED": "Apple одобрила",
    "READY_FOR_BETA_TESTING": "готова, людям ещё не открыта",
    "IN_BETA_TESTING": "у людей",
    "BETA_REJECTED": "Apple отклонила",
    "MISSING_EXPORT_COMPLIANCE": "нет ответа о шифровании",
    "EXPIRED": "срок вышел",
    "PROCESSING": "обрабатывается",
}


class Refused(Exception):
    """Apple отказала; текст — её словами."""


def token() -> str:
    now = int(time.time())
    payload = {"iss": os.environ["ASC_ISSUER_ID"], "iat": now, "exp": now + 600, "aud": "appstoreconnect-v1"}
    return jwt.encode(payload, os.environ["ASC_KEY_P8"].strip() + "\n", algorithm="ES256", headers={"kid": os.environ["ASC_KEY_ID"], "typ": "JWT"})


def reason(error: urllib.error.HTTPError) -> str:
    try:
        errors = json.load(error)["errors"]
        return f"{error.code}: " + "; ".join(f"{e.get('code')} — {e.get('detail') or e.get('title')}" for e in errors)
    except (ValueError, KeyError):
        return str(error.code)


def call(method: str, path: str, body: dict | None = None, **query) -> dict:
    """Запрос к App Store Connect. Сбой связи и «слишком часто» повторяются, отказ — сразу [Refused]."""
    url = f"{API}/{path}" + ("?" + urllib.parse.urlencode(query) if query else "")
    failure = ""
    for attempt in range(5):
        if attempt:
            time.sleep(PAUSE / 6 * attempt)
        request = urllib.request.Request(
            url, method=method, data=None if body is None else json.dumps(body).encode(),
            headers={"Authorization": f"Bearer {token()}", "Content-Type": "application/json"},
        )
        try:
            with urllib.request.urlopen(request, timeout=30) as answer:
                text = answer.read()
                return json.loads(text) if text else {}
        except urllib.error.HTTPError as e:
            failure = reason(e)
            if e.code != 429 and e.code < 500:
                break
        except OSError as e:
            failure = f"нет связи ({type(e).__name__})"
    raise Refused(failure)


def get(path: str, **query) -> dict:
    return call("GET", path, **query)


def app_id() -> str:
    return get("apps", **{"filter[bundleId]": BUNDLE})["data"][0]["id"]


def count(answer: dict) -> int:
    return answer.get("meta", {}).get("paging", {}).get("total", len(answer.get("data", [])))


# ---------- Состояние ----------

def status() -> None:
    app = app_id()
    builds = get("builds", **{
        "filter[app]": app, "sort": "-uploadedDate", "limit": 5, "include": "buildBetaDetail,preReleaseVersion",
        "fields[builds]": "version,uploadedDate,expirationDate,expired,processingState,buildBetaDetail,preReleaseVersion",
    })
    linked = {(i["type"], i["id"]): i["attributes"] for i in builds.get("included", [])}
    print("Сборки, новые сверху:")
    for b in builds["data"]:
        a = b["attributes"]
        detail = linked.get(("buildBetaDetails", (b["relationships"]["buildBetaDetail"].get("data") or {}).get("id")), {})
        version = linked.get(("preReleaseVersions", (b["relationships"]["preReleaseVersion"].get("data") or {}).get("id")), {})
        outside = detail.get("externalBuildState")
        print(f"  {version.get('version')} ({a['version']}) · загружена {a['uploadedDate'][:16]} · действует до {(a['expirationDate'] or '')[:10]}"
              f" · {a['processingState']} · внутри: {detail.get('internalBuildState')} · снаружи: {outside} — {STATES.get(outside, '?')}")
    groups = get("betaGroups", **{"filter[app]": app, "limit": 50})["data"]
    print(f"Групп: {len(groups)}")
    for i, g in enumerate(groups, 1):
        a = g["attributes"]
        people = count(get(f"betaGroups/{g['id']}/relationships/betaTesters", limit=1))
        has = [b["attributes"]["version"] for b in get(f"betaGroups/{g['id']}/builds", limit=200, **{"fields[builds]": "version"})["data"]]
        last = max(has, key=lambda v: int(v) if v.isdigit() else 0, default="нет")
        print(f"  группа {i}: {'внутренняя' if a.get('isInternalGroup') else 'внешняя'} · людей {people} · все сборки сами: {a.get('hasAccessToAllBuilds')}"
              f" · вход по ссылке: {a.get('publicLinkEnabled')} · сборок {len(has)}, последняя {last}")


# ---------- Выпуск ----------

class Release:
    def __init__(self, version: str | None, number: str | None, dry: bool):
        self.app, self.dry, self.build = app_id(), dry, ""
        self.version, self.number = (version, number) if number else self.newest()
        self.name = f"{self.version} ({self.number})"

    def newest(self) -> tuple[str, str]:
        answer = get("builds", **{
            "filter[app]": self.app, "sort": "-uploadedDate", "limit": 1, "include": "preReleaseVersion", "fields[builds]": "version,preReleaseVersion",
        })
        return next(i["attributes"]["version"] for i in answer["included"] if i["type"] == "preReleaseVersions"), answer["data"][0]["attributes"]["version"]

    def change(self, what: str, method: str, path: str, body: dict) -> None:
        if not self.dry:
            call(method, path, body)
        print(f"  {'сделал бы' if self.dry else 'сделано'}: {what}", flush=True)

    def look(self) -> tuple[str, str]:
        """Обработана ли сборка и что с ней снаружи; сборки ещё нет в списке — пустые."""
        answer = get("builds", **{
            "filter[app]": self.app, "filter[version]": self.number, "filter[preReleaseVersion.version]": self.version,
            "include": "buildBetaDetail", "fields[builds]": "version,processingState,expired,buildBetaDetail", "limit": 1,
        })
        if not answer["data"]:
            return "", ""
        self.build = answer["data"][0]["id"]
        detail = next((i for i in answer.get("included", []) if i["type"] == "buildBetaDetails"), {"attributes": {}})
        return answer["data"][0]["attributes"]["processingState"], detail["attributes"].get("externalBuildState") or ""

    def processed(self) -> str:
        """Ждёт, пока Apple обработает сборку. Возвращает её состояние снаружи."""
        shown = None
        for minute in range(PROCESSING):
            done, outside = self.look()
            if (done, outside) != shown:
                print(f"  сборка {self.name}: {done or 'ещё не появилась'}{' · ' + STATES.get(outside, outside) if outside else ''}", flush=True)
                shown = (done, outside)
            if done in ("FAILED", "INVALID"):
                raise Refused(f"обработка сборки {self.name} не удалась: {done}. Причина — в письме Apple")
            if done == "VALID" and outside != "PROCESSING":
                return outside
            if self.dry:
                raise Refused(f"сборка {self.name} не готова")
            time.sleep(PAUSE)
        raise Refused(f"за {PROCESSING} минут Apple не обработала сборку {self.name}. Перезапустить это задание")

    def tell(self) -> None:
        """«Что проверить» — на всех языках, которые у сборки есть; нет ни одного — русский."""
        text = WHAT_TO_TEST.read_text(encoding="utf-8").strip()
        there = get(f"builds/{self.build}/betaBuildLocalizations")["data"]
        for one in there:
            if one["attributes"].get("whatsNew") != text:
                self.change(f"«Что проверить», язык {one['attributes']['locale']}", "PATCH", f"betaBuildLocalizations/{one['id']}",
                            {"data": {"type": "betaBuildLocalizations", "id": one["id"], "attributes": {"whatsNew": text}}})
        if not there:
            self.change("«Что проверить», язык ru", "POST", "betaBuildLocalizations", {"data": {
                "type": "betaBuildLocalizations", "attributes": {"locale": "ru", "whatsNew": text},
                "relationships": {"build": {"data": {"type": "builds", "id": self.build}}},
            }})

    def notify(self) -> None:
        detail = get(f"builds/{self.build}/buildBetaDetail")["data"]
        if not detail["attributes"].get("autoNotifyEnabled"):
            self.change("уведомление людям — само, как только сборка доступна", "PATCH", f"buildBetaDetails/{detail['id']}",
                        {"data": {"type": "buildBetaDetails", "id": detail["id"], "attributes": {"autoNotifyEnabled": True}}})

    def submit(self) -> None:
        """На проверку Apple. Просит «повторить позже» — повторяется; пока на проверке другая сборка, эту не возьмут."""
        for attempt in range(SUBMIT):
            try:
                return self.change("на проверку Apple", "POST", "betaAppReviewSubmissions", {"data": {
                    "type": "betaAppReviewSubmissions", "relationships": {"build": {"data": {"type": "builds", "id": self.build}}},
                }})
            except Refused as e:
                # Ответ мог потеряться по дороге, а сборка уже отправлена.
                if self.look()[1] != "READY_FOR_BETA_SUBMISSION":
                    return
                print(f"  Apple не приняла: {e}", flush=True)
                if attempt == SUBMIT - 1:
                    raise Refused(f"Apple не приняла сборку {self.name} на проверку: {e}.{self.busy()} Людям она не открыта."
                                  " Перезапустить это задание позже") from e
                time.sleep(PAUSE * 5)

    def busy(self) -> str:
        others = get("builds", **{
            "filter[app]": self.app, "filter[betaAppReviewSubmission.betaReviewState]": "WAITING_FOR_REVIEW,IN_REVIEW", "fields[builds]": "version", "limit": 5,
        })["data"]
        return f" Ещё на проверке — сборка {', '.join(b['attributes']['version'] for b in others)}." if others else ""

    def open(self) -> None:
        groups = [g for g in get("betaGroups", **{"filter[app]": self.app, "limit": 50})["data"] if not g["attributes"].get("isInternalGroup")]
        if not groups:
            raise Refused("внешних групп в TestFlight нет")
        for i, group in enumerate(groups, 1):
            has = get(f"betaGroups/{group['id']}/relationships/builds", limit=200)["data"]
            if self.build not in [b["id"] for b in has]:
                self.change(f"открыта внешней группе {i}", "POST", f"betaGroups/{group['id']}/relationships/builds",
                            {"data": [{"type": "builds", "id": self.build}]})

    def run(self) -> str:
        """Весь выпуск; возвращает, чем кончилось."""
        outside = self.processed()
        if outside in ("BETA_REJECTED", "MISSING_EXPORT_COMPLIANCE", "EXPIRED"):
            raise Refused(f"сборка {self.name}: {STATES[outside]}")
        self.tell()
        self.notify()
        if outside == "READY_FOR_BETA_SUBMISSION":
            self.submit()
        self.open()
        if self.dry:
            return f"Сборка {self.name}: проба, ничего не изменено"
        for _ in range(SETTLE):
            outside = self.look()[1]
            if outside == "IN_BETA_TESTING":
                return f"Сборка {self.name} у людей: TestFlight пришлёт им уведомление"
            time.sleep(PAUSE)
        return f"Сборка {self.name}: {STATES.get(outside, outside)}. Одобрят — TestFlight сам пришлёт людям уведомление"


def main() -> None:
    parser = argparse.ArgumentParser()
    commands = parser.add_subparsers(dest="command", required=True)
    commands.add_parser("status")
    one = commands.add_parser("release")
    one.add_argument("--version")
    one.add_argument("--build")
    one.add_argument("--dry", action="store_true")
    args = parser.parse_args()
    if args.command == "status":
        return status()
    if not (args.version and args.build) and not args.dry:
        one.error("для выпуска нужны --version и --build")
    try:
        print(f"::notice title=iPhone: TestFlight::{Release(args.version, args.build, args.dry).run()}")
    except Refused as e:
        print(f"::error title=iPhone: TestFlight::{e}")
        sys.exit(1)


if __name__ == "__main__":
    main()
