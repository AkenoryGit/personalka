#!/usr/bin/env bash
# Переключение версии сервера на VPS и откат (ТЗ 7.4). Запускает выкладка из GitHub Actions по SSH:
#   server.sh switch <N>   — включить версию 0.1.N из /opt/trener/releases/<N>; /health не ответил — вернуть прежнюю
#   server.sh rollback     — вернуть ближайшую младшую версию, которая не падала (кнопка «Откат сервера»)
#   server.sh status       — какая версия включена и что отвечает /health
# Версии лежат в /opt/trener/releases/<N>/personalka-server.jar, включённая — ссылка /opt/trener/current.
# Запускается от root (выкладка заходит root, как у Planovo); кладёт его deploy/setup.sh.
set -euo pipefail

ROOT=${TRENER_ROOT:-/opt/trener}
PORT=${TRENER_PORT:-8090}
KEEP=5          # сколько версий хранить для отката
WAIT=${TRENER_WAIT:-60}  # сколько секунд ждать ответа /health

current() { if [ -L "$ROOT/current" ]; then basename "$(readlink "$ROOT/current")"; fi; }

# Ответ /health с нужной версией: старая версия, ещё не остановившаяся, не считается.
healthy() {
    local version=$1 body
    for _ in $(seq "$WAIT"); do
        if body=$(curl -fsS --max-time 2 "http://127.0.0.1:$PORT/health" 2>/dev/null) && grep -qx "версия 0.1.$version" <<<"$body"; then
            echo "$body"
            return 0
        fi
        sleep 1
    done
    return 1
}

link() {
    ln -sfn "releases/$1" "$ROOT/current.new" || return 1
    mv -T "$ROOT/current.new" "$ROOT/current" || return 1
    # Ручной перезапуск — не «падения подряд»: без сброса после упавшей версии systemd не запустит и прежнюю.
    systemctl reset-failed trener 2>/dev/null || true
    systemctl restart trener
}

# The build binds this manifest capability to the implementation. Deployment already verifies exact source
# and artifact checksum. A missing/unreadable marker is NOT guard-capable.
result_guard_artifact() {
    python3 -I - "$ROOT/releases/$1/personalka-server.jar" "$2" >/dev/null 2>&1 <<'PYJAR'
import sys,zipfile
with zipfile.ZipFile(sys.argv[1]) as z:
    names=set(z.namelist())
    manifest=z.read("META-INF/MANIFEST.MF").decode("utf-8").splitlines()
    assert sys.argv[2] in ("v1","v2") and manifest.count("Personalka-Result-Guard: "+sys.argv[2])==1
    if sys.argv[2]=="v2": assert "db/migration/V29__linked_competition_result_guard.sql" in names
    assert "com/akenory/personalka/server/OwnerProtectedCasProof.class" in names
    assert "db/migration/V27__assistant_result_reservation_guard.sql" in names
    assert "db/migration/V28__assistant_competition_card_result_proof.sql" in names
PYJAR
}

