# Устройства: защита изменений, а не модель телефона (proof only)

Первый этап — запрос подключения из реального shared Settings → Account. Only exact synthetic configured owner, existing bearer/session; server records PENDING for that live session, idempotent and revocable, no fence, no grant, no command worker, no production route. Session logout removes request. Session count and local pending hints do not prove other devices are clean. The actual deployment still has no activation wiring. No machine/model binding. This stage uses existing hashed account session only for the request, **not** an execution credential.

Before execution, separately issue secure random per-install credential held outside backup (Android Keystore / iOS Keychain), store server-side hash and public installation id; bind to exact authenticated own session, capability/version, owner and epoch. Two installations may enroll after user knowingly reconciles all sessions and upgrades; per-command server lease has one executor, monotonic generation, reservation, deadline and durable receipt. No new handoff of uncertain reserved command; recover original receipt or reconcile while both variants remain. Logout/reinstall never silently transfers authority. Rebind explicitly in owner admin after verification, old credential invalidated. Pending request never enables protection automatically.

## Acceptance matrix (before enabling any real write)
- A1/A2 enrolled, sequential ordinary edits plus assistant command on same protected row, exact current server revision, no local data lost. Server sequence/revision is authority; phone time for display/audit only in protected CAS.
- A1 clock ahead and A2 behind; reverse delivery order; stale CAS rejects and both versions preserved, not latest wall-clock wins.
- A1 offline pending vs A2 protected command: no stale server overwrite, retain base/local/server, explicit merge; same-ms newer local pending retained.
- Replay/lost reply/restart: same receipt idempotently; new write requires new revision. Uncertain lease not handed off to A2.
- A1 current and A2 old app: no silent overwrite/deletion of pending; user sees upgrade/reconciliation required before opt-in; no global restriction or surprise fence.
- Different coach B1/B2 existing legacy sync unchanged and no assistant permissions or visible control. Existing timestamp-based LWW semantics for ordinary unprotected rows remain a known limit, not solved by this proof.
- Restore/rebind/logout/expired token/suspension: no command until new secure binding; unread pending and data retained. Fail closed if sessions/pending unknown.
- Both platforms use same shared protocol; Android emulator and shared tests, no model fork.
- Diary exact same client with multiple completed sessions requires time choice; no automatic association, missing sections preserved, successful acknowledgement/read-back only.

Verified exact source 4e5630c226503de67e52038d67469167ea2d27c7: targeted #51816921474/job160194662986 2 request + 2 diary browser tests passed; full #51816921386/job160194778402 1629 tests zero failures/skips, APK. No production or real data.
