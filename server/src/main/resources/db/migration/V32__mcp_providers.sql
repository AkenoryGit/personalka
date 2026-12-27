-- No provider is enabled by an upgrade, including for previously enrolled owners.
CREATE TABLE assistant_mcp_provider (
    coach_id TEXT NOT NULL REFERENCES assistant_grant(coach_id) ON DELETE CASCADE,
    provider TEXT NOT NULL CHECK(provider IN ('ChatGPT','Claude')),
    PRIMARY KEY(coach_id,provider)
);
-- An OAuth client registration conveys no access. Each consent has its own token family in V31.
CREATE TABLE assistant_mcp_registration (
    id TEXT PRIMARY KEY,
    coach_id TEXT NOT NULL,
    provider TEXT NOT NULL,
    redirect_uris TEXT NOT NULL,
    method TEXT NOT NULL CHECK(method IN ('none','client_secret_post','client_secret_basic')),
    secret_hash BYTEA,
    created_ms BIGINT NOT NULL,
    FOREIGN KEY(coach_id,provider) REFERENCES assistant_mcp_provider(coach_id,provider) ON DELETE CASCADE,
    CHECK((method='none')=(secret_hash IS NULL))
);