# Query the actual local service DB as postgres, read-only and bounded. No row contents, identities or keys
# in output. Never use an ambiguous/unknown schema as evidence that an older binary is safe.
db_read() {
    runuser -u postgres -- env -i PATH=/usr/bin:/bin PGOPTIONS='-c default_transaction_read_only=on -c statement_timeout=5000' \
        psql -XqAt -h /var/run/postgresql -p 5432 -U postgres -d trener -v ON_ERROR_STOP=1 -c "$1" 2>/dev/null
}
legacy_result_safe() {
    local target=$1 schema
    # The only permitted unmarked binary after this rollout is the previously proven 763 release.
    [[ "$target" == 763 ]] || return 1
    python3 -I - "$ROOT/releases/$target/personalka-server.jar" >/dev/null 2>&1 <<'PYJAR'
import sys,zipfile
with zipfile.ZipFile(sys.argv[1]) as z:
    assert z.read("META-INF/MANIFEST.MF").decode().splitlines().count("Implementation-Version: 0.1.763")==1
PYJAR
    [[ $? == 0 ]] || return 1
    # An enabled future result profile is itself a rollback blocker until explicitly disabled.
    local service_env=/etc/trener/trener.env
    [[ -f "$service_env" && ! -L "$service_env" && -r "$service_env" &&
       "$(stat -c '%U:%G:%a' "$service_env")" == root:trener:640 ]] || return 1
    local grep_status=0
    grep -qE '(^|[[:space:]])TRENER_ASSISTANT_(RESULT_PROFILE|LINKED_RESULT_PROFILE)' "$service_env" || grep_status=$?
    [[ "$grep_status" == 1 ]] || return 1
    schema=$(db_read "SELECT max(version::int) FROM flyway_schema_history WHERE success AND version ~ '^[0-9]+$'") || return 1
    [[ "$schema" =~ ^(26|27|28)$ ]] || return 1
    [[ "$(db_read "SELECT count(*) FROM flyway_schema_history WHERE NOT success")" == 0 ]] || return 1
    [[ "$(db_read "SELECT count(*) FROM owner_protected_row_proof WHERE entity='result'")" == 0 ]] || return 1
    [[ "$(db_read "SELECT count(*) FROM owner_sync_reserved_row WHERE entity='result'")" == 0 ]] || return 1
    [[ "$(db_read "SELECT count(*) FROM owner_protected_ordinary_receipt_proof WHERE entity='result'")" == 0 ]] || return 1
    # Every current typed lease must belong to a known pre-result move/diary intent; unknown leases fail closed.
    [[ "$(db_read "SELECT count(*) FROM assistant_execution_lease_proof l WHERE NOT EXISTS (SELECT 1 FROM assistant_move_write_intent m WHERE m.coach_id=l.coach_id AND l.command_id=('move:'||m.command_id)) AND NOT EXISTS (SELECT 1 FROM assistant_diary_wire_proof_intent d WHERE d.coach_id=l.coach_id AND l.command_id=('diary:'||d.command_id))")" == 0 ]] || return 1
    if ((schema>=27)); then
        [[ "$(db_read "SELECT count(*) FROM owner_result_reservation_proof")" == 0 ]] || return 1
    else
        [[ "$(db_read "SELECT to_regclass('public.owner_result_reservation_proof') IS NULL")" == t ]] || return 1
    fi
    if ((schema>=28)); then
        [[ "$(db_read "SELECT count(*) FROM assistant_result_create_intent")" == 0 ]] || return 1
        [[ "$(db_read "SELECT count(*) FROM assistant_result_device_ready_proof")" == 0 ]] || return 1
        [[ "$(db_read "SELECT count(*) FROM assistant_grant WHERE result_competition_create")" == 0 ]] || return 1
    else
        [[ "$(db_read "SELECT to_regclass('public.assistant_result_create_intent') IS NULL AND to_regclass('public.assistant_result_device_ready_proof') IS NULL")" == t ]] || return 1
        [[ "$(db_read "SELECT count(*) FROM information_schema.columns WHERE table_schema='public' AND table_name='assistant_grant' AND column_name='result_competition_create'")" == 0 ]] || return 1
    fi
}


# The previously proved v1 artifact 824 understands standalone results, not linked start/result pairs.
# Preserve existing result grants, intents and receipts, but deny any linked evidence or unknown lease.
legacy_linked_safe() {
    local target=$1 schema
    [[ "$target" == 824 ]] && result_guard_artifact "$target" v1 || return 1
    python3 -I - "$ROOT/releases/$target/personalka-server.jar" >/dev/null 2>&1 <<'PYJAR'
import sys,zipfile
with zipfile.ZipFile(sys.argv[1]) as z:
    assert z.read("META-INF/MANIFEST.MF").decode().splitlines().count("Implementation-Version: 0.1.824")==1
PYJAR
    [[ $? == 0 ]] || return 1
    local service_env=/etc/trener/trener.env
    [[ -f "$service_env" && ! -L "$service_env" && -r "$service_env" &&
       "$(stat -c '%U:%G:%a' "$service_env")" == root:trener:640 ]] || return 1
    local grep_status=0
    grep -qE '(^|[[:space:]])TRENER_ASSISTANT_LINKED_RESULT_PROFILE' "$service_env" || grep_status=$?
    [[ "$grep_status" == 1 ]] || return 1
    schema=$(db_read "SELECT max(version::int) FROM flyway_schema_history WHERE success AND version ~ '^[0-9]+$'") || return 1
    [[ "$schema" =~ ^(28|29|30)$ ]] || return 1
    [[ "$(db_read "SELECT count(*) FROM flyway_schema_history WHERE NOT success")" == 0 ]] || return 1
    [[ "$(db_read "SELECT count(*) FROM owner_protected_row_proof WHERE entity='competition_start'")" == 0 ]] || return 1
    [[ "$(db_read "SELECT count(*) FROM owner_sync_reserved_row WHERE entity='competition_start'")" == 0 ]] || return 1
    [[ "$(db_read "SELECT count(*) FROM owner_protected_ordinary_receipt_proof WHERE entity='competition_start'")" == 0 ]] || return 1
    [[ "$(db_read "SELECT count(*) FROM assistant_execution_lease_proof l WHERE NOT EXISTS (SELECT 1 FROM assistant_move_write_intent m WHERE m.coach_id=l.coach_id AND l.command_id=('move:'||m.command_id)) AND NOT EXISTS (SELECT 1 FROM assistant_diary_wire_proof_intent d WHERE d.coach_id=l.coach_id AND l.command_id=('diary:'||d.command_id)) AND NOT EXISTS (SELECT 1 FROM assistant_result_create_intent r WHERE r.coach_id=l.coach_id AND l.command_id=('result:'||r.command_id))")" == 0 ]] || return 1
    if ((schema>=29)); then
        [[ "$(db_read "SELECT count(*) FROM owner_linked_competition_result_proof")" == 0 ]] || return 1
    else
        [[ "$(db_read "SELECT to_regclass('public.owner_linked_competition_result_proof') IS NULL")" == t ]] || return 1
    fi
    if ((schema>=30)); then
        [[ "$(db_read "SELECT count(*) FROM assistant_linked_result_create_intent")" == 0 ]] || return 1
        [[ "$(db_read "SELECT count(*) FROM assistant_linked_result_device_ready_proof")" == 0 ]] || return 1
        [[ "$(db_read "SELECT count(*) FROM assistant_grant WHERE result_linked_create")" == 0 ]] || return 1
    else
        [[ "$(db_read "SELECT to_regclass('public.assistant_linked_result_create_intent') IS NULL AND to_regclass('public.assistant_linked_result_device_ready_proof') IS NULL")" == t ]] || return 1
        [[ "$(db_read "SELECT count(*) FROM information_schema.columns WHERE table_schema='public' AND table_name='assistant_grant' AND column_name='result_linked_create'")" == 0 ]] || return 1
    fi
}
legacy_target_safe() {
    if [[ "$1" == 824 ]]; then legacy_linked_safe "$1"; else legacy_result_safe "$1"; fi
}

