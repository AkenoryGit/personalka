#!/bin/bash
# Сервер «Персоналки»: установка и обновление на VPS Planovo (Ubuntu 24.04, ТЗ 7.4) — по образцу deploy/setup.sh Planovo.
#
# Запускает выкладка (.github/workflows/deploy.yml) от root перед каждой новой версией; повторный запуск ничего не
# ломает. Ставит рядом с Planovo, но отдельно от него: пользователь trener, база trener в том же PostgreSQL 16,
# служба trener.service на 127.0.0.1:8090, поддомен в том же Caddy. Planovo не трогается: ни его служба и база,
# ни брандмауэр, ни его блок в Caddyfile — блок «Персоналки» лежит своим файлом /etc/caddy/sites/trener.caddy,
# в Caddyfile только строка import (её же пишет setup.sh Planovo, иначе его выкладка стирала бы блок).
# Пароль базы создаётся здесь и хранится только на сервере (/etc/trener/db-password).
#
# TRENER_TEST=1 — проверка в CI на чистой Ubuntu: свой сертификат Caddy вместо Let's Encrypt.
set -euo pipefail
DOMAIN=${TRENER_DOMAIN:-trener.planovo-app.ru}
TEST=${TRENER_TEST:-0}
PORT=8090   # Planovo — 8080
HERE=$(cd "$(dirname "$0")" && pwd)
export DEBIAN_FRONTEND=noninteractive
cd /tmp

step() { echo "== $*"; }

