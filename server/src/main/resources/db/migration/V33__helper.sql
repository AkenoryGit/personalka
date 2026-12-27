-- ChatGPT и Claude как ещё одно устройство тренера на сервере (docs/assistant-server-device.md).
-- Кому администратор закрыл подключение; остальные с копией на сервере подключают помощника сами.
CREATE TABLE helper_closed (
    coach_id TEXT PRIMARY KEY REFERENCES coach(id) ON DELETE CASCADE,
    closed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
-- Программа, зарегистрировавшаяся сама (OAuth). Доступа не даёт: его даёт только вход тренера.
CREATE TABLE helper_client (
    id TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    redirect_uris TEXT NOT NULL,
    method TEXT NOT NULL CHECK (method IN ('none', 'client_secret_post', 'client_secret_basic')),
    secret_hash BYTEA,
    created_ms BIGINT NOT NULL,
    CHECK ((method = 'none') = (secret_hash IS NULL))
);
-- Подключение тренера; ключи — только хэшами.
CREATE TABLE helper_connection (
    id TEXT PRIMARY KEY,
    coach_id TEXT NOT NULL REFERENCES coach(id) ON DELETE CASCADE,
    client_id TEXT NOT NULL REFERENCES helper_client(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    redirect_uri TEXT NOT NULL,
    code_hash BYTEA UNIQUE,
    code_until BIGINT,
    challenge TEXT,
    access_hash BYTEA UNIQUE,
    access_until BIGINT,
    refresh_hash BYTEA UNIQUE,
    -- Новая пара ключей ещё ни разу не пришла: прежний ключ обновления действует (ответ мог потеряться по дороге).
    unproven BOOLEAN NOT NULL DEFAULT FALSE,
    created_ms BIGINT NOT NULL,
    used_ms BIGINT NOT NULL
);
CREATE INDEX helper_connection_coach ON helper_connection(coach_id);
CREATE TABLE helper_spent_refresh (
    hash BYTEA PRIMARY KEY,
    connection_id TEXT NOT NULL REFERENCES helper_connection(id) ON DELETE CASCADE,
    spent_ms BIGINT NOT NULL
);
-- Журнал: что помощник изменил и какими строки были до этого — для «отмени».
CREATE TABLE helper_action (
    id BIGSERIAL PRIMARY KEY,
    coach_id TEXT NOT NULL REFERENCES coach(id) ON DELETE CASCADE,
    connection_name TEXT NOT NULL,
    at_ms BIGINT NOT NULL,
    tool TEXT NOT NULL,
    title TEXT NOT NULL,
    request_hash BYTEA NOT NULL,
    answer TEXT NOT NULL,
    changes JSONB NOT NULL,
    undone_ms BIGINT
);
CREATE INDEX helper_action_coach ON helper_action(coach_id, id DESC);

-- Прежний «защищённый режим» выключается: его отметки очищаются, сами таблицы остаются для возврата на прежний сервер.
DELETE FROM owner_linked_competition_result_proof;
DELETE FROM owner_result_reservation_proof;
DELETE FROM owner_protected_ordinary_receipt_proof;
DELETE FROM owner_protected_row_proof;
DELETE FROM owner_protected_device_ready_proof;
DELETE FROM owner_protected_cohort_proof;
DELETE FROM owner_sync_reserved_row;
DELETE FROM owner_sync_cas_receipt;
DELETE FROM owner_sync_fence;