# First check while running, then stop only Personalka and re-check. This closes the reservation/command race
# between a rollback decision and replacing the process. A denied second check restarts the CURRENT binary.
activate_target() {
    local target=$1 prior
    if result_guard_artifact "$target" v2; then link "$target"; return $?; fi
    if ! legacy_target_safe "$target"; then
        echo "::error title=Сервер::Откат без защиты результатов недоступен: требуется проверка сохранённых данных и конфигурации"
        return 1
    fi
    prior=$(current)
    [[ -n "$prior" ]] || return 1
    if ! systemctl stop trener; then return 1; fi
    local service_state main_pid
    service_state=$(systemctl show -p ActiveState --value trener) || service_state=unknown
    main_pid=$(systemctl show -p MainPID --value trener) || main_pid=unknown
    if [[ "$main_pid" != 0 || ! "$service_state" =~ ^(inactive|failed)$ ]] || ! legacy_target_safe "$target"; then
        echo "::error title=Сервер::Проверка безопасного отката после остановки не прошла; прежний guard сохранён"
        systemctl start trener || true
        return 1
    fi
    link "$target"
}

enable() {
    local target=$1 previous
    previous=$(current)
    [ -f "$ROOT/releases/$target/personalka-server.jar" ] || { echo "::error title=Сервер::Нет версии 0.1.$target в $ROOT/releases"; exit 1; }
    echo "Включаю 0.1.$target (было: ${previous:+0.1.}${previous:-ничего})"
    if ! activate_target "$target"; then
        # A link already changed but service restart failed: fall through to guarded health/fallback.
        [[ "$(current)" == "$target" && "$previous" != "$target" ]] || return 1
    fi
    if healthy "$target"; then
        echo "::notice title=Сервер::Включена версия 0.1.$target, /health отвечает"
        return 0
    fi
    echo "::error title=Сервер::Версия 0.1.$target не ответила на /health за $WAIT с"
    touch "$ROOT/releases/$target/failed"   # «Откат сервера» на неё не вернёт
    journalctl -u trener -n 30 --no-pager || true
    if [ -n "$previous" ] && [ "$previous" != "$target" ]; then
        if ! activate_target "$previous"; then
            echo "::error title=Сервер::Автоматический откат заблокирован защитой результатов; сохранена текущая версия"
            return 1
        fi
        if healthy "$previous"; then
            echo "::warning title=Сервер::Автоматический откат: снова работает 0.1.$previous"
        else
            echo "::error title=Сервер::Откат на 0.1.$previous тоже не ответил — нужна проверка на сервере"
        fi
    fi
    return 1
}

cleanup() {
    local now
    now=$(current)
    ls -1 "$ROOT/releases" | sort -n | head -n -"$KEEP" | while read -r old; do
        [ "$old" = "$now" ] || rm -rf "${ROOT:?}/releases/$old"
    done
}

case "${1:-}" in
    switch)
        [[ "${2:-}" =~ ^[0-9]+$ ]] || { echo "Нужен номер сборки: server.sh switch <N>"; exit 2; }
        exec 9>/run/lock/trener-server-switch.lock; flock -x 9
        enable "$2"
        cleanup
        ;;
    rollback)
        exec 9>/run/lock/trener-server-switch.lock; flock -x 9
        now=$(current)
        before=$(ls -1 "$ROOT/releases" | sort -n | awk -v now="$now" '$1 < now' | while read -r n; do
            [ -f "$ROOT/releases/$n/failed" ] || echo "$n"
        done | tail -1)
        [ -n "$before" ] || { echo "::error title=Откат сервера::Нет версии старше 0.1.$now"; exit 1; }
        enable "$before"
        ;;
    status)
        echo "Включена 0.1.$(current)"
        curl -fsS --max-time 2 "http://127.0.0.1:$PORT/health" || echo "/health не отвечает"
        ;;
    *)
        echo "server.sh switch <N> | rollback | status"
        exit 2
        ;;
esac