# Preserve only already-existing, exact and reviewed assistant profiles. Never add a grant/key/profile.
# Validate scoped key metadata and shape locally before package/database/service side effects; no key bytes in output.
OLD_ENV=/etc/trener/trener.env
ASSISTANT_LINES=()
ASSISTANT_OLD_ADMIN=""
ASSISTANT_KEY=/etc/trener/assistant-keys/diary-keyring.json
valid_assistant_key() {
  local dir=/etc/trener/assistant-keys
  [[ -d "$dir" && ! -L "$dir" && "$(stat -c '%U:%G:%a' "$dir")" == root:trener:750 ]] || return 1
  [[ -f "$ASSISTANT_KEY" && ! -L "$ASSISTANT_KEY" && "$(realpath -e "$ASSISTANT_KEY")" == "$ASSISTANT_KEY" &&
     "$(stat -c '%U:%G:%a' "$ASSISTANT_KEY")" == trener:trener:400 ]] || return 1
  local size
  size=$(stat -c '%s' "$ASSISTANT_KEY") || return 1
  ((size>0 && size<=16384)) || return 1
  # The service owns this existing file. Do not copy, regenerate, rotate or log it during setup.
  runuser -u trener -- python3 -I - "$ASSISTANT_KEY" >/dev/null 2>&1 <<'PYKEY'
import base64, json, os, re, stat, sys
p=sys.argv[1]
def distinct(pairs):
    out={}
    for k,v in pairs:
        if k in out: raise ValueError()
        out[k]=v
    return out
fd=os.open(p,os.O_RDONLY|os.O_NOFOLLOW)
with os.fdopen(fd,"rb") as f:
    st=os.fstat(f.fileno())
    assert stat.S_ISREG(st.st_mode) and st.st_uid==os.getuid() and stat.S_IMODE(st.st_mode)==0o400
    raw=f.read(16385)
    assert 0<len(raw)<=16384
    obj=json.loads(raw,object_pairs_hook=distinct)
assert set(obj) in ({"active","keys"},{"active","keys","legacy"})
keys=obj["keys"]
assert isinstance(keys,dict) and 1<=len(keys)<=16 and obj["active"] in keys
assert obj.get("legacy") is None or obj["legacy"] in keys
for k,v in keys.items():
    assert re.fullmatch(r"[A-Za-z0-9_-]{1,48}",k) and isinstance(v,str)
    assert len(base64.b64decode(v,validate=True))==32
PYKEY
}
if [[ -e "$OLD_ENV" || -L "$OLD_ENV" ]]; then
  [[ -f "$OLD_ENV" && ! -L "$OLD_ENV" && "$(stat -c '%U:%G:%a' "$OLD_ENV")" == root:trener:640 ]] || { echo "Existing service environment has unexpected permissions" >&2; exit 1; }
  mapfile -t ASSISTANT_LINES < <(grep -E '(^|[[:space:]])TRENER_ASSISTANT_' "$OLD_ENV" || true)
  if (("${#ASSISTANT_LINES[@]}" > 0)); then
    enabled=0 mode=0 coach=0 enrollment=0 scoped=0 key=0 result=0 linked=0
    for line in "${ASSISTANT_LINES[@]}"; do
      if [[ "$line" == 'TRENER_ASSISTANT_ENABLED="true"' ]]; then enabled=$((enabled+1))
      elif [[ "$line" == 'TRENER_ASSISTANT_MODE="durable_otp"' ]]; then mode=$((mode+1))
      elif [[ "$line" =~ ^TRENER_ASSISTANT_COACH_ID=\"[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\"$ ]]; then coach=$((coach+1))
      elif [[ "$line" == 'TRENER_ASSISTANT_WRITE_PROFILE="enrollment"' ]]; then enrollment=$((enrollment+1))
      elif [[ "$line" == 'TRENER_ASSISTANT_WRITE_PROFILE="scoped"' ]]; then scoped=$((scoped+1))
      elif [[ "$line" == "TRENER_ASSISTANT_DIARY_KEY_FILE=\"$ASSISTANT_KEY\"" ]]; then key=$((key+1))
      elif [[ "$line" == 'TRENER_ASSISTANT_RESULT_PROFILE="enabled"' ]]; then result=$((result+1))
      elif [[ "$line" == 'TRENER_ASSISTANT_LINKED_RESULT_PROFILE="enabled"' ]]; then linked=$((linked+1))
      else echo "Refuse unknown or invalid assistant configuration" >&2; exit 1
      fi
    done
    [[ "$enabled:$mode:$coach" == 1:1:1 && "$enrollment" -le 1 && "$scoped" -le 1 &&
       "$key" -eq "$scoped" && "$result" -le "$scoped" && "$linked" -le "$result" && "$((enrollment+scoped))" -le 1 &&
       "${#ASSISTANT_LINES[@]}" -eq "$((3+enrollment+scoped+key+result+linked))" ]] || { echo "Refuse incomplete or duplicate assistant configuration" >&2; exit 1; }
    if ((scoped)); then
      valid_assistant_key || { echo "Refuse unavailable or invalid scoped assistant key file" >&2; exit 1; }
    fi
    [[ "$(grep -c '^TRENER_ADMIN_EMAIL=' "$OLD_ENV")" == 1 ]] || { echo "Current admin selector ambiguous" >&2; exit 1; }
    ASSISTANT_OLD_ADMIN=$(sed -n 's/^TRENER_ADMIN_EMAIL="\([^"]*\)"$/\1/p' "$OLD_ENV")
    [[ -n "$ASSISTANT_OLD_ADMIN" ]] || { echo "Current admin selector invalid" >&2; exit 1; }
  fi
fi

step "Пакеты"
# Planovo их уже поставил — тогда apt не трогаем. Выкладка Planovo или автообновление могут держать apt — ждём.
# age и python3 — ночные копии базы (backup.sh, ТЗ 7.5).
PACKAGES=(postgresql openjdk-21-jre-headless caddy curl openssl age python3)
MISSING=()
for p in "${PACKAGES[@]}"; do dpkg -s "$p" >/dev/null 2>&1 || MISSING+=("$p"); done
if [ ${#MISSING[@]} -gt 0 ]; then
  echo "Ставлю: ${MISSING[*]}"
  apt-get -o DPkg::Lock::Timeout=600 update -qq
  apt-get -o DPkg::Lock::Timeout=600 install -y -qq --no-install-recommends "${MISSING[@]}" >/dev/null
fi
JAVA=$(ls -d /usr/lib/jvm/java-21-openjdk-*/bin/java 2>/dev/null | head -1)
[ -x "$JAVA" ] || { echo "Нет Java 21 в /usr/lib/jvm" >&2; exit 1; }

step "Пользователь и папки"
id -u trener >/dev/null 2>&1 || useradd --system --no-create-home --home-dir /opt/trener --shell /usr/sbin/nologin trener
install -d -m 755 /opt/trener /opt/trener/releases /opt/trener/bin
install -d -m 750 -o root -g trener /etc/trener
# Служба запускает Java 21 по этой ссылке, а не /usr/bin/java: та может указывать на другую версию.
ln -sfn "$JAVA" /opt/trener/java

step "База PostgreSQL"
systemctl enable --now postgresql >/dev/null 2>&1
for _ in $(seq 1 30); do runuser -u postgres -- pg_isready -q && break; sleep 1; done
PASS_FILE=/etc/trener/db-password
if [ ! -s "$PASS_FILE" ]; then (umask 077; openssl rand -hex 24 > "$PASS_FILE"); fi
DB_PASSWORD=$(cat "$PASS_FILE")
runuser -u postgres -- psql -qtA -v ON_ERROR_STOP=1 -v pass="$DB_PASSWORD" >/dev/null <<'SQL'
SELECT 'CREATE ROLE trener LOGIN' WHERE NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'trener') \gexec
ALTER ROLE trener PASSWORD :'pass';
SELECT 'CREATE DATABASE trener OWNER trener ENCODING ''UTF8'' TEMPLATE template0' WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'trener') \gexec
-- Только роль trener подключается к базе trener. В чужих базах прав у неё нет: таблицы Planovo ей не видны.
REVOKE ALL ON DATABASE trener FROM PUBLIC;
SQL

step "Почта"
# Письма с кодами (шаг 2.8) — пока через ящик Planovo (решение Дмитрия 24.10.2026): адрес и SMTP — из настроек
# Planovo на этом же сервере (/etc/planovo/ops.env, только root). Свои секреты «Персоналки» главнее: выкладка кладёт
# их файлом TRENER_SECRETS (MAIL_USER, MAIL_PASSWORD, ADMIN_EMAIL) и удаляет его после установки.
read_env() {  # read_env файл ИМЯ — значение строки ИМЯ="…" без исполнения файла
  [ -r "$1" ] || return 0
  sed -n "s/^$2=\"\(.*\)\"\$/\1/p; s/^$2=\([^\"]*\)\$/\1/p" "$1" | tail -1
}
OPS=${TRENER_PLANOVO_OPS:-/etc/planovo/ops.env}
SECRETS=${TRENER_SECRETS:-}
pick() {  # pick ИМЯ — из секретов «Персоналки», иначе из Planovo
  local v=""
  [ -n "$SECRETS" ] && v=$(read_env "$SECRETS" "$1")
  [ -n "$v" ] || v=$(read_env "$OPS" "$1")
  printf '%s' "$v" | tr -d '[:space:]'
}
MAIL_USER=$(pick MAIL_USER)
MAIL_PASSWORD=$(pick MAIL_PASSWORD)
SMTP_HOST=$(read_env "$OPS" SMTP_HOST)
SMTP_PORT=$(read_env "$OPS" SMTP_PORT)
SMTP_TLS=$(read_env "$OPS" SMTP_TLS)
# Администратор — почта из секрета ADMIN_EMAIL, иначе адрес писем о сбоях Planovo (это почта Дмитрия).
ADMIN_EMAIL=$(pick ADMIN_EMAIL)
[ -n "$ADMIN_EMAIL" ] || ADMIN_EMAIL=$(pick ALERT_EMAIL)
if [ -n "$MAIL_USER" ] && [ -n "$MAIL_PASSWORD" ]; then
  SMTP_HOST=${SMTP_HOST:-smtp.mail.ru}
  MAIL_STATE="ящик $SMTP_HOST ($(printf '%s' "$MAIL_USER" | sed 's/^\(..\)[^@]*/\1***/'))"
else
  SMTP_HOST=""
  MAIL_STATE="НЕ настроены — регистрация и сброс пароля не работают"
  echo "ВНИМАНИЕ: нет ящика (MAIL_USER и MAIL_PASSWORD в $OPS или в секретах) — письма с кодами не уходят" >&2
fi

step "Настройки сервера"
if (("${#ASSISTANT_LINES[@]}" > 0)); then
  [[ "$ADMIN_EMAIL" == "$ASSISTANT_OLD_ADMIN" ]] || { echo "Refuse to change configured durable read owner during setup" >&2; exit 1; }
  rollback_env=$(mktemp -d /etc/trener/setup-env-before.XXXXXX)
  chmod 700 "$rollback_env"
  install -m 600 -o root -g root "$OLD_ENV" "$rollback_env/trener.env"
  cmp -s "$OLD_ENV" "$rollback_env/trener.env" || { echo "Service environment rollback copy failed" >&2; exit 1; }
  echo "Root-only original service environment retained: $rollback_env"
fi
env_tmp=$(mktemp /etc/trener/trener.env.new.XXXXXX)
trap 'rm -f -- "$env_tmp"' EXIT
# Строка для EnvironmentFile systemd: значение в кавычках, без кавычек, обратной косой черты и переводов строки внутри.
env_line() {
  if [[ "$2" == *[\"\\]* || "$2" == *$'\n'* ]]; then echo "Недопустимый символ в $1" >&2; exit 1; fi
  printf '%s="%s"\n' "$1" "$2"
}
{
  env_line TRENER_DB_URL "jdbc:postgresql://127.0.0.1:5432/trener"
  env_line TRENER_DB_USER trener
  env_line TRENER_DB_PASSWORD "$DB_PASSWORD"
  env_line TRENER_DOMAIN "$DOMAIN"
  env_line TRENER_HOST 127.0.0.1
  env_line TRENER_PORT "$PORT"
  env_line TRENER_SMTP_HOST "$SMTP_HOST"
  env_line TRENER_SMTP_PORT "$([ -n "$SMTP_HOST" ] && echo "$SMTP_PORT")"
  env_line TRENER_SMTP_TLS "$([ -n "$SMTP_HOST" ] && echo "$SMTP_TLS")"
  env_line TRENER_SMTP_USER "$([ -n "$SMTP_HOST" ] && echo "$MAIL_USER")"
  env_line TRENER_SMTP_PASSWORD "$([ -n "$SMTP_HOST" ] && echo "$MAIL_PASSWORD")"
  env_line TRENER_MAIL_FROM "$([ -n "$SMTP_HOST" ] && echo "Персоналка <$MAIL_USER>")"
  env_line TRENER_ADMIN_EMAIL "$ADMIN_EMAIL"
  if (("${#ASSISTANT_LINES[@]}" > 0)); then
    printf '\n'
    printf '%s\n' "${ASSISTANT_LINES[@]}"
  fi
} > "$env_tmp"
chown root:trener "$env_tmp"
chmod 640 "$env_tmp"
if [[ -f "$OLD_ENV" ]] && { cmp -s "$env_tmp" "$OLD_ENV" || { (("${#ASSISTANT_LINES[@]}" > 0)) && cmp -s <(sed '/^[[:space:]]*$/d' "$env_tmp") <(sed '/^[[:space:]]*$/d' "$OLD_ENV"); }; }; then
  rm -f -- "$env_tmp"
else
  if [[ "${scoped:-0}" == 1 ]]; then
    echo "Refuse to rewrite existing scoped environment; separate review required" >&2
    exit 1
  fi
  mv -T -- "$env_tmp" "$OLD_ENV"
fi
trap - EXIT

step "Скрипт выкладки и службы"
install -m 755 "$HERE/server.sh" "$HERE/backup.sh" /opt/trener/bin/
# Открытый ключ age — не секрет; закрытого ключа на сервере нет.
install -m 644 "$HERE/backup_mail.py" "$HERE/backup.pub" /opt/trener/bin/
install -m 644 "$HERE/trener.service" "$HERE/trener-alert.service" "$HERE/trener-backup.service" "$HERE/trener-backup.timer" \
  /etc/systemd/system/
systemctl daemon-reload
# Первый запуск — из server.sh switch, когда jar уже на месте.
systemctl enable trener.service >/dev/null 2>&1
# Ночная копия базы в 03:30 по клубу (backup.sh); первую делает выкладка сразу после установки.
systemctl enable --now trener-backup.timer >/dev/null 2>&1

step "HTTPS (Caddy)"
install -d -m 755 /etc/caddy/sites
{
  echo "# Сервер «Персоналки» (кладёт deploy/setup.sh из репозитория personalka). Сертификат Caddy выпускает сам."
  echo "$DOMAIN {"
  [ "$TEST" = 1 ] && echo "	tls internal"
  cat <<EOF
	encode gzip
	reverse_proxy 127.0.0.1:$PORT
}
EOF
} > /etc/caddy/sites/trener.caddy.new
mv /etc/caddy/sites/trener.caddy.new /etc/caddy/sites/trener.caddy
IMPORT='import /etc/caddy/sites/*.caddy'
CADDYFILE=/etc/caddy/Caddyfile
if ! grep -qxF "$IMPORT" "$CADDYFILE" 2>/dev/null; then
  printf '\n# Сайты других приложений на этом сервере — каждый своим файлом.\n%s\n' "$IMPORT" >> "$CADDYFILE"
fi
caddy validate --config "$CADDYFILE" --adapter caddyfile >/dev/null 2>&1 || {
  caddy validate --config "$CADDYFILE" --adapter caddyfile
  exit 1
}
systemctl enable caddy >/dev/null 2>&1
systemctl reload caddy 2>/dev/null || systemctl restart caddy

step "Готово"
# Итог — одной строкой (выкладка показывает её в итогах сборки), без паролей.
SYSTEM=$(. /etc/os-release && echo "$PRETTY_NAME")
ALERT=$([ -x /usr/local/bin/planovo-alert ] && echo "через ящик Planovo" || echo "НЕТ planovo-alert — только журнал")
MEM=$(free -m | awk '/^Mem:/ { print $7 }')
DISK=$(df -BG --output=avail / | tail -1 | tr -d ' G')
BACKUP=$(cut -f1-2 /var/lib/trener/backup-status 2>/dev/null | tr '\t' ' ' || true)
echo "ИТОГ: $SYSTEM; $DOMAIN → 127.0.0.1:$PORT; $("$JAVA" -version 2>&1 | head -1); $(runuser -u postgres -- psql -tAc 'SHOW server_version' | cut -d' ' -f1 | sed 's/^/PostgreSQL /'); письма о падениях — $ALERT; письма с кодами — $MAIL_STATE; администратор — $([ -n "$ADMIN_EMAIL" ] && printf '%s' "$ADMIN_EMAIL" | sed 's/^\(..\)[^@]*/\1***/' || echo 'НЕ задан'); копии — ключ $(head -c 12 "$HERE/backup.pub")…, последняя: ${BACKUP:-ещё не было}; свободно памяти $MEM МБ, диска $DISK ГБ"
