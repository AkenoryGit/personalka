# Ход работ

## Где остановились

### 27.12.2026 · Standalone competition card result pilot, server-only guard release

First narrow result scope implements standalone creation in actual client-card ResultRepository; exact own active client/date/stroke/distance/pool/title/time, no linked competition start, no duplicate, no existing overwrite. Separate default-off permission, exact scoped lease and client revision, natural tuple/absent-result reservation, server canonical time/seq and durable mobile ACK. Encrypted payload retired atomically only after exact ACK; ambiguous/expired reserved commands retain reconciliation evidence. Existing ordinary unprotected sync and colleagues unchanged. No general result update/delete, training result, official meet/start/roster or split diary writing.

Exact integrated code 013154bb: targeted #52055028913 (9 tests), full #52055028932 (1674 tests, 0 failures/skips, APK + Room unchanged), actual Chromium and two native Android client cards #52055028902 (both capability reports required before grant, exact preview/confirm, actual server and phone ACK, one result only, both native card readback after restart; no other domain row changed), actual forward schema and rollback #52055028934 retry success (initial runner Caddy startup failure before application; verified exact old 763→schema28, acknowledged old move lease preserved, wrong-kind orphan refused, protected ordinary CAS and other owner unchanged, automatic/manual legacy fallback refused after result evidence). Exact synthetic setup #52055028923 retry success: scoped env/key byte-equivalent, unsafe setup rejected, Planovo and restore probe fixture pass. No production data in these tests.

Live read-only preflight #52056407994 pass: 763/schema26, exact existing read/move/diary grants and one active scoped owner cohort, no foreign grant, old typed leases recognized, no result schema/evidence. Fresh sealed pre-release backup #52056504805 pass 09:25 local (862083 bytes, root-only age with same recipient, pg_restore-list; no real source DB writes, mail, retention or restore; exact scoped environment/key hashes and 763 artifact checkpoint retained). Main fast-forward to 013154bb only after gates. Main #52056957547 success build824, server-build separate, public latest-build and iOS skipped. Actual deployment #52057911666 retry passed synthetic setup and production switch/HTTPS (initial runner setup timeout before production). Independent disabled #52059704444 pass: live824/schema28 guard manifest/checksum, previous763 rollback artifact, Planovo/Postgres healthy, backup/env/key unchanged, existing grants intact, all result grants/readiness/intents/reservations/receipts zero and routes absent; public mobile647 full fingerprint unchanged.

Technical result profile only: #52059760654 activation and #52059822181 independent postflight both pass. Added one explicit flag to existing scoped configuration, original root-only env rollback retained; same 824 key and old grants preserved, routes require authentication, owner-only admin permission page protected, new result scope false, no commands/reservations/receipts/readiness, foreign grant zero. Legacy 763 rollback forbidden while flag or any result evidence remains; after evidence appears retain 824 or newer verified guard+retirement-aware binary, never clear receipts/locks or restore DB to downgrade.

Private Android APK819 exact code, CI #52056332626 encrypted-only artifact, independent local signature/package/version/size/SHA verification and owner-only Drive checksum/permission verified; public 647 unchanged and no private URL or PII archived. SHA256 25be7b4544d22be2b38efbfdea027ff8a369a3e5ab045bb8f303ef16e967d551 (56733362 bytes), same existing signer, Room schema unchanged from private773, temporary transfer key destroyed. In-place update only, no uninstall/clear or re-enroll. Owner must open updated device, normal sync/capability ready, then personally enable separate result permission in own web admin; no self-grant. Wait for actual user-requested record, no synthetic production writes or claim of success without ACK. Native physical iOS result execution and unseen concurrent ordinary device states not proven.

### 26.12.2026 · Bound readiness refresh mobile-only correction

Real owner confirmed personal device binding; independent #51945520379/job160605490538 SUCCESS, exact owner/installation and fresh readiness, one active session; returned only encrypted comparison, private key destroyed. No identifiers, user code, record contents or device name archived. Enrollment-only 727 remains healthy, prior read enabled, no scopes/cohort/commands at this checkpoint, public latest-build647 unchanged.

The next admin prepare button requires all bound installations to report current clean readiness ≤5 minutes. APK727's already-bound «Проверить локальную привязку» called idempotent bind only, not report; once readiness expires, there is no UI path to refresh it. Do not bypass stale/roster gate or manually edit DB. Isolated mobile-only fix `fix/assistant-bound-readiness-20261226` exact bb3116cf5: existing explicit synced action «Обновить готовность устройства» sends current exact snapshot using same installation credential, then verifies idempotent bind, no new enrollment or grant. Server API already supports bound report; no production/server change. Targeted #51946050706, full #51946050644 SUCCESS; actual two-Android #51946022180/job160607071790 SUCCESS: expire >5min, wrong seq rejected, first device refresh alone doesn't cover stale second, both exact reports restore roster, existing installations preserved, real admin prepare/activate and full move/diary/offline/restart/guard/legacy recovery. Actual screen automation first selector run #51946152253 did not reach refresh (label selector failed; no app/runtime failure); selector diagnostic retry separate. Candidate APK744 exact source same signer/package, private signed upgrade only; SHA256 `9fe3b269081bf8119d8b092081947e5b238c79e1d2ac49e5c99e82af33d9ec17`, 56,536,754 bytes; CI #51946554363 encrypted-only artifact, local decrypt/verification and owner-only private file checksum verified, temporary private key destroyed. 
**Actual UI verification completed:** #51947762201/job160612480934 SUCCESS, real Android emulator MainActivity → Ещё → Аккаунт → «Обновить готовность устройства» button click, existing bound report expired >5min; observed exact refreshed server report, one installation unchanged, no fence or write grants. The earlier merged-label selector and transient secondary synthetic sync failures were fixture-only and superseded by this one-device actual UI check plus the complete two-device runtime regression above. No production code/flags changed.
No public raw APK or mobile publication. In-place update only, no uninstall/clear or re-enroll. Keep code branch isolated from public release until explicitly integrated; future general release must include fix.


### Backlog: simplified owner enrollment UX

Feedback from the real owner pilot: switching app → admin → app → admin → app is too cumbersome; aim for one continuous experience and two explicit user actions for a future broader rollout. Do not remove the security gates. The phone should automatically obtain exact current server cursor and zero-pending readiness, generate protected installation credential, report capability/baseline and refresh expired evidence in the background of that screen. Present one consolidated owner approval showing exact identified installation(s), currently active session roster, pending/sync readiness and selected executor. After this explicit owner consent, the phone should automatically finish binding and prepare its baseline when it remains valid; require new review if roster/cursor, credentials or pending data change. Keep scope enable separate from device approval and never self-grant scope; protect existing ordinary sessions, preserve offline edits and allow immediate revoke/recovery. Require secure cross-device UI handoff or owner-only confirmation, no reusable enrollment codes as bearer credentials, no auto approval based on device model, no weakening of CSRF, ownership, capability, current cohort and optimistic consistency checks. Verify equivalent multi-device, stale/replay/unknown device, offline conflict and revocation tests, then actual user flow before changing production. Existing pilot unchanged; this is a future UX task, not authorization to simplify live security now.


## 26.12.2026 · Enrollment-only на 0.1.727, права записи по-прежнему выключены

После подтверждённого disabled server-only релиза и указания владельца продолжать безопасные этапы, подготовлен закрытый Android pilot exact source `f7ccf073672858b46a0176199eaac939b5d4d9d9`. CI #51890823517/job160431603780 SUCCESS: actual official 647 APK byte checksum and signer verified; candidate package `com.akenory.personalka`, versionCode727 / 0.1.727, тот же действующий debug signing certificate. Точный candidate APK SHA256 `95a2fed88747a39bfaceebb6f201fc74e687ec06c7162b4a25e6e0d4b24ffe12`, 56,536,754 bytes. Только короткоживущий encrypted-only Actions artifact (CMS AES-GCM, ephemeral key), архив/шифртекст проверены, после локального расшифрования повторно проверены SHA256, apksigner, aapt2. APK передан владельцу приватно; raw APK, ключи или персональные данные не публиковались. Временный private key уничтожен. Existing debug keystore is repository-visible; it preserves current installed signing identity but is not a suitable long-term secure release-signing model. Do not change certificate identity during this pilot; future separate signed distribution/migration plan required.

- #51891238880/job160432926988 SUCCESS: protected fresh schema26 pg_dump/pg_restore-list/age, 03:35:49UTC, 857031 bytes, isolated root-only encrypted file, no email/IMAP/retention, original config/service and ordinary backup status unchanged.
- #51891350303/job160433288048 SUCCESS: exact existing owner HMAC, current 727 guard/baseline verified; one appended `TRENER_ASSISTANT_WRITE_PROFILE="enrollment"`, no key or write grant, root-only exact previous env copy, atomic env/restart same binary; automatic exact env restoration designed if check failed. Independent #51891456331/job160433619040 SUCCESS at 03:37UTC: health 727/schema26 external/internal, Planovo200, PostgreSQL healthy, retained 647 and 727 guard hash, existing durable read flags and owner read grant unchanged; anonymous actual enrollment GET401, write/worker routes404, zero 14 protection/intent/lease/cohort/receipt tables and all write scopes off. No owner requests/attachments/cohort created by assistant. Existing ordinary mobile latest-build remains build647 same fingerprint and assets; no iOS TestFlight push or general mobile rollout.
- Владелец лично проверяет актуальные устройства и pending sync, обновляет APK **поверх** установленного приложения только по штатному «Обновить», при несовместимой подписи/версии стоп, не удалять приложение/не очищать данные. Ещё → Аккаунт → синхронизация → «Помощник: подключение устройства» → запрос. Сопоставить отображённый код с запросом в собственном admin, «Это мой запрос», затем на каждом действующем устройстве проверить готовность/нулевой pending, владелец подтверждает сверенный roster и разрешает привязку, устройство завершает привязку. Не делать cohort или включать scope автоматически. Подтверждение всех текущих установок остаётся обязательным; реальный signed upgrade и online owner device пока не проверены. Если среди установок iPhone — отдельная проверка совместимости native/runtime до защиты.
- Аварийно остановить enrollment: только после проверки текущего 727 и exact owner env сравнить с root-only перед activation copy; убрать исключительно один enrollment flag атомарно и restart только trener, проверить prior durable read/health and disabled routes. Никаких DB restore/downmigration/clearing. Пока не возникло ни одного protection/enrollment evidence разрешён prior 647 code fallback после явной проверки нулей; после появления этих данных сохранять 727 guard и pending/recovery evidence. Нынешний setup intentionally rejects extra write-profile/key flags, так что будущий deploy должен отдельно подтвердить safe preservation or profile-off path, не теряя enrollment/registry state. Не включать scoped profile/key ring или scope до того, как владелец завершит сверку выбранных устройств; scoped stage отдельно. Foreground-only initial release, no arbitrary add/delete/full account or unattended claim.


## 26.12.2026 · Выложен сервер 0.1.727, schema26; запись выключена

Фактический код `f7ccf073672858b46a0176199eaac939b5d4d9d9`. Согласованный server-only выпуск, без публикации Android/Watch/import или iOS TestFlight. Полный RC CI #51886028651/job160416396264 SUCCESS, actual setup #51886028695/job160416296136 SUCCESS: существующий durable read env сохранён побайтно (включая blank lines), root-only copy, unknown/duplicate/invalid flags rejected before packages; повтор/Planovo/rollback/backup probe. Split server-build проверен #51884105088 и #51885694615; прежний mobile latest-build pipeline при обычной сборке сохраняется. Main build #51887101006/job160419711297 SUCCESS, public mobile publication SKIPPED, separate server-build artifact published source f7ccf073 version727 + checksum. Initial #51885157594 (720) canceled before deployment when discovered unsafe setup env rewrite; correction proved. Initial iPhone #51885157559 SKIPPED, correction did not touch iOS/shared paths.

- Изолированная свежая зашифрованная копия schema10: #51883785949 SUCCESS (pg_dump, pg_restore-list, age, isolated root-only outbox no email/IMAP/retention). Финальный preflight #51886408585 SUCCESS; backup/rollback available. Actual deploy #51888523442 first setup job160424229143 timed out on apt Caddy before any VPS changes, deploy skipped. Independent live 647 recheck #51890268363 SUCCESS. One targeted retry setup160430140088 and deploy160430711009 both SUCCESS; no production parallel switch.
- Независимый live disabled postflight #51890698492/job160431212268 SUCCESS at 03:30 UTC: actual current jar SHA matches server-build, internal/external health 0.1.727/schema26, PostgreSQL and Planovo healthy, existing owner exact read grant and prior three env flags unmodified, original env root-only backup exact bytes, all 14 new protection/intent/lease/cohort/receipt tables empty and all write scopes off, real enrollment/typed endpoints absent; latest-build build647 metadata/tag/assets fingerprint `5db286e64d5de8dabbd3e9ca05b51e652f1d6846260b19af0b1c46bbe6faffca` unchanged. Existing owner browser independently reloaded read-only schedule without new OTP; no private rows exported.
- Retained 647 jar manifest and SHA match original published artifact; **647 binary rollback is allowed only while all new protection/enrollment/intent evidence remains zero**. No DB restore/downmigration. After enrollment/protection use retained guard-capable 727 and reversible profile changes.
- No write profile/key configured, no new grants/enrollment/owner requests/cohort. Next: private signed 727 Android APK in-place only, owner confirms all currently active installations and pending sync; enrollment-only then scope separately. No raw APK public distribution/colleague update. No claim of unattended execution.


## Актуальный итог: готовый к отдельному согласованию disabled-кандидат (изолированная ветка)

**Продакшен не менялся:** 647/schema10, действующий доступ владельца только на чтение; main 556d674c. Изолированная ветка `feature/assistant-write-consolidated-proof`. Код V26 1dc4dae3, verification checkpoint f9065a05: итоговый full #51856457352/job160321150132 SUCCESS, 1657 тестов, 0 failures/0 skipped, APK 55212 КБ, schema26. Все прежние записи «pending» ниже исторические, этот итог их заменяет.

- [Общая архитектура и реальные проверки](docs/assistant-protected-multidevice.md): один универсальный протокол, проверка всех активных устройств, выбранный исполнитель, разные часы, атомарные типизированные move/diary, серверный seq/CAS, потерянный ответ, restart, локальные конфликты сохранены.
- [Безопасный профиль и этапы выпуска](docs/assistant-write-profile-rollout.md): отсутствующий/off профиль, enrollment отдельно, scoped отдельно, owner-only admin права и exact confirmation, отсутствие новых прав по умолчанию, foreground-only начальный пилот и предложение bounded ordinary background sync, без обещания немедленного iOS background.
- [Откат/retention](docs/assistant-protected-rollout-rollback.md): независимый guard, durable receipt, encrypted diary key rotation/retirement после точного ACK, no restore/down-migration. После первой защищённой операции rollback только guard-capable.
- **Реальные isolated проверки:** 1dc4dae3 full #51854725221 SUCCESS (tests + APK, matching UI); target30 #51854725186; Chromium #51854725279; Android/iOS shared simulator compile #51854725192 (не signed iPhone runtime); actual two Android phones + old 647-source APK #51854725285/160315554466. Old B обычный обмен на current disabled jar; old A без конфликта нормален, protected stale сохраняется, unrelated accepted, restart/in-place upgrade без очистки, несовпадение отказано, owner on bound device chooses value, exact matching local recovery and normal sync. Реальный current jar write-profile absent сохранил durable read cookie и no typed routes; prior guard 0732728c на forward schema26 сохранил unresolved receipt/lock/registry, pending conflict, ordinary protected CAS.
- **Отдельный rollback до активации:** f9065a05 #51856457435/160321149209 SUCCESS, actual pinned 647-source server jar manifest 0.1.647 на separate forward schema26 DB с нулевыми protected evidence, health/read cookie/grant/row digest, ordinary A update accepted B unchanged. 647 никогда не запускался против защищённых строк. Синтетическая миграция schema10→26 проверена target30.

Никаких настоящих писем/данных/прав/привязок, main/production/env untouched. Следующее действие только после отдельного согласования: свежая штатная encrypted backup + read-only preflight, disabled build release с write flags absent и всеми новыми scope off, postflight existing read/ordinary, retaining guard rollback. Реальное приложение владельца обновлять в месте без очистки только перед отдельным enrollment/scoped pilot; реальная signed upgrade и iPhone runtime не проверены. Первая запись включает перенос одной planned тренировки и создание/дополнение дневника exact completed session; не произвольное добавление/удаление/full account. Никакого unattended обещания.


### Exact same-client lesson selection · 25.12.2026 (isolated acceptance)

[Требование и тест](docs/assistant-diary-lesson-selection.md): same client multiple same-day DONE lessons show times only, mandatory explicit choice, bind source+participation seq/rev at selection, reject stale choice, no automatic draft association, preserve omitted fields/no invented data. Synthetic Ktor tests pending, no real data.

### Diary browser exact preview + encrypted durable payload · 25.12.2026 (отдельный synthetic proof)

[Архитектура и owner UI proposal](docs/assistant-diary-browser-architecture.md): V16 AES-GCM only encrypted new intent payload, exact own client/date/DONE lesson bounded selection, same-origin/CSRF/revision explicit three fields/next target preview+confirm, duplicate status no re-write, actual mobile multi-row CAS proof reused. Same-name other coach and wrong chosen excluded, scope/default off, encrypted durable fields and actual Ktor/Room synthetic save targeted #51815284883 success 7 tests zero fail/skip, full #51815284780 pending. No real user data/activation. Real Chromium and actual upgraded Android UI/device lease next.

### Atomic remote diary CAS synthetic proof · 25.12.2026 (отдельная изолированная ветка)

[Архитектура](docs/assistant-diary-atomic-cas-architecture.md): V15 default-off synthetic diary flags and intent, explicitly seeded synthetic approved command (no real browser/owner), actual three-row local domain transaction + immutable bundle ledger, all reservations, one typed server atomic CAS/receipt, local all-or-none ack, lost reply/restart, mid-batch SQL failure, revoke and newer local desired pending. Actual Ktor/PostgreSQL/Room #51814127258 success, 5 tests zero fail/skip; full #51814127103 pending. No new mobile schema, no production caller, local fallback remains separate. Browser exact client/lesson preview/consent + secure retention and actual enrollment still required.

### Typed diary multi-row domain proof · 25.12.2026 (отдельная изолированная ветка)

[Архитектура](docs/assistant-diary-multirow-proof.md): exact completed own individual lesson + client/participation revision, fact/create only, optional behavior/next plan exact target, no overwrite, real DiaryRepository three paths in one Room transaction, validate all changed rows/outbox and dry-run rollback. Synthetic actual Room + typed rules #51812880302 successful: 7 tests 0 fail/skip; full #51812880230 pending. Remote multirow CAS/lease still required; [общая device-agnostic архитектура](docs/assistant-device-agnostic-enrollment.md), без привязки к телефону/модели, no actual enrollment/deploy.

### Typed assistant move E2E · 25.12.2026 (отдельный synthetic proof)

[Архитектура](docs/assistant-typed-move-e2e-architecture.md): V14 separate default-off scope and durable intent, explicit browser actual move preview/confirm, deps stamp, enrolled synthetic mobile actual CalendarRepository.move + immutable ledger atomic, conditional reservation, typed server CAS start/version/time, canonical receipt, exact mobile ack/releases, offline/revoked conflict preserves pending, lost response restart/idempotency. Actual Ktor forms/Room/PostgreSQL exact #51812007334 successful, 4 tests zero fail/skip; full #51812007244 pending; no production enrollment/UI/scheduler/scope. This proof verified actual synthetic move, not real user operation. Recovery/upgrade/physical device/Chromium and diary multirow next.

### Selected upgraded ordinary sync + reserved row · 25.12.2026 (отдельный proof)

[Архитектура](docs/assistant-single-elector-sync-architecture.md): V13 empty reservation, exact synthetic selected capability/session/device/epoch, ordinary A unaffected rows proceed, protected rows не через LWW, whole batch guard, canonical observation in actual SyncRepository page transaction, protected pending explicit unresolved, older A denied harmlessly and B wire29 unchanged. Local Room31/wire30 no change, actual ordinary sync+typed CAS targeted #51810671251 SUCCESS, 1 exact test zero fail/skip, full #51810671079 pending. No production config/caller/activation; real enrollment/consent/upgrade/recovery and command execution remain.

### Protected canonical pull · 25.12.2026 (отдельный proof)

[Архитектура](docs/assistant-protected-pull-architecture.md): exact enrolled ordinary-mobile read single live own training, clean plan-only canonical apply without spurious outbox, dirty pending never overwrite, observed shadow + original base preserve conflict, PREPARED replays old receipt without shadow regression, actual two Room phones/Ktor test and reopen; no new schema or production route. Explicit reconciliation/complete protected sync/upgrade still required, no assistant write. Targeted #51809732367 success, 2 actual tests no fail/skip; full #51809732375 pending. [Single-device pilot preflight/recovery (design)](docs/assistant-single-device-pilot.md).

### Локальная долговечная CAS очередь · 25.12.2026 (отдельный proof)

[Архитектура](docs/assistant-mobile-ledger-architecture.md): local-only Room31 при wire30, пустая migration 30→31, synthetic first-base trigger, durable operation/receipt/shadow, file reopen exact retry after lost response, same-ms newer pending preserved, no production caller/route/activation. Actual Ktor+Room #51808246623 and full #51808246522 successful, 1,606 tests zero fail/skip, APK0.1.660, schema31 generated df8ad2b0 only. Full protected pull/conflict UI and safe upgrades remain, actual assistant write disabled.

### Protected owner sync CAS compatibility proof · 25.12.2026 (отдельная изолированная ветка)

[План и rollout gates](docs/assistant-sync-fence-architecture.md): V12 empty owner fence + receipts; test-only injection ordinary protected owner A legacy push/pull отказ 426, existing colleague B LWW, actual two Room phones compare exact source seq and ordinary plan-only CAS, durable hash receipt replay, guarded full snapshot ack, losing pending preserved. Production main не регистрирует proof, релиз/активация запрещены; это ещё не полноценная защищённая синхронизация, следующий gate durable base seq/index + conflict store/canonical pull/upgrade/rollback, затем assistant write. Synthetic exact targeted CI #51807208155 success (2 tests/no errors), full CI #51807208018 pending.

### Дневник через чат · 25.12.2026 (проектирование)

Запрос владельца: диктовка факта, поведения и плана следующего занятия в связанную запись проведённой тренировки. Разобраны реальные DiaryRepository/DiaryRules/NextTraining/PlanAnchor: три поля могут затронуть Training, Participation, следующую Training либо Client.pendingPlan. [Архитектура и ограничения](docs/assistant-diary-architecture.md): отдельные scope, минимальный поиск, DONE/own, create/append, никакой перезаписи неупомянутых полей, CAS всех сущностей, actual domain transaction, preview и подтверждение, защита pending sync. Только design, не рабочее разрешение; реализация после общих gate безопасных remote commands.

### Долговечная очередь проверки переноса · 25.12.2026 (изолированная разработка)

**Не remote write.** После проверки локального proof V11 добавляет отдельные таблицу typed intent/receipt и validation scope default false, test-only dependency injection; production main не регистрирует новые маршруты. В synthetic web preview показывает точное до/после и не пишет БД, explicit confirm создаёт один immutable queued validation intent, exact owner/session/grant revision/source seq/CSRF/Origin/TTL, idempotent повтор; отдельный mobile poll/receipt только exact зарегистрированный synthetic bearer session+device+capability. Actual mobile SyncRepository/Room проверяет typed command true dry-run через обычный calendar, отправляет только READY/refusal без локальной или серверной правки. Срок/ревизия/отзыв/конфликт и idempotent receipt, никакой обычной sync/push выдачи ассистенту. Реальные записи, аккаунт, grants и main не затрагиваются. [Архитектура и ограничения](docs/assistant-write-architecture.md). Следующий gate: durable commit ledger и CAS/сохранение офлайн конфликтов при обновлении телефона, enrollment/capability и настоящий write scope только после этого. Full CI #51804933041 (63c4f4d4) successful: 1 602 tests, 0 fail/skip, APK0.1.656, actual server↔Room validation. Browser regression #51804933060 19 PASS; stage browser #51804731171 success, #51804933070 9 browser + SQL PASS, final shell assertion failed due escaping; corrected script syntax verified, rerun pending. No remote write. Ignore any new write feature until protected sync CAS/upgrade gate.

### Безопасная команда переноса для ассистента: внутренний proof и архитектура · 25.12.2026

**Изолированная разработка, не удалённая запись.** Реальный 647 owner-only durable read pilot работает; пользователь сам выдал schedule.read, привязал браузер. Production/grants/device/main не трогали. Аудит: текущий sync last-writer-wins по timestamp/device (version не CAS), stale pending удаляются, прямой patch sync_row может потерять офлайн правку; настоящий перенос через CalendarRepository.move → TrainingRepository.update затрагивает series, ограничения, участников, план/лист ожидания, отмена и статусы дополнительно attendance/SPT/зарплату. Выбран узкий локальный proof одного будущего собственного разового ПТ в тот же день, без attendance/серий/групп/коллег/конфликтов/побочных правок: typed revision/TTL, true dry-run через реальный repository с rollback, повторная проверка в транзакции, target-only outbox и все прочие поля/участия идентичны; отказ при any pending/stale/replay. Не подключается к routes/UI/grant, без миграций/нового scope. [Архитектура команды, durable idempotency, CAS и offline conflict gate](docs/assistant-write-architecture.md): требуется новый мобильный command/capability protocol с non-destructive conflict handling, а не обход sync. Full CI и synthetic Room data/domain tests + прежний PostgreSQL/Chromium regression, никаких реальных записей/писем. Exact `99ca7ae5`: [Full CI 51802140251](https://github.com/AkenoryGit/personalka/actions/runs/51802140251) success 1 600 tests, 0 ошибок/пропусков (+2 domain/+5 data), APK652, mobile schema unchanged, release skipped; [прицельные Room/domain 51803098576](https://github.com/AkenoryGit/personalka/actions/runs/51803098576) success; [Chromium read/admin regression 51802140127](https://github.com/AkenoryGit/personalka/actions/runs/51802140127) 19 PASS. Подтверждены true preview rollback и одна target-row локальная правка через настоящую доменную операцию, не удалённая запись. Main/production unchanged. Следующий обязательный этап — полноценный command/idempotency/receipt и конфликтобезопасная синхронизация телефона, затем web confirmation и реальный mobile scenario; без этого не выдавать write scope.

### Отдельная настройка durable_otp для владельца на 647 · 25.12.2026

**Серверный режим включён только для ранее подтверждённого владельца, разрешение не выдано.** После отдельного согласия, свежий read-only [preflight 51799589804](https://github.com/AkenoryGit/personalka/actions/runs/51799589804) PASS 19:27:17 Тюмень: 647/schema10, предыдущий 633 jar/rollback, обе health, Planovo200; старая обычная и свежая изолированная зашифрованная копии сохранены, все три grant/device/audit таблицы пусты, flags отсутствовали, приватная привязка прежнего точного владельца, active/confirmed/server_copy, SMTP настроен (без пробного письма). Отдельная [активация 51799664054](https://github.com/AkenoryGit/personalka/actions/runs/51799664054) PASS 19:28:05: root-only оригинал service env сохранён, атомарно добавлены ровно три флага enabled, durable_otp, согласованный owner UUID без раскрытия значения. Restart только trener той же версии, проверены health и Planovo, анонимная durable login и защищённая admin login. Никаких записей grant, device, audit, реальных OTP или доступа к рабочим данным.

[Независимый read-only postflight 51799727925](https://github.com/AkenoryGit/personalka/actions/runs/51799727925), job 160139903534, 19:28:28 Тюмень (14:28:28 UTC), PASS: 647/schema10, обе health, Planovo200, PostgreSQL active, 633 retained 31 605 074 B, backup root-only 757 094 B, exact owner binding и три flags в процессе, байтовое сравнение исходной env копии и актуального файла, безопасные OTP cookie/form, защищённый admin login; все новые таблицы **0,0,0** на момент проверки. Состояние двух переключателей по умолчанию OFF, владелец сам выдаёт доступ.

Владелец: открыть `/admin`, войти своим обычным способом (пароль + код), выбрать свой аккаунт в списке тренеров, раздел «Доступ ассистента», включить «Разрешить доступ ассистента» и «Чтение расписания», затем «Сохранить доступ». После разрешения связать приватный браузер через `/assistant` и одноразовый код. Сама защищённая админская страница рабочего аккаунта ещё не открывалась при этой проверке: только анонимный GET, фактические формы проверены на синтетической БД ранее. Следующий реальный вход/сессия — отдельное подтверждение владельцем. Отзыв через админку (отозвать браузер или выключить мастер); при необходимости глобальный config-only отзыв/rollback — [порядок](docs/assistant-release-checklist.md).

### Выпуск 0.1.647 — долгосрочное разрешение установлено, все доступы выключены · 25.12.2026

**История выпуска с выключенным режимом до отдельной настройки.** Проверенный release candidate `3683d7be`, [RC CI 51793622522](https://github.com/AkenoryGit/personalka/actions/runs/51793622522) success, fast-forward main с проверкой SHA. [Main build 51793987996](https://github.com/AkenoryGit/personalka/actions/runs/51793987996) success: 1 593 теста (server118, Android4, data326, domain818, UI320, import7), 0 ошибок/пропусков, APK647, мобильная схема совпала. Серверная аддитивная V10 добавляет три новые таблицы grant/device/audit, не меняет существующие. Синтетическая реальная браузерная проверка [51792814064](https://github.com/AkenoryGit/personalka/actions/runs/51792814064) ранее подтвердила 19 сценариев, включая предыдущий бинарник 633 на V10, перезапуск, отзыв и отсутствие изменения данных.

**До выпуска:** [read-only preflight 51793670382](https://github.com/AkenoryGit/personalka/actions/runs/51793670382) PASS — 633/schema9, прежний 624 доступен, PostgreSQL и обе health, Planovo200; активен только предыдущий owner email_otp, durable отсутствует. Установленные backup.sh, backup_mail.py и открытый ключ сверены с источником. Дополнительно создана свежая защищённая резервная копия исходной schema9 через прежний штатный pg_dump → pg_restore --list → age: [backup 51793847652](https://github.com/AkenoryGit/personalka/actions/runs/51793847652) PASS, 25.12 18:40:23 Тюмень (13:40:23 UTC), 757 094 байт, root-only 0600, отдельный каталог pre-release-v10-633-20261225 и status ok. Обычная ночная копия/статус и сервис/конфигурация не изменялись. Временный защищённый local outbox без почты/IMAP, никаких удалений старых копий, данные не раскрыты; подтверждён читаемый до шифрования dump, не полное восстановление конкретной копии.

**Выкладка:** [51794369050](https://github.com/AkenoryGit/personalka/actions/runs/51794369050) success, отдельный setup-check и реальная выкладка; 18:46:35 переключение 633 → 647; 18:46:42 internal и 18:46:43 external 647/schema10. Штатный setup переписал service env без флагов ассистента, поэтому прежняя краткая сессия закрыта. [Read-only postflight 51794726813](https://github.com/AkenoryGit/personalka/actions/runs/51794726813) PASS 18:47:35: 647/schema10, PostgreSQL/Personalka active, Planovo200, /assistant 404 internal/external, все TRENER_ASSISTANT_* отсутствуют, 633 jar/manifest 31 605 074 байт сохранён как rollback target. Обе резервные копии сохранены, новая extra-схема до миграции — та же свежая root-only копия. Три новые таблицы существуют, пусты (read-only counts 0,0,0); нет grant, device session, audit. Реальных OTP, чтения рабочих расписаний, иных учётных записей или записи данных в этом этапе не было.

Следующий этап отдельно согласовать и настроить owner-only durable_otp **без выдачи grant автоматически**; мастер и scope владелец включает сам в веб-админке, затем связывает приватный браузер. Пока оба режима выключены. [Подробности и безопасный отзыв/откат](docs/assistant-release-checklist.md).

### Долгосрочное разрешение ассистента в админке · 25.12.2026

**История проверок изолированного прототипа до выпуска 647.** От проверенного main 633 `97b88aa2`: отдельный `durable_otp`, мастер и единственный реальный scope чтения расписания в веб-админке только своего настроенного аккаунта; другой тренер и обычный токен не получают grant. 30-дневная привязка одного браузера, hash в новых таблицах V10, повторная проверка прав/expiry, отзыв и rotation, audit, revision/CSRF/origin. По умолчанию закрыто, старые key/OTP не меняются. Full CI [51792814078](https://github.com/AkenoryGit/personalka/actions/runs/51792814078) success, 1 593 теста (server 118, +5; 0 ошибок/пропусков), APK 642, mobile schema unchanged, release skipped; [настоящий Chromium 51792814064](https://github.com/AkenoryGit/personalka/actions/runs/51792814064) success, 19 PASS на синтетической БД с FakeMailer, включая реальный вход/форму админки, безопасную привязку, чужую цель/Origin/stale revision, настоящий предыдущий jar 633 на V10, restart browser/server без OTP, отзыв и master off. Проверен exact `0452d2dd`. Устранены обнаруженные browser-only проблемы test TLS proxy и существующих no-referrer header/meta: только страница собственного grant теперь same-origin, строгая проверка Origin сохранена. Данные не менялись (хэш активных синтетических sync_row совпал). [Архитектура, границы и будущие scope](docs/assistant-durable-grant.md). В ходе веточной разработки production пилот 633 не трогали; реальная почта и данные не использовались.

### Выпуск 0.1.633 и отдельная активация OTP владельца · 25.12.2026

**Опубликовано, включено только для подтверждённого владельца.** Проверенный release candidate `2508f1e3`, [CI № 51788319906](https://github.com/AkenoryGit/personalka/actions/runs/51788319906), затем fast-forward main и [Main build № 51788785774](https://github.com/AkenoryGit/personalka/actions/runs/51788785774) — success, APK 633, прежняя схема 9. Штатный мобильный код, sync/API, аккаунты и миграции не менялись. [Deploy № 51789290609](https://github.com/AkenoryGit/personalka/actions/runs/51789290609) success (проверка установки и реальная выкладка); переключение 624 → 633, оба health отвечают, Planovo 200. Сначала выпущено с отключённой интеграцией для всех.

**Проверки и активация отдельными шагами.** [Preflight 624 № 51788306467](https://github.com/AkenoryGit/personalka/actions/runs/51788306467), [Postflight 633 выключенного модуля № 51789702673](https://github.com/AkenoryGit/personalka/actions/runs/51789702673), [проверка владельца № 51788464424](https://github.com/AkenoryGit/personalka/actions/runs/51788464424) — success; точная подтверждённая учётная запись активна и имеет право серверной копии, её данные не раскрыты. [Активация № 51789759021](https://github.com/AkenoryGit/personalka/actions/runs/51789759021) success: атомарная замена только настроек ассистента, сохранена root-only копия исходного окружения, перезапущена только служба trener. [Независимый enabled postflight № 51789824833](https://github.com/AkenoryGit/personalka/actions/runs/51789824833), 18:07:29 Тюмень, PASS: версия 633/схема 9, оба health, PostgreSQL, Planovo 200; установлен режим строго одного владельца, исходное окружение изменено ровно тремя переменными, анонимная форма OTP и защищённая cookie доступны. Зарезервирован jar 624 (31 558 970 байт) для точечного отката; свежая зашифрованная копия 25.12 03:30:50 Тюмень, status ok, 752 889 байт, таймер активен.

До завершения enabled postflight не отправлялись реальные письма/OTP, не открывались реальные расписания, не изменялись данные пользователей. Вход владельца через приватный браузер — отдельная следующая проверка. Клиентские имена и записи на изменение не доступны. Отзыв: удалить три переменные, перезапустить только trener, проверить /assistant 404 и обычные health; [порядок восстановления](docs/assistant-release-checklist.md). Следующая штатная выкладка по-прежнему переписывает окружение без этих флагов (закрывается по умолчанию); нельзя обещать постоянный доступ между перезапусками. 

### Изолированный режим входа ассистента по одноразовому коду · 25.12.2026

**История разработки и проверок до выпуска 633.** От выпуска 624 (main, ассистент выключен для всех) добавлен явно выбираемый режим `email_otp`; прежняя отдельная схема ключа остаётся совместимой. Для отправки нужно ввести почту своего аккаунта, но получатель берётся исключительно из подтверждённого активного аккаунта UUID в серверной конфигурации с открытой серверной копией. Отдельная подписанная preauth cookie и CSRF, challenge конкретного браузера, код 5 мин/5 попыток/одноразовый, отдельная квота 3 отправки в скользящий час с задержкой 60 сек (в памяти, сброс при контролируемом перезапуске). Только явная same-origin POST-форма отправки. Код только в теле письма; нет записи или использования code/session таблиц обычного приложения и админки. Старый key mode не регистрирует email-OTP маршруты. Не отображаются адрес/код/ключ в URL или журнале. Изменения штатного API, мобильной части, БД или миграций отсутствуют.

**Проверки.** Полный [CI № 51784387671](https://github.com/AkenoryGit/personalka/actions/runs/51784387671) коммита `bb85ed68` success: 1 588 тестов (server 113, из них 11 новых OTP проверок; Android 4, data 326, domain 818, UI 320, import 7), 0 ошибок/пропусков, APK 629, схема совпала, публикация релиза skipped. Первый run № 51783915806 не собрал один тест из-за опечатки `now` вместо `clock`; исправлено в `bb85ed68`, код сервера не менялся в этом исправлении. Отдельная [проверка настоящего Chromium с FakeMailer № 51784387761](https://github.com/AkenoryGit/personalka/actions/runs/51784387761) success, 16 PASS: signed preauth, отправка только своему аккаунту, same-origin send/verify, foreign browser и неверный код отклонены, cookie/отзыв/повтор, расписание только A и защита штатного sync/push, выход; hash sync_row до/после совпал, coach/admin/mail таблицы пусты. На изолированном PostgreSQL и test classpath Ktor с файлом захвата только синтетического кода, без SMTP. На этом этапе main и production 624 не менялись, режим не включался, настоящих писем не было. [Описание, ограничения и сценарии](docs/assistant-email-otp.md).

### Выпуск 0.1.624 — первый этап ассистента, выключен для всех · 25.12.2026

**Опубликовано и проверено.** Выпущен проверенный release candidate `b514de63` (fast-forward из main `e6e705c5`, без force). [Main build № 51780032080](https://github.com/AkenoryGit/personalka/actions/runs/51780032080) успешно выполнил 1 577 тестов (server 102, domain 818, data 326, UI 320, Android 4, import 7; 0 ошибок/пропусков), сборку APK 624 и сверку схемы; релиз latest-build опубликован. Штатный мобильный код, правила синхронизации, API и миграции не менялись. Код ассистента добавлен на сервер, но конфигурация отсутствует и маршрут не зарегистрирован ни для одного тренера.

**Выкладка.** Read-only [preflight № 51779766913](https://github.com/AkenoryGit/personalka/actions/runs/51779766913) подтвердил текущие 617/схему 9, сохранный jar 617, активные сервисы, Planovo 200, свежую зашифрованную копию (25.12 03:30:50 Тюмень, status ok, 752 889 байт, совпадает с отметкой, таймер активен), отсутствие переменных ассистента. [Выкладка № 51780416660](https://github.com/AkenoryGit/personalka/actions/runs/51780416660): проверка установки рядом с Planovo успешна; первая попытка production job завершилась таймаутом SSH на первоначальном scp до переключения. [Повторная read-only проверка № 51780854929](https://github.com/AkenoryGit/personalka/actions/runs/51780854929) подтвердила, что 617 и схема 9 оставались рабочими, копия и отключённость сохранены. После этого один раз повторена только неудачная job: success, 25.12 в 16:55 Тюмень сервер переключился на 0.1.624, /health отвечал новым номером.

**Итоговая независимая [postflight № 51781222166](https://github.com/AkenoryGit/personalka/actions/runs/51781222166)** (25.12 16:56:37 Тюмень): PASS. Работает 0.1.624, manifest совпадает, PostgreSQL и Personalka активны, внутренний/внешний /health возвращает схему 9, Planovo 200; /assistant возвращает 404 и внутренне, и снаружи; TRENER_ASSISTANT_* не обнаружены в EnvironmentFile, unit/drop-in, effective systemd environment и окружении процесса. Прежний jar 617 сохранён (31 497 227 байт, manifest подтверждён), штатный rollback выбирает именно 617. Резервная копия и таймер повторно подтверждены. Никаких реальных записей тренеров при pre/postflight не читали и не изменяли, восстановление БД и откат не выполнялись.

**Дальше.** Отдельно согласовать безопасную выдачу доступа единственному владельцу; никакого включения в этом выпуске не было, в том числе для владельца. Запись дневников и перенос/отмена остаются будущими этапами. [Чеклист выпуска и отката](docs/assistant-release-checklist.md).

### Интеграция с персональными ассистентами — проверка первого этапа до выпуска · 25.12.2026

**До выпуска 624: реализация и проверки в отдельной ветке.** Добавлен независимый серверный раздел /assistant с чтением расписания и меткой обмена с сервером. Включение только по отдельной настройке конкретного coach ID и отдельному секрету, по умолчанию маршрут отсутствует; ключ в GitHub не хранится. Вывод ограничен расписанием без клиентских имён, контактов, дневников, ID и денежных полей. Выборка не принимает произвольный coach ID; доступ и серверную копию проверяют на каждом чтении. Собственные сессия, лимит входа и CSRF; никаких прав admin/sync/push. Миграций и изменений в Android/iPhone, штатном API и синхронизации нет.

**Проверки.** Штатная [проверка GitHub Actions № 51777330807](https://github.com/AkenoryGit/personalka/actions/runs/51777330807) коммита `b1379fe0` успешно завершилась 25.12.2026: JDK 21, отдельный PostgreSQL 16, `:server:test`, полная команда `check`, APK и проверка схемы. Сборка 619 (0.1.619), BUILD SUCCESSFUL, всего 1 577 тестов (server 102, shared/domain 818, shared/data 326, shared/ui 320, androidApp 4, tools/import 7), 0 ошибок, 0 пропусков. Схема совпала с репозиторием. Шаг публикации в релизе пропущен. В тестовый набор входят сценарии AssistantSiteTest с изоляцией двух вымышленных тренеров, проверками сессии, отказов и совместимости штатного API. Локальная сборка не выполнялась. Затем [браузерная проверка № 51778506875](https://github.com/AkenoryGit/personalka/actions/runs/51778506875), коммит `17832e2b`, на временном runner Ubuntu 24.04 прошла успешно: отдельный Ktor jar, PostgreSQL 16 с записями A/B, настоящий Chromium/Playwright по loopback HTTPS, 12 PASS. Форма входа, cookie, фильтр расписания, отсутствие чужих и личных полей, отказ чужого ID и попытки записи через /sync/push, отзыв/выход подтверждены; хэш содержимого sync_row до и после совпал. Первый run № 51778228067 упал только при установке браузера: ubuntu-latest (26.04) не поддерживался Playwright; runner закреплён на 24.04. На этапе этих тестов внешнего staging-развёртывания, активации или production-деплоя не проводилось; main и production тогда не менялись. [Описание и критерии](docs/assistant-integration.md).

### Интеграция с персональными ассистентами · 25.12.2026

**Проект решения, только документация.** Цель — чтение актуального расписания, дневников и отчётов, затем внесение ограниченных изменений из чата без дублирования базы. Другие тренеры сохраняют прежнюю работу. По ТЗ 7.1/7.2 текущий сервер хранит синхронизируемые строки JSONB, поэтому прямой `/sync/push` для ассистента не используется: необходимы ограниченная сессия, проверка принадлежности тренеру, безопасные команды и существующие бизнес-правила. Первый этап — изолированный приватный веб-интерфейс для чтения; запись после тестов. Подробно — [проект интеграции](docs/assistant-integration.md).

**Статус.** Отдельная ветка `design/assistant-integration` от `e6e705c5`; код, база, текущий ТЗ, сборка и сервер не изменены. Проверены документация и протокол, не подключено к реальным данным. Следующий шаг — тестовый экземпляр с двумя вымышленными аккаунтами и проверка доступа из фактического клиента; внедрение только после проверки сохранности данных, работы коллег и отката. На данном этапе тесты приложения не запускались: нет исполняемых изменений.

### Совместная проверка возврата за период и сверки с 1С · 20.12.2026

**Выпуск из `main`, коммит `a521aec5`.** [Android 617](https://github.com/AkenoryGit/personalka/actions/runs/50621143193) опубликован в `latest-build`. На GitHub прошли 1 572 теста без пропусков, схема базы совпала с репозиторием. У скачанного APK проверены версия 0.1.617, размер, SHA-256 и подпись. Сертификат тот же, что у 611 и 616. В APK присутствуют действие «Вернуть все» и код повторной проверки имени 1С. [Сервер 0.1.617](https://github.com/AkenoryGit/personalka/actions/runs/50622122820) прошёл проверку `/health`. [Сборка для iPhone 0.1.0 (539)](https://github.com/AkenoryGit/personalka/actions/runs/50621143192) загружена в App Store Connect. Доступность в TestFlight после обработки Apple и оба сценария на физических устройствах пока не проверены.

**Состав.** От опубликованной 616 (`094dab81`) объединены ветки `fix/report1c-duplicates` (`2b0b1f2b`) и `test/followup-training-formats` (`02f9aabc`, только тесты и журнал). У всех трёх веток одна база `7aa48697`. Единственный конфликт в `PROGRESS.md` разрешён сохранением всех записей. В результате `a459f2d9` проверены идентификаторы Git каждого из 26 файлов за пределами журнала. Все 12 файлов изменения возврата, 12 файлов изменения 1С и 2 файла тестов «Без записи» совпадают со своими исходными ветками. Ни один файл приложения из 616 не заменён предыдущей версией. Сервер, схема базы и правила «Без записи» прежние.

**Что осталось отдельно.** Ветка `step-1.5-proverka` содержит специально сломанный интерфейс для проверки тестов. Ветка `ccr-6841b513-47ttpj` — ранняя версия главного экрана 1.16, в `main` уже есть реализация `e1fadf88` с последующими доработками. Обе ветки оставлены без изменений. Локальная доработка переноса старых настроек `work` (`9b02a83e`, см. запись о 611) в этот выпуск не включена.

**Проверка.** Первый совместный прогон выявил ошибку ожидания в `Report1cResultUiTest`. Проверка `awaitNode(hasTestTag(...).not())` находила любой другой элемент, пока кнопка отправки ещё была видна. Тест теперь ждёт исчезновения конкретной кнопки и строки и появления нужных действий. В приложении это поведение не меняли. Повторный запуск успешен. Проверены 1 203 теста (818 domain, 326 data, 59 ui), собран отладочный APK. Дополнительно три раза подряд прошёл весь `Report1cResultUiTest` через JUnit. Для повтора с JDK 21 и Android SDK выполнить команду из корня проекта.

```sh
./gradlew :shared:domain:jvmTest :shared:data:jvmTest :shared:ui:jvmTest --tests '*TrainingCardUiTest*' --tests '*ClientsUiTest*' --tests '*Report1c*' --tests '*ReconcileUiTest*' --tests '*FollowupUiTest*' --tests '*HomeUiTest*' :androidApp:assembleDebug
```

### Возврат тренировок после отмены за период · 20.12.2026

**Что проверили.** На основе `main` (`7aa48697`, код Android 611) через тест интерфейса отменили три занятия за разные дни из календаря. На экране одновременно оставались «Вернуть» в карточке и «Отменить» в нижнем сообщении. Первая кнопка возвращала только открытую тренировку, вторая при нажатии возвращала все три с участиями. Частичный возврат через саму нижнюю кнопку в тесте не воспроизвели. Какая последовательность была на устройстве, неизвестно.

**Изменение.** В `shared/data` метод `TrainingCardRepository.cancelPeriod` возвращает `PeriodCancellation` с фактическим числом отмен и единым снимком для возврата. В `shared/ui` после нескольких отмен `TrainingCardHost` закрывает исходную карточку, `PeriodCancelPanel` предлагает «Вернуть все» и после записи сообщает число возвращённых занятий. Для одной даты остаётся обычное действие. Подписи в `shared/domain/format/PeriodCancelFormat.kt`. По-прежнему восстанавливаются только изменения этого действия в одной транзакции. Схема базы, сервер и протокол синхронизации не менялись. См. [ТЗ 4.2а](docs/tz/4.2.md), [5.6](docs/tz/5.6.md) и [5.20](docs/tz/5.20.md).

**Проверки.** Собран отладочный APK. Локально прошёл 141 тест (45 в domain, 64 в data, 32 в ui). На экране из календаря вернулись три занятия, из карточки клиента два. Для одной даты сохранилось прежнее действие. Автотесты на временной базе проверяют все даты и участников, сплит, группу, списание, план, отмену до выбранного действия, период за пределами восьми недель и синхронизацию с двумя экземплярами базы через FakeServer. Команда из корня проекта с JDK 21 и Android SDK.

```sh
./gradlew :shared:ui:jvmTest --tests '*TrainingCardUiTest*' --tests '*ClientsUiTest*' \
  :shared:data:jvmTest --tests '*PeriodCancelRepositoryTest*' --tests '*TrainingCardsTest*' --tests '*SyncRepositoryTest*' --tests '*PlanCarryTest*' --tests '*ClientWaitListTest*' \
  :shared:domain:jvmTest --tests '*PeriodCancelTest*' --tests '*StatusRulesTest*' :androidApp:assembleDebug
```

**Публикация.** Ветка [fix/period-cancel-undo](https://github.com/AkenoryGit/personalka/tree/fix/period-cancel-undo). Коммит `094dab81` в `main`. [Android 616](https://github.com/AkenoryGit/personalka/actions/runs/50597519414) опубликован после 1 561 успешного теста. Проверены размер и SHA-256 скачанного APK, подпись совпадает с 611. [iPhone 0.1.0 (533)](https://github.com/AkenoryGit/personalka/actions/runs/50597519400) выгружен в App Store Connect. [Выкладка сервера](https://github.com/AkenoryGit/personalka/actions/runs/50598222745) успешна. На физическом устройстве не проверяли. Для ручной проверки отменить три занятия из календаря, нажать «Вернуть все» и сверить все три даты после повторного открытия приложения. Повторить из карточки клиента.

### Дубли в расписании после сверки с 1С · 19.12.2026

**Разбор на коде 611** (ветка `fix/report1c-duplicates` от `7aa48697`). В тестовой базе подтверждение пары и две загрузки оставили одного клиента, одну тренировку и одно участие. Установить последовательность на телефоне по описанию нельзя. Без сохранённой пары «Клёнов Лёня» и «Кленов Леонид» не попадали в вопрос «Кто это?». После «Добавить в приложение» получались два клиента и два участия в одной тренировке. Тот же результат при добавлении из старой сверки после подтверждения имени. Две строки нового ребёнка в разные дни создавали две карточки. Из восьми тестов `Report1cRepositoryTest` при воспроизведении упали три.

**Исправление.** В `shared/domain` правила `Reconcile1cRules` предлагают однофамильцев для ручного выбора. Автоматически принимается только сохранённая связь с существующей карточкой или единственное точное совпадение. В `shared/data` метод `Report1cRepository.addFromReport` повторно проверяет клиента внутри транзакции. Открытые строки показывают найденное имя. При смене привязки или возможном совпадении занятия у недавно найденного клиента экран `Report1cResult` в `shared/ui` просит повторить загрузку. Так сохраняется обычное сопоставление по времени и статусу. В `ClientRepository.merge` действующие привязки из 1С переходят на выбранную карточку при ручном объединении. Существующие дубли автоматически не объединяются. Схема базы и сервер прежние. См. [выбор имени](docs/tz/8.3.md), [добавление](docs/tz/8.4.md), [экран](docs/tz/5.14.md) и [объединение](docs/tz/5.8.md).

**Проверка.** Локально прошёл 61 тест (30 правил и разбора PDF, 24 работы с базой, 7 интерфейса). В тесте экрана прежнее ожидание семи шагов не учитывало ещё трёх однофамильцев из файла. При первой загрузке теперь проверяются десять шагов, при повторной — только три неподтверждённых имени. Список карточек и расписание остаются прежними. Собран отладочный APK, скомпилированы правила и слой данных для iOS ARM64. Для повтора нужны JDK 21 и Android SDK. Выполнить из корня проекта.

```sh
./gradlew --max-workers=3 :shared:data:jvmTest --tests '*Report1cRepositoryTest*' --tests '*ClientRepositoryTest*' \
  :shared:domain:jvmTest --tests '*Reconcile1c*' --tests '*Report1c*' \
  :shared:ui:jvmTest --tests '*Report1c*' --tests '*ReconcileUiTest*' \
  :androidApp:assembleDebug :shared:data:compileKotlinIosArm64
```

**Проверки GitHub.** В [сборке 612](https://github.com/AkenoryGit/personalka/actions/runs/50427549998) для `52d9d6e7` прошли 1 564 теста, схема базы совпала с репозиторием. APK 0.1.612 собран в ветке исправления. По правилам [build.yml](.github/workflows/build.yml) обновление `latest-build` происходит только при отправке в `main`. Для ветки `fix/*` [ios.yml](.github/workflows/ios.yml) автоматически не запускается.

**Публикация.** Изменения и проверки в отдельной ветке [fix/report1c-duplicates](https://github.com/AkenoryGit/personalka/tree/fix/report1c-duplicates). Вошло в `main` вместе с возвратом за период, начиная с Android 617. На реальном устройстве не проверяли. Для ручной проверки загрузить отчёт с полным именем, выбрать короткое имя в уже заполненной группе, повторить загрузку и проверить число карточек и участников. Затем проверить «Нет такого клиента» для другого ребёнка с той же фамилией.

### «Без записи» после разового сплита вместо мини-группы · 19.12.2026

**Проверка поведения сборки 611** на основе `main` (`7aa48697`). По [ТЗ 4.15](docs/tz/4.15.md) напоминание означает, что у клиента нет следующей индивидуальной записи. В `FollowupRules.INDIVIDUAL` вместе учитываются ПТ, сплит и СПТ. В `ClientFollowup.observe` достаточно любой из них со статусами «Запланировано» и «Ждём» для этого клиента. Группы и мини-группы не запускают и не снимают напоминание. Это позволяет отдельно следить за ПТ у детей, которые также ходят в группу. Подписи `TodoListFormat.followupWhy` и `FollowupFormat.sectionNote` шире фактического правила. Для разовой замены есть «⋮ → Убрать из списка» без изменения расписания.

**Тесты.** В `TrainingRepositoryTest` создана еженедельная мини-группа из троих. Только первое занятие заменили на сплит для двоих и провели. Оба пришедших попали в «Без записи», на следующей неделе осталась исходная мини-группа со всеми тремя участниками. Отдельно проверены переходы ПТ → сплит → ПТ. В `ClientFollowupTest` проверены 30 сочетаний пяти прошедших форматов с пятью будущими и отсутствием записи. Прошли все 49 тестов пяти выбранных классов, в том числе пять тестов интерфейса. Для повтора запустить из корня проекта с JDK 21 и Android SDK.

```sh
./gradlew :shared:data:jvmTest --tests '*ClientFollowupTest*' --tests '*TrainingRepositoryTest*' \
  :shared:domain:jvmTest --tests '*FollowupRulesTest*' --tests '*TodoListFormatTest*' \
  :shared:ui:jvmTest --tests '*FollowupUiTest*'
```

**Статус.** Только тесты и журнал в ветке `test/followup-training-formats`. Логика приложения, база и тексты не менялись. Тесты включены в общую проверку с исправлениями 1С и возврата за период. На телефоне не проверяли.

### Передача работы между разработчиками и ИИ · 18.12.2026

В журнале пропустили сборки 608–610, а после проверки 611 на телефоне осталась открытая задача. Восстановили историю ниже. [Единые правила записи](AGENTS.md#журнал-работ) действуют и для внеплановых исправлений. На них ссылаются [инструкция для Claude](CLAUDE.md) и [план](docs/plan.md). Ссылки и номера сборок сверены с GitHub Actions. В этой правке меняется только документация.

### Сборки Android 608–611 · 18.12.2026

**На сборке 611 пользователь подтвердил успешный вход и восстановление данных при переходе с iPhone на Xiaomi.** Инцидент закрыт. В тестах воспроизвели несколько причин сбоя. Какая из них проявилась на этом телефоне, установить не удалось, поскольку в 610 код ошибки не отображался. Рабочую базу аккаунта не исследовали.

| Сборка и проверка GitHub | Что изменилось и где искать |
| --- | --- |
| [608](https://github.com/AkenoryGit/personalka/actions/runs/50290511720) · `abd404cd` | При открытии тестовый APK проверяет релиз `latest-build`. Перед системной установкой проверяются размер и SHA-256. См. `PhoneUpdate.kt`, `UpdatePrompt.kt`, `PhoneUpdateTest` и [ТЗ 7.7](docs/tz/7.7.md). |
| [609](https://github.com/AkenoryGit/personalka/actions/runs/50294414876) · `8e07beba` | При разовом добавлении клиента в группу панель учитывает высоту клавиатуры и прокручивается к полям имени и фамилии. См. `TrainingCard.kt`, `AppShell.kt` и тест `newGuestNamesStayVisibleWithLittleSpace`. |
| [610](https://github.com/AkenoryGit/personalka/actions/runs/50302881055) · `26240328` | `SyncOutbox.kt` заполняет отсутствующие обязательные поля старых строк. На первом входе появилась диагностика ошибок SQLite. На Xiaomi загрузка всё ещё не завершалась, код для других ошибок отсутствовал. |
| [611](https://github.com/AkenoryGit/personalka/actions/runs/50308024909) · `0a84ad28` | Исправлена многостраничная загрузка, добавлены повтор меньшей страницей и отдельные коды ошибок связи, ответа сервера и записи. [Выкладка сервера](https://github.com/AkenoryGit/personalka/actions/runs/50310184115) подтвердила версию 0.1.611 через `/health`. |

**iPhone.** При выпуске Android 609 GitHub [выгрузил в App Store Connect сборку 0.1.0 (529)](https://github.com/AkenoryGit/personalka/actions/runs/50294414918). Для 610 [запуск отменён](https://github.com/AkenoryGit/personalka/actions/runs/50302881042). Для 611 [GitHub не выделил машину macOS](https://github.com/AkenoryGit/personalka/actions/runs/50308024804), сборка не начиналась. Результат публикации iOS проверять отдельно по шагу «Выгрузка в TestFlight» и отметке о номере сборки.

**Как воспроизвести исправленный сбой.** Если после очистки старых удалений первая страница полной копии заканчивалась до границы очистки, сервер мог снова вернуть HTTP 410 на следующей странице. Телефон показывал «Нет связи». С 611 `SyncRoutes.kt` и `SyncRepository.kt` передают `purged_seq` между страницами. `RestoreBuffer.kt` собирает копию во временной таблице. Замена данных происходит одной транзакцией после получения последней страницы. Подробности в [ТЗ 7.2](docs/tz/7.2.md).

**Проверки 611.** Тест `newPhoneLogsInAndRestoresOldCopyFromPostgres` восстанавливает профиль, настройки и 520 клиентов из PostgreSQL. `SyncRepositoryTest` проверяет загрузку 1 200 записей и сохранность прежней базы при обрыве связи или ошибке последней строки. `SyncUiTest` проверяет повтор с экрана входа. Для повторного запуска после настройки [тестовой базы](AGENTS.md) выполните из корня проекта

```sh
./gradlew :shared:data:jvmTest --tests '*SyncRepositoryTest*' \
  :shared:ui:jvmTest --tests '*SyncUiTest*' \
  :server:test --tests '*SyncTest*'
```

**Дополнительно после 611.** Сгенерированный Room код доступа к данным Android и iOS совпал за исключением служебной аннотации. При сравнении прямой загрузки с последовательными миграциями схем 4–30 обнаружили два отличия в настройках. Для старых записей «Редко ходят в группу» должно наследовать значение «Надёжность клиентов», а учёт пропущенных напоминаний должен начинаться со дня обновления. Связь этих отличий со сбоем входа не установлена.

**Отложено до следующего выпуска.** В локальной ветке `work` (коммит `9b02a83e`, на GitHub не опубликован) исправлены оба отличия и добавлен `SyncMigrationTest`. В 611 эти правки не входят. Локально прошли 88 тестов, включая расширенную проверку восстановления после закрытия старого сеанса и моделирования перерыва в 91 день. APK собран. Перед следующим выпуском проверьте наличие правок в целевой ветке. Если локальный коммит недоступен, сравните обработку отсутствующих полей `groupRareEnabled` и `remindersMarkedFrom` в `SyncOutbox.kt` с переходами 27→28 и 28→29 в `Migrations.kt`. Сохраняйте явные значения и не сдвигайте уже установленную дату при повторном получении строки.

**5.50г Пример в мастере зарплаты — сразу новая мотивация** (09.12.2026, вопрос Дмитрия: не предложат ли новому тренеру вводить ставки по старой системе). Проверено снимками мастера: ввод уже новый — ступени строками «порог · надбавка», одна «Ставка» на место, надбавка «как в ступенях»; старого ввода «ступень 1 / 2 / 3» нигде нет (первый запуск ставок не спрашивает, ставки — только в мастере и в «Ставках и ступенях»). Но цифры «Взять ставки-пример» были старые. Решение Дмитрия — пример только по новой мотивации: `ExampleRates.TIER_THRESHOLDS` 101 · 141 · 176 · 201, `TIER_BONUSES` +40 · +70 · +90 · +110, `amounts(service, place)` — ПТ 1 080 (ДБ 970), сплит 1 820 (ДБ 1 640), грудничковое 790; место «ДБ» — по короткому названию. `RateRules.exampleFrom` — подсказки порогов из примера (101, 141, 176, 201, дальше через 25). Тесты: `SalarySetupTest`, `RatesTest`, `SalarySetupUiTest`. **Изменено в ТЗ:** 5.18. **Проверить на телефоне:** на чистой установке «Зарплата» → «Взять ставки-пример» → ступени 101 / 141 / 176 / 201 с надбавкой, ставки ПТ ББ 1 080 и ДБ 970. **Следующий шаг — 5.42 (если Дмитрий решит) или 5.6 «Публикация в RuStore».**

**5.50а–5.50в Гибкая мотивация: любое число ступеней, надбавка и «Изменения оплаты»** (09.12.2026, три шага подряд в одной сессии по просьбе Дмитрия — новая мотивация клуба с 01.02.2027).
- **Правила** (`domain/money/Pay.kt`): `TierScheme.thresholds` — пороги ступеней 2, 3, … списком (до 9, `TierRules.MAX_THRESHOLDS`), `TierScheme.bonuses` — надбавка ступеней для ставок «как в ступенях»; `PayRate` — `amountT1` (база) + `bonuses` (`null` — «как в ступенях», список — своя; пустое место — как ступень ниже). Сумма — `PayRate.amount(tier, tierBonuses)`, ступень месяца — `TierRules.tierOf`. Старые `PayRate(…, t2, t3)` и `TierDraft(…, t2From, t3From, …)` остались как `invoke`: «920 / 960 / 1 000» = база 920 и своя надбавка +40, +80 (`TierRules.legacyBonuses`) — прошлые месяцы не меняются, на ступени 4–5 такая ставка — как ступень 3.
- **Форма** (`domain/money/Rates.kt`): `RateAmounts(t1, bonuses, sptBonus)`, `RateRules.changes` удаляет версию даты, если она совпала с версией до неё; `likePt`, `bonuses`, `bonusFields`, `thresholdTexts`, `bonusTexts`, `tierProblem(List)`, `tierRowsProblem`, `canAddTier`, `exampleFrom`. Строки — `RateFormat`: «920 +40 +80», «Ступени от 101 · 141 · 176 · 201 ПТ», «надбавка +40 · +70 · +90 · +110», тексты изменений.
- **Изменения оплаты** (`domain/money/PayChanges.kt`): изменение — все версии ставок и ступеней с одной датой, отдельной записи нет; `list`, `of`, `defaultDate` (1-е следующего месяца), `tiersEditable` (только 1-е), `moveProblem` (`Busy`, `TiersNotFirst`, `TiersBusy`), `orphans`.
- **База версии 30** (`Migration29To30`): `rate_version.bonuses` (копейки через запятую), `rate_version.bonusFromTiers`, `tier_scheme_version.thresholds`, `tier_scheme_version.bonuses`; схема синхронизации 30. Телефону на прежней сборке пишутся и старые поля: суммы ступеней 2–3 (`TierRules.legacyAmount`), первые два порога в `t2From`/`t3From` (третьего нет — 100 000). Новая ставка «как в ступенях» у старого телефона — без надбавки.
- **Данные** (`RatesRepository`): `moveChange`, `moveTo`, `deleteChange`, `restore` (с `ChangeIds` для «Отменить»); `ReferenceDao.rateVersionsByIds`, `tierSchemeVersionsByIds`.
- **Экраны** (`ui/settings/RateSettings.kt`): «Ставки и ступени» — «Ступени» сверху (пороги и надбавка), «Ставки», «Изменения оплаты» (`changeRowTag`), главная кнопка «Новые условия с даты» (`NEW_CHANGE_TAG`). `PayChangeScreen` (маршрут `settings/pay-change/<дата>`): «Действуют с» переносит всё изменение с «Отменить» и сообщениями о помехах, «Ступени» (только у 1-го числа, маршрут `settings/tiers@<месяц>`), типы «новые: …» / «как раньше: …» (маршрут `rate/<id>@<дата>`), «Удалить изменение» с окном и «Останутся без ставки». Ставки типа: «Ставка» по местам, переключатель «Надбавка как в ступенях» (один на тип, `FROM_TIERS_TAG`), выключен — своя надбавка по порогам «от 101»… по 4 в ряд (`rateBonusTag`), «Надбавки как у ПТ». Ступени — строки «Ступень N — с какой ПТ · Надбавка, ₽» (`TierRows`, `tierFromTag`, `tierBonusTag`), «Ещё ступень», «Убрать ступень». Мастер зарплаты — одна «Ставка» на место, ступени примера 101 и 151 с надбавкой +40 и +80.
- **Решения в коде** (сказать Дмитрию): (1) «Надбавка как в ступенях» — одна на вид тренировки, не на каждое место: по документу клуба надбавка одинакова во всех бассейнах; (2) «Ступени» на экране — сверху, над «Ставками» (как в ТЗ 5.16); (3) у грудничкового в примере мастера надбавка теперь как у ПТ (+40 / +80), раньше было +30 / +60 — это пример «сверьте с листком»; (4) телефон на прежней сборке не видит надбавку «как в ступенях» — коллегам с «Сервером» обновиться до 01.02.2027.
- **Тесты:** `MotivationTest` (8: примеры 31–36 ТЗ 12, своя надбавка рядом со ступенями, ступень по любому числу порогов), `PayChangesTest` (5), `RatesTest` (надбавка, ступени списком, строки), `SalarySetupTest`, `HomeMoneyFormatTest` (5 ступеней), `MigrationTest.version29RatesKeepTheirTierAmounts`, `RatesRepositoryTest` (новая мотивация для старых телефонов, перенос и удаление с «Отменить»), `RateSettingsUiTest` (6: в том числе «как в ступенях» и изменение с 01.11 — ступени, ставка, удаление, «Отменить»), `SalarySetupUiTest`.
**Изменено в ТЗ:** 3.3, 4.6, 4.7, 5.12, 5.16, 5.18, 12 (в начале шага, см. запись 5.50 ниже). **Проверить на телефоне:** «Ещё → Ставки и ступени» — старые ставки «ББ 920 +40 +80», зарплата октября и ноября та же; «Новые условия с даты» → 01.02.2027 → «Ступени»: включить, 101 / 141 / 176 / 201 и надбавка 40 / 70 / 90 / 110 → «ПТ»: «Надбавка как в ступенях», ББ 1 080, ДБ 970 → назад: в «Изменениях оплаты» «С 01.02.2027 · впереди · Ступени · ПТ»; перенос даты на 05.02 — сообщение про 1-е число; удаление и «Отменить». **Следующий шаг — 5.42 (если Дмитрий решит) или 5.6 «Публикация в RuStore».**

**5.50 Согласована гибкая мотивация** (09.12.2026, просьба Дмитрия: с 01.02.2027 клуб меняет мотивацию — пять ступеней 101 / 141 / 176 / 201, надбавка за объём «+40, +70…» вместо отдельной суммы на ступень; старые ставки и расчёты прошлых месяцев должны сохраниться, новые условия — вноситься заранее с даты, переноситься и править; подойти и другим клубам). Дмитрий прислал документ клуба «Оплата тренерам» (4 страницы): базовые ставки по виду, месту и категории; надбавка одна на все виды из счётчика ПТ и все места, зависит от категории (Мастер-тренер +40 / +70 / +90 / +110); идёт на все ПТ месяца; к сплиту — один раз. Решения Дмитрия: надбавка — на все ПТ месяца, как сейчас; пороги ступеней — только с 1-го числа, ставки — с любого дня; сделать гибко (надбавка в ступенях одна на всех, у вида можно включить свою). Устройство: ступени — список порогов с надбавками, ставка — база + надбавка («как в ступенях» или своя), старые «920 / 960 / 1 000» читаются как «920 +40 +80»; раздел «Изменения оплаты» — даты, с которых что-то меняется, «Новые условия с даты», перенос и удаление всего изменения. Код не менялся. **Изменено в ТЗ:** 3.3, 4.6, 4.7, 5.12, 5.16, 5.18, 12 (примеры 31–36); в плане — шаги 5.50а–5.50в. Следующим был шаг 5.50а.

**5.49в Зачёркнутое время у живой тренировки** (05.12.2026, заметил Дмитрий: у Завьяловой «09:00» зачёркнуто, хотя тренировка не отменена; пропадает с выключенным «Показывать отменённые»). Причина: под ней в то же время лежала отменённая (шаг 5.29 — отменённая рисуется под живыми во всю ширину). Измеритель текста кэширует раскладку без учёта зачёркивания, и одинаковое «09:00» живой брало абзац отменённой; на Android `drawText` без явного `textDecoration` зачёркивание абзаца не снимает. Исправлено в `DayGrid.drawTraining`/`drawMeta`: имя и время рисуются с явным `TextDecoration.None` у живой и `LineThrough` у отменённой. Просвечивания блоков нет — живой блок непрозрачный; страдала только строка с тем же текстом (время). ТЗ не менялось. **Проверить на телефоне:** вс 06.12, 09:00 — у Завьяловой время не зачёркнуто при включённом «Показывать отменённые».

**5.49а–5.49б Напоминания: «Сделано», «Перенести», заметка, «Нужно сделать» и точки** (05.12.2026, оба шага подряд по просьбе Дмитрия: напоминание не открывалось по-настоящему, не было ни текста, ни отметки, проигнорированное просто пропадало).
- **Правила** (`domain/restriction/Personal.kt`): у `Restriction` — `note` и `doneDates`, у `RestrictionDraft` — `note` (у запрета не пишется). `PersonalRules.overdue` — напоминания без отметки: прошёл `OVERDUE_AFTER` (60 мин) с их времени, каждый день повторяющегося отдельно, не дальше `OVERDUE_DAYS` (14) и не раньше `remindersMarkedFrom`; `overdueDays` — дни для точек; `postponeTo` — «Через час» (от сейчас, до 5 мин вверх, после полуночи — завтра) и «Завтра в это время» (от сегодня); `alerts` пропускают отмеченные дни. `RestrictionFormRules.postponed` — разовое на новое время с той же заметкой и уведомлением. Слова — `PersonalFormat` («Сделано», «Перенести», «Отмечено: сделано», «Перенесено на сб 05.12, 10:00», «Напоминания без отметки»); в сводке — `ReminderFormat` «2 напоминания без отметки». `TodoKind.REMINDERS` — в «Нужно сделать» сразу после групп без отметки.
- **База версии 29** (`Migration28To29`): `schedule_block.note`, `schedule_block.doneDates` (даты через запятую, как `skipDates`), `coach_settings.remindersMarkedFrom` — при обновлении день обновления по часам клуба: старые напоминания без отметок не высыпают списком; у нового тренера пусто — с начала (но не дальше 14 дней). `SyncRules.SCHEMA_VERSION = 29`: сервер принимает 29 и 28; телефоны на прежней сборке (27) перестанут синхронизироваться до обновления — как при каждом шаге схемы. Синхронизация общая по колонкам — новые поля уходят сами.
- **Данные** (`RestrictionRepository`): заметка и отметки сохраняются при правке; `markDone(id, date, done)` и `postpone(id, date, to)` с «Отменить» (разовое переезжает; повторяющееся — день в `skipDates` и новое разовое); `overdue(now)` — поток для «Главной», календаря и сводки; «Личное» выключено — пусто. `CalendarZone` — `note`, `marked`; у напоминания заголовок окна — его название, текст — «сб 05.12 · 09:00», на плашке отмеченного — «✓».
- **Экраны:** окно напоминания (`CalendarScreen.ZonePanel`) — заметка, «Сделано» / «Не сделано», «Перенести» (вместо кнопок «Через час», «Завтра в это время», «Изменить»), «Изменить»; «Удалить» — в форме (10.7). У дела в окне — заметка. Поле «Заметка» в форме личного (`ZoneForms`, `FORM_NOTE_TAG`). «Главная» — пункт «Напоминания без отметки» (колокольчик) и окно со списком (`TodoPanels.ReminderRows`): название, когда, заметка, «Сделано», «Перенести». Коралловая точка у дней (`OverdueDot.kt`, `LocalOverdueDays`, семантика `OverdueDay`) — строка недели, дни над колонками, «Месяц». Поиск: нажатие на дело или напоминание открывает и его окно.
- **Уведомления:** у напоминания кнопка «Сделано» (у дела — «Готово», как было) — отметка без открытия приложения: Android — `ReminderReceiver` → `Reminders.markDone` (`EXTRA_MARK` «id/день» идёт и через «Через 10 мин»); iPhone — категория `reminder` с действием `done` в `IosNotifications`, Swift вызывает `markReminderDone` и ждёт записи. Число на значке приложения не делали (решение Дмитрия: хватает точек и счётчика «Главной»).
- **Тесты:** `ReminderMarksTest` (7), `ReminderMarksRepositoryTest` (4), `MigrationTest.version28RemindersMarkedFromUpdateDay`, `ReminderMarksUiTest` (2: окно «Нужно сделать» — «Сделано» и «Через час»; точка в календаре, окно из поиска, «Сделано» убирает точку).
**Изменено в ТЗ:** 3.4, 5.2, 5.3, 5.5, 5.19; в плане — шаги 5.49а и 5.49б. **Проверить на телефоне:** поставить напоминание на сейчас минус час с заметкой — на «Главной» «Напоминания без отметки», у дня в календаре коралловая точка; нажать напоминание в календаре — название, время, заметка, «Сделано» / «Перенести»; «Сделано» — точка и пункт уходят, на плашке «✓»; новое напоминание через 2 минуты — в уведомлении «Сделано» отмечает его без открытия приложения (и на iPhone). **Следующий шаг — 5.42 (если Дмитрий решит) или 5.6 «Публикация в RuStore».**

**5.48а–5.48б Поиск по календарю и «Мои дела»** (04.12.2026, оба шага подряд по просьбе Дмитрия; макет — `docs/mockups/search/`).
- **Правила** (`domain/calendar/CalendarSearch.kt`): `SearchText` — слова запроса без регистра и «ё/е», каждое слово должно найтись в каком-нибудь поле, совпадение с начала слова или внутри, `ranges` — что подсветить (места совпадений те же, что в исходном тексте); `SearchFilter` (`ALL / TRAININGS / TASKS`, код для телефона); `CalendarSearch.training` — строка тренировки: «ПТ · Орлов Артём» / «Группа «Дельфины»», под ней «16:00–17:00 · Детский бассейн» или «… · Орлова Мария в составе», если слово нашлось только в составе группы; `tasks` — свои дела и напоминания по дням (повторяющееся — каждый день), «дело · до 19:30» / «напоминание»; `tasksGoOn` — есть ли дни дальше окна; `result` — дни «впереди» с сегодня и «прошло» от вчера назад, `complete`. Слова — `CalendarSearchFormat` («Сегодня, пт 04.12», «впереди 7», «Прошло · 23»).
- **Данные** (`data/calendar/CalendarSearchRepository.kt`, `CalendarRepository.search`): тренировки — все строки базы без дежурств, с клиентами в порядке записи, группой и составом на день тренировки, типом и местом; дела и напоминания — только при включённом «Личном» (`tasksEnabled`). Вперёд — окно `aheadDays` (60 дней, подгрузка по 60); прошедшие повторяющиеся дела — не дальше года назад (`PAST_DAYS`), прошедшие тренировки — все. Без слова — только «Мои дела» (чип «Дела и напоминания»), с другим чипом — пусто. База не менялась.
- **Экран** (`ui/calendar/CalendarSearchPane.kt`): лупа в шапке календаря рядом с «Сегодня» (`CALENDAR_SEARCH_BUTTON_TAG`); «Назад», вдавленное поле (`SearchField` из списка клиентов), чипы (выбранный — `DevicePrefs.CALENDAR_SEARCH_FILTER`), дни карточками `surface`, строка — квадратик места или значок дела (фиолетовый) / напоминания (янтарный), подсветка найденного мягкой подложкой цвета `primary`, у дел время справа и значок повтора (`PIcons.Repeat`). Отменённые — только при «Показывать отменённые», зачёркнутые. Без слова — подсказка. Состояние поиска (`SearchState`) и прокрутка — над веткой сложенного и разложенного.
- **Нажатие на строку** (`CalendarScreen.openHit`): день выбран во всех видах, сетка — на часе до блока (`DayGridState.show`), блок дважды мигает обводкой (`GridFlash`, `drawFlash`; семантика `CalendarFlash` для тестов). Сложенный — вид «День», поиск закрывается; разложенный — список слева 380 dp, день справа в текущем виде, поиск остаётся. В приложении (`App`) — `calendarSearch`: «Назад» закрывает сначала карточку, потом поиск; нижней панели и «+» на поиске нет; переход с «Главной» на день закрывает поиск.
- **Решения в коде** (сказать Дмитрию): (1) «заметки к тренировке», которую ТЗ называло среди полей поиска, в базе нет — есть только дневник, а он не ищется; из ТЗ убрано. (2) Если впереди есть напоминание, повторяющееся без конца, список вперёд бесконечный и до кнопки «Прошло» внизу не дойти — тогда она над списком; когда список кончается — внизу, как в макете. «впереди N» — только у конечного списка. (3) Личное выключено — чипов нет, ищутся только тренировки. (4) Дежурства и запреты не ищутся.
- **Тесты:** `CalendarSearchTest` (8: слова и «ё», подсветка, тренировка, группа по составу, повтор по дням, подгрузка, дни впереди и прошло, чип); `CalendarSearchRepositoryTest` (3: тренировки, дела и состав; повтор и порции; «Личное» выключено); `CalendarSearchUiTest` (4: сложенный — поиск и «День» с миганием; «Мои дела», запомненный чип, «Прошло»; без «Личного» — без чипов; разложенный — список остаётся).
**Изменено в ТЗ:** 5.3. **Проверить на телефоне:** календарь → лупа → «орлов» (своя фамилия клиента) — тренировки и дела по дням, найденное подсвечено; нажать строку — «День» на этом дне, блок мигает; лупа снова → чип «Дела и напоминания» без слова — свои дела впереди, повторяющееся каждый день со значком повтора; закрыть и открыть — чип тот же; разложить Fold — список слева, нажатая строка открывает день справа. **Следующий шаг — 5.42 (если Дмитрий решит) или 5.6 «Публикация в RuStore».**

**Согласован поиск по календарю и «Мои дела»** (04.12.2026, просьба Дмитрия: искать по всем событиям словом, как в календарях, и отдельно видеть только свои дела и напоминания — «не всегда могу найти, когда у меня запланировано»). Макет — холст [«Персоналка — поиск и „Мои дела“»](https://claude.ai/artifact/HZdC18KeHGcMAHwpP1jMi4), описание — `docs/mockups/search/README.md`. Решения Дмитрия: вход — лупа в шапке календаря и общий экран; «Мои дела» — тот же экран без слова с чипом «Дела и напоминания»; повторяющееся — каждый день отдельной строкой, как в календарях; текст дневника не ищется. Код не менялся. **Изменено в ТЗ:** 5.3; в плане — шаги 5.48а и 5.48б. **Следующий шаг — 5.48а «Поиск по календарю: правила и данные».**

**5.47 Удаление дел и напоминаний своими словами** (01.12.2026, вопрос Дмитрия: нажал на напоминание → «Удалить» → вышло «Удалить запрет?»; показалось, что это второй вопрос — про запрет под напоминанием). На деле вопрос был один и про то же напоминание: окно удаления из окна зоны (шаг 5.3р) делили на «дежурство» и «всё остальное — запрет», а личные дела и напоминания (5.10е–ж, та же таблица `schedule_block`) пришли позже и попали в ветку запрета — заголовок «Удалить запрет?», сообщения «Запрет удалён», «Запрет снят на …». Удалялось при этом именно напоминание. По решению Дмитрия («делай всё как надо») сделано три вещи и ещё одна того же рода:
- **Слова по виду записи** (`ZoneFormat`): `deleteTitle`, `deleteQuestion`, `deleted`, `deletedFrom`, `skipped(kind, date)`, `editTitle`, `moveTitle`; `scopeQuestion` через общее «Запрет / Дело / Напоминание». `ZoneFormat.RESTRICTION_DELETED` и `restrictionEnded` убраны — их заменили `deleted(kind)` и `deletedFrom(kind, date)`. Сообщения: «Напоминание удалено», «Напоминание удалено с вс 29.11», «Напоминания не будет вс 29.11» (у дела — «Дело удалено…», «Дела не будет…»; у запрета — как было).
- **Данные** (`RestrictionRepository`): `delete(id)` возвращает сообщение по виду записи и «Отменить» (было — только «Отменить»); новое `skipDay(id, date)` — «Только этот день» у своего запрета, дела или напоминания (пропущенный день, пересчёт флагов, «Отменить» — прежняя запись целиком); `endBefore` — сообщение по виду. `CalendarRepository.skipRestrictionDay` остался для «Пропустить этот день» у запрета клуба. `CalendarZone.blockKind` — вид записи зоны (у дороги — дело).
- **Окно календаря** (`ui/calendar/ZoneDelete.kt`): ветка запрета стала общим `BlockDeletePanel` (заголовок по виду, повторяющееся — «Только этот день — вс 29.11» / «Этот и все следующие» / «Не удалять», разовое — «Удалить» / «Не удалять»). Разовые дело и напоминание (`CalendarZone.deletesAtOnce`) удаляются из окна зоны сразу — `deleteAtOnce`, сообщение с «Отменить», второго окна нет (как кнопкой внизу формы). У своего запрета подтверждение осталось (5.3р).
- **Форма** (`ZoneForms.kt`): «Удалить запрет / дело / напоминание» у повторяющегося, открытого из календаря на день (`RestrictionFormRules.asksDeleteScope`), открывает тот же `BlockDeletePanel` (`Panels.DELETE`) с вопросом «Напоминание повторяется. Что удалить?»; «Не удалять» возвращает в форму. Разовое и открытое из списка в «Настройки → Календарь» — сразу целиком (`deleteWhole`), как раньше. Формам передаётся `today` (кнопка «Только этот день» — у сегодняшнего и будущих дней).
- **Того же рода — слова тренировки у дел:** вопрос «только этот день» при изменении повторяющегося (шаг 5.23) был «Изменить тренировку серии?» с кнопками «Только эту — …» / «Эту и следующие», при переносе по сетке (5.25) — «Перенести тренировку серии?». Теперь «Изменить напоминание?» / «Перенести дело?» и т. п., кнопки «Только этот день — вт 20.10» / «Этот и все следующие» (`ScopePanel` получил `only`, `following`; вид записи при переносе — третьей частью ключа `zone~id~минуты~вид`). У тренировок и дежурств — без изменений.
- **Тесты:** `ZoneFormatTest.deleteWordsByKind`; `RestrictionFormTest.oneDayOfRepeatingTask` (+ `asksDeleteScope`); `RestrictionRepositoryTest.reminderDeletedWithItsOwnWords`, `deleteAndUndo`, `endBeforeAndUndo`; `TrainingFormUiTest.oneOffReminderDeletedAtOnce`, `repeatingReminderAsksAboutItself`, `repeatingReminderFormAsksAboutItself`, `ownRestrictionEditAndDelete` (повторяющийся запрет из календаря — теперь с вопросом). База не менялась.
**Изменено в ТЗ:** 5.3, 5.5. **Проверить на телефоне:** разовое напоминание → нажать → «Удалить» — сразу «Напоминание удалено» с «Отменить», без второго окна; повторяющееся → «Удалить» — «Удалить напоминание?», строка «вс 29.11 · 20:00 …», «Только этот день — …» → «Напоминания не будет …»; «Изменить» → поменять название → «Сохранить» — «Изменить напоминание?» с «Только этот день»; «Удалить напоминание» внизу формы — тот же вопрос, что в окне. То же с личным делом и своим запретом. **Следующий шаг — 5.42 (если Дмитрий решит) или 5.6 «Публикация в RuStore».**

**5.46 Настройки «Не ходят в группу»** (30.11.2026, просьба Дмитрия: пункт «Не ходят в группу» приходит и по проценту, и по дням; хочется выключать каждое правило отдельно и выбирать срок — 30 дней или 20). Было: оба правила зашиты в код — 30 дней и ниже 50 % из 10 занятий, «ходят редко» — только при включённой надёжности.
- **Правило** (`domain/group/GroupAbsence.kt`): `AbsenceSettings(absent, days, rare, rareBelow)`, `DAYS_CHOICES` 14 / 20 / 30 / 45 / 60, `RARE_CHOICES` 30 / 40 / 50 / 60 / 75; `ask(input, held, attendance, today, settings)` — сначала «не был N дней», потом «ходит редко», выключенное не спрашивает; «Оставить» — тишина на те же N дней. `ReliabilityRules.rareInGroup(r, below)`. Тексты: `GroupFormat.absentDays`, `absentTitle(list, settings)` (только редкие — «Ходят редко»), `kept(keeps, days)`; `TodoListFormat.absentWhy(settings)` вместо `ABSENT_WHY` — с подсказкой, где настройки; `ReminderFormat.GROUP_*`. «30 дней» в этих строках — теперь с неразрывным пробелом (`RuText.count`).
- **База версии 28** (`Migration27To28`): `coach_settings.groupAbsentEnabled` (1), `groupAbsentDays` (30), `groupRareEnabled` (= `reliabilityEnabled` — у кого надёжность выключена, «редко» и раньше не спрашивало), `groupRareBelow` (50). `SyncRules.SCHEMA_VERSION` 28 — сервер принимает 27 и 28; телефон с версией 26 обмениваться перестанет, пока не обновится. Сервер не менялся. Схема — `shared/data/schemas/…/28.json` (записана локальной сборкой).
- **Данные:** `GroupRepository.absenceSettings`, `absent(today)` — по настройкам, оба выключены — пусто; посещаемость для «редко» — `ClientReliability.groupAttendance()` (без выключателя надёжности; `observeGroups()` для карточки тренировки — по-прежнему с ним). `DiaryPrefs.groups`, `ReminderSettingsRepository.saveGroupAbsent`, `saveGroupAbsentDays`, `saveGroupRare`, `saveGroupRareBelow` (срок и порог — только из чипов).
- **Экран:** «Дневник и напоминания» — под «Клиентами без записи» `SwitchRow` «Не ходят в группу» (`GROUP_ABSENT_TAG`) с чипами «Нет на занятиях» (`groupAbsentDaysTag`) и «Редко ходят в группу» (`GROUP_RARE_TAG`) с чипами «Посещаемость ниже» (`groupRareBelowTag`); чипы — только у включённого. Окно пункта на «Главной» и карточка группы (заголовок, «Оставили. Спрошу ещё раз через 20 дней») читают те же настройки. Вечерняя сводка берёт пункты «Нужно сделать» — её строка «не ходят в группу: N детей» меняется вместе с ними.
- **Тесты:** `GroupAbsenceTest.daysFromSettings`, `rareFromSettings`, `titleFromSettings`, `lines`; `TodoListFormatTest.followupAndAbsent`; `ReminderSettingsTest.groupAbsenceSwitchesAndThresholds`; `MigrationTest.version27KeepsGroupQuestionsAsBefore` / `newDatabaseIsVersion28`; `GroupsUiTest.absentDaysAndSwitchFromSettings`, `rareChildOfferedAndPercentInTrainingCard` (порог, выключатель, не зависит от надёжности); `ReminderSettingsUiTest.groupAbsenceChipsAndSwitches`.
**Изменено в ТЗ:** 5.10, 5.16, 5.2, 3.2, 4.18. **Проверить на телефоне:** «Ещё → Настройки → Дневник и напоминания» — под «Клиентами без записи» два переключателя, выбраны 30 дней и 50 %; выключить «Редко ходят в группу» — из пункта «Не ходят в группу» на «Главной» уходят дети с подписью «ходит на N % занятий», проценты в карточке тренировки остались; выбрать 20 дней — пункт спрашивает о тех, кого нет 20 дней, в карточке группы заголовок «Не ходят 20 дней»; «Оставить» — «Спрошу ещё раз через 20 дней». **Следующий шаг — 5.42 (если Дмитрий решит) или 5.6 «Публикация в RuStore».**

**5.44а Дежурства к оплате в «Поделиться» и «Отчётах»** (29.11.2026, вопрос Дмитрия: с «Неполный час дежурства — как полный» текст «Поделиться» за месяц не округлял — каждый день на 15 мин меньше, за месяц не хватало нескольких часов против того, что оплачивает администратор). Так и было: `ReconcileFormat.shareText` брал `durationMin` и `doneMinutes` (часы по графику), а округление шага 5.44 попало только в «Зарплату», «Главную» и итог на экране «Сверок». Теперь строки текста — `DutyRow.paidMin`, итог — `donePaidMinutes`; если к оплате больше, чем по графику, — «Итого к оплате: 24 ч», иначе «Итого: 24 ч», как было. В «Отчётах» у почасовых строк было то же: «в зарплату» = проведённые по графику. Теперь `ReportItem.paidMin` (`PayRules.paidMinutes` с `roundUpHours` типа), `ReportRow.paidMinutes`, `salaryMinutes` = `paidMinutes`; «проведено» и «отменено» — по графику; в тексте «Поделиться» отчёта у дежурства добавляется «в зарплату 7 ч», только если больше проведённого. База и сервер не менялись. **Тесты:** `DutyCheckTest.roundUpHoursPaysEveryStartedHour` (текст с округлением и без), `ReportsTest.dutyRoundUpInSalary`, `ReportsTest.matchesSalaryBreakdown` (часы дежурств — `salaryMinutes`). **Изменено в ТЗ:** 5.14, 5.15. **Проверить на телефоне:** включено «Неполный час — как полный» → «Ещё → Сверки → Дежурства → Поделиться» — у дежурства 08:00–11:45 «4 ч», внизу «Итого к оплате: … ч» — столько же, сколько «к оплате» на экране; «Отчёты» — у дежурств справа часы к оплате. **Следующий шаг — 5.42 (если Дмитрий решит) или 5.6 «Публикация в RuStore».**

**5.41а Прошедшие соревнования — галочкой** (29.11.2026, просьба Дмитрия: видеть, какие соревнования уже прошли, — галочкой или ручной отметкой). Сделано автоматически по дате: она есть у каждого соревнования, а ручная отметка потребовала бы нового столбца и базы версии 27 (телефоны версии 25 перестали бы обмениваться с сервером). Прошедшие (`date < today`) — в «Прошли», в строке списка справа `PIcons.CheckCircle` цвета `done` (`competitionPastTag`, описание «Прошли»); в карточке под названием — `StatusLabel` «Прошли» тоном `doneTone()` (`COMPETITION_PAST_TAG`). В день соревнования строка списка — «сегодня · …» (`CompetitionFormat.listLine`, `TODAY`), соревнование ещё в «Впереди». База и сервер не менялись. **Тесты:** `CompetitionsUiTest.pastCompetitionIsMarkedWithCheck`, `CompetitionFormatTest.cardAndListLines` («сегодня»). **Изменено в ТЗ:** 5.21. **Проверить на телефоне:** соревнование с прошедшей датой — в «Прошли» с зелёной галочкой, в карточке метка «Прошли»; с сегодняшней — «сегодня» в строке. **Следующий шаг — 5.42 (если Дмитрий решит) или 5.6 «Публикация в RuStore».**

**5.45 Закрытые кабинеты в админке — отдельно** (29.11.2026, просьба Дмитрия: закрытым клиентам кабинет не открывается, а в админке они по-прежнему висят в «Заходят» / «Ни разу не открывали» и в итоге «Кабинеты: N из M»). Раньше у своих клиентов закрытый стоял в общем списке с пометкой «Кабинет закрыт — ссылка не открывается», а у коллег и на главной `/admin` признак вообще не считался (`closed` только при `withNames`).
- **Правила** (`domain/cabinet/CabinetVisits.kt`): `CabinetUsage.closed`; `usage` считает группы только по открытым, закрытые — числом; `lines` — только открытые; новое `closedLines` — закрытые, последние открывшие сверху, не открывавшие — в конце. Строки (`AdminFormat`): `usage` — «Кабинеты: 1 из 2 открывали за 30 дней, 1 — ни разу, 3 — закрыты» (1, 21 — «закрыт»), открытых нет — «Открытых кабинетов нет, 3 — закрыты»; `closedTitle` — «Закрытые · 3»; `CLOSED_NOTE`; `CABINET_CLOSED` убрано.
- **Сервер** (`Cabinets.visits`): «открыт» — колонка запроса ссылок: `EXISTS` по `coach_settings.cabinetsEnabled` и `client.cabinetEnabled` (живая запись), через `flagSql` — то же, что `JsonObject.flag` (`true` или число не 0). Считается у всех тренеров, записи целиком не читаются — имена коллег сервер по-прежнему не читает (5.17); имена и `mediaShown` — только при `withNames`. Приостановка тренера и срок «Кабинетов» в «закрыт» не входят — это видно в строке тренера. «· 5 кабинетов» в строке тренера (`Accounts.summaries`) не менялось — все действующие ссылки.
- **Админка** (`AdminHtml.cabinets`): после трёх списков — «Закрытые · N», пояснение и строки: имя, «Последний раз открывали», посещения, «Фото и видео» — только если переходили, «Ссылка выдана» — у не открывавших. Пометки у строки больше нет.
- **Тесты:** `CabinetVisitsTest.closedGoToTheirOwnList`, `AdminFormatTest.closedCabinetsInUsageLine`, `CabinetTest.closedCabinetsAreListedSeparately` (свой закрытый и закрытый у коллеги, `false` и `0`, открыли снова — вернулся в «Заходят»). Приложение не менялось — только `shared/domain` и сервер.
**Изменено в ТЗ:** 5.17; в плане — шаг 5.45. **Проверить:** после выкладки сервера открыть `/admin` — под «Дмитрий · вы» в строке «Кабинеты: …» в конце «N — закрыты»; нажать — внизу «Кабинеты клиентов» список «Закрытые · N», в «Заходят» и «Ни разу не открывали» закрытых нет. Открыть кабинет одного из них в приложении («Кабинет» в карточке → «Кабинет открыт») и дождаться обмена — клиент вернулся в общий список. **Следующий шаг — 5.42 (если Дмитрий решит) или 5.6 «Публикация в RuStore».**

**5.43–5.44 Прогноз плана и дежурства** (29.11.2026, просьбы Дмитрия: «зачем мне две одинаковые цифры» у выполненного плана; клуб платит за дежурство за каждый начатый час; часы и деньги от дежурств — на «Главной» для тех, кому нужно). Два шага в одной сессии, тесты и сборка — один раз в конце.
- **5.43 — строка плана** (`HomeFormat.pace`): сделано сейчас — у суммы «Денег» (`view.percent`, 5.22: проведённые и отменённые со списанием плюс доплаты; запланированные, в том числе сегодняшние, не входят — это и был вопрос Дмитрия). Строка под полосой — всегда прогноз к концу месяца (`monthEnd`): «Хорошо идёте: к концу месяца ≈ 105 %», «План выполнен · к концу месяца ≈ 126 %» (прогноз не больше сделанного — просто «План выполнен»), «Поднажать: до плана ещё 20 ПТ» / без K — «Поднажать: к концу месяца ≈ 84 %». Прогноз — полный `forecastPercent` (5.10в). Текст — до двух строк (`maxLines = 2`). Тот же текст у большого виджета (Android `pace_text`, iPhone `m.pace`); `paceShort` и «Бассейн плана» не менялись.
- **5.44 — дежурства.** База версии 27 (`Migration26To27`): `coach_settings.dutyRoundUp` и `dutyOnHome`, оба 0 — у прежних тренеров ничего не меняется. `SyncRules.SCHEMA_VERSION` 27 (сервер принимает 26 и 27; после обновления телефон один раз получает всё с начала — правило 5.38). Схема — `shared/data/schemas/…/27.json` (записана локальной сборкой).
  - **Расчёт** (`shared/domain`): `PayType.roundUpHours` (только у `DUTY`; ставит `TrainingTypeEntity.payType(ptTypeId, dutyRoundUp)` в `SalaryRepository` — флажок тренера приходит потоком `observeSettings`, пересчёт сразу); `PayRules.paidMinutes(minutes, roundUp)` — до целого часа вверх; оплата дежурства — `perHour(rate, paidMinutes)`. `MonthPay.dutyMinutes` теперь часы **к оплате** (без выключателя — как было), новое `MonthPay.dutyEarned`. Разбивка «Зарплаты» — часы к оплате (часы × ставка = сумма), «Год» и выгрузка — тоже. Сверка дежурств (`DutyRow.paidMin`, `DutyCheck.donePaidMinutes`) — часы по графику, а если к оплате больше — «Проведено 2 ч · к оплате 3 ч · 600 ₽» (`ReconcileFormat.doneTotal`); «Сверены» сравнивается по-прежнему с часами по графику. `OTHER` с оплатой за час не округляется. Выключатель действует на все месяцы, и на сверенные тоже (правило клуба, не версия с даты).
  - **Экраны:** «Профиль → Зарплата» под «Совместным ведением групп» — `SwitchRow` «Неполный час дежурства — как полный» (`DUTY_ROUND_UP_TAG`, подпись по положению `SalarySetupFormat.dutyRoundUpNote`) и «Дежурства на „Главной“» (`DUTY_ON_HOME_TAG`); видны при действующем типе «Дежурство» или если один из них включён (`dutyRows`). Данные — `SalarySetupRepository.dutyRoundUp`, `dutyOnHome`, `saveDutyRoundUp`, `saveDutyOnHome` (общий `saveSettings`). «Главная»: `HomeMoney.Month(view, duties)` — строка внизу карточки «Деньги» `HomeFormat.dutyLine` (`MONEY_DUTY_TAG`): «Дежурства: 14 ч · 7 000 ₽», без ставки — только часы, нет дежурств — «Дежурств пока не было».
- **Тесты:** `HomeMoneyFormatTest.pace` / `dutyLine`, `WidgetTest`, `DutyCheckTest.roundUpHoursPaysEveryStartedHour`, `SalaryRepositoryTest.dutyRoundUpFromSettings`, `MigrationTest.version26DutiesStayByMinutesAndOffHome` / `newDatabaseIsVersion27`, `HomeMoneyUiTest.earnedPlanAndTier` / `dutyLineBySwitch`, `SalarySetupUiTest.profileDutySwitches`.
**Изменено в ТЗ:** 5.2, 4.7, 3.2, 5.16, 5.14; в плане — шаги 5.43, 5.44. **Проверить на телефоне:** «Главная» — у суммы 121 %, внизу «План выполнен · к концу месяца ≈ 126 %»; «Ещё → Профиль → Зарплата» — «Неполный час дежурства — как полный» и «Дежурства на „Главной“» выключены; включить второй — в «Деньгах» строка «Дежурства: … ч · … ₽»; включить первый — дежурство 3 ч 30 мин стало 4 ч, сумма и «Заработано» выросли; «Зарплата → Сверки» — «Проведено … · к оплате … · …». **Следующий шаг — 5.42 (если Дмитрий решит) или 5.6 «Публикация в RuStore».**

**5.38–5.41 Соревнования** (27.11.2026, просьба Дмитрия: списки на соревнования — подбор детей по полу и годам рождения, что с кого собрать, заявка с временем, итоги и места). Четыре шага сделаны подряд в одной сессии по просьбе Дмитрия: тесты и сборка — один раз в конце.
- **Правила** (`domain/competition/Competitions.kt`, `CompetitionRules`): условие `EntryRule` (пол или любой, годы рождения с–по), `fit` (да / нет / неизвестно), `pick` — разделы по условиям (клиент — в первом подходящем), «Не указан год или пол» отдельно, без условий — все одним разделом, поиск — без условий, архивные — по флажку; сбор — `missing`, `owing`, `collected`, `keepHanded`; заявочное время — `entryTime`: введённое вручную или `ResultRules.best` — лучшее за всё время на этой дистанции **в бассейне соревнования и до его дня** (результат самих соревнований в заявку не попадает), `storedEntry` (совпало с лучшим — храним пусто, дальше обновляется само); итоги — `gain` (против лучшего до дня соревнования), `results`; списки — `upcoming`, `past`, `entryList`, `withoutStarts`; хранение — `encodeRules` (`M 2010 2015;F 2008 2013;* 2012 2014`), `encodeItems` («id\tназвание\tкопейки» строками), `encodeHanded`; форма — `problems`, `draft` (`RuleInput`, `ItemInput`, суммы — `RateRules.money`). Строки и тексты «Поделиться» (`entryText`, `debtText`, `resultsText`) — `CompetitionFormat`.
- **База версии 26** (`Migration25To26`): таблицы `competition`, `competition_entry`, `competition_start` (3.5). `SyncRules.SCHEMA_VERSION` 26, таблицы — в `ENTITIES`; сервер хранит строки JSON — миграции сервера нет, после выкладки принимает 25 и 26. Схема — `shared/data/schemas/…/26.json` (записана локальной сборкой).
- **Данные** (`data/competitions/CompetitionRepository`, доступ — `clients.competitions`): `rows` — соревнования с участниками (по фамилии) и стартами; результат старта читается из карточки клиента (правка там видна здесь; удалён там — у старта пусто). `create`; `update` — отметки убранных пунктов стираются, результаты стартов получают новые название, дату и бассейн; `delete`/`undoDelete`; `add` (убранный раньше оживает с прежними отметками); `setHanded`; `remove`/`undoRemove`; `saveStart` — результат пишется в `result` («соревнования», название и день соревнования), сообщение «Личный рекорд, − 1,07» / «Результат сохранён» / «Старт сохранён», стёртое время убирает результат; `deleteStart`/`undoDeleteStart` (результат в карточке остаётся). «Отменить» оживляет записи, удалённые тем же действием (`deletedAt` = момент удаления). `ClientRepository`: `erase` стирает участие и старты, `merge` переносит их (оба участвовали — отметки и старты складываются), `saveBirthAndSex` — для окна «Год и пол».
- **Синхронизация после обновления приложения** (`SyncRepository.pull`, ключ `sync.schema`): телефон прежней версии пропускал строки незнакомых таблиц, а номер `since` уходил дальше — после обновления они бы не пришли. Теперь версия схемы, с которой телефон получал, не совпадает с нынешней → получение с начала, один раз (`pullFromStart` запоминает версию). У всех при обновлении на 26 — одно полное получение, своё не теряется («новее побеждает»).
- **Экраны** (`ui/competitions`): `MoreItem.COMPETITIONS` — «Ещё → Работа», после «Групп», значок `PIcons.Trophy` (кубок). `CompetitionRoute`: `competitions`, `competition/new`, `competition/{id}`, `…/edit`, `…/pick`; форма и подбор — во весь экран (`App.kt`, `isForm`). `CompetitionsScreen.kt` — список «Впереди / Прошли», форма `CompetitionEditor` (строки условий и пунктов в `rememberSaveable` одной строкой текста; чипы «Взнос», «Справка», «Заявление», «Страховка», «Свой пункт»), «Удалить соревнование» с окном и «Отменить». `CompetitionCard.kt` — карточка: чипы «Взнос · не сдали 4» с отбором, «Собрано … из … ₽», главная кнопка «Подобрать участников», `ParticipantRow` (флажки «сдал» нажатием), `ParticipantPanel`, `StartPanel` (поле заявочного времени показывает лучшее, пока его не тронули; результат и место — с дня соревнования), `SharePanel` («Заявка», «Кто не сдал», «Итоги»). `CompetitionPick.kt` — подбор и `BirthSexPanel`. `TimeTransformation` формы результата стала `internal` — то же поле времени.
- **Тесты:** `CompetitionRulesTest` (11), `CompetitionFormatTest` (5), `CompetitionRepositoryTest` (6), `MigrationTest.version25GetsEmptyCompetitionTables`, `SyncRepositoryTest.afterAppUpdatePullStartsOverOnce`, `CompetitionsUiTest` (3).
- **Не сделано (шаг 5.42, по решению Дмитрия после проверки):** срок сдачи и пункт «Собрать к …» на «Главной», строка соревнования в карточке клиента. Кабинет родителя соревнований не показывает (результаты — как раньше, из карточки).
**Изменено в ТЗ:** новый 5.21; 3.5, 5.1, 5.11, 7.2, 10.3; в плане — шаги 5.38–5.42. **Проверить на телефоне:** «Ещё → Соревнования» → «Добавить соревнование»: название, дата, бассейн 50 м, «Условие» — мальчики 2010–2015 и девочки 2008–2013, «Взнос» с суммой и «Справка» → «Сохранить»; «Подобрать участников» — подходящие разделами, «Не указан год или пол» → указать дату и пол — клиент переходит в свой раздел; отметить 2–3 → «Добавить»; в карточке нажать «Взнос» у ребёнка — «не сдали» уменьшается; нажать ребёнка → «Добавить старт» — заявочное время подставилось из лучшего результата в 50-метровом; «Поделиться → Заявка». **Следующий шаг — 5.42 (если Дмитрий решит) или 5.6 «Публикация в RuStore».**

**5.37 Порог «Уточнить, придёт ли»** (27.11.2026, просьба Дмитрия: пункт приходит слишком на многих — ниже 75 %, а ему удобнее ниже 50 %; каждый тренер выбирает свой порог и может выключить пункт).
- **Правило** (`ReliabilityRules.ask(reliability, below)`): надёжность посчитана (не «новый») и строго ниже `below`; `CONFIRM_DEFAULT` = 75 (= `MIDDLE_FROM`, как было), чипы `CONFIRM_CHOICES` = 40, 50, 60, 75, 90. Цвета (`level`, 90 / 75) от порога не зависят.
- **База версии 25** (`Migration24To25`): `coach_settings.confirmEnabled` (по умолчанию 1) и `confirmBelow` (75) — у прежних тренеров всё как было. `SyncRules.SCHEMA_VERSION` 25 — сервер принимает 24 и 25. Схема — `shared/data/schemas/…/25.json` (записана локальной сборкой).
- **Данные:** `ClientReliability.confirmBelow` — порог или null (пункт выключен или выключена надёжность); `confirm(now)` идёт от него, поэтому пункт на «Главной», окно и вечерняя сводка (`App.kt` считает через тот же `confirm`) — по одному порогу. `ReminderSettingsRepository.saveConfirm`, `saveConfirmBelow` (только из чипов), `DiaryPrefs.confirm`, `confirmBelow`.
- **Экран:** «Дневник и напоминания» — под «Надёжностью клиентов» (если включена) `SwitchRow` «Уточнить, придёт ли» (`CONFIRM_SWITCH_TAG`) и, если включён, «Надёжность ниже» + `Chips` (`confirmBelowTag`). Пояснение в окне пункта — `TodoListFormat.confirmWhy(below)` (было `CONFIRM_WHY` с 75), с подсказкой, где порог.
- **Тесты:** `ReliabilityTest.askBelowChosenThreshold`, `TodoListFormatTest.confirm`, `ReminderSettingsTest.confirmSwitchAndThreshold`, `MigrationTest.version24AsksToConfirmBelow75AsBefore` / `newDatabaseIsVersion25`, `ReminderSettingsUiTest.confirmThresholdChipsUnderReliability`, `HomeUiTest.confirmThresholdAndSwitchFromSettings`.
**Изменено в ТЗ:** 4.18, 5.16, 5.2. **Проверить на телефоне:** «Ещё → Настройки → Дневник и напоминания» — под «Надёжностью клиентов» строка «Уточнить, придёт ли» и чипы «Надёжность ниже», выбран 75 %; нажать 50 % — в «Нужно сделать» на «Главной» остаются только клиенты ниже 50 %; выключить — пункта нет, проценты в карточках остались. **Следующий шаг — 5.6 «Публикация в RuStore».**

**5.36 Переходы на «Фото и видео» в админке** (27.11.2026, просьба Дмитрия: видеть, когда последний раз нажимали «Фото и видео» в кабинете). Сам альбом — в облаке тренера (Яндекс Диск и т. п.), сколько его смотрели, сервер не знает; видно только нажатия на ссылку в кабинете.
- **Кабинет:** кнопка «Фото и видео» ведёт не на альбом, а на `GET /c/{token}/media` (`CabinetLinks.media`): те же проверки, что у страницы (ссылка действует, код введён — cookie `kb` с `Path=/c/<токен>` туда доходит, согласие с фото, адрес http(s) — `Cabinets.mediaUrl` через `CabinetMediaRules.media`), затем `Cabinets.mediaOpened` и 303 на альбом (`asciiUrl` — не-ASCII в `%XX`, переводы строк в заголовок не попадут). Не прошло — 303 обратно в кабинет, неверная ссылка — 404 «Ссылка больше не действует». Адреса альбома в HTML кабинета больше нет. Предпросмотр (`/p/`) — `media = null`, кнопка ведёт прямо на альбом и не считается.
- **База:** `V9__cabinet_media.sql` — `cabinet_access.last_media_at`, `cabinet_visit.media` (переходы за день тем же правилом 30 минут по `last_media_at`; строка дня может быть с `visits = 0`, если перешли после полуночи — `CabinetVisits.days` такие дни не берёт). Схема сервера — 9.
- **Админка:** `CabinetVisits.lastMedia`, `media`, `mediaShown` (ссылка есть в кабинете: адрес у клиента и последнее неотозванное согласие с фото — только у своих клиентов), `CabinetUseLine.mediaRecent`; строка — `AdminFormat.media` («Фото и видео открывали: вчера, 21:14 · 3 раза за 30 дней» / «Фото и видео ещё не открывали» / ничего), время — `CabinetLinkFormat.moment` (вынесено из `lastOpened`). Под списком — `MEDIA_NOTE`. У коллег ничего нового.
- **Тесты:** `CabinetTest.photoLinkGoesThroughServerAndAdminSeesLastClick` (303 на альбом, полчаса — один переход, без фото и без кода — обратно, 404, предпросмотр прямо, строки админки), `photosOnlyWithPhotoConsent` (href — `/c/<токен>/media`), `CabinetVisitsTest.mediaClicksInWindow`, `AdminFormatTest.mediaLine`; `DatabaseTest`, `HealthTest` — схема 9.
- Политика обработки не менялась (решение Дмитрия 26.11.2026, шаг 5.35).
**Изменено в ТЗ:** 6.3, 5.17, 3.7. **Проверить:** открыть кабинет своего клиента со ссылкой на фото и согласием на фото, нажать «Фото и видео» — откроется альбом; в `/admin` → «Кабинеты клиентов» у клиента «Фото и видео открывали: сегодня, …». С 27.11.2026 перенос в `main` — без вопроса (`.claude/settings.json`).

**5.35 Посещения кабинетов в админке** (26.11.2026, просьба Дмитрия: видеть, кто из клиентов пользуется кабинетом, а кто нет). Раньше сервер помнил только последнее открытие ссылки (`cabinet_access.last_opened_at`), и видно его было только тренеру в окне «Кабинет».
- **Сервер:** миграция `V8__cabinet_visits.sql` — таблица `cabinet_visit` (тренер, клиент, день клуба, число посещений; без IP и браузера) и `cabinet_visit_since` (с какого момента считаем). `Cabinets.opened` под блокировкой строки ссылки: прошло ≥ 30 минут с прошлого открытия этой ссылки (`CabinetVisitRules.newVisit`) — +1 посещение за день. Предпросмотр (`/p/`) `opened` не зовёт — не в счёт. `Cabinets.visits(c, coachId?, withNames)` — действующие ссылки, последнее открытие по всем ссылкам клиента, посещения по дням; имена и «закрыт» читаются только при `withNames` (свои клиенты администратора).
- **Правила** (`domain/cabinet/CabinetVisits.kt`): группы `CabinetUse` — `ACTIVE` (открывали за 30 дней: сегодня и 29 до него), `IDLE`, `NEVER`; счёт за 30 дней, дни, всего; порядок — последние открывшие сверху, среди не открывавших — раньше выданные. Строки — `AdminFormat.usage`, `visits`, `useTitle`, `issued`, `visitsNote`; последний вход — `CabinetLinkFormat.lastOpened`, как в приложении.
- **Админка:** под тренером — строка-ссылка «Кабинеты: 1 из 2 открывали за 30 дней, 1 — ни разу» → `/admin/coaches/{id}#cab`; на странице тренера раздел «Кабинеты клиентов» (`AdminHtml.cabinets`): у себя — списки с именами, у коллеги — только итог и пояснение, что имён нет (5.17, оператор данных — тренер).
- **Тесты:** `CabinetVisitsTest` (5), `AdminFormatTest` (+3), `CabinetTest.visitsAreCountedByHalfHourAndDay`, `adminSeesOwnClientsByNameAndColleaguesOnlyAsNumbers`.
- **Политика обработки не меняется** (решение Дмитрия 26.11.2026): в `LegalText` (раздел 3) нет строки о том, что сервер запоминает, когда и сколько раз открывали кабинет, — так и оставить, редакцию не поднимать, без его просьбы тексты согласия и политики не трогать.
- **Как устроено, для следующих шагов:** посещения пишет только `Cabinets.opened` — его зовёт лишь `GET /c/{token}` после кода и согласия; новый адрес кабинета, который должен считаться посещением, зовёт `opened`, предпросмотр и служебные — нет. Окно «за 30 дней» и порог 30 минут — `CabinetVisitRules.RECENT_DAYS` и `NEW_VISIT_MINUTES`. Имена клиентов в админке — только у своих клиентов администратора (`withNames` = id тренера страницы совпадает с сессией); у коллег сервер их не читает — так и держать (5.17). День посещения — по часовому поясу клуба по умолчанию (`ClubTime.today`), не по поясу тренера. Номер схемы сервера проверяют `DatabaseTest` и `HealthTest` (`/health`: «схема N») — при новой миграции поднять (5.35 — 8, 5.36 — 9). В приложении ничего не менялось: в окне «Кабинет» по-прежнему только «Последний раз открывали».
**Изменено в ТЗ:** 5.17, 3.7, 6.4. **Проверить:** после выкладки сервера открыть кабинет любого своего клиента по ссылке (не через «Как видит родитель»), затем `/admin` → под «Дмитрий · вы» строка «Кабинеты: …» → нажать: клиент в «Заходят», «сегодня», «1 посещение». Выложено 26.11.2026 (сервер 0.1.574, схема 8).

**5.34 Будущий день «если все придут»** (22.11.2026, решение Дмитрия по вопросу коллеги: в воскресенье по расписанию ≈ 6 300 ₽, а под числом — 4 910). Причина была не в ошибке: будущий день получал долю «будет» месяца, а оно уже со скидкой на обычную долю отмен (у коллеги ≈ 22 %, шаг 3.9щ). Заодно в будущие дни уезжали деньги неотмеченных тренировок прошлых дней, а скидка на остаток сегодняшнего дня вычиталась из будущих.
- **Теперь** (`CalendarMoneyRules.month`): будущий день — сумма `shown.forecastTrainings` его запланированных тренировок — по расписанию, по ступени «если всё пройдёт по расписанию», без доли отмен; отменённые не в счёт; группы и мини-группы — средним пришедших (`expectedChildren`); тип, снятый в «Что считать в „будет“» (5.10в), — только отмеченными. Неотмеченные прошлых дней — ни в своём дне, ни в будущих. Сегодня — как было (заработано + остаток дня без доли отмен).
- **«Будет» месяца** (строка месяца, «Деньги по месяцам») — по-прежнему `shown.forecast`, со средними, как на «Главной» и в «Зарплате»; сумма дней с ним больше не совпадает (в днях нет доли отмен и пересчёта проведённых на новую ступень). С фильтром места — заработано и остаток сегодня места плюс его доля «будет» сверх них (`placeShare`, нарастающим итогом: места вместе — ровно «будет» месяца); в доле теперь участвуют и неотмеченные прошлых дней — их деньги в «будет» есть.
- Строки (`CalendarMoneyFormat`) не менялись: будущий день — «будет ≈ 6 320 ₽». База и сервер не менялись.
- **Тесты:** `CalendarMoneyTest.futureDaysIfEveryoneComes` (доля отмен 22 %, отменённая в будущем дне, неотмеченные прошлых дней, группа средним и снятая из «будет»), `pastTodayAndFutureDays` — будущие дни по ступени расписания.
**Изменено в ТЗ:** 5.3. **Проверить на телефоне:** «Календарь → День» и «Месяц» — у завтрашнего дня сумма равна сумме ставок его тренировок (без отменённых); строка месяца «будет ≈ …» — та же цифра, что на «Главной». **Следующий шаг — 5.6 «Публикация в RuStore».**

**5.33 Тема и «О приложении»** (21.11.2026, вопрос Дмитрия «есть ли выбор темы?» — не было; в ТЗ 5.16 раздел «О приложении» был, а в плане шага под него не было). Новый пункт `MoreItem.ABOUT` («Ещё → Помощь → О приложении», `ui/about/AboutScreen.kt`):
- **Тема** — `Segmented` «Как в телефоне / Светлая / Тёмная» (`AppTheme` в `domain/about`), сразу и без «Сохранить»; хранится в `DevicePrefs.APP_THEME` («app.theme»), в копию и на сервер не идёт. `App` читает выбор и зовёт `PersonalkaTheme(dark = theme.isDark(isSystemInDarkTheme()))`; новый параметр `App(onTheme)` — платформа красит системные панели: Android — `MainActivity.systemBars` (`enableEdgeToEdge` с `SystemBarStyle.auto { dark }`), iPhone — `setWindowTheme` (`overrideUserInterfaceStyle` окон, у «как в телефоне» — `Unspecified`). Окно ошибки при запуске (`CrashReport(dark)`) — тоже в выбранной теме. Виджеты и заставка запуска — по теме телефона.
- **Версия** — строка в карточке; строка «Версия …» внизу списка «Ещё» и `MoreFormat.version` убраны.
- **«Проверить обновление»** (только Android, `AboutTools` = `AndroidAbout`): GET `UpdateRules.RELEASE_URL` (GitHub API, релиз «Последняя сборка», репозиторий открытый), `UpdateRules.check(BuildConfig.VERSION_CODE, ответ)` ищет «Сборка N» в описании (его пишет `build.yml` — там комментарий не менять формат). Новее — «Есть новая версия 0.1.N» и главная кнопка «Скачать» (браузер, `UpdateRules.APK_URL`); иначе «У вас последняя версия» или «Не удалось проверить — нет связи с интернетом». На iPhone `about = null` — только тема и версия.
- **Журнал ошибок** — файл `crash-log.txt` (`PersonalkaApplication.crashLogFile`): после «Продолжить» в окне ошибки текст уходит в журнал (`keepCrash`, `CrashLogRules.add` — последние 5, не больше 60 000 знаков). Карточка видна, только когда журнал не пуст: «2 ошибки · последняя в версии 0.1.567», «Отправить разработчику» (`shareText`), «Очистить».
- **Тесты:** `AboutRulesTest` (тема, сравнение сборок, журнал, строки), `AboutUiTest` (тема сразу и после перезапуска, «Скачать», «последняя версия» и «нет связи», журнал — отправить и очистить). iOS-klib собирается.
**Изменено в ТЗ:** 5.16, 7.7, 10.5. **Проверить на телефоне:** «Ещё → О приложении»: «Тёмная» в светлом телефоне — всё приложение и значки строки состояния тёмные, закрыть и открыть — осталась тёмная; «Как в телефоне» — снова по телефону; «Проверить обновление» — «У вас последняя версия»; на iPhone — тема и версия.

**5.32 «Не придёт» — только этот клиент** (21.11.2026, Дмитрий: в «Проверить, придёт ли» «Не придёт» у участника мини-группы отменял всю мини-группу). `TrainingCardKey.cancel(id, clientId)`: панель отмены открывается сразу на этом клиенте (`cancelWho`); остальные участники мини-группы и сплита остаются. У персоналки один клиент — отмена его отменяет тренировку, как раньше. Группы в этом списке не показываются (так и было). **Изменено в ТЗ:** 5.6.

**5.31 Без точки на «Без дневника»** (21.11.2026, Дмитрий: точку обрезало вдавление, «нужна ли она?»): коралловая точка у значка строки «Нужно сделать» убрана — число есть в строке и в шапке.

**5.30а Блоки светлее сетки** (21.11.2026, Дмитрий: «блоки того же цвета, что фон, сливаются»): заливка блока тренировки — `blockFill`: днём белая, ночью `surface` на 9 % к белому; полоса места 6 dp. Дела и отмены — как в 5.30.

**5.30 Минимум цвета в сетке** (21.11.2026, решение Дмитрия: «визуально шумно», вариант 3 на холсте «Спокойный день»). `drawBlock`: заливка `colors.surface` + тень, полоса `PLACE_STRIPE` 5 dp переливом места сверху вниз, текст `colors.text`; отменённая — без заливки, пунктир `outline`, текст приглушённый. `drawZoneBlock`: дело — `surfaceAlt` без тени и рамки, полоса цвета дела, название тоном дела и время приглушённо; дорога — то же с прозрачностью 0,55 и одной строкой. Запрет — как в 5.28 (полоса слева, штриховка фона). **Изменено в ТЗ:** 5.3, 10.5.

**5.29 Отменённые на заднем плане** (20.11.2026, решение Дмитрия, вариант А). `dayBlocks`: раскладка `DayLayoutRules.layout` — только по живым тренировкам и делам; отменённые — `BlockPlace(column 0, span 1, columns 1)` в начале списка: во всю ширину, рисуются первыми, нажатие попадает в живую сверху (`lastOrNull`). **Изменено в ТЗ:** 5.3.

**5.28 Запреты сбоку, дела блоками** (20.11.2026, решение Дмитрия; 5.27 «налезает в узком масштабе, второе дело не видно» — заменено). `dayBlocks`: личные дела и дорога — в общей раскладке с тренировками (`zoneLayoutId`, `DayBlocks.zoneBlocks`, `ZoneBlockInfo`); «можно ставить» — справа в треть ширины (`FREE_SHARE`), всё рядом сжимается. Запреты — полосы `RESTRICTION_STRIP` 22 dp с шагом `ZONE_PEEK` 24 dp, своё место в стопке (до 3), блоки в их время правее (`peek`). Рисование: `drawPeek` (штриховка, рамка, подпись сверху вниз), `drawZoneBlock` (перелив цвета дела, пунктир, «● название», время / «можно ставить»; дорога — бледная со штриховкой). Фон личного и дороги во всю ширину и их подписи больше не рисуются. Нажатие/удержание: блок дела — его форма / перетаскивание; полоса — запрет; пустое место в часы дела — новая тренировка. `BlockInfo.under` (5.27) остался пустым. **Изменено в ТЗ:** 5.3.

**5.27 «Под ней» второй строкой** (20.11.2026, решение Дмитрия: вариант Б + значки; стопка полос 5.26 «не очень понятно» — убрана, осталась одна полоса 20 dp для нажатия и перетаскивания). `BlockInfo.under`: личные дела, запреты, дорога в время тренировки и напоминания, начавшиеся в нём. `measureBlock`: если у блока ≥ 2 строк, основная часть меряется на строку меньше (`measureMain`), последняя — значки и подписи (`UNDER_ICON` 14 dp); в блоке в одну строку — только значки справа перед значками блока. Значки: `PIcons.Block` (красный) — запрет, `EventAvailable` (фиолетовый) — дело, `Notifications` (янтарный) — напоминание, `PIcons.Car` — дорога. **Изменено в ТЗ:** 5.3.

**5.26 Стопка дел под тренировкой** (20.11.2026, решение Дмитрия: вариант А, «как стопка с выдвинутыми»). `dayBlocks`: личные дела, запреты и дорога, над которыми есть блок левой колонки, получают место в стопке (`ZoneInfo.stack`, жадно по началу, до `MAX_PEEK` = 3); блок отступает на (глубина + 1) × `ZONE_PEEK` (20 dp). `drawPeek`: полоса на своём месте — ярче фона зоны (личное — переливом, запрет и дорога — штриховкой), тень справа, подпись сверху вниз (`measurePeek`: у запрета — «ДБ · групповая», у дела — название). Нажатие и удержание на полосе — именно это дело (`peekColumnAt`); запрет тащится за свою полосу. **Изменено в ТЗ:** 5.3.

**5.25 Перетаскивание дел и запретов; архивные «на раз»** (20.11.2026, просьба Дмитрия).
- `DayGrid`: длительное нажатие на видимую часть личного дела, напоминания или запрета (своих, `MOVABLE_ZONES`) берёт его, как тренировку (запрет — только за левую полосу до блоков, 28 dp: по остальной ширине удержание ставит тренировку): блок цвета зоны под пальцем, подсказка времени; отпустили без сдвига — открывается форма. `onZoneMove` → `CalendarScreen.moveZone`: `RestrictionFormRules.movedTo` (длительность прежняя, не дальше полуночи). Разовое — новый день и время. Повторяющееся в тот же день — окно «Только этот день / Этот и следующие» (`saveScoped`); на другой день — только этот день. «Отменить» — в сообщении.
- «Ребёнок на раз» (`GuestChoice.archived`): в поиске — и архивные, ниже и бледно, «в архиве — выберите, чтобы вернуть»; выбор — `addSimilarGuest` (возвращает из архива). Без поиска — только действующие.
**Изменено в ТЗ:** 5.3, 5.4. **Проверить на телефоне:** потащить дело и повторяющееся дело; «на раз» — найти архивного.

**5.22–5.24 Просьбы Дмитрия 20.11.2026.**
- **5.22.** У суммы «Денег» — процент плана по факту (`view.percent`, `HomeFormat.planBadge`); прогноз — в строке «Хорошо идёте». Время дела и запрета: новое начало сдвигает конец на ту же длительность (`RestrictionFormRules.withStart`), конец не позже начала отодвигает начало назад (`withEnd`) — «конец раньше начала» выбрать нельзя. Над личным делом, запретом или дорогой блок тренировки левой колонки отступает ещё на 20 dp (`ZONE_PEEK`, в колонках уже 200 dp — нет): зону видно и её можно нажать. Перетаскивать дела и запреты пока нельзя — отдельный шаг.
- **5.23.** Ключ формы запрета и дела несёт день из календаря (`TrainingFormKey.restriction(id, date)`). У повторяющегося, если что-то поменяли, — окно «Только этот день / Этот и следующие» (`RestrictionFormRules.asksScope`, `scoped`; `RestrictionRepository.saveScoped`): прежний с пропуском дня или до накануне, новый — разовый или с этого дня; одно «Отменить». Из списка в настройках — как раньше, всё целиком.
- **5.24.** `TrainingFormData.archivedClients`: в поиске формы тренировки и «Добавить в группу» архивные — ниже действующих, бледно, «в архиве — выберите, чтобы вернуть»; выбор возвращает из архива («… снова в клиентах»). Архив сам собой (`AutoArchiveRules`, `ClientRepository.archiveStale`, раз в день при открытии): нет отметки «пришёл» и правки карточки 90 дней, нет тренировки впереди и своей серии, не в группе коллеги — как «В архив»; сообщение «В архив: 3 клиента — не были 3 месяца».
**Изменено в ТЗ:** 5.2, 5.3, 5.5, 5.9. **Проверить на телефоне:** процент у суммы; время дела; полоса дела под тренировкой; правка одного дня повторяющегося дела; поиск архивного в форме и в группе.

**5.21а Цифра по центру счётчика** (20.11.2026): цифра стояла выше середины — текст теперь центруется в кружке (`Box` + `LineHeightStyle` с обрезкой запаса строки).

**5.21 Счётчик дел поверх вдавления** (20.11.2026, просьба Дмитрия по скриншоту). `NavItem` (NavBars.kt): вдавлена только подложка с значком, счётчик — её сосед, на уровне «сверху» (`raised`, кайма цветом панели), чуть выше — вдавление его больше не обрезает.

**5.20 Отмены вдавлены** (19.11.2026, просьба Дмитрия по скриншоту ночной темы). Отменённый блок в сетке дня и недели — уровень «вдавлено»: дно `colors.inset`, тень сверху внутрь, пунктирная рамка `outline` вместо серой полосы; текст приглушённый и зачёркнутый, как раньше. Живые блоки — «сверху» с переливом места, так три уровня и разводят их. **Изменено в ТЗ:** 5.3. **Проверить на телефоне:** день с отменами в ночной и светлой теме.

**5.19 Иконка «Сияние» и блик ярче** (19.11.2026, решение Дмитрия — вариант Б на холсте «Сияние»). Иконка: фон — перелив «Сияние» со свечением в углу (`drawable/ic_launcher_background.xml` вместо цвета #F3EFE6), «П» белая объёмная — с тенью, точка коралловая с переливом; монохромный слой прежний; то же в `wearApp`; iPhone — `icon-1024.png` из нового `docs/mockups/icon/icon-master.svg`; для RuStore — `docs/mockups/icon/icon-512-rustore.png`. Блик карточки «Деньги»: пятно 0,18 (было 0,12), полоса 0,13 (было 0,09), ходят шире, напротив пятна — бирюзовое свечение; наклон чувствительнее (`tiltOf`: вбок ×2, вдоль ×2,5). Ярче не делали: белый текст карточки теряет контраст. **Проверить на телефоне:** иконка на рабочем столе и в списке приложений; покачать телефон на главной. **Следующий шаг — 5.6 «Публикация в RuStore».**

**5.18 Формы создания шагами** (19.11.2026, решение Дмитрия — вариант А на холсте «Сияние», ряд Ж: «всё накидано, приходится вчитываться»). `FormStep` (Surfaces.kt) — объёмная карточка: номер в кружке «Сиянием», название, справа сводка выбранного; `StepLabel` — подпись внутри шага; `PlaceChip` (Controls.kt) — место чипом его перелива, выбранное с галочкой и рамкой (`FormPlace.color2`). Тренировка: 1 «Что и где» (тип, место) · 2 «С кем» · 3 «Когда» (дата, время, длительность) · 4 «Повтор и план» (у «Изменить с даты» — «Дни недели», без плана). Дежурство: «Где» · «Когда» · «Повтор» (с «За кого»). Запрет: «Где» · «Когда» (время, повтор, период или дата) · «Причина». Личное: «Что» · «Когда» · «Повтор» · «Тренировки и уведомление» (у напоминания — «Уведомление»). Теги полей прежние, логика форм не менялась. **Изменено в ТЗ:** 5.5. **Проверить на телефоне:** «+» → все четыре вкладки и «Изменить» у тренировки, дежурства, запрета и личного. **Следующий шаг — 5.6 «Публикация в RuStore».**

**5.17 Виджеты в стиле «Сияние»** (19.11.2026, просьба Дмитрия). Android: `widget_colors.xml` (одинаковый для дня и ночи) — белый текст, `widget_surface_alt` чёрный 24 % (дорожки, плашка), мятный `done`, янтарный `charged`, коралл `accent`; `widget_bg` — градиент 315° #145A66 → #2E3F86 → #4B2F8C, скругление 24; `widget_chip` — вдавленная (тёмное дно + тень сверху); прогноз полосы — `widget_forecast` (белый 40 %); полоски мест — ночной тон (`Widgets.stripe`). iPhone: `Theme.swift` — `P` под «Сияние», `P.aurora` (LinearGradient) — фон четырёх обычных виджетов, полоски мест — ночной тон. Яркие виджеты (5.9б) и экран блокировки не менялись. **Проверить на телефоне:** виджеты на рабочем столе в светлой и тёмной теме (если не обновились — убрать и поставить заново). **Следующий шаг — 5.6 «Публикация в RuStore».**

**5.16 Переход у дежурства, «Сегодня всё», рабочий график** (19.11.2026, просьбы Дмитрия по скриншотам).

- **Дежурство:** `TrainingTypeEntity.dutyColor2` / `TypeDraft.dutyColor2`, база 24 (`Migration23To24`), `SCHEMA_VERSION` 24. В форме типа «Дежурство» при своём цвете — «Переход цвета» и «Свой переход: второй цвет»; без своего цвета заливка берёт переход места. `CalendarZone.duty(color2)`, `DayGrid` рисует заливку переливом; образцы в форме — тоже.
- **«Главная»:** `Block` — уровень «сверху» (и «Нужно сделать», дни рождения); строка следующей тренировки под «Сегодня всё» — `BlockRow(place)` объёмной плашкой переливом цветов её места.
- **Рабочий график:** дни — отдельной `ListCard` через 12 dp под выключателем, `ScheduleDayRow`: день в кружке («Сиянием» — рабочий, вдавленный — выходной), часы во вдавленной плашке, стрелка.
- **Ещё по пути:** выбранная строка вида в форме типа, раздел «Ещё» на Fold, клиент в списке на Fold и текущий месяц «Денег за год» — вдавленные (было — плоская серая); радиокнопки, переключатели и флажки — «Сиянием».
- **Тесты:** `MigrationTest.version23DutyTypesGetAutoGradient`, `newDatabaseIsVersion24`.
- **Изменено в ТЗ:** 3.3, 5.16.
- **Проверить на телефоне:** форма типа «Дежурство» (свой цвет → переход), дежурство в календаре; «Главная» вечером — «Сегодня всё» и плашка завтрашней; «Настройки → Календарь → Мой рабочий график». **Следующий шаг — 5.6 «Публикация в RuStore».**

**5.15 «Сияние» без остатков старого** (19.11.2026, после проверки Дмитрием на телефоне: «отголоски старого дизайна в менюшках»). Поиском по коду — рамки `outline`, плоские `surfaceAlt`, графит `primary`, толстые черты:

- `PickBox` (часы сетки, дата и время в форме) — вдавленный, рамка только при ошибке; `ChooserRow` (Surfaces.kt) — выпуклая строка выбора: «С / По» и «Группы: все» в «Отчётах»; стрелки периодов в «Отчётах», «Сверках», «Зарплате → Год», «Месяце» календаря и «Деньгах за год» — `RaisedIconButton`.
- «На руки» и «Заработано за год» — `auroraTone()` (`ToneCard` рисует её `AuroraBrush`); столбцы «Года», линия графика месяца, полосы `TwoPartBar` и легенды — «Сиянием»; толстые чёрные черты итогов — тонкие `divider`; итог у коллег — вдавленный; `SalaryCard` — уровень «сверху».
- Короткие имена мест в «Местах и типах» — переливом цветов места, выпуклые (без рамки); метки «Ребёнок / В архиве», «Напомнить с», СПТ — вдавленные; «Освободилось» и наставшее «Напомнить с» — «Сиянием»; «рамочный» статус в карточке тренировки — вдавленный.
- Все плоские плашки `background(colors.surfaceAlt, shape)` (пояснения, похожий клиент, родственники, дневник, результаты, кабинет, знакомство, пустой экран, невыбранные чипы, дорожка денег года) — `insetLevel`; выбранный день «Месяца» — вдавленный с дном цвета суммы (было — чёрная рамка).
- **Изменено в ТЗ:** 10.5 (строка шага 5.14 дополнена). База и сервер не менялись.
- **Проверить на телефоне:** «Ещё → Настройки → Календарь» (часы сетки), «Места и типы», «Отчёты → Свой период / Группы», «Зарплата → Выплаты / Коллеги / Год», «Календарь → Месяц». **Следующий шаг — 5.6 «Публикация в RuStore».**

**5.14а–5.14е «Сияние»: доработка** (19.11.2026, решения Дмитрия по холсту https://claude.ai/artifact/NksQJtMfrkzxQx266Wj7Sz, ряды Г–Д: состав группы — Б, клиенты — А, зарплата — А, карточка — А одним столбиком; «Ещё» и подменю — тоже). Ветка `step-5.14`, одна сборка.

- **Состав группы (5.14а):** `MemberList` — `PersonRow(card = true)` с аватаркой, справа `VisitDots` (точки во вдавленной плашке, тег `memberVisitsTag`, процент). Считает `GroupRules.attendance` (проведённые тренировки, где ребёнка ждали, по порядку; `LAST_VISITS` = 5), диктору — `GroupFormat.visits`.
- **Клиенты (5.14б):** строки — `PersonRow(card = true)` через 8 dp, без разделителей; `NextPlaque` — дата ближайшей на переливе цветов её места (`NextTraining.locationId`, `ClientRow.nextPlace`). `RaisedIconButton` (Surfaces.kt) — кнопки шапки, «Новый клиент» — «Сиянием». `Tile(selected)` — «Сияние»; невыбранные и цветные плитки — вдавленные своим тоном.
- **Зарплата (5.14в):** `EarnedCard` — «Сияние» с `AuroraBar` и плитками `SalaryFormat.todayTile/forecastTile/workTile/cancelsTile` (теги `SALARY_WORK_TAG`, `SALARY_SCHEDULED_TAG` — на плитках); стрелки и «Ставки» — `RaisedIconButton`; `TwoPartBar` — вдавленная дорожка; `SalaryCard` — скругление 20.
- **Карточка тренировки (5.14г):** шапка — `PlaceGradient` (`TrainingCard.placeColor2`), `raised`; дети группы — каждый своей строкой (пришёл — `raised`, остальные — `insetLevel`, имя приглушено); «Добавить на раз» — `SecondaryButton`; кнопки внизу — `PrimaryButton` и одинаковые `SecondaryButton`, в ряду из трёх без значков, первая шире (1,2).
- **Календарь (5.14д):** `drawInset` у личных дел и дороги, заливка дела — перелив `CalendarZone.color2`; часы `TimeColumn` — полужирные с чертой и тенью; кнопки шапки — `raised` 7, «Сегодня» — `RaisedIconButton`.
- **Личные дела и стиль везде (5.14е):** `CoachSettingsEntity.personalColor2`, база 23 (`Migration22To23`), `SCHEMA_VERSION` 23; «Настройки → Календарь» — палитра, «Переход цвета» и второй цвет. `SecondaryButton` и `OutlineButton` — одна выпуклая кнопка `RaisedButton` (подпись в одну строку); `ListCard`, `SettingsGroup`, группы «Ещё», `ToneCard` (по умолчанию), `PlaceBadge` и значки «Ещё» — уровень «сверху»; `Note` — вдавленная.
- **Тесты:** `GroupRulesTest.memberAttendanceGivesPercentAndLastFive`, `MigrationTest.version22PersonalColorGetsAutoGradient`, `newDatabaseIsVersion23`; `SalaryMonthUiTest` — прогноз, отмены и час — по плиткам.
- **Изменено в ТЗ:** 5.16, 10.5.
- **Проверить на телефоне:** группа (точки и проценты), «Клиенты», «Зарплата → Месяц», карточка группы (шапка, дети столбиком, кнопки), календарь (личное, часы, шапка), «Настройки → Календарь → Переход цвета», «Ещё» и подменю — в обеих темах. **Следующий шаг — 5.6 «Публикация в RuStore».**

**5.13а–5.13в «Сияние»: три уровня и переход цвета у мест** (19.11.2026, решения Дмитрия по холсту https://claude.ai/artifact/NksQJtMfrkzxQx266Wj7Sz, ряд В; одна ветка `step-5.13`, одна сборка в конце — просьба Дмитрия). Правила — `docs/mockups/redesign/README.md`, раздел «Шаги 5.13а–5.13в».

- **5.13а — тема и уровни.** Палитра обеих тем (`theme/Color.kt`): светлая — фон #EFEAE0, `surface` #F7F4EE, новые поля `inset` #E7E2D7 и `nav` #FBFAF7, подписи #62605A; ночная — фон #0B1019, `surface` #171D27, `inset` #0D1017, `nav` #161D2A, текст #F1EEE7, подписи #A3A8B4. Коралл #FF6A4D вместо оранжевого (`accent`; графика светлой темы #E9502F, текст #B23A20). Новый `theme/Levels.kt`: `AuroraBrush`/`AuroraColors`/`OnAurora`, `Modifier.raised(shape, colors)` (тень + светлая черта), `Modifier.insetLevel(shape, colors)` (дно, тень внутри, черта снизу), `Modifier.screenBackground(colors)` — фон экрана, ночью со свечением бирюзы и фиолета сверху; им заменён `background(colors.bg)` у оболочки и экранов во весь экран (форма, карточка, дневник, слоты, кабинет, первый запуск), у прокручиваемых тел «Сверок», «Зарплаты», «Отчётов» фон убран. «+» — `Box` на «Сиянии» (тег `FAB_TAG` прежний); `PrimaryButton` — «Сияние» с белым текстом, недоступная — `surfaceAlt`; выбранный чип, `Segmented` и `SegmentTabs` — «Сияние» (дорожка сегментов вдавленная); поля — вдавленные, рамка только в фокусе и при ошибке; нейтральная `Tile` — вдавленная; `ToneCard(raised)` — «Сейчас» на «Главной»; «Деньги» — `raised`. Нижняя панель плавает: отступ 10, скругление 22, высота 70, `NavBarHeight` = 80 (место под панелью), выбранный раздел — вдавленная плашка; боковая панель Fold — без своего фона.
- **5.13б — календарь.** `DayGrid`: сетка — ровный уровень во всю ширину (отступ 8 по краям ломал расчёт колонок в тестах и на Fold — убран), блок — перелив `PlaceGradient` оттенком типа, тень тремя слоями (`drawBlockShadow`), светлая черта сверху, скругление 8, полосы у неотменённых нет; запрет — вдавленный (`drawInset`) со штриховкой на дне; линия «сейчас» — коралл со свечением 6 dp, точка ярче. Сегодняшнее число в «Дне», «Неделе», «Месяце» и мини-календаре — «Сиянием»; выбранный день недели — вдавленный; кнопки шапки — `raised` на `nav`. Строки «Месяца» и «Списка» — переливом цветов места (`EntryRow(tintTo)`).
- **5.13в — переход цвета.** `LocationEntity.color2` (пусто — переход по прежнему цвету `ReferenceRules.gradientPartner`, равен `color` — один цвет), база версии 22 (`Migration21To22`), `SyncRules.SCHEMA_VERSION` = 22 (сервер хранит строки JSON как есть — его таблицы не меняются, но выкладка нужна: телефон 22 со старым сервером не обменяется). `PlaceDraft.color2`, `gradient`; `ReferenceRules.gradient/gradientPresets/presetOf`. `CalendarTraining.color2`, `CalendarPlace.color2`. UI: `PlaceGradient` (концы, текст — тон, что читается на обоих концах), форма места — «Переход цвета» (`GradientPresets`, теги `gradientTag`), «Свой переход: второй цвет» (`secondColorTag`), образцы переливом (`BlockSample(PlaceGradient)`); первый запуск сохраняет второй цвет; образцы конструктора типа — переливом.
- **Тесты:** `ThemeContrastTest` — новые пары (`inset`, `nav`), белый на «Сиянии», текст перелива для всех 16 × 16 пар и 4 оттенков в обеих темах (посчитано заранее: худший 5,52 : 1); `ReferenceRulesTest.gradientFollowsOldColorUntilChosen`; `MigrationTest.version21PlacesKeepColorAndGetAutoGradient`, `newDatabaseIsVersion22`; `SettingsUiTest.placeGradientPresetAndOwnSecondColor`.
- **Изменено в ТЗ:** 3.3, 5.3, 5.16, 10.5; правило оранжевого в `CLAUDE.md` заменено правилом «Сияния».
- **Не сделано (сознательно):** шапка карточки тренировки и квадратики мест — пока одним цветом места; полупрозрачный ровный уровень ночной темы (белый 4,5 %) заменён сплошным #171D27, поэтому под карточками свечение не просвечивает — только в промежутках.
- **Проверить на телефоне:** обе темы (светлая и ночная по теме телефона): свечение сверху ночью, плавающая панель, «+» и главные кнопки «Сиянием», поля вдавленные; «Календарь → День» — блоки переливом с тенью, запреты вдавленные, линия «сейчас» светится; «Ещё → Настройки → Места и типы → ББ» — «Переход цвета», выбрать «Сирень» и свой второй цвет, «Один цвет». **Следующий шаг — 5.6 «Публикация в RuStore».**

**5.12е** (19.11.2026, просьба Дмитрия): в «Календаре → День» под карточкой недели зазор 8 dp (`WeekRow`, `padding(bottom = space2)`) — неделя больше не прилипает к сетке часов. ТЗ не менялось. **Проверить на телефоне:** «День» — между неделей и 07:00 виден фон.

**5.12д** (19.11.2026, решение Дмитрия по холсту https://claude.ai/artifact/ETLQPAKozoBibtQxHPGq28): карточка «Деньги» — `AuroraCard` в `HomeScreen.kt` (градиент `AURORA`, текст белый, блик `drawBehind`: радиальное пятно 12 % и косая полоса 9 %, сглаживание `animateFloatAsState` со `StiffnessVeryLow`). Наклон — `TiltSource`/`LocalTilt`/`tiltOf` в `components/Tilt.kt`; Android — `AndroidTilt` (датчик гравитации или акселерометр, 60 мс, слушается от ON_START до ON_STOP, «Убрать анимацию» = `ANIMATOR_DURATION_SCALE` 0), iPhone — `IosTilt` (CoreMotion, 15 Гц, `UIAccessibilityIsReduceMotionEnabled`); в тестах источника нет — блик стоит. Ступень и пояснение — `Modifier.insetWell` (Surfaces.kt), `TierChip`, `InsetNote`; точка темпа — `AURORA_GOOD`/`AURORA_BEHIND`, полоса на карточке — белая (со ступени 2 мятная). Цвет карточки больше не зависит от темпа. **Изменено в ТЗ:** 5.2, 10.5. **Проверить на телефоне:** «Главная» — «Сияние», наклон телефона двигает блик, ступень и ⓘ вдавленные; в тёмной теме то же; «Настройки → Спец. возможности → Убрать анимацию» — блик стоит. **Следующий шаг — 5.6 «Публикация в RuStore».**

**5.12г** (19.11.2026, просьба Дмитрия после проверки 5.12): на «Главной» под ближайшей вместо строки «Ещё сегодня: N, последняя в …» — подпись «Дальше сегодня · N ›» (`LATER_TAG`, день в календаре) и список всех оставшихся тренировок дня (`LaterList` в `HomeScreen.kt`, строки `laterRowTag`): время на плашке оттенка 1 цвета места, имя 17 SemiBold, справа «ПТ · ББ»; строка открывает карточку тренировки. `HomeFormat.laterTitle`. Часы — без изменений. Тесты `HomeUiTest` (список, строка → карточка, подпись → календарь), `HomeRulesTest`. **Изменено в ТЗ:** 5.2. **Проверить на телефоне:** «Главная» днём — под «Сейчас» список следующих тренировок. **Следующий шаг — 5.6 «Публикация в RuStore».**

**5.12а–5.12в «Один стиль»** (19.11.2026, одна ветка `step-5.12`, одна сборка — решение Дмитрия): внутренние экраны «Ещё», вкладки «Зарплаты» и карточки клиента, настройки и «Список» календаря — в стиле 5.11. Что именно — `docs/mockups/redesign/README.md`, раздел «Что сделано».

- **Общее:** `PlaceBadge`, `PlaceDot`, `StatusLabel`, `ValueRow`, `SettingsGroup` в `components/Surfaces.kt`; `Tile(compact)`; `MoneyRow(place)`; `EntryRow(tint)`. Данные: `CalendarPlace.color`, `ReportNames.placeColor`. База и сервер не менялись.
- **Тесты:** теги прежние; «На руки» (`SALARY_ON_HAND_TAG`) — теперь крупная сумма в зелёной карточке сверху «Выплат», строка внизу — без тега.
- **Изменено в ТЗ:** 10.5.
- **Проверить на телефоне:** «Группы» и карточка группы (плитки, метки статусов); «Сверки» (зелёная карточка у сверенного месяца); «Свободные слоты» (сегменты периода, время цветом помещения); «Отчёты» (сегменты, точки мест, итог карточкой); «Зарплата → Выплаты / Коллеги / Год»; «Инфо» клиента; «Напоминания» и тип тренировки — переключатели карточками; «Календарь → Список» и «Месяц» — строки карточками цвета места, в обеих темах. Что не понравится — правками одной следующей сборкой. **Следующий шаг — 5.6 «Публикация в RuStore».**

**5.11д** (19.11.2026, после проверки на телефоне): плитки «Денег» были разной высоты — `TileRow` теперь `IntrinsicSize.Min`, `Tile` — `fillMaxHeight`; у `Tile` третья строка `note` (labelMedium, цвет текста карточки). Вернулись сегодняшние ПТ и отмены: «сегодня 0 / 4» (`HomeFormat.ptTodayNote`), «сегодня 1» (`cancelTodayNote`), подписи «ПТ за месяц», «отмена за месяц», «заработано сегодня» + «будет ≈ …». Тест `HomeMoneyUiTest` дополнен. **Изменено в ТЗ:** 5.2.

Шаги **5.11а–5.11г «Новое оформление»** — 19.11.2026, просьба Дмитрия: «всё работает, но визуально сливается — перегружено текстом, нет акцентов». Варианты — холст «Персоналка — варианты оформления» (https://claude.ai/artifact/7Bz4tnNCzHr3AQCh7TKBBn), выбран гибрид А+Б; решения — `docs/mockups/redesign/README.md`. Одна ветка `step-5.11`, одна сборка в конце (решение Дмитрия).

- **Тема (5.11а):** заголовок экрана 24 SemiBold, подзаголовок 17 SemiBold, `titleLarge` 20 SemiBold tnum (цифра плитки), `displaySmall` 28 SemiBold, новый `displayMedium` 40 (сумма месяца); `labelSmall` 11 — как было у Material. Скругления: блок календаря 8, `medium` 14 (карточки, кнопки, поля). Тёмный `surface` #212428 (было #1E2124) — карточки отделяются от фона, `textMuted` на нём 5,2 : 1.
- **Общие элементы (5.11а):** `components/Surfaces.kt` — `Tone` (`neutralTone`, `doneTone`, `chargedTone`, `PlaceColor.cardTone`), `ToneCard`, `SurfaceCard`, `Tile`/`TileRow` (с `onClick` — кнопка, с `selected` — фильтр с рамкой), `SegmentTabs` (заменил три одинаковые подчёркнутые вкладки: карточка клиента, «Зарплата», «Отчёты»), `BlockTitle`.
- **«Главная» (5.11б):** «Деньги» — `ToneCard` (зелёная при темпе не «Поднажать»), сумма 40 sp, «127 %», «будет ≈ …» с ⓘ, полоса (`ChargedBar(onTone)`), оценка; под ней три плитки (`MONEY_PT_TAG`, `MONEY_CANCEL_TAG`, `MONEY_TODAY_TAG`); колонки `MoneyColumn` удалены. «Ближайшая» сегодня — `ToneCard` цвета места, «Ещё сегодня» — отдельной карточкой. Строки — `HomeFormat.ptTileSuffix/PT_TILE/cancelTile/todayTile/forecastBadge`.
- **Календарь и карточка (5.11в):** строка недели «Дня» — карточкой на `surface` (высота прежняя); шапка карточки тренировки (имя, время 17 SemiBold, тип, статус) — на фоне цвета места: `TrainingCard.placeColor` из `Location.color`.
- **Клиенты, зарплата, «Ещё» (5.11г):** фильтры клиентов — плитки «118 · активные», «0 · без записи» (янтарная при > 0), «N · в архиве» (теги прежние `filterChipTag`), чипов больше нет; аватарки прежние. Счётчики карточки клиента — 4 плитки. «Заработано» в «Зарплате» — `ToneCard`, сумма 40 sp, `TwoPartBar(onTone)`. «Ещё» — группы карточками, значок в цветном квадратике (`MoreItem.place`), пояснение пункта — только для диктора (`contentDescription`).

Тесты экранов поправлены: `HomeMoneyUiTest` (плитки), `ClientsUiTest`, `WaitUiTest`, `FollowupUiTest` (плитки-фильтры), `MoreMenuUiTest`, `CoCoachingUiTest` (пояснения — в описании). База и сервер не менялись. **Изменено в ТЗ:** 5.2, 10.5. **Проверить на телефоне:** «Главная» в светлой и тёмной теме — зелёная карточка и три плитки, «Сейчас» цветом ББ; «Клиенты» — плитки вместо чипов; карточка клиента — плитки и вкладки-сегменты; карточка тренировки — цветная шапка; «Зарплата» — зелёное «Заработано»; «Ещё» — карточки. Что не понравится — правками одной следующей сборкой. **Следующий шаг — 5.12а.**

### Предыдущий: 5.10з

Шаг **5.10з «Раскраска сумм дней»** — 18.11.2026, просьба Дмитрия после проверки на Fold (снимок ноября): суммы одного цвета с числами, читать каждую тяжело; под месяцем почти не видно тренировок. Выбран вариант Б (порог 5 000 ₽ на его цифрах красил почти весь месяц зелёным).

- **Расчёт:** `DayTone` (`WEAK`/`NORMAL`/`STRONG`) у `DayMoney` вместо `level`; `CalendarMoneyRules.tone(amount, average)` — средний по дням месяца с деньгами (с фильтром места — по его дням), пороги `WEAK_BELOW` = 80, `STRONG_ABOVE` = 120.
- **Экран:** `dayFill` (сильный — `done` на 10 % поверх сетки), `moneyText` (сильный — `done`, обычный — `text`, слабый — `textMuted`), `DayMoney.weight()` (заработано — SemiBold, «будет» — Normal). Контраст посчитан: зелёный на своём фоне 4,8 : 1 / 5,4 : 1, приглушённый без фона 5,5 : 1 / 5,4 : 1. Число дня при деньгах — `textMuted`; точек типов нет, строка `MONTH_ROW_MONEY` = 52 dp.

Тесты: `CalendarMoneyTest.tones`, `pastTodayAndFutureDays` (сильный 22-е). **Изменено в ТЗ:** 5.3. **Проверить на телефоне:** «Месяц» ноября — зелёные дни с фоном (4, 8, 11, 15, 22, 25, 29), серые (1, 3, 5, 10, 12, 19, 20, 24, 26), под сеткой видно больше тренировок. **Следующий шаг — 5.6 «Публикация в RuStore».**

### Предыдущий: 5.10д–5.10ж

Шаги **5.10д «Рабочий график», 5.10е «Личные дела», 5.10ж «Напоминания»** — 18.11.2026, одна сессия и одна ветка `step-5.10д` по просьбе Дмитрия («запускай все шаги сразу»). Макет — холст «Персоналка — личные дела и рабочий график» (https://claude.ai/artifact/DpD8aDTfojUzd1dnu3VkXD). Решения Дмитрия: дорога — одно значение до и после; вне графика и под делом — спрашивать, в том числе когда под него попадает один повтор серии; цвет — один на все личные дела.

- **Модель:** всё, что занимает время, — запреты «Все места» для правил 4.5. `BlockKind` (`RESTRICTION`, `PERSONAL`, `REMINDER`, `SCHEDULE`) и поля личного у `Restriction`; `PersonalRules.forTrainings` (дело с дорогой → запрет, напоминания и «можно ставить» — ничего, личное выключено — ничего) и `WorkSchedule.restrictions` (вне графика, вид `SCHEDULE`, в базе их нет). В данных — одна точка: `restrictionsOf(blocks, settings)` / `db.restrictions()` в `data/restrictions/RestrictionFlags.kt`; ей пользуются форма, перенос, серии, карточка, лист ожидания, флаг «поверх запрета» и слоты. Списки запретов и склейка «Все места» берут только `RESTRICTION`.
- **База версии 21** (`Migration20To21`, `SyncRules.SCHEMA_VERSION` = 21): `coach_settings.workSchedule`/`personalEnabled`/`personalColor`, `schedule_block.kind`/`travelMinutes`/`blocksTrainings`/`monthly`/`notifyMinutes`. Личное пишется в `schedule_block` через `RestrictionRepository` (место «*», `reason` — название). Сервер хранит строки JSON — миграция сервера не нужна; телефон 21 и сервер 20 не обмениваются, пока сервер не обновится (выкладка сама после `main`).
- **Слоты:** `FreeSlots.day` закрывает личное и вне графика всегда; запреты мест — по «Учитывать запреты».
- **Календарь:** `ZoneKind` + `TRAVEL`, `PERSONAL`, `REMINDER`; зоны — `CalendarZone.personal` (дорога — id «id|before/after», `blockId`), фон вне графика — `CalendarRepository.offHours` → `DayGrid(offHours)`; рисование — `drawZones`/`drawZoneLabel`/`drawOffHours`. В «Месяце» и «Списке» — строки, как дежурства. Нажатие на дорогу открывает дело; «Изменить» — форма запрета по `blockId`.
- **Форма:** `FormMode.PERSONAL` (только при `TrainingFormData.personal`), `PersonalFields` в `ui/training/ZoneForms.kt`; правила черновика — `RestrictionFormRules.newPersonal/switchKind/reminderEnd/repeatOf/withRepeat`, `ReminderRepeat`.
- **Настройки:** `CalendarSettingsRepository.saveSchedule/savePersonal/savePersonalColor` (график и выключатель пересчитывают флаг), экран — разделы «Мой рабочий график» (окно дня) и «Личное» с палитрой (`ColorPalette`).
- **Уведомления:** `PersonalRules.alerts` → `Reminder.Personal` в `ReminderRules.due/next`; `Reminders` берёт их из `CalendarRepository.personalAlerts/observePersonalAlerts` (7 дней вперёд, iPhone — 31). Android: канал `personal` (высокая важность), кнопки «Готово» и «Через 10 мин» (`ReminderReceiver`: `ACTION_DONE/SNOOZE/SHOW`), будильник точный при `canScheduleExactAlarms`, разрешение `SCHEDULE_EXACT_ALARM` в манифесте. Строки — `PersonalFormat`.

Тесты: `PersonalTest` (график, окно и серия, дело с дорогой, напоминания не занимают, слоты, уведомления, месяц, форма), `MigrationTest.version20RestrictionsStayRestrictions`, `TrainingFormUiTest.personalTaskWithTravelAsksAndReminderTakesNoTime`. **Изменено в ТЗ:** 3.2, 4.5, 4.13, 5.3, 5.5, 5.16, 5.19. **Проверить на телефоне:** «Настройки → Календарь» — «Рабочий график» вкл., поменять часы дня; в календаре после конца дня фон темнее; тренировка на 21:30 — «Поставить всё равно?»; «Свободные слоты» — после 21:00 пусто. «Личные дела и напоминания» вкл. → «+» → «Личное» → дело с дорогой 1 ч — заливка и штриховка дороги; тренировка в дорогу — вопрос; напоминание на ближайшие минуты с «за 5 мин» — уведомление с «Готово» и «Через 10 мин». Если уведомление опаздывает — «Настройки телефона → Приложения → Персоналка → Будильники и напоминания» → разрешить. **Следующий шаг — 5.6 «Публикация в RuStore».**

### Предыдущий: 5.10г

Шаг **5.10г «Деньги в календаре»** — 18.11.2026, просьба Дмитрия: видеть в календаре, в какой день сколько заработано или будет по плану, и по месяцам. Макет согласован на холсте «Персоналка — деньги в календаре» (https://claude.ai/artifact/8NoCQCtFoP6AcVvwwFsXz8), вариант «цифры + фон по сумме».

- **Расчёт:** `CalendarMoneyRules.month(view, input, today, placeIds)` в `shared/domain/money/CalendarMoney.kt` → `CalendarMoney` (дни `DayMoney(amount, forecast, level)`, заработано, «будет», план, сегодня). Прошедшие дни — `SalaryMonth.days` (раскладка графика «По дням»), сегодня — заработано + остаток дня (как `todayAhead`), будущие — «будет» месяца (`shown`) сверх заработанного и остатка сегодня, нарастающим итогом по будущим запланированным тренировкам пропорционально `shown.forecastTrainings`. Без фильтра сумма дней = `shown.forecast`. Фильтр места — только тренировки мест, доплаты без места не входят, плана нет. Ступень фона — `level` (до 35/60/85 % от максимума месяца). Строки — `CalendarMoneyFormat`.
- **Экраны:** `ui/calendar/CalendarMoney.kt` — строка месяца `MonthMoneyLine`, окно `MonthsPanel` («Деньги по месяцам», `Panel` по центру), цвета `heat` (графит 5/9/13/17 %) и `moneyText` (бледный — текст на 68 %: не ниже 4,9 : 1 на любом фоне, посчитано для обеих тем), загрузка `rememberMonthsMoney` / `rememberYearMoney` через `SalaryRepository.monthsData`. `MonthView` / `MonthCell` — сумма вместо числа тренировок, фон по сумме, выбранный — рамкой; `DayTitle` — вторая строка денег; `WeekRow` «Дня» — сумма под числом (строка на 14 dp выше). Флажок «Деньги по дням» — `CalendarHeader` (`DevicePrefs.CALENDAR_SHOW_MONEY`, по умолчанию да); `CalendarScreen(salary = …)` получает репозиторий только при настроенной зарплате (`SectionScreens`).
- **Чего нет:** денег в «Нескольких днях» и «Списке» (10.7); сумм у дней соседнего месяца в крайних строках «Месяца»; окно — по центру, а не нижней панелью макета (как все окна календаря, переживает сложение).

База и сервер не менялись. Тесты: `CalendarMoneyTest` (дни, фильтр места, прошедший и будущий месяц, ступени фона, строки), `CalendarMoneyUiTest` (месяц, строка месяца и окно, флажок, строка недели, без зарплаты). **Изменено в ТЗ:** 5.3. **Проверить на телефоне:** «Календарь → Месяц» — суммы в днях (прошедшие жирные, будущие бледные), фон темнее у денежных дней, строка месяца совпадает с «Деньгами» на «Главной»; нажатие на строку — «Деньги по месяцам», нажатие на месяц — календарь на нём; фильтр «ДБ» — суммы только ДБ; «День» — суммы под числами недели; меню вида → «Деньги по дням» выключает всё. **Следующий шаг — 5.6 «Публикация в RuStore».**

### Предыдущий: 5.10в

Шаг **5.10в «Что считать в „будет“»** — 14.11.2026, просьба Дмитрия: коллеги видят с утра большое «будет», после отметки пришедших денег меньше — демотивирует; Дмитрию нынешний прогноз подходит. Решение: настройка у каждого тренера своя, по умолчанию — как было.

- **Где:** «Ещё → Профиль → Зарплата → Что считать в «будет»» (`ForecastTypesScreen` в `ui/settings/ProfileSalary.kt`, маршрут `SettingsRoute.FORECAST`): пояснение сверху (просьба Дмитрия: чтобы не решили, что выключенное пропадёт из «Заработано»), выключатель у каждого действующего типа без оплаты напрямую, пишется сразу (`SettingsRepository.setInForecast`; `updateType` отметку не сбрасывает). Строки — `SalarySetupFormat.FORECAST*`.
- **Хранение:** `training_type.inForecast` (по умолчанию 1), **база версии 20** (`Migration19To20`), `SyncRules.SCHEMA_VERSION` = 20 — сервер принимает 19 и 20, миграция сервера не нужна; телефон с 20 и сервер со старой версией не обмениваются, пока сервер не обновится (выкладка идёт сама после зелёной `main`). `PayType.inForecast`.
- **Расчёт:** `PayRules.month(…, shownOnly)`: выключенные типы со статусом PLANNED идут в прогноз как в факт — только отмеченные, без среднего, без скидки на отмены, в счётчике ступени — тоже по факту. `MonthInput.shownPay()` / `hidesForecast`. `SalaryMonth.shown` — показанный прогноз (`=== pay`, если выключенных нет), `shownPercent`; `todayAhead`, `todayPtAhead`, график — по нему. `pay` — полный: план, «не хватает», ступени, `forecastPercent`.
- **Показано по `shown`:** «будет» сегодня и за месяц и «ПТ · будет» на «Главной» и в виджетах, ⓘ (+ `HomeFormat.FORECAST_HIDDEN_NOTE`), прогноз, % и полоса в «Месяце», «по расписанию», график, «Год» и выгрузка. **По полному:** «Хорошо идёте / Поднажать», полоса плана «Главной» и виджетов, бассейн ярких, «не хватает … K ПТ», ступень, «Выплаты по расписанию». Одна настройка на день и месяц (решение Дмитрия).

Тесты: `SalaryMonthTest.forecastWithoutUncheckedTypes`, `MigrationTest.version19TypesStayInForecast`, `SalarySetupUiTest.profileForecastTypes`. **Изменено в ТЗ:** 4.12, 5.16, 3.2. **Проверить на телефоне:** «Профиль → Зарплата → Что считать в «будет»» — пояснение и все типы включены; выключить «Группа» — на «Главной» «будет» меньше на неотмеченных детей групп, «Заработано» и «Хорошо идёте / Поднажать» прежние; отметить детей в группе — их деньги сразу и в «Заработано», и в «будет». **Следующий шаг — 5.6 «Публикация в RuStore».**

### Предыдущий: 5.10б

Шаг **5.10б «Тип и место по клиенту»** — 14.11.2026, просьба Дмитрия: форма ставила тип и место последней созданной тренировки вообще — после ПТ в ДБ следующему взрослому легко поставить ДБ вместо ББ.

- **Правило** — `TrainingFormRules.fromClientLast` (domain): тип и место последней тренировки клиента; тип, выбранный тренером (`keepType`), и место, выбранное им (`keepPlace`), не трогает; место — только если тип совпал; архивные тип и место не ставит; длительность — как `withType`.
- **Данные** — `TrainingDao.lastOfClient` / `TrainingRepository.lastOfClient` → `ClientLast`: последняя по `createdAt` тренировка клиента с `groupId IS NULL` (отменённые тоже).
- **Форма** (`TrainingForm.kt`): `keepType` — чип типа, «Вставить скопированную», тип из ключа формы; `select` у первого клиента новой тренировки подтягивает `lastOfClient`; форма из карточки клиента — сразу при открытии.

Тесты: `TrainingFormTest.clientLastTypeAndPlace`, `TrainingRepositoryTest.lastOfClientIsLatestCreatedWithoutGroup`, `TrainingFormUiTest.clientBringsHisLastTypeAndPlace`. База не менялась. **Изменено в ТЗ:** 5.5. **Проверить на телефоне:** создать тренировку детскому клиенту в ДБ, потом новую — выбрать взрослого, у которого последней была ПТ в ББ: в форме сразу ПТ и ББ. **Следующий шаг — 5.6 «Публикация в RuStore».**

### Предыдущий: 5.10а

Шаг **5.10а «Полные имена в составе тренировки»** — 14.11.2026, замечание Дмитрия: в группе два брата (одна фамилия, имена на «М»), в карточке оба «Фамилия М.» — не понять, кого отмечать.

- **Карточка тренировки** (`TrainingCards`): имя клиента в списке, сообщения («Отменено», «Добавили на раз», «Убрали», «Вернули»), подписи кнопок и день рождения — `ClientName.short` («Фамилия Имя»), не `CalendarFormat.client`.
- **Дневник** (`DiaryRepository`): «Поведение · Фамилия Имя».
- **Форма тренировки** (`FormClient.label`): чипы клиентов — «Фамилия Имя».
- Блоки календаря, «Главная», часы, «.ics» — без изменений («Фамилия И.»).

Тесты обновлены под полные имена. **Изменено в ТЗ:** 5.6. **Проверить на телефоне:** открыть группу с братьями — в составе «Фамилия Имя» у каждого. **Следующий шаг — 5.6 «Публикация в RuStore».**

### Предыдущий: 5.10

Шаг **5.10 «Виджеты на iPhone»** (вместе с яркими) — 08.11.2026, просьба Дмитрия: всё, что сделано для Android в 5.9–5.9в, — на iPhone. Репозиторий снова открытый: сборка iPhone идёт сама при push (ветка — только архив, `main` — TestFlight).

- **Общий код:** `WidgetSource` (shared/ui) — данные виджетов для Android и iPhone (Android `WidgetBridge` теперь берёт его); `WidgetRules.timeline` (domain) — минуты смены кадров iPhone; `IosWidgets` (iosMain) — кадры на 3 дня JSON-ом в общую папку `group.com.akenory.personalka` (ключ `widget.timeline`), `WidgetCenter.reloadAllTimelines()` через `setWidgetReloader` из Swift; `openUrl` понимает `personalka://card/<id>` и `personalka://home`.
- **Расширение** `iosApp/PersonalkaWidgets` (`com.akenory.personalka.widgets`): `Model.swift` (кадры, провайдер, образец для списка), `Theme.swift` (роли дизайн-системы, фон iOS 17/16), `StandardWidgets.swift` (4 обычных + экран блокировки), `BrightWidgets.swift` (6 ярких), Тюля — SVG из векторов Android в `Assets.xcassets`. Цель в `project.pbxproj` добавлена вручную: сборка, ресурсы, «Номер сборки», встраивание в приложение, общая папка в обоих `entitlements`.
- **Не как на Android:** счётчика дел нет; деньги в кадрах — на момент записи (обновляются при открытии приложения); отсчёт «до конца» — живой.

Тесты: `WidgetTest.iphoneTimelineFramesAtEdgesTicksAndMidnights`. **Изменено в ТЗ:** 5.2 («iPhone»). **Проверить на телефоне:** в TestFlight новая сборка, в списке виджетов «Персоналка» — десять; на экране блокировки — «Сейчас и следующая» и «Месяц»; отметить тренировку в приложении — виджет меняется. **Следующий шаг — 5.6 «Публикация в RuStore».**

### Предыдущий: 5.9в

Шаг **5.9в «Виджеты крупнее и образцы в списке»** — 08.11.2026, замечание Дмитрия после 5.9б на Fold: содержимое мелкое, не заполняет виджет; в списке виджетов — пустые цветные плашки.

- **Масштаб** (`WidgetScale` в `Widgets.kt`): по `OPTION_APPWIDGET_MIN_WIDTH` / `MAX_HEIGHT` — во сколько раз клетка больше слоя (4 × 2 ≈ 320 × 146 dp, 2 × 2 ≈ 146 × 146 dp), от 1 до 2. Текст — `setTextViewTextSize`, картинки ярких — `setViewLayoutWidth/Height` (Android 12+) и рисуются в том же масштабе (`BrightWidgets.factor`). Размеры по умолчанию — в `Kind` ярких и `Widgets.texts` обычных. Большой не масштабируется — заполняется строками (5.9а).
- **Образцы для списка:** в слоях `android:text` с придуманными цифрами и именами, в картинках ярких — векторы `preview_pool`, `preview_lane`, `preview_ring`, `preview_drops`, `preview_bars`; на экране код заменяет всё сразу. У «Сегодня» и «За месяц» в `widget_money` появились id.

База и сервер не менялись. **Изменено в ТЗ:** 5.2. **Проверить на телефоне:** в списке виджетов у каждого — образец с цифрами и картинкой; поставленные виджеты заполнены, текст крупнее; растянуть виджет — всё растёт. **Следующий шаг — 5.10 «Виджеты на iPhone»** после проверки на Android.

### Предыдущий: 5.9б

Шаг **5.9б «Яркие виджеты на Android»** — 08.11.2026, просьба Дмитрия: виджеты «как у Duolingo» в дополнение к обычным. Холст — доска «Яркие варианты» (`docs/mockups/widgets/`), ТЗ 5.2 «Яркие виджеты».

- **Шесть виджетов** (`BrightWidgets.kt`, слои `res/layout/bright_*.xml`, фоны `bright_*_bg.xml`): «Бассейн плана», «Дорожка», «Тюля» (4 × 2), «Заряд бонуса», «День», «До получки» (2 × 2). Рисуются из того же `WidgetView`, что обычные, в том же `Widgets.updateAll`; картинки (вода, дорожка, кольцо, капли, полоска дней) — `Bitmap` в коде под ширину виджета, текст — текстом.
- **Тюля** — векторы `tyulya_wave`, `tyulya_sleep`, `tyulya_swim`; фразы — `WidgetRules` (`WidgetView.mascot`).
- **Данные:** `WidgetMoney` дополнен (заработано со знаком, % плана, фраза бассейна, ПТ до порога ступени, ближайшая выплата); `WidgetRules.payday` — первая выплата с сегодняшнего дня из выплат прошлого месяца (по проведённым) и текущего (по расписанию), сумма всех выплат этого дня. `WidgetBridge` читает два месяца (`months`). Версия текста `g2`: после обновления виджеты до первого пересчёта пишут «Откройте Персоналку».

Тесты: `WidgetTest` — передача новых полей, выплата и полоска дней, кольцо ступени, настроения Тюли и строка дня. **Изменено в ТЗ:** 5.2. **Проверить на телефоне:** в списке виджетов «Персоналки» десять пунктов; шесть ярких добавляются; «Бассейн» — вода на доле плана, «Дорожка» — Тюля движется во время тренировки, «До получки» — дни до 10.11 и сумма как во «Выплатах». **Следующий шаг — 5.10 «Виджеты на iPhone»** после проверки на Android.

### Предыдущий: 5.9а

Шаг **5.9а «Виджет без пустого места»** — 08.11.2026, замечание Дмитрия после проверки 5.9 на Fold: под двумя следующими тренировками у большого виджета пустая половина.

- **Строки по высоте** (`Widgets.rowsFor`): из `OPTION_APPWIDGET_MAX_HEIGHT` — (высота − 310 dp) ÷ 27 dp, от 1 до 8 (`WidgetRules.MAX_ROWS`); `WidgetRules.view(…, rows)` берёт столько следующих, остальное — «ещё N · последняя в …». Строк в слое — 8 (`next1`…`next8`). Смена размера — `onAppWidgetOptionsChanged` перерисовывает. «Нужно сделать» — когда строк меньше, чем влезает.
- **Текст крупнее** (`widget_styles.xml`): подписи 12 → 13 sp, имя 15 → 17, строки 13 → 15, суммы 22 → 26, плашка 11 → 12.

Тест: `WidgetTest.runningTrainingIsNowWithEndTimeAndNextRows` — при 5 строках все следующие без «ещё». **Изменено в ТЗ:** 5.2. **Проверить на телефоне:** большой виджет днём заполнен тренировками до низа, растянуть или сжать — строк больше или меньше; текст читается крупнее; маленькие и средний не обрезаются. **Следующий шаг — 5.10 «Виджеты на iPhone»** (или 5.6 «Публикация в RuStore» — как решит Дмитрий).

### Предыдущий: 5.9

Шаг **5.9 «Виджеты на Android»** — 08.11.2026, просьба Дмитрия: основное с «Главной» — на экране телефона. Макеты — холст «Персоналка — виджеты» (`docs/mockups/widgets/`), ТЗ 5.2, раздел «Виджеты».

- **Четыре виджета** (`Widgets.kt`, RemoteViews без новых библиотек, слои `res/layout/widget_*.xml`): большой 4 × 4 — «Деньги» как на «Главной», «Сейчас» / «Следующая», две следующие сегодня и «ещё N · последняя в …», вечером — первая завтрашняя и «Нужно сделать · N»; средний 4 × 2 — только деньги; маленькие «Сейчас / следующая» (с полоской хода) и «Месяц». Цвета — роли дизайн-системы в `values(-night)/widget_colors.xml`, полоска тренировки — цвет места (`PlaceColor`, с Android 12 свой тон в каждой теме).
- **Данные** (`WidgetBridge`): приложение кладёт в настройки телефона (`widget.day`) расписание на 3 дня и готовые строки «Денег» — `WidgetRules.money` из того же `SalaryMonth`, что «Главная»; текстом `WidgetCodec` (как у часов). Виджет сам выбирает «Ближайшую» (`WidgetRules.view`, правило `HomeRules.nearest`) и ставит неточный будильник (`WidgetTick`) на следующую смену — начало или конец тренировки, полночь, раз в 10 минут пока идёт (`WidgetRules.nextUpdate`); по будильнику процесс поднимается и пересчитывает деньги из базы (`WidgetBridge.refresh`). Запасное обновление системы — раз в 30 минут.
- **Решения:** время часами («до 11:50», «в 07:00»), а не минутами — виджеты Android не обновляются каждую минуту; имена клиентов показываются всегда (решение Дмитрия; «Без имён» — только часы); счётчик дел — из `WatchBridge.todo`. Нажатие на тренировку — её карточка (`AppLink.Card`), на остальное — «Главная».

База и сервер не менялись. Тесты: `WidgetTest` (передача текстом, «Сейчас» с полоской и следующими, «Следующая», вечер с завтрашней, отмеченная не «Сейчас», вчерашние деньги не видны, будильник). **Изменено в ТЗ:** 5.2. **Проверить на телефоне:** долгое нажатие на рабочем столе → «Виджеты» → «Персоналка» — четыре виджета; добавить большой: деньги совпадают с «Главной», «Сейчас» с концом тренировки сменяется «Следующей»; отметить тренировку или отменить в приложении — виджет сразу меняется; нажатие на тренировку открывает её карточку; тёмная тема телефона — тёмные виджеты. **Следующий шаг — 5.10 «Виджеты на iPhone»** (или 5.6 «Публикация в RuStore» — как решит Дмитрий).

### Предыдущий: 5.3ю

Шаг **5.3ю «Запрет на все места одной записью» и цвета запретов** — 07.11.2026, просьба Дмитрия: запрет «Все места» создавал по запрету на каждое место, подписи ложились друг на друга, и было видно только верхнюю («ДБ · …») и толстую полосу слева — казалось, что запрет один и на одно место.

- **Модель** (ТЗ 3.4, 4.5): у запрета «Все места» `locationId = "*"` (`Restriction.ALL_PLACES`), одна запись; действует в каждом месте, в том числе в добавленных потом (`Restriction.covers`, `RestrictionRules.on`). **Почему не `null`:** колонка остаётся обязательной — база и сервер не меняются (версия 19), а сборка без этого шага (iPhone собирается вручную) видит такой запрет без места, а не падает на пустом поле.
- **Форма** (ТЗ 5.5): выбраны все места (чипом «Все места» или каждым, мест ≥ 2) — одна запись, «Запрет создан» (`RestrictionFormRules.withPlaces`, `RestrictionDraft.selected`). В изменении — чипы «Все места» и мест по одному (`pickPlace`).
- **Старые тройки** (`RestrictionRules.allPlacesMerges`, `RestrictionRepository.mergeAllPlaces`, вызов при открытии в `App.kt`): склеиваются, только если совпадают полностью (время, дни, дата, период, причина, пропущенные дни) и вместе покрывают все действующие места. Остаётся запрет с наименьшим id (на двух телефонах одинаково), остальные мягко удаляются и уходят на сервер, как обычная правка.
- **Цвета** (ТЗ 5.3, `DayGrid.drawZones`): штриховка запрета — цветом места на 50 % поверх сетки, полоска и край — полосой места (к сетке ≥ 3,3 : 1), подпись — текстом места (≥ 10,6 : 1). «Все места» — цветом текста (графит / кремовый), штриховка как прежний серый, полоска штрихом 3 dp вместо 2. Красный не взят — он у ошибок.
- **Подписи:** запреты одного времени и причины в разных местах — одна подпись «ББ, ДБ · причина» (`joinRestrictionLabels`, после фильтра места); остальные подписи запретов, начинающихся рядом, — одна под другой (`stackRestrictionLabels`, строка 22 dp). Запрет «Все места» виден при любом фильтре места (`CalendarZone.shownIn`). В окне зоны, в окне «Поставить всё равно?», в карточке тренировки и в списке запретов настроек — «Все места».
- **Не менялось:** у полосок по-прежнему две дорожки; три запрета разных мест в одно время с разными причинами — третья полоска ложится на вторую, подписи при этом видны все.

Тесты: `RestrictionRulesTest.allPlacesCoversEveryPlace`, `oldPerPlaceRestrictionsMergeIntoAllPlaces`, `RestrictionFormTest.severalPlacesInNewRestriction`, `editSwitchesBetweenPlaceAndAllPlaces`, `RestrictionRepositoryTest.allPlacesIsOneRecord`, `oldPerPlaceRestrictionsMerge`, `sameTimeLabelsJoined`, `TrainingFormUiTest.restrictionOnAllPlacesAtOnce`. **Изменено в ТЗ:** 3.4, 4.5, 5.3, 5.5. **Проверить на телефоне:** старые запреты на все места после обновления — один запрет «Все места · …» с графитовой полоской; новый запрет «Все места» — одна запись; запрет ББ — синяя штриховка и полоса, ДБ — розовая; фильтр «ДБ» — запрет «Все места» виден; запрет ББ и ДБ в одно время — подпись «ББ, ДБ · …». **Следующий шаг — 5.6 «Публикация в RuStore».**

### Предыдущий: 5.3э

Шаг **5.3э «Разобрано» и удаление сверки с 1С** — 07.11.2026, просьба Дмитрия: после сверки «Расхождения с 1С · 35» висели на «Главной», убрать можно было только «Игнорировать» у каждого пункта (≈ 70 нажатий).

- **Правило** (ТЗ 8.4): «Разобрано» — отметка на сверке (`ReconciliationEntity.reviewedAt`), пункты не меняются. «Нужно сделать» берёт `Report1cRepository.todo()` (`Report1cDao.observeTodo` — без разобранных и удалённых сверок); карточка «Отчёт 1С» и экран сверки по-прежнему считают все открытые (`unresolved()`), у строки — «· разобрано». Новая загрузка того же периода (`check`) собирает сверку заново без `reviewedAt` — расхождения снова на «Главной»; «Игнорировать» по одному переходит, как было.
- **Почему не новое значение `ReconcileResolution`:** синхронизация пишет строки колонками, а Room читает enum по имени — телефон со старой сборкой (iPhone собирается вручную) упал бы на незнакомом значении. Незнакомую колонку старая сборка просто пропускает (`SyncOutbox.columns`).
- **Удаление:** `delete(id)` мягко удаляет сверку и её пункты одним моментом, `restore(id, at)` возвращает их («Отменить» в сообщении). `reconciliationOf` удалённую не видит — отчёт того же периода после удаления даёт новую сверку.
- **Экран** (`Report1cResult`): в сводке при открытых пунктах — подсказка `REVIEWED_HINT` и главная «Разобрано»; разобранная — `reviewedNote` и «Вернуть на «Главную»»; внизу красная «Удалить сверку» (назад и «Сверка удалена · Отменить»). Кнопок в карточке не больше трёх.
- **База версии 19** (`Migration18To19`: `ALTER TABLE reconciliation ADD COLUMN reviewedAt INTEGER`), `SyncRules.SCHEMA_VERSION` = 19 — сервер принимает 18 и 19, миграция сервера не нужна (строки — JSON). Данные при обновлении не меняются: все сверки — не разобранные.
- **Замечено, не менялось:** сверка другого периода (1–31.10 после 1–25.10) — отдельная сверка, и открытые пункты старой тоже идут в счётчик «Главной». Теперь старую можно отметить «Разобрано» или удалить.

Тесты: `Report1cRepositoryTest.reviewedHidesFromHomeUntilNextLoadAndDeleteCanBeUndone`, `MigrationTest.version18KeepsReconciliationsNotReviewed`, `Report1cResultUiTest.reviewedLeavesHomeAndDeleteHasUndo`. **Изменено в ТЗ:** 3.7, 8.4. **Проверить на телефоне:** «Ещё → Сверки» → сверка → «Разобрано» — строка «Расхождения с 1С» на «Главной» пропала, в карточке «Отчёт 1С» — «· разобрано»; «Вернуть на «Главную»» возвращает; загрузить тот же отчёт ещё раз — расхождения снова на «Главной»; «Удалить сверку» → «Отменить». **Следующий шаг — 5.6 «Публикация в RuStore».**

### Предыдущий: 5.3ы

Шаг **5.3ы «Идущая группа не дважды в „Сегодня“»** — 07.11.2026, замечание Дмитрия в 09:01: 1 ПТ проведена, на группе отмечены 9, впереди 4 ПТ — «будет ≈ 9 460 ₽» вместо 7 030 ₽. Отмеченные дети идущей группы уже в «Заработано» за сегодня (`SalaryMonth.today`), а остаток дня (`plannedNow`) брал их ещё раз. Теперь `todayAhead` = прогноз запланированных сегодня минус то, что по ним уже заработано. Тест `ForecastGroupsTest.startedGroupNotCountedTwiceToday`. Месяц не задет: там прогноз — целая сумма, а не «заработано + остаток». **Изменено в ТЗ:** 4.12. **Следующий шаг — 5.6 «Публикация в RuStore».**

### Предыдущий: 5.3щ

Шаг **5.3щ «Остаток дня по ступени дня и ⓘ у прогноза»** — 07.11.2026, просьба Дмитрия после 5.3ш: «будет» за сегодня стало по ступени 1, а прогноз месяца — по ступени 2.

- **Сегодня** (ТЗ 4.12, `PayRules.month(…, today)` → `MonthPay.plannedNow`): остаток дня — по ступени от «проведено за месяц + запланировано ПТ на сегодня». Не переваливаем порог — ступень «Заработано», переваливаем за 101 / 151 — ступень 2 / 3. `MonthInput.today` (по умолчанию дата `now`), `SalaryMonthRules.build` подставляет свой `today`.
- **ⓘ у «За месяц»** (`HomeScreen.MoneyColumn`, `HomeFormat.forecastNote`): нажатие на заголовок со значком раскрывает `Note` под колонками — доля отмен ПТ и сплитов за 8 недель, дети групп по 4 последним, «По расписанию, без отмен: N ПТ, ≈ X ₽», если отличается. Повторное нажатие прячет; на «Зарплату» не уходит. Только текущий месяц. Заголовки колонок — 24 dp, суммы на одной линии.

Тесты: `ForecastGroupsTest` (переход порога сегодня, текст пояснения), `HomeMoneyUiTest.forecastNoteByInfo`. **Изменено в ТЗ:** 4.12. **Проверить на телефоне:** ⓘ у «За месяц», текст пояснения с вашими цифрами; «будет» за сегодня ≈ 5 680 ₽ (до 101 далеко). **Следующий шаг — 5.6 «Публикация в RuStore».**

### Предыдущий: 5.3ш

Шаг **5.3ш «Прогноз групп и остаток дня»** — 06.11.2026, просьба Дмитрия: на «Главной» в 20:19 «Сегодня всё», а «будет ≈ 12 570 ₽» при заработанных 9 325 ₽ — прогноз ждал детей на группе, которая уже шла или закончилась без отметок.

- **Правило** (ТЗ 4.12, `PayRules.expectedChildren(…, now)`): до начала группы — среднее оплаченных по 4 последним проведённым (как было), но не больше тех, кто не отменён заранее; с начала группы (идёт или закончилась, не закрыта) — только отмеченные: пришли и отмена со списанием. «Каждый своих» — свои и дети коллеги отдельно, так же.
- **Сегодня** (`MonthPay.plannedNow` → `SalaryMonth.todayAhead`): остаток дня — по текущей ступени, как «Заработано»; раньше — по ступени «по расписанию», и «будет» смешивало ступени.
- **Месяц:** доля отмен ПТ и сплитов и среднее детей в группах уже были в прогнозе (шаг 3.9щ); строка «29 ПТ · будет N» теперь тоже с долей отмен (`MonthPay.likelyPtCount`), раньше — по расписанию.
- **«Сейчас»:** `SalaryRepository.month(…, now: Flow<LocalDateTime>?)` — «Главная» передаёт поток минут (`SectionScreens`), расчёт пересчитывается без нового чтения базы; остальные экраны берут часы при пересчёте.

База и сервер не менялись. Тесты: `ForecastGroupsTest` (среднее, отменённые заранее, идущая, закончившаяся без отметок, остаток дня по ступени «Заработано», счётчик ПТ с отменами). **Изменено в ТЗ:** 4.12. **Проверить на телефоне:** во время группы «будет» за сегодня растёт с каждой отметкой ребёнка; после конца группы без отметок «будет» = «Заработано» (группа — в «Нужно сделать»). 
### Предыдущий: 5.3ч

**Попутно 06.11.2026 — часть шага 5.8:** Дмитрий сделал репозиторий приватным. Ссылка на APK работает только после входа в GitHub (без входа — 404): Дмитрий качает сам и пересылает коллегам файлом. Workflow «iPhone» — только кнопкой (`workflow_dispatch`): бесплатных минут 2000 в месяц, сборка iPhone ≈ 250 (Mac ×10), «Сборка» ≈ 7. После каждого переноса правок приложения в `main` — напомнить Дмитрию запустить iPhone (текст — `CLAUDE.md`, «После переноса в `main`»). Не сделано из 5.8: `main` не пересобирает коммит ветки — по необходимости. Расход — GitHub → Settings → Billing and licensing → Usage.

Шаг **5.3ч «Дневник групп в кабинете»** — 03.11.2026, просьба Дмитрия: план и факт групп и мини-групп родителям по умолчанию не показывать, дневник групп вести для себя; показ включается в настройках.

- **Настройка** `coach_settings.cabinetGroupDiary` (по умолчанию `false`), **база версии 18** (`Migration17To18`), `SyncRules.SCHEMA_VERSION` = 18 — сервер принимает 17 и 18; телефон с 18 и сервер со старой версией не обмениваются, пока сервер не обновится (выкладка идёт сама после зелёной `main`). Миграция сервера не нужна: строки хранятся JSON.
- **Правило** (`CabinetRules.item(…, groupDiary)`): у `CabinetTraining.group` без `CabinetInput.groupDiary` полей дневника нет ни в «Ближайших», ни в истории; дата, время, тип · место, статус, причина отмены и счётчики — как были. ПТ и сплит не трогаются. Сервер (`Cabinets.input`) ставит `group` по `kind == GROUP` типа (мини-группа тоже GROUP) и читает настройку.
- **Экран:** «Настройки → Кабинеты» — `SwitchRow` «Дневник групп в кабинете» под выключателем кабинетов, виден только при включённых кабинетах; подписи `CabinetLinkFormat.GROUP_DIARY_ON/OFF`; сохраняется той же «Сохранить» (`SettingsRepository.saveCabinets(…, groupDiary)`, поток `cabinetGroupDiary`). Почему не в карточке клиента — ТЗ 5.16.
- Дневник групп, «без дневника» и сводка не менялись. **Важно:** у уже приглашённых родителей план и факт групп пропадут после выкладки — так решил Дмитрий.

Тесты: `CabinetRulesTest.groupDiaryHiddenUnlessTurnedOn`, `CabinetTest.groupChildSeesNoOtherNames` (план и факт скрыты) и `groupDiaryShownWhenCoachTurnsItOn`, `MigrationTest.version17HidesGroupDiaryInCabinets`, `CabinetUiTest.groupDiaryInCabinetIsOffByDefaultAndShownOnlyWithCabinets`; в серверных тестах признак открытого кабинета — «Ближайшие тренировки» вместо плана группы. **Изменено в ТЗ:** 3.2, 5.16, 6.3. **Проверить на телефоне:** «Настройки» → «Кабинеты» — «Дневник групп в кабинете» выключен; «Как видит родитель» у ребёнка группы — дата, время и отметка без плана и факта; включить, «Сохранить» — план и факт появились. **Следующий шаг — 5.6 «Публикация в RuStore».**

### Предыдущий: 5.3ц

Шаг **5.3ц «Сделано» у отозванного согласия** — 03.11.2026, просьба Дмитрия: пункт «Удалить данные клиента» висел и после того, как он разобрался с данными, — убрать его можно было только «Удалить полностью» (клиент уходит из телефона целиком).

- **Правило** (`CabinetLinkRules.due(…, done)`, `doneKey` — «id@revokedAt»): отмеченный отзыв не попадает в пункт; новый отзыв того же клиента — другое время, пункт появится снова. `ConsentDue.revokedAt`.
- **Данные:** `CabinetRepository.markDone(item, done)` — набор в защищённом хранилище (`DONE_KEY = cabinet-consents-done`), переживает перезапуск и работу без связи. База не менялась.
- **Экран:** окно пункта (`TodoPanels.ConsentRows`) — «Открыть карточку» и «Сделано»; сообщение «Соколов Пётр — отмечено сделанным · Отменить». Пояснение окна дополнено. Колбэк идёт App → SectionScreen → HomeScreen → TodoListPanel.

База и сервер не менялись. Тесты: `CabinetLinksTest`, `CabinetRepositoryTest.revokedConsentIsDueUntilTheClientIsDeletedAndSurvivesOffline`, `CabinetUiTest.revokedConsentIsATodoAndNoPhotoIsMarkedInInfo`. **Изменено в ТЗ:** 5.2, 6.1. **Проверить на телефоне:** «Главная» → «Удалить данные клиента» → «Сделано» — пункт ушёл, «Отменить» возвращает. **Следующий шаг — 5.6 «Публикация в RuStore».**

Ранее: 5.3х

Шаг **5.3х «Код кабинета постоянный»** — 03.11.2026, вопрос Дмитрия: фраза «На этом устройстве код больше не спросят 30 дней» читалась так, будто каждый месяц нужен новый код от тренера. На деле код привязан к ссылке и не меняется (меняется только «Код доступа» или «Выпустить новую ссылку»), а 30 дней — срок пропуска браузера (`Cabinets.PASS_DAYS`).

- **Страница кода** (`CabinetFormat.CODE_REMEMBER`): «Код постоянный, сохраните его. На этом устройстве его спросят снова через 30 дней, а на новом — сразу: вводите этот же код.»
- **Текст «Отправить» / «Скопировать»** (`CabinetLinkRules.shareText`): под «Код для входа: 4719» — `CabinetLinkFormat.SHARE_PIN_NOTE` «Код постоянный, сохраните это сообщение: кабинет иногда спрашивает код снова, подходит этот же.»
- Макет `KbCode` и README кабинета — тот же текст.

База и логика не менялись; сервер — только строка на странице кода. Тесты: `CabinetLinksTest.urlAndShareText`, `CabinetUiTest`. **Изменено в ТЗ:** 5.9, 6.1. **Проверить на телефоне:** карточка клиента → «Кабинет» → «Скопировать» — под кодом строка «Код постоянный…»; ссылка в браузере без cookie — под «Войти» новый текст (после выкладки сервера). **Следующий шаг — 5.6 «Публикация в RuStore».**

Ранее: 5.3ф

Шаг **5.3ф «Не купит» у СПТ** — 02.11.2026, просьба Дмитрия: клиент после СПТ сказал, что блок покупать не будет, а пункт «СПТ ждут покупки» висел до конца окна, и убрать его можно было только ложной покупкой (доплата 140 ₽ в зарплату, расхождение со сверкой 1С).

- **Правило** (ТЗ 4.9): `SptRules.decline` — открытое дело без покупки сразу `NOT_CLOSED`; `SptRules.isDeclined` — так отмечено, а окно ещё идёт. Новый статус не нужен. `SptRules.reconcile` больше не открывает `NOT_CLOSED` в окне, пока СПТ на своём дне и у того же клиента; перенесли СПТ — окно заново, дело `OPEN`. Доплаты нет, напоминания нет, в конверсии — незакрытое; вопрос «Засчитать СПТ закрытой?» на первой оплаченной ПТ остаётся, «Купил блок со скидкой» в окне закрывает как обычно.
- **Данные:** `SptRepository.decline` → `SptSaved`, «Отменить» — прежний `undo`.
- **Экраны:** окно «СПТ ждут покупки» (`TodoPanels.SptList`) — «Купил блок», «Не купит», звонок (три кнопки — в бюджете); пояснение «…когда купят или откажутся — отметьте». «Инфо» клиента (`SptBlock`) — текстовая «Не купит» под «Купил блок со скидкой» у открытого дела, статус «Не купит блок со скидкой». Сообщение «Шубин Р. — не купит блок · Отменить» (`SptFormat.declinedMessage`).
- **Замечание:** на другом телефоне со старой версией сверка вернёт такое дело в «ждём покупку» — у Дмитрия один телефон, после обновления APK это не случится.

База и сервер не менялись. Тесты: `SptTest.decline_*` (domain, 2), `SptFormatTest`, `SptUiTest.homeTodoDeclineRemovesItemAndUndoReturnsIt`. **Изменено в ТЗ:** 4.9, 5.2, 5.9. **Проверить на телефоне:** «Главная» → «СПТ ждут покупки» → у Шапошникова Р. «Не купит» — пункт ушёл, внизу сообщение с «Отменить»; в «Инфо» клиента — «Не купит блок со скидкой», доплаты в «Зарплате» нет. **Следующий шаг — 5.6 «Публикация в RuStore».**

Ранее: 5.3у

Шаг **5.3у «Не будет на период» и группы без списания»** — 01.11.2026, две просьбы Дмитрия одной сессией и одной сборкой в конце.

- **Группы без списания** (ТЗ 4.2, 5.6). В сверке нашлась «отмена со списанием» у ребёнка группы: `ChargeRule` применял порог «за час» и к группам. Теперь `ChargeRule.decide` у `TrainingKind.GROUP` — всегда без списания (`ChargeCause.GROUP`). `TrainingState.miniGroup` (из типа: `ReliabilityRules.isMiniGroup`, в `TrainingCards.toState(type, …)`): у большой группы `StatusRules.noCharge` — ни «Когда предупредили», ни переключателя (`CancelRules.summary` даёт `decision = null`), `cancelClients` игнорирует переключатель, `setCharge(…, true)` запрещён; у мини-группы по правилу без списания, переключатель остаётся для исключений, пояснение «в группах без списания». **Старые записи не исправляются сами** (могли попасть в сверенный месяц): у такой тренировки — «Вернуть» ребёнка и отменить снова.
- **«Не будет на период»** (новый ТЗ 4.2а). Меню «…» карточки клиента → «Не будет на период…» и ссылка внизу панели отмены (в прокрутке, когда отменяют одного клиента). Окно `PeriodCancelPanel` (ui/training): «С» / «По» (+13 дней), причина (по умолчанию «Отъезд»), «Отменится 6 тренировок · вт 03.11 – чт 26.11», «Со списанием: N», кнопка «Отменить 6 тренировок». Правила — `PeriodCancelRules` (`domain/training/PeriodCancel.kt`: что попадает, ошибки, год максимум), строки — `PeriodCancelFormat`. Запись — `TrainingCardRepository.periodPreview` / `cancelPeriod`: серии сначала продлеваются до «По» (`TrainingRepository.extendSeries(until)` — лето лежит дальше 8 недель), каждая тренировка — `StatusRules.cancelClients` для этого клиента (ПТ целиком, в сплите и группе — он один), планы отменённых целиком — после всех отмен на первую тренировку после периода (есть свой — дописывается с новой строки), одно «Отменить» на всё, освободившееся время — в лист ожидания. Из карточки клиента — через `TrainingRepository.cards`.

База и сервер не менялись. Сборка 439: domain 695, data 271, ui 266, server 90 — всё зелёное. **Изменено в ТЗ:** 4.2 (группы), 4.2а (новый), 5.6, 5.9. **Проверить на телефоне:** карточка клиента с серией → «…» → «Не будет на период…» → период через 2 месяца → число тренировок, «Отменить N тренировок», в календаре серые, «Отменить» в сообщении возвращает; в карточке ПТ «Отменить» → ссылка внизу открывает то же окно с днём тренировки; ребёнок группы за 10 минут — «Отменено», переключателя нет; ребёнок мини-группы — переключатель есть, выключен. **Следующий шаг — 5.6 «Публикация в RuStore».**

Ранее: Шаг **5.3т «Часы Galaxy Watch»** — 01.11.2026 (просьба Дмитрия: на Galaxy Watch Ultra 2 вместо календаря — следующая тренировка, деньги дня и другое важное; Apple Watch отложены — отдельная работа на Swift, проверить не на чем).

- **Модуль `wearApp`** (Wear OS 3+, `minSdk` 30): пакет `com.akenory.personalka` и та же отладочная подпись, что у телефона, — иначе Data Layer их не свяжет. Своих экранов нет. Ячейки циферблата (`Complications.kt`): «Следующая тренировка» — короткая «16:00» + «ПТ», длинная «16:00 ПТ · Никитин А. · ББ» с отсчётом (`TimeDifferenceComplicationText` — считают сами часы); «Деньги сегодня» — кольцо «заработано из того, что будет к вечеру», в центре «12 600»; «План месяца» — «60 %»; «Нужно сделать» — число дел. Система спрашивает ячейки раз в 5 (следующая) или 15 минут. Плитка «Ближайшая» (`NextTileService`): заголовок как на «Главной», имя, «ПТ · ББ», «через 12 мин», «Ещё сегодня», деньги; с начала минус 15 минут — «Проведено» / «Все пришли» (нажатие отмечает на часах сразу и шлёт сообщение телефону). Данные — `WatchStore` (SharedPreferences часов), приём — `DayListenerService`.
- **Телефон** (`androidApp`): `WatchBridge` стартует в `PersonalkaApplication.onCreate` рядом с обменом — пока процесс жив, при любом изменении тренировок, денег, имён и раз в 15 минут собирает `WatchDay` и кладёт в Data Layer (`/personalka/day`), только если текст изменился; ошибки Play Services глотаются (не должны стать «отчётом об ошибке»). `WatchActionService` принимает «Проведено» (`TrainingCards.markDone` — те же правила, что карточка) и «пришлите данные». Счётчик дел даёт `App` (`watch.todoCount`), он же хранится в настройках телефона. `androidx.fragment` 1.8.5 — явно: Play Services тянут fragment 1.0, lint падал.
- **Общий код:** `shared/domain/watch/Watch.kt` — `WatchSlot`, `WatchDay`, `WatchRules` (расписание на 3 дня, «Ближайшая» и «Ещё сегодня» — правилами «Главной», кнопка с −15 мин, деньги/план/дела только за сегодняшний день), `WatchCodec` (текст через табуляцию); строки — `WatchFormat`. Переключатель «Имена клиентов на часах» — `ui/watch/WatchTools.kt`, в «Дневнике и напоминаниях» → «Часы», виден, только когда подключены часы с Персоналкой (умение `personalka_watch`). Тесты: `WatchTest` (7), `WatchSettingsUiTest` (2).
- **Сборка:** `:wearApp:assembleDebug` в `build.yml`; в релизе «Последняя сборка» — `personalka-watch.apk`.

Сборка 434: domain 689, data 268, ui 266, server 90 — всё зелёное. **Изменено в ТЗ:** 2.3 (часы), 10.3 (что уходит на часы; Data Layer может идти через серверы Google, когда часы далеко от телефона — поэтому переключатель имён). **Проверить на часах:** поставить `personalka-watch.apk` (adb по Wi-Fi), открыть Персоналку на телефоне; на циферблате — долгое нажатие → «Изменить» → ячейка → «Персоналка»; плитка «Ближайшая тренировка»; «Проведено» с часов — отметка есть в телефоне; «Имена клиентов на часах» выкл. — имени нет. **Не проверено без часов:** вид ячеек на конкретном циферблате Samsung, как часто Samsung на самом деле перерисовывает ячейки. **Следующий шаг — 5.6 «Публикация в RuStore».**

Ранее: Шаг **5.3с «Удаление групп, разное время по дням, оплата напрямую»** — 01.11.2026, три просьбы Дмитрия одной сессией и одной сборкой в конце.

- **Группы не удалялись.** «Удалить группу» было только у группы без тренировок и серий, а серия есть почти у каждой — пункта не было. Теперь он есть всегда (`GroupRepository.deletion` / `delete(id, withHistory)`, `ScheduleDao.seriesOfGroup`): без истории — удаляется группа, состав, серии и все тренировки; с историей (проведена, «пришёл», списание, факт или поведение) — «Удалить расписание, историю оставить» (серии и тренировки без истории удаляются, состав закрыт вчерашним днём, группа в «Закончились») или «Удалить вместе с историей» со вторым подтверждением. Строки — `GroupFormat`.
- **«В разные дни разное время».** `Repeat.times` и `Repeat.slots` (shared/domain): переключатель в «Повторе» формы при двух днях и больше, у дня — своё время, у дня первой тренировки — время из «Когда». Сохраняется **по серии на каждое время** (`TrainingRepository.createSeries`), поэтому изменение, перенос, «Эту и следующие», «Завершить» и удаление одного дня не трогают другие — то, о чём спрашивал Дмитрий. Логика серий не менялась, база тоже. Черновик формы хранит время дней (11-е поле `DraftSaver`).
- **Оплата напрямую от клиента** (выезды к клиенту и т. п.). У типа `paidDirect` (база **версии 17**, `Migration16To17`), переключатель «Клиент платит мне напрямую» в конструкторе: «как ПТ» и ступени выключены. Такие тренировки не входят в расчёт клуба (`SalaryRepository.build` отделяет их) — ни в ПТ и ступень, ни в начислено, налог, аванс, план, коллег — и не идут в сверку с 1С (`Report1cRepository.visits`). Считаются отдельно (`DirectPayRules`, `SalaryMonthData.direct`) по ставке типа из «Ставок»: карточка «Напрямую от клиентов» во вкладках «Месяц» и «Выплаты» («Вместе с оплатой напрямую»). В «Отчётах» считаются как все (`SalaryMonthData.reportPairs`). «Главная» и «Год» — только касса клуба. Серверу миграция не нужна: строки хранятся JSON.

База — версия 17, синхронизация — `SyncRules.SCHEMA_VERSION` 17 (сервер принимает 16 и 17). Сборка 429: domain 682, data 268, ui 264, server 90 — всё зелёное. **Изменено в ТЗ:** 3.3, 4.4, 4.10, 5.5, 5.10, 5.12, 5.16, 8; в плане — шаг 5.3с. **Проверить на телефоне:** группа с расписанием → «…» → «Удалить группу» (оба варианта); новая ПТ с повтором вт и чт → «В разные дни разное время» → чт 17:00, потом у четверга «Эту и следующие» — вторник на месте; новый тип «Выезд» с «Клиент платит мне напрямую», ставка в «Ставках», тренировка — в «Зарплате» отдельная карточка, «Заработано» клуба не изменилось. **Следующий шаг — 5.6 «Публикация в RuStore».**

Ранее: Шаг **5.3р «Удалить дежурство и запрет»** выполнен 31.10.2026 (просьба Дмитрия: «не получается удалить дежурства, хоть прошлые, хоть текущие, хоть будущие»). Причина: ТЗ 5.4 обещало «Удалить → Эту и все следующие» и у дежурств, но дежурство открывается не карточкой тренировки, а окном зоны (5.3), где было только «Изменить»; в форме дежурства удаления тоже не было. Теперь в окне зоны у дежурства и своего запрета вторая кнопка **«Удалить»** (`ZoneDelete.kt`):
- **дежурство** — тем же кодом, что тренировка (`TrainingCardRepository.delete` / `deleteFollowing` / `followingCount`): будущее серии — «Только это — сб 31.10» или «Это и все следующие» → «Удалить 9 дежурств»; разовое — одно подтверждение; проведённое — «Удалить прошедшее дежурство?», «Оно уйдёт из зарплаты», только одно (`CalendarZone.done`); в сверенном месяце — сначала подтверждение правки. Сообщения «Дежурство удалено», «Удалено: 9 дежурств с …» (`ZoneFormat`);
- **свой запрет** — повторяющийся: «Только этот день — …» (прежнее «Пропустить этот день», с сегодняшнего дня) или «Этот и все следующие»: `RestrictionRules.endBefore` ставит `valid_to` накануне и отбрасывает пропуски после него, до этого дня запрет ни разу не действовал — удаляется целиком (`RestrictionRepository.endBefore`, `CalendarZone.repeating`); разовый — одно подтверждение. У запрета клуба по-прежнему только «Пропустить этот день».

База (схема та же) и сервер не менялись. Сборка 424: domain 681, data 264, ui 264, server 90 — всё зелёное. **Изменено в ТЗ:** 5.3 (кнопки окна и новый пункт «Удалить»), 5.4 (дежурство удаляется из окна зоны). **Проверить на телефоне:** нажать на дежурство в календаре → «Удалить» — у еженедельного два варианта и число во втором окне, у прошедшего — «Удалить прошедшее»; «Отменить» в сообщении возвращает; у своего повторяющегося запрета — «Только этот день» и «Этот и все следующие». **Следующий шаг — 5.6 «Публикация в RuStore».**

Шаги **5.3м–5.3п** выполнены 31.10.2026 одной сессией, сборка — одна в конце (просьба Дмитрия).

**5.3м «Каждый своих»: экраны** (ТЗ 5.4, 5.10, 5.12, 5.15). `CoCoachingRules.CHOICES` — четвёртый чип «Каждый своих» в форме группы и в «Кто ведёт» карточки. Карточка группы: над составом «Моих 7 · Лены 5» (`CoCoachingFormat.kidsSplit`), у ребёнка справа «мой» / «Лена», в окне ребёнка — «Чей ребёнок: Мой / Лена» над «Убрать из группы» (`GroupRepository.setCoach`; окна «В группе с / Не ходит с» нет с 3.9т). Карточка тренировки: у ребёнка коллеги подпись «Лена» (`CardClient.colleagueKid`), в «Добавить на раз» — чипы «Чей: Мой / Лена» до выбора (`addGuest(..., coach)`); строка оплаты «мои 7 × 270 ₽ = 1 890 ₽ · Лены 5: отдаёте 1 262,25 ₽» / «Лена отдаёт вам …» (`CoCoachingFormat.eachOwnPay`) — тем же расчётом месяца, что «Зарплата»: у `TrainingCardRepository` свой `SalaryRepository`, поэтому `CalendarRepository` и `TrainingCardRepository` получают `payTypes` (параметр перед `clock`). Разбивка: `BreakdownLine.colleagueChildren`, строка «моя группа · каждый своих: Лена · 2 трен. · мои 14 × 270 ₽ · Лены 10»; `RuText.genitive` (Лена → Лены, Ольга → Ольги, Иван → Ивана). «Коллеги» и «Поделиться расчётом» уже были готовы в 5.3л. Тесты: `EachOwnTest.screenLinesOfExample27`, `colleagueNameInGenitive`.

**5.3н Состав группы в прошедших тренировках** (ТЗ 4.4). `GroupRules.pastFill`: начавшаяся запланированная тренировка группы без единого «пришёл» получает текущий состав, кто уже есть — не трогается. Вызывается из `syncGroupTrainings` (любая правка состава, `fillPastGroupTrainings`) и из `Recorder.write` (серия задним числом, «Изменить с даты» — через Recorder, «Отменить» работает). `GroupRules.guests`: кто в составе сейчас и пришёл позже даты — не «на раз» (тест `GroupRulesTest` поправлен). История — с первого «пришёл»: `GroupRules.historyStarts` + `hiddenFromHistory` в `ClientRepository.trainings` (карточка клиента, счётчики), `ReportRepository.client` (отчёт по клиенту) и `Cabinets.input` на сервере (кабинет); «со списанием» видно всегда. Тесты: `GroupRulesTest.pastUnmarkedGetCurrentMembers`, `historyStartsAtFirstAttended`; `TrainingRepositoryTest.groupSeriesInThePastGetsCurrentMembers`, `membersAddedAfterSeriesFillPastUnmarkedOnly`, `groupHistoryStartsAtFirstAttended`.

**5.3о Отчёт по группам** (ТЗ 5.15). Вкладка «Группы» в «Отчётах» (`ReportTab.GROUPS`, `GroupReportTab.kt`): «Группы: все · 4» → окно галочками, выбор в `DevicePrefs` (`reports.groups`); блок группы — «проведено 8 · в среднем пришли 6,4 из 12», «не отмечено · отменены целиком», дети с «6 из 8 · 75 %», «не пришёл · отменено · со списанием», «последний раз», «пропустил 3 подряд» цветом ошибки, «Уже не в группе», «На раз: …», подпись коллеги у «Каждый своих». Нажатие на группу — её карточка, на ребёнка — вкладка «Клиент». «Поделиться» — «Текстом» или «Файлом Excel» (`otchet-gruppy-ГГГГММДД.xlsx`: «Итоги» и журнал на группу, «:» в имени листа → «.»). Код: `GroupReportRules` (`shared/domain/report/GroupReport.kt`), `GroupReportFormat`, `ReportRepository.groups`, `groupsExcel`. Тест: `GroupReportTest` (12 детей, история с первого «пришёл», ушедшая, «на раз», текст, листы).

**5.3п «Поделиться» пришедшими** (ТЗ 5.4). Значок в шапке карточки группы и мини-группы, когда отмечен хоть один ребёнок (`GroupShareFormat.canShare`): «Сб 31.10 · 09:00 · Сб 9:00 ББ», «Пришли: 5», «1. Белова Ева» по фамилии, «на раз» — в том же списке. `LocalShareText` (дал `App`), без него текст копируется. `TrainingCard.groupName`, `CardClient.fullName`. Тест: `GroupShareTextTest`.

Сборка 421: domain 678, data 262, ui 263, server 90 — всё зелёное. **Изменено в ТЗ:** 4.4, 5.4, 5.10, 5.15 (уточнения шагов). **Проверить на телефоне:** чип «Каждый своих» и пометки детей в составе; строка оплаты в карточке; прошлые субботы группы получили состав; вкладка «Группы» и Excel в Google Таблицах; «Поделиться» пришедшими уходит в Макс. **Следующий шаг — 5.6 «Публикация в RuStore»** (5.4 и 5.5 сняты).

Ранее: Шаг **5.3л «Каждый своих»: расчёт, база, сервер»** выполнен 31.10.2026 (решение Дмитрия 31.10.2026; ТЗ 4.8, 3.5, 4.12, 7.2, 12). **Расчёт** (`shared/domain/money`): `ConductedBy.EACH_OWN`; у `PayTraining` — `coaches` (чей каждый клиент, по номеру в `clients`); `PayRules.share` у `EACH_OWN` уходит в `eachOwn`: моё n₁ × R = G × n₁ / p, начислено — G в моей группе, взаиморасчёт по доле налога владельца w(O) — в моей я отдаю (G − n₁R) × (1 − w), в группе коллеги он отдаёт n₁R × (1 − w); «Один» и «Замена» пометки не видят (пример 30). `TrainingPay.colleagueClients`; `PayRules.paidColleague`; прогноз — `expectedChildren` теперь `ExpectedKids(total, colleague)`: у «Каждый своих» среднее своих и детей коллеги отдельно по 4 последним проведённым «Каждый своих». Новые `GroupCase.MINE_EACH_OWN`, `THEIRS_EACH_OWN` — в разбивке (дети — только мои), «Взаиморасчёте» (дети и сумма — за кого отдают, «(1 − 0,065) от суммы за детей»), «Отчётах», «Детях в группах»; группа коллеги без моих детей — нигде. Тексты случаев («моя группа · каждый своих: Лена», «Твоя группа, каждый своих», «каждый своих» в отчёте, «Каждый своих» на плашке и в выгрузке) уже есть, их вид на экранах — 5.3м. **Выбора на экранах ещё нет:** чипы «Проводим» берутся из `CoCoachingRules.CHOICES` (без `EACH_OWN`) — чип добавит 5.3м. **База версии 16** (`Migration15To16`): `group_member.coach`, `participation.coach` (`Owner`, по умолчанию `SELF`); `SyncRules.SCHEMA_VERSION` = 16 — сервер старой версии не обменивается, пока не обновится (выкладка идёт сама после зелёной `main`). `GroupMember.coach` в domain, `coachOn(клиент, день)`; `addParticipant` ставит пометку из состава на день тренировки («на раз» — мой); `syncGroupTrainings` переносит смену пометки на будущие неотмеченные; `GroupRepository.setCoach(memberId, coach)` — для экрана 5.3м; `TrainingEntity.pay` передаёт `coaches`. **Сервер не менялся:** строки телефона хранятся JSON как есть, телефон пишет пришедшее только своими столбцами — миграция Flyway и правки обмена, записанные в плане, не нужны (план и ТЗ 7.2 поправлены). Тесты: `EachOwnTest` (примеры 27–30, только оплаченные, группа коллеги без моих, месяц: разбивка = «Заработано», взаиморасчёт, отчёт; прогноз своих и чужих отдельно; пометки из состава), `MigrationTest.version15KeepsGroupsAndChildrenAreMine`; примеры 9–14 (`GroupShareTest`) не менялись. Сборка 415: domain 669, data 259, ui 263, server 90 — всё зелёное. **Изменено в ТЗ:** 4.8 (уточнения шага), 4.12 (прогноз «Каждый своих»), 3.5 (версия 16, без миграции сервера), 7.2 (новые столбцы без миграции). На телефоне видимых изменений нет. **Следующий — 5.3м «Каждый своих»: экраны.**

## Замечание 31.10.2026: состав группы в прошедших тренировках (шаг 5.3н)

Группа поставлена серией с 01.10, сегодня 31.10 — прошедшие тренировки пустые, будущие с детьми. Причина: при «+ В состав» ребёнок в группе с сегодня (`GroupMember.fromDate`), на прошлые даты состава нет. Решение Дмитрия: прошедшие неотмеченные тренировки получают текущий состав (для отметки), а история ребёнка в группе — карточка, кабинет, счётчики, отчёт — начинается с первого «пришёл». ТЗ 4.4, 5.10, 5.9, 6.3 обновлены, в плане шаг 5.3н после 5.3м. Порядок — после 5.3л и 5.3м, либо раньше, если мешает в работе.

## Решение 31.10.2026: группа «Каждый своих» (шаги 5.3л–5.3м)

Просьба Дмитрия: у коллег группа числится на одном тренере, а дети в ней — двух тренеров; каждый получает за своих детей полную ставку, тот, на ком группа, отдаёт коллеге деньги за его детей. Ответы Дмитрия: (1) отдаётся по ставке владельца группы, с его «Официально с налогом 6,5 %» (открыта в админке) — за вычетом 6,5 %, со «Вся сумма» — целиком; схема второго тренера не важна — это готовая w(O) из 4.8; (2) ставка — того, на ком числится группа; (3) провёл всех один — все деньги ему (готовые случаи «Один» и «Замена»). Внесено в ТЗ: 4.8 (вариант `EACH_OWN`, два случая, формулы), 3.5 (`GroupMember.coach`, `Participation.coach`, `EACH_OWN`), 5.4, 5.10, 5.12, 12 (примеры 27–30). В плане — шаги 5.3л (расчёт, база, сервер) и 5.3м (экраны). 5.3л выполнен — выше.

Шаг **5.3к «Отчёт по клиенту»** выполнен 30.10.2026 (ТЗ 5.15, 5.9, 4.1). В «Отчётах» под периодом — вкладки «Тренировки» и **«Клиент»** (`ReportTab`, `ReportTabs`). Клиент не выбран — поле «Фамилия или имя» и список всех клиентов по фамилии, у архивных — «в архиве»; выбран — имя и «Другой клиент». Таблица по парам «тип · место» (у групп — случаи 4.8, у группы коллеги, которую вёл коллега, — строка «группа коллеги, вёл коллега», не в зарплату), под строкой группы «пришёл · не пришёл · отменено · со списанием», справа — в зарплату; итог «В зарплату: N из M»; «Ещё не отмечены» и «Впереди по расписанию»; ниже «Тренировки по датам» — дата · время · тип · место, статус («Не пришёл» у группы), под отменой причина и «предупредили за N»; нажатие — карточка тренировки. У периода «Год» — весь год одной таблицей. Из карточки клиента «⋮ → Отчёт» (пункт есть, когда у клиента были тренировки) открывает «Ещё → Отчёты» на «Клиенте» с ним и текущим месяцем (`ReportsRoute.forClient`, стек «Отчёты» → клиент, «Назад» — на «Тренировки»). «Поделиться» — `ClientReportFormat.shareText`. **Код:** `ClientReportRules` (`shared/domain/report/ClientReport.kt`) поверх `ReportRules.items` того же расчёта месяца, что «Зарплата»; итог клиента — `ClientOutcome` (как карточка и кабинет); `ReportRepository.client` и `clients`; экран — `ui/reports/ClientReportTab.kt`; тексты — `ClientReportFormat`. Решения: «Отменено» включает «не пришёл» — за всё прошедшее время числа равны счётчикам карточки (отменённые заранее на будущее в карточке уже есть, в отчёте ещё нет); «В зарплату» у клиента — он оплачен (пришёл или списан) на тренировке, которую считает «Зарплата»; «предупредили за N» — у обеих отмен. Тесты: `ClientReportTest` (сходится с `ClientStats` карточки, пары и случаи групп, «не пришёл», «предупредили за», текст «Поделиться»), `ClientReportUiTest` (выбор с архивными, строки, итог, карточка тренировки, «⋮ → Отчёт» из карточки клиента, «Другой клиент»). База и сервер не менялись. **Изменено в ТЗ:** 5.15 (уточнения шага). **Проверить на телефоне:** карточка клиента → «⋮ → Отчёт» → числа против счётчиков в шапке карточки; клиент в архиве находится поиском. **Следующий — по плану.**

Шаг **5.3и «Отчёты: тренировки за период и год»** выполнен 30.10.2026 (просьба Дмитрия 30.10; ТЗ 5.15, 5.1). «Ещё → Работа → Отчёты» (`MoreItem.REPORTS`, значок `PIcons.BarChart`): чипы «Месяц / Год / Свой период», у месяца и года стрелки, у своего периода «С» и «По» (не длиннее года). **Месяц и свой период** — строки «тип · место» (у групп с коллегой — случай 4.8), справа число «В зарплату» (у дежурств — часы), под названием «проведено · со списанием · отменено» без нулей, у групп «детей N · в среднем X», у СПТ «закрыто N»; итог «Всего» и «в счёт ступени N»; «Ещё не отмечены» и «Впереди по расписанию». Нажатие на строку — окно со списком её тренировок, нажатие на тренировку — её карточка поверх отчёта (`TrainingCardHost` в самом экране). **Год** — «Что считать» (Все или пара), месяцы строками с отметкой «сверен», «Итог за год»; нажатие на месяц открывает его. На разложенном Fold — полная таблица «пары × месяцы» с прокруткой вбок. «Поделиться» — текстом (`ReportFormat.shareText`, `shareYear`). **Код:** подсчёт — `ReportRules` (`shared/domain/report/Reports.kt`) из тех же `MonthInput` и `MonthPay`, что «Зарплата»; новый `SalaryRepository.monthsData`; `ReportRepository` (`data/report`, `settings.reports`) добавляет названия и «за кого»; экран — `ui/reports/ReportsScreen.kt`; тексты — `ReportFormat`. Решения: «В зарплату» — это «Зарплата» по той же тренировке (группа без детей проведена, но не в зарплату), будущие отменённые заранее ещё не входят, «сейчас» отчёта обновляется раз в час. Тесты: `ReportsTest` (сходится с разбивкой 4.10, «Заработком за период», счётчиком ступени, детьми и часами; год = сумма месяцев), `ReportsUiTest`; в `ReminderSettingsUiTest` — прокрутка к пункту «Ещё» (пунктов стало больше). База и сервер не менялись. **Изменено в ТЗ:** 5.15 (уточнения шага). **Проверить на телефоне:** октябрь в «Отчётах» против «Зарплаты → Месяц», год на разложенном Fold. **Следующий — 5.3к «Отчёт по клиенту».**

**Решение 30.10.2026 (просьба Дмитрия): отчёты.** Отложенная «Статистика» (ТЗ 5.15) заменена разделом «Отчёты» в «Ещё → Работа»: количество тренировок по парам «тип · место» (ПТ · ББ и ПТ · ДБ раздельно — ставки разные) со статусами за месяц, год или свой период, сверка месяцев за год и отчёт по одному клиенту — чтобы находить нестыковки. Денег в отчётах нет, числа «В зарплату» обязаны совпадать с «Зарплатой». В план добавлены шаги 5.3и и 5.3к. **Изменено в ТЗ:** 5.15, 5.1, оглавления 5 и README. Кода нет — следующий по плану.

Шаг **5.3з «Возможности из админки — после синхронизации»** выполнен 30.10.2026 (замечание Дмитрия: коллеге в админке открыли «Официально с налогом 6,5 %» и «Кабинеты родителей», после «Синхронизировать» в приложении они не появились; ТЗ 1.5). Причина: профиль `GET /me` (возможности) телефон читал только при входе и при открытии экрана «Сервер» — один раз на заход, обмен его не трогал; проверка шага 5.2г «после обмена выбор появился» была описана неверно. Теперь `App` перечитывает `/me` (`AccountRepository.refresh`) при запуске, после каждого удачного обмена и при смене проблемы обмена (закрыто, приостановлен). Ключ — новое поле `SyncState.completed` (удачных обменов с запуска, растёт в `done()`): `lastSync` не годится — при неподвижных часах тестов и двух обменах в одну миллисекунду он не меняется. Без связи остаётся сохранённый профиль; устаревший вход, как и раньше на экране «Сервер», выводит из аккаунта. Тест: `SyncUiTest.featureFromAdminArrivesWithSync` (кабинеты открыты на сервере → после `sync()` они в телефоне, «Сервер» не открывали). База телефона и сервер не менялись. **Изменено в ТЗ:** 1.5. **Проверка Дмитрия:** админка → коллеге поставить галочку → у коллеги «Синхронизировать» (или перезапуск приложения) → в «Ещё → Профиль» есть «Схема выплат», в карточке клиента — «Кабинет». **Следующий — по плану.**

Шаг **5.3ж «Сборка iPhone: временный сертификат»** выполнен 29.10.2026 (сборка 9ee5c6f упала: «Your account has reached the maximum number of certificates» — каждая сборка на чистом Mac GitHub создавала новый сертификат «Apple Development»). Дмитрий отозвал старые сертификаты на developer.apple.com; в `ios.yml` добавлен шаг «Отзыв временного сертификата» (`.github/scripts/revoke_runner_cert.py`, `if: always()`): серийные номера «Apple Development» из связки ключей машины → `GET /v1/certificates` → `DELETE` только совпавших; ошибка отзыва — предупреждение, сборку не роняет. При лимите в отметке «iPhone: ошибка» — что делать. Проверено: сборка 0.1.0 (366) выгружена, «Временный сертификат машины GitHub отозван (1)» — ключа API хватает прав. Описано в `iosApp/README.md`. Разработчик в TestFlight — «Julia Stark» (команда N32V26YV5Y): Дмитрий решил 29.10.2026 оставить так; смена — только своим аккаунтом и передачей приложения после выхода в App Store. **Следующий — 5.3ж.**

Шаг **5.3е «Тексты первого запуска и поиска клиента»** выполнен 29.10.2026 (просьба Дмитрия после проверки на iPhone; ТЗ 5.18, 5.5). Экран ФИО: «Впишите настоящие фамилию, имя и отчество. Поменять можно потом в «Ещё → Профиль»» — без кабинетов и согласия. Форма тренировки: пока в поиске одно слово, под ним подсказка `TrainingFormat.NEW_CLIENT_HINT` (`NEW_CLIENT_HINT_TAG`) — раньше «Новый клиент» просто не появлялся, и новый тренер застревал. Знакомство, карточка: «Когда тренировка закончится, она сама отметится как проведённая. Нажимать ничего не нужно.», «Если клиент отменил, нажмите «Отменить». Предупредил за 1 час или раньше — без списания, позже — со списанием…»; на «Календаре» — «впишите фамилию и имя через пробел». Тесты: `TrainingFormUiTest.oneWordShowsHowToAddClient`, `TourRulesTest.texts`. **Изменено в ТЗ:** 5.18, 5.5. **Следующий — 5.3е.**

Шаг **5.3д «Клавиатура убирается нажатием мимо поля»** выполнен 29.10.2026 (просьба Дмитрия после проверки на iPhone: в мастере зарплаты цифровая клавиатура закрыла «Далее», а кнопки «Готово» у неё нет; ТЗ 5.20). `Modifier.hideKeyboardOnTap()` (`ui/components/Keyboard.kt`) — один раз на корне `App`: смотрит нажатие в проходе `Final` и ничего не съедает; если нажатие никто не взял (пустое место, текст, фон, прокрутка без сдвига) — `clearFocus()` и `hide()`. Поле ввода, кнопка, чип, перетаскивание и прокрутка нажатие берут — клавиатура остаётся. Карточки окон, форма тренировки, дневник, карточка тренировки и карточка знакомства ловили нажатия пустым `detectTapGestures { }` — теперь `swallowTaps()`: нажатие так же не уходит на затемнение, но убирает клавиатуру. Тесты: `KeyboardUiTest` (экран и окно). База и сервер не менялись. **Изменено в ТЗ:** 5.20. **Проверка Дмитрия на iPhone:** мастер зарплаты → «День зарплаты» → нажать на пустое место — клавиатура уходит, «Далее» видна. **Следующий — 5.3д.**

Шаг **5.3г «Знакомство: доработка после проверки»** выполнен 29.10.2026 (замечания Дмитрия 28.10 по Fold; ТЗ 5.18, абзац 5.3г). **Полного пропуска нет** — у каждой остановки главная «Дальше» (`TourCard.main`), на «Зарплате» главная «Настроить» и «Дальше» текстом, на «Копии» — «Выбрать папку» и «Дальше»; «Дальше» на «Календаре» без новой тренировки ведёт сразу к «Клиентам» (`TourRules.next(hasTraining)`), на последней без папки — «Без копии?». **Затемнение всегда**, у карточки рамка `outline`, тень и заголовок 22 sp, что сделать на экране — плашкой со значком; карточка встаёт снизу или сверху — где меньше закрывает обведённые места (`TourPlacement.atTop`). **Пустой час** — сегодня, а вечером, когда места нет, календарь открывается на завтра (`tour.slotDay`). **Только включённое:** «Проведено» — «отметится сама» или «нажмите» по настройке автоотметки; правило списания — время из «Ещё → Календарь» со словами «Это время вы задаёте сами» (в кабинете родителя то же время из настроек — уже было, `Cabinets.cancelNoticeMinutes`); дневник на «Главной» и кабинет в карточке клиента не упоминаются, пока их не включили. **Папка выбрана раньше** — «Копия уже ложится сама в папку «…»» и «Готово». Заголовок остановки клиентов — «Ваши клиенты» (не путать с разделом). Тесты: `TourRulesTest`, `TourUiTest` переписаны под «Дальше». **Изменено в ТЗ:** 5.18. **Проверка на телефоне:** «Ещё → Знакомство с приложением» вечером — календарь на завтра с обведённым часом; карточка отделена от экрана; «Дальше» на каждой остановке; у вас папка выбрана — в конце «Готово». **Следующий — 5.3г.**

Шаг **5.3в «Удалить проведённую тренировку»** выполнен 28.10.2026 (просьба Дмитрия: прошедшую ПТ, внесённую по ошибке, нельзя было ни снять с «Проведено» — закрылась сама, — ни удалить; ТЗ 5.4). «⋮» → «Удалить» теперь есть и у проведённой (`TrainingCardRules.buttons`, последним в меню; `canDelete` убран): окно «Удалить проведённую тренировку?» с текстом «Она уйдёт из зарплаты и истории клиента. Вернуть её можно только сразу — кнопкой «Отменить» в сообщении» (`TrainingCardFormat.DELETE_DONE_TITLE`, `deleteDoneText`), только одна — без «Эту и все следующие». В сверенном месяце — прежнее подтверждение правки (`guarded`), а не скрытый пункт: так устроены все правки сверенного месяца. «Отменить» возвращает тренировку проведённой с отметками клиентов. База и сервер не менялись. Тесты: `TrainingCardTest` (меню проведённой), `TrainingCardsTest.doneDeletedAndBackWithUndo` (data), `TrainingCardUiTest.deleteDoneTraining`. **Изменено в ТЗ:** 5.4. **Проверка на телефоне:** проведённая тренировка → «⋮» → «Удалить» → окно → «Удалить»; «Отменить» в сообщении её возвращает. **Следующий — 5.3в.**

Шаг **5.3б «Знакомство с приложением»** выполнен 28.10.2026 (решение Дмитрия 28.10.2026, макет согласован тем же днём — `docs/mockups/tour`, ТЗ 5.18, 5.20, 5.1). Сразу после «Готово» первого запуска — шесть остановок, на каждой настоящее действие: **Календарь** (рамка вокруг первого свободного целого часа сегодня, `TourRules.slotMinute`; удержание или «+» → форма, клиент заводится в ней; после «Сохранить» сама открывается карточка этой тренировки — `SaveResult.Saved.createdId`, `TrainingFormSheet(onCreated)`), **Карточка** (рамки вокруг статуса и «Отменить», правило списания словами из `cancelNoticeMinutes`, «Отменить» только показывается), **Клиенты** (открыть карточку клиента из тренировки, тогда «Дальше»; клиентов нет — «Добавьте клиента»), **Главная** («Нужно сделать» и «Деньги»), **Зарплата** («Настроить» — мастер 5.3а, после его «Готово» дальше сама; «Позже»; зарплата настроена — остановки нет), **Резервная копия** («Выбрать папку» — системный выбор, папка выбрана — конец). «Пропустить» на любой остановке; без папки копии — окно «Без копии?» («Выбрать папку» / «Без копии»). В конце — сообщение «Готово. Повторить — «Ещё → Знакомство с приложением»»; пункт — в новой группе «Помощь» внизу «Ещё» (`MoreItem.TOUR`, своего экрана нет). Устройство: `domain/tour` (`TourStop`, `TourRules`), `TourFormat`; `ui/tour/Tour.kt` — `TourState` (остановка в `DevicePrefs`, ключ `tour.stop`), `LocalTour`, `Modifier.tourTarget(key)` (место в координатах окна), `TourOverlay` — затемнение с вырезами и рамкой, нажатий не ловит (тренер делает жест на экране под ним); мест нет — нет затемнения; карточка снизу над панелью разделов, сверху — если места в нижней половине, в «Календаре» — выше «+». Карточки знакомства нет, пока открыты форма, дневник, окно «Без копии?» или мастер зарплаты. Копия на сервере — словами в тексте 6-й остановки («Ещё → Аккаунт»), а не второй строкой, как на макете: вход и копия на сервере живут в «Аккаунте». База (15) и сервер не менялись. Тесты: `TourRulesTest` (domain, 5), `TourUiTest` (ui, 6: весь путь с настоящими действиями, «Без копии», «Выбрать папку» из окна, «Позже» без копии, пустые клиенты, повтор из «Ещё»); всего domain 648, ui 251, data 258, server 90. **Изменено в ТЗ:** 5.18 (знакомство), 5.20 (первые три подсказки — в знакомстве), 5.1 (группа «Помощь»). **Проверка Дмитрия на телефоне:** «Ещё → Знакомство с приложением» — пройти все остановки (тренировку на 1-й лучше внести настоящую или потом удалить); рамки на месте, карточка не закрывает нужное, «Пропустить» без папки спрашивает «Без копии?». У вас зарплата настроена — «Зарплаты» не будет, остановок пять. **Следующий — 5.6 «Публикация в RuStore».**

Шаг **5.3а «Приложение для любого тренера»** выполнен 28.10.2026 (решение Дмитрия 28.10.2026, подготовка к показу коллегам; ТЗ 3.3, 4.11, 5.16, 5.18). **Категорий тренера и сетки ставок клуба нет:** `ClubRateGrid`, `ClubService`, `CategoryVersion` и `saveCategory` убраны; вместо сетки — `ExampleRates` (ПТ 920 / 960 / 1 000, сплит 1 550 / 1 600 / 1 650, грудничковое 670 / 700 / 730 — одинаково для любого места). Таблица категорий в базе осталась (база 15 не менялась, миграции нет), но не читается; `club_service` больше не пишется. **Мастер «Настроить зарплату»** (`SalarySetupWizard`): 1) «Как вам платят» — «Взять ставки-пример и поправить» / «Вписать свои» и обязательное поле «День зарплаты» (1–31, «например, 10» — подсказкой); 2) схема — только с открытой «налог 6,5 %», у схемы с авансом обязательный «День аванса» («например, 25»); 3) ступени — у примера включены с 101 и 151, у своих выключены с пустыми порогами; 4) ставки — пример с текстом «Это пример — сверьте со своим расчётным листком и поправьте» или пустые поля; без ступеней — одно поле «Ставка». «Готово» пишет схему последней: признак «зарплата настроена» — есть версия схемы (`SalarySetupRules.needed(schemes)`; на «Главной» тоже). Дни хранятся в версии схемы (`salary_day`, `advance_day` — поля уже были), `plain()` сохраняет свой день зарплаты, `sameScheme` сравнивает и дни. **«Профиль»:** строки «Категория» нет — «День зарплаты» («10-го числа следующего месяца», форма `PayDayEditor` с «С какого месяца»; пока зарплата не настроена — «Настройте зарплату», ведёт в мастер); в форме схемы — «День аванса». **Ступени в «Ставках и ступенях»:** пока версий нет — «Без ступеней», поля порогов пустые с подсказками «например, 101 / 151» (`RateRules.tierDraft` теперь `enabled = false`, `thresholdText`). **Первый запуск:** места и типы предложены, но не отмечены, текст «Отметьте, где вы работаете и какие тренировки ведёте…». **Запреты клуба:** в «Календаре» один список «Запреты» (только `scope = COACH`), `ZoneLists.club` убран. **Тексты:** «100 % по ставкам одной выплатой», «С неё считается зарплата», в админке «всё 100 % одной выплатой», «ФИО, день зарплаты, совместное ведение групп», «Как вы зовёте коллегу, например «Аня»». Тесты: server 90, data 258, domain 643, ui 245 (новые `wizardWithExampleRates`, `wizardWithOwnRates`, `profilePayDayFromMonth`, `exampleRatesAndOwnRatesWin`, `daysFromFields`). **Изменено в ТЗ:** 3.3 (сетка убрана, места и типы не отмечены, ступени без шаблона), 4.11 (дни выплат свои), 5.16 (Профиль, Ставки, Календарь, абзац 5.3а), 5.18 (шаг 3 первого запуска, новый мастер). **Проверка Дмитрия на телефоне:** у вас зарплата уже настроена — мастер не откроется; в «Профиле» вместо «Категории» строка «День зарплаты · 10-го числа следующего месяца», в форме схемы — «День аванса 25»; в «Календаре» один список «Запреты». Мастер и первый запуск целиком видны на чистой установке (второй телефон или эмулятор). **Следующий — 5.3б «Знакомство с приложением»** (сначала макет на согласование).

Шаг **5.3 «Сервер в админке»** выполнен 28.10.2026 (решение Дмитрия 28.10.2026; ТЗ 5.17, 7.5, 11.5). **Раздела «Клуб» в приложении нет и не будет:** общих мест, запретов клуба, сетки ставок и ступеней клуба нет — каждый тренер настраивает места, запреты и ставки сам, поэтому не нужен и «Шаблон клуба». Прежний 5.3 вычеркнут, на его месте — строка «Сервер» на главной странице `/admin` над тренерами: «Сервер 0.1.N · диск 7,4 из 19,6 ГБ (38 %) · копия базы сегодня 03:30» (`AdminFormat.server`, `ServerStatus`, `BackupMark` в domain; `ServerState` на сервере читает диск `/` и файл `backup-status`, его путь — `TRENER_BACKUP_STATUS`, по умолчанию `/var/lib/trener/backup-status`). Цветом ошибки (`.msg`) — копия с ошибкой («копия базы не сделана сегодня 03:31 — шифрование»), копии нет 36 часов и больше («— новой нет больше суток»), копий ещё не было, диск занят на 85 % и больше. У удачной копии подробности (имена файлов) не показываются. База телефона (15) и таблицы сервера не менялись, приложение не менялось. Тесты: `AdminFormatTest` (три новых), `ServerStateTest`, `AdminSiteTest.serverLineShowsBackup`, `serverLineWithoutBackups`, `ServerConfigTest`. **Изменено в ТЗ:** 5.17, 7.5, 11.5 (критерий «запрет клуба» заменён), 5.5 («Для всего клуба» не делается). **В плане** добавлены по решению Дмитрия 28.10.2026 (подготовка к показу коллегам): **5.3а «Приложение для любого тренера»** — без названий и цифр одного клуба, категории тренера нет, свои ставки по типам с датой «с какого числа», при первой настройке «Взять ставки-пример и поправить» / «Вписать свои», пороги ступеней и дни выплат — поля с примером, места и типы первого запуска не отмечены заранее, убрать остатки запретов клуба (`scope = CLUB`, список «Запреты клуба», `ClubRateGrid` → пример); **5.3б «Знакомство с приложением»** — 6 остановок с действиями: календарь, карточка тренировки («Проведено» ставится само, «Отменить» и правило списания; дневник не показывается — по умолчанию выключен), клиенты, «Главная», «Зарплата», резервная копия (папка в телефоне и копия на сервере; облако не упоминать — Дмитрий не смог выбрать облачную папку на своём телефоне), «Пропустить» и повтор из «Ещё»; сначала макет. Это меняет 5.20 («подсказки вместо обучения») — поправить там же. Проверка в коде 28.10: имён Дмитрия и Лены в текстах экранов нет (только в комментариях и подсказке «Как вы зовёте коллегу: «Лена»» — заменить в 5.3а); специфика клуба — `ClubRateGrid` (ставки по категориям), `Reference.defaultPlaces` (ББ, ДБ, Зал), типы «Грудничковое / Гидрореабилитация / Кинезио», ступени 101 / 151, аванс 25-го и выплата 10-го. **Проверка Дмитрия:** после выкладки открыть `https://trener.planovo-app.ru/admin` — над тренерами строка «Сервер …» с сегодняшней копией 03:30 обычным цветом. 5.3а выполнен — выше.

Шаг **3.16 «Окна пунктов «Нужно сделать»»** выполнен 28.10.2026 (просьба Дмитрия 28.10: нажатие на пункт открывало карточку первого клиента — непонятно, что делать; макет `home-todo/nuzhno-sdelat-spiski.png` в папке проекта, «газ» 28.10; ТЗ 5.2). «Уточнить, придёт ли», «Клиенты без записи», «Не ходят в группу», «СПТ ждут покупки» открывают окно поверх «Главной» (`ui/home/TodoPanels.kt`, `TodoListPanel`): пояснение на сером фоне (`TodoListFormat`), список с подробностями и кнопками, сделанный уходит, пустой список закрывает окно. Списки читаются в окне, пока оно открыто. «Без записи» — те же карточки, что в «Клиентах» (`FollowupCard`, `FollowupPause` вынесены из `FollowupList`), «Не ходят в группу» — `AbsentList` карточки группы (стал `internal`, группа под именем), «СПТ» — `SptPurchasePanel`; окна поверх окна рисуются рядом (`overlay`), внутри прокрутки они не измеряются. **База версии 15** (`Migration14To15`, `participation.confirmedStart` — на какое начало тренировки клиент ответил «Придёт»; `SyncRules.SCHEMA_VERSION` = 15) — сервер со старой версией не обменивается, пока не обновится. `ConfirmVisit` и `SptWaiting` дополнены (тип, место, надёжность, доплата, телефон). Тесты: `HomeUiTest.confirmTodoOpensListComingAndNotComing`, `GroupsUiTest.absentTodoOpensListAndLeaveClearsIt`, `SptUiTest.homeTodoOpensListAndPurchaseCloses`, `TodoListFormatTest`, `MigrationTest.version14KeepsParticipationsUnconfirmed`. **Изменено в ТЗ:** 5.2. **Проверка на телефоне:** нажать каждый из четырёх пунктов — окно с пояснением и всеми людьми; «Придёт» убирает клиента, «Не придёт» открывает отмену; последний сделанный — окно закрылось, пункт ушёл. **3.16а** (тот же день): окнами стали «Без дневника» («Заполнить» — дневник), «Группа без отметки» («Отметить, кто пришёл» — карточка группы) и «Удалить данные клиента» («Открыть карточку»: удаление необратимо, поэтому только в карточке с вводом фамилии); для последнего `ConsentDue` идёт из `App` в `HomeScreen(consents)`. «Освободилось время» и «Пора записать» оставлены в «Клиенты» → «Без записи» (там поиск времени и форма ожидания). Тесты: `DiaryUiTest`, `HomeUiTest.unmarkedGroupIsTodoUntilAllCame`, `CabinetUiTest.revokedConsent…` переведены на окна, `TodoListFormatTest.diaryGroupsConsents`. База не менялась (15). **Проверка на телефоне:** все семь пунктов открывают окно. **Дмитрий проверил 0.1.377 на телефоне 28.10.2026: «всё ок, пока устраивает».**

Шаг **3.15а «Новая структура меню «Ещё»»** выполнен 28.10.2026 (просьба Дмитрия 27.10, «газ» 27–28.10; ТЗ 5.1, 5.16). «Ещё» — один экран без пункта «Настройки»: группы «Работа» (Группы, Свободные слоты, Сверки, Отпуск), «Как я работаю» (Профиль, Места и типы, Ставки и ступени, Коллеги, Календарь, Дневник и напоминания, Кабинеты родителей), «Данные» (Аккаунт, Резервная копия, Выгрузки); под каждым пунктом — пояснение (`MoreFormat`). Код: `MoreItem` с группой, пояснением и тегом (у бывших строк «Настроек» теги прежние), видимость «Коллег», «Кабинетов», «Аккаунта», копии и выгрузок — в `SectionScreen`; `SettingsHome` удалён, у корневых экранов настроек «Назад» теперь `null` на разложенном; `DataSettingsScreen(part = SERVER / BACKUP / EXPORTS)`; «Отпуск» — `CalendarSettingsScreen(vacation = true)` по маршруту `settings/vacation`; новые значки Person, LocationOn, CurrencyRuble, Handshake, Notifications, Cloud, Save, Download. «Сделать копию» с «Главной» открывает «Резервную копию», «Ставки» из «Зарплаты» — «Ставки и ступени» сразу. База (14) и сервер не менялись. Тест: `MoreMenuUiTest`, остальные тесты переведены на новое меню. **Изменено в ТЗ:** 5.1, 5.16. **Проверка на телефоне:** «Ещё» — три группы с пояснениями, «Настроек» нет; «Отпуск» открывает «Отпуск с … по …», в «Календаре» его больше нет; «Аккаунт», «Резервная копия», «Выгрузки» — отдельные экраны; на разложенном Fold справа открытый пункт без «Назад».

Шаг **5.1в «iPhone: TestFlight из GitHub»** (просьба Дмитрия 28.10.2026: обновлять iPhone без Mac): workflow «iPhone» (`.github/workflows/ios.yml`) — после push в `main` с правками `shared/`, `iosApp/` или Gradle собирает архив на `macos-latest` (Xcode последний стабильный, Java 21, Gradle с памятью 5 ГБ) и выгружает в TestFlight; подпись автоматическая по ключу App Store Connect API с ролью «Администратор», сертификаты не экспортируются. Первый запуск 28.10.2026 с ключом «Менеджер приложения» (`3C74XHNM3W`): архив в GitHub собрался, выгрузка — «Cloud signing permission error» (облачная подпись для App Store — только у «Администратора»); Дмитрий завёл ключ «Администратор» и сменил `ASC_KEY_ID` и `ASC_KEY_P8`; второй запуск 28.10.2026 (вручную, Run workflow) — **сборка 0.1.0 (339) выгружена в TestFlight**, шаг 5.1в закрыт. Ключ «Менеджер приложения» для сборки больше не нужен. Секреты `ASC_KEY_ID`, `ASC_ISSUER_ID`, `ASC_KEY_P8` задаёт Дмитрий; без них сборка пропускается с отметкой. Машины Mac для открытого репозитория бесплатные.

**Для 5.1в (TestFlight из Actions), 27.10.2026:** Дмитрий создал ключ App Store Connect API с ролью «Менеджер приложения» (Key ID `3C74XHNM3W`) и кладёт в секреты GitHub `personalka`: `ASC_KEY_ID`, `ASC_ISSUER_ID`, `ASC_KEY_P8` (содержимое файла .p8 целиком). Второй ключ с ролью «Разработчик» (`U2QLLDW85N`) не нужен — Дмитрию предложено его отозвать.

Шаг **5.1б «TestFlight»** начат 28.10.2026: Дмитрий создал приложение «Персоналка» (`com.akenory.personalka`, SKU `personalka`) в App Store Connect, сборка **0.1.0 (333)** собрана и выгружена из Mac (`iosApp/README.md`, «TestFlight»). Осталось: Дмитрий ставит её через TestFlight на свой iPhone и проверяет без сервера (первый запуск, тренировка, копия, уведомление, быстрый ввод в дневнике и поиске) — после этого галочка 5.1б.

Шаг **5.1 «Сборка для iPhone: симулятор»** выполнен 27.10.2026 на Mac Дмитрия (Remote Control, папка «Загрузки/iOS Personalka/personalka»): у `shared/domain`, `shared/data`, `shared/ui` есть цели iOS, проект Xcode `iosApp` (пакет `com.akenory.personalka`, на экране — «Персоналка») собирается, приложение открывается в симуляторе iPhone 17 Pro (iOS 26.5) и работает в режиме «Только телефон»: первый запуск, календарь, форма тренировки, настройки, копия (zip проверен `unzip -t`), окно «Поделиться», разрешение на уведомления. Шаг больше двух часов — **TestFlight выделен в 5.1б** (нужно приложение `com.akenory.personalka` в App Store Connect — см. «Шаг 5.1 подробно»). Android не менялся, кроме общего кода напоминаний (`Reminders.upcoming`) и одной строки «Ставок». ТЗ не менялось. Дальше — **5.1б** (когда Дмитрий создаст приложение в App Store Connect) или **3.15а**.

**Курсор на iPhone (опыт Planovo, вопрос Дмитрия 27.10.2026) — сделано в 5.1:** поля `Field` (`ui/components/Controls.kt`) и поиск (`SearchField` в `ClientList.kt`) держат текст и курсор сами (`ui/components/HeldText.kt`, `rememberHeldText`, как `WriteField` Planovo): пока печатают, запоздавший текст экрана поле не сбрасывает; текст экрана берётся, когда он новый снаружи или экран поправил ввод (обрезал) — через 400 мс после последней буквы. Тест `HeldTextUiTest` (буквы по порядку при ответе экрана на кадр позже — без правки падает; поправка и очистка снаружи видны). Проверить на iPhone (5.1б): дневник, заметка клиента, поиск — быстро напечатать «Привет».

Шаг **4.4 «Приёмка этапа 4»** закрыт 27.10.2026 по слову Дмитрия: критерии [ТЗ 11.4](docs/tz/11.4.md) отмечены без отдельного прогона по списку и без месяца сверок — что он заметит в работе, исправляем отдельными правками. Дальше — **5.1 «Сборка для iPhone»** на его Mac (Remote Control), потом **3.15а** (новая структура «Ещё»: «газ» Дмитрия 27.10.2026).

Шаг **4.3б «Время начала по помещениям»** выполнен 27.10.2026 (просьба Дмитрия к «Свободным слотам»; ТЗ 4.13, 5.13): вместо промежутков «07:00–09:00» экран и текст для клиента показывают время начала занятий — только в :00 и :30, отдельно по каждому помещению: «ББ:», под ним «Вторник (27.10.2026): 7.00 7.30 8.00 11.00 …». Тренировка в 9:00 — предлагается 7.00 7.30 8.00 (с длительностью 50 мин). Нажатие на время — тренировка на него в этом помещении. К периоду (неделя, 2 недели, месяц) добавлены «Свои даты» и строка «С … По …» с календарём; помещение выбирается как раньше («Все» или одно). «ждёт: Петров К.» — под днём. База и сервер не менялись. **Изменено в ТЗ:** 4.13, 5.13. Проверка на телефоне — «Шаг 4.3б подробно».

Шаг **3.15 «Понятные подписи в «Дневник и напоминания»»** выполнен 27.10.2026 (просьба Дмитрия: «другой пользователь вообще не поймёт»; ТЗ 5.16, 5.19, 4.15). Только тексты в `ReminderFormat` и одна подпись в `ReminderSettings`: свёрнутая строка «Дополнительно» → «Другие уведомления»; «Дневник сразу» → «Дневник сразу после тренировки», «Группа сразу» → «Отметить группу сразу», «План на день» → «План на день утром» — в подписях прямо «Уведомление через 15 минут…/в 07:00…» и «Без него напомнит только вечерняя сводка». У «Клиентов без записи» появилась подпись, чипы срока — «Был на тренировке за последние» (прежнее «Нет записи дальше чем на» описывало правило 4.15 неверно: N — давность последней тренировки, а не дальность записи). Поправлены подписи «Вести дневник», «Вечерняя сводка», «Аванс». Заголовки и тексты самих уведомлений не менялись. База (14) и сервер не менялись. **Изменено в ТЗ:** 5.16, 5.19. **Проверка на телефоне:** «Ещё → Настройки → Дневник и напоминания» — новые подписи, строка «Другие уведомления» раскрывается. **Следующий шаг по этой просьбе:** новая структура меню «Ещё» — предложена Дмитрию с макетом, ждёт его «газ» (шаг 3.15а после одобрения).

Шаг **5.2г «Виды оплаты — только из админки»** выполнен 27.10.2026 (просьба Дмитрия; ТЗ 4.11, 4.8, 1.5). Возможность «Официально с налогом 6,5 %» в админке (по умолчанию выключена у всех) теперь открывает виды оплаты целиком. Выключена или нет входа в аккаунт — в приложении о них ни слова: нет строки «Схема выплат» в «Профиле» (раньше оставалась при старой схеме), нет выбора схемы коллеги и строки схемы в «Коллегах», нет «вся сумма, без аванса» под «Начислено клубом» и «как у вас» во «Взаиморасчёте»; поле плана — «Сколько заработать, ₽», пояснение доплаты — «С неё считается выплата 10-го»; аванса и пункта «Введите сумму аванса» нет. Расчёт — «100 % 10-го» и для своей схемы, и для коллег (`SalarySetupRules.payTypes`, `plain`; `SalaryRepository` получает `payTypes` из аккаунта — `AccountRepository.payTypes`, так же лист «Год» выгрузки). Сохранённые версии схем не стираются: откроют возможность — вернутся. У Дмитрия (администратор) открыто всё — у него ничего не меняется, пока он не снимет галочку себе. **Важно:** без входа в аккаунт виды оплаты закрыты — если Дмитрий выйдет из аккаунта, зарплата покажется «100 % 10-го», после входа вернётся. База телефона не менялась (версия 12), сервер не менялся. Тесты: `SalarySetupTest` (payTypes, plain), `SalaryRepositoryTest.withoutPayTypesEverythingIsPlain`, `CoCoachingUiTest` (без видов оплаты выбора схемы нет; с открытыми — есть). **Изменено в ТЗ:** 4.11, 4.8, 1.5. **Проверка Дмитрия:** у себя — всё как было; у коллеги без галочки — в «Профиле» нет «Схемы выплат», в «Коллегах» нет схемы, в «Зарплате → Выплаты» нет налога и аванса; поставить ему галочку в админке → после обмена выбор появился.

Шаги **3.14а «Выключатель надёжности и блоки календаря»** и **3.14б «Надёжность в группах»** выполнены 27.10.2026 (просьба Дмитрия; ТЗ 4.18, 5.3, 5.4, 5.10, 5.16). **База версии 14** (`Migration13To14`, `coach_settings.reliabilityEnabled`, `SyncRules.SCHEMA_VERSION` = 14) — телефон с версией 14 и сервер со старой не обмениваются, пока сервер не обновится (выкладка идёт сама после зелёной сборки `main`). Следующая новая версия базы — 15. Подробно — «Шаг 3.14а–б подробно». Следующий по плану — 5.3 «Раздел „Клуб“».

Шаг **3.9щ «Прогноз месяца с отменами»** выполнен 27.10.2026 (решение Дмитрия 27.10.2026 по идеям из выгрузки Excel; ТЗ 4.12, 5.12). Доля отмен — ПТ и сплиты тренера за 8 недель до сегодня: отменённые без денег (отмена со списанием оплачена — не потеря) из всех прошедших; отмены «По инициативе тренера/клуба» не считаются вовсе; меньше 10 прошедших или ни одной отмены — доли нет. Запланированные ПТ и сплиты идут в прогноз со скидкой на долю (деньги и счётчик ступени), ступень прогноза — по ожидаемому счётчику. **Группы и мини-группы — как раньше, средним пришедших:** в среднем отмены детей уже есть, вторая скидка задвоила бы их (мини-группа в приложении — тип вида «Группа»). `MonthPay.forecast` теперь с отменами — его берут Главная («будет ≈ …», «Хорошо идёте / Поднажать»), «Месяц», график, «Год» и выгрузка; `MonthPay.scheduled` — по расписанию (из него «Ещё N ПТ сверх расписания дадут …»; «Если всё пройдёт по расписанию» в «Выплатах» и полоса ступени не менялись). «До плана не хватает … — это K ПТ» — от прогноза с отменами, добавочные ПТ тоже со скидкой. В «Месяце» под прогнозом — «по расписанию ≈ …, обычно отменяется N %», под «Заработано» — «Работа: N ч в неделю, ≈ … ₽ за час» (проведённые, что вёл сам или вместе с коллегой, пересечения — один раз; на дни месяца по сегодня). `PayTraining.byUs` — отменена по инициативе тренера или клуба. База не менялась (версия 12). Тесты: `CancelsTest`, `SalaryMonthUiTest.forecastWithCancelsAndWorkHours`. **Изменено в ТЗ:** 4.12, 5.12. **Проверка Дмитрия:** «Зарплата → Месяц» — прогноз ниже прежнего, под ним «по расписанию ≈ …, обычно отменяется N %» (N похож на правду за последние 2 месяца), строка «Работа: … ч в неделю»; на Главной «будет ≈ …» — та же цифра, что прогноз в «Месяце».

Шаг **3.14 «Надёжность клиента»** выполнен 27.10.2026 (решение Дмитрия 27.10.2026; ТЗ 4.18 — новый подраздел, 5.9, 5.4, 5.2). Надёжность = проведено ÷ (проведено + отменено) за последние 50 ПТ, сплитов и мини-групп клиента; отмены тренера и клуба не считаются; меньше 5 — «новый»; от 90 % зелёный, 75–89 % жёлтый, ниже — красный. Видна в карточке клиента, у запланированной тренировки и пунктом «Уточнить, придёт ли» на «Главной». Только тренеру. База не менялась (версия 13). Подробно — «Шаг 3.14 подробно». **Изменено в ТЗ:** 4.18 (новый), 4.md, 5.2, 5.4, 5.9. Следующий по плану — 5.3 «Раздел „Клуб“».

**5.2в, поправка 27.10.2026:** на телефоне Дмитрия (браузер Samsung) после входа в админку — заглушка «Страница недоступна»: на ответ 401 с нашей страницей браузер показывает свою. Все страницы админки теперь отвечают 200, что не так — пишет сама страница («Неверная почта или пароль»).

Шаг **5.2в «Админка: возможности тренеров»** выполнен 27.10.2026 (решение Дмитрия 27.10.2026; ТЗ 1.5, 5.17, 7.1). В админке у каждого тренера строка «Открыто: …», имя — ссылка на его страницу: галочка и «Открыто до» у «Официально с налогом 6,5 %», «Кабинетов родителей», «Копии на сервере», «Сохранить» заменяет все разом (неверная дата — «Проверьте дату», ничего не сохранено). Блок **«Новым тренерам по умолчанию»** (таблица `feature_default`): сейчас «Копия на сервере» — решение Дмитрия; миграция сервера **V7** открыла копию и всем, кто уже зарегистрирован. **Администратор регулирует и себя:** пока он ни разу не сохранил свои возможности, у него открыто всё (как раньше), после — только отмеченное (`coach.features_set`). Каждое сохранение пишется в журнал («Лена · Кабинеты родителей до 31.12.2026»). **Из приложения убран «Ещё → Клуб → Тренеры»** (экран, запросы и тест); в приложении нет ни одного переключателя возможностей — только то, что открыто, видно. `/api/v1/admin/*` на сервере оставлены. База телефона не менялась (версия 12). Тесты: `AdminSiteTest.featuresAreSwitchedInAdmin`, `AdminFormatTest`; тесты, где тренеру нужна закрытая копия, теперь снимают её сами. Картинка страниц — `admin/adminka-5.2b-5.2v.png` в файлах проекта. **Изменено в ТЗ:** 1.5, 5.17, 7.1. **Проверка Дмитрия:** админка → «Лена»/коллега → снять «Копию на сервере» → у коллеги после обмена пропадает обмен; себе — оставить все три галочки и «Сохранить» (иначе пропадут кабинеты и 6,5 %). **Следующий — 5.3 «Раздел „Клуб“»** (5.1 ждёт Mac).

Шаг **5.2б «Админка на сайте: вход и тренеры»** выполнен 27.10.2026 (решение Дмитрия 27.10.2026: настройки тренеров — в админке на сайте, в приложении их не должно быть; шаг 5.2а заменён шагами 5.2б и 5.2в; ТЗ 1.5, 5.17, 7.1, 7.3). На сервере страница **`/admin`** (kotlinx.html, без JavaScript, стили кабинета + `/admin.css`): вход почтой и паролем администратора, затем **код из письма** («Код входа в админку: 123456»); тренер с верным паролем получает то же «Неверная почта или пароль», что и посторонний, письма нет. Сессия — cookie `adm` на 12 часов (`HttpOnly; Secure; SameSite=Strict; Path=/admin`), не продлевается; каждая форма несёт поле `csrf` сессии. Администратор — только почта из `TRENER_ADMIN_EMAIL`: убрали почту из настроек — прежняя сессия больше не пускает. После входа — «Тренеры · N» строками как в приложении (`ClubFormat`), «Приостановить» / «Возобновить» (у администратора кнопки нет и через адрес не приостановить), **журнал**: входы с IP, выходы, приостановки. Пределы — те же попытки входа (5 в минуту на почту и IP), 5 попыток кода, 30 запросов в минуту с IP. Новое: `AdminSite.kt`, `AdminHtml.kt`, `AdminFormat` (domain), письмо `Letters.admin`, цель кода `admin`, миграция сервера **V6** (`admin_session`, `admin_log`); `robots.txt` запрещает `/admin`. База телефона не менялась (версия 12), приложение не менялось. Тесты: `AdminSiteTest` (5), `AdminFormatTest`. **Изменено в ТЗ:** 1.5, 5.17, 7.1. **Решение Дмитрия 27.10.2026:** новому тренеру «Копия на сервере» открыта сразу (вопрос 5.2а о платности закрыт), «Кабинеты» и «С налогом 6,5 %» — по умолчанию закрыты; делается в 5.2в. **Проверка Дмитрия:** после выкладки сервера открыть `https://trener.planovo-app.ru/admin` с компьютера или телефона → почта и пароль от приложения → код из письма → список тренеров и строка «Вход в админку» в журнале; «Выйти» возвращает ко входу. **Следующий — 5.2в «Админка: возможности тренеров»** (переключатели с датой «до», умолчания, возможности администратора строками, «Клуб → Тренеры» уходит из приложения).

Шаг **3.9ш «Тренировки в истории кабинета свёрнуты»** выполнен 27.10.2026 (просьба Дмитрия, ТЗ 6.3): в «Истории» кабинета каждая прошедшая тренировка — строка «дата · время» и метка статуса со стрелкой; нажатие раскрывает тип · место, план, факт, поведение или причину отмены (`<details class="tr">`, без JavaScript). «Ближайшие» не менялись. Только сервер; приложение и база не менялись. Макет `docs/mockups/cabinet/KbCabinet.png` показывает раскрытые — верно ТЗ. **Изменено в ТЗ:** 6.3. **Проверка Дмитрия:** «Кабинет → Как видит родитель» — в «Истории» тренировки свёрнуты, по нажатию раскрываются.

Шаг **3.9ч «Разрешение на фоновый обмен»** выполнен 27.10.2026 — настоящая причина вылета из 3.9ц: окно ошибки на телефоне Дмитрия (0.1.339) показало `SecurityException: android.permission.ACCESS_NETWORK_STATE required for jobs with a connectivity constraint` в `SyncJob.schedule`. Когда сервер подключается, приложение ставит фоновую задачу обмена с условием «есть сеть», а в манифесте не было `ACCESS_NETWORK_STATE` — Android отказывал, и это роняло приложение при каждом запуске (сервер подключён — задача ставится на старте). Разрешение добавлено (обычное, без вопроса пользователю), `schedule` больше не роняет приложение при отказе системы. База не менялась.

Шаг **3.9ц «Обмен с сервером не роняет приложение»** выполнен 27.10.2026 (сообщение Дмитрия: «Кабинет → Как видит родитель» дал ошибку, и приложение перестало открываться). Причина: обмен (`SyncRepository.exchange`) ловил только ошибки сети и сервера, а сбой в самом телефоне (запись пришедшей страницы в базу и т. п.) улетал из корутины приложения и ронял процесс; сервер подключён, обмен идёт сразу при запуске — поэтому падал каждый запуск. Теперь: такой сбой — `SyncProblem.FAILED`, страница откатывается целиком, номер получения не сдвигается, текст ошибки (`SyncState.error`) виден в «Настройки → Данные → Сервер»; `SyncRunner` и корутины приложения тоже не роняют процесс; любой вылет записывается в `last-crash.txt`, и следующий запуск сначала показывает окно «Прошлый раз приложение закрылось с ошибкой» с «Скопировать текст ошибки» и «Продолжить». База не менялась (данные телефона не трогались). **Открыто:** настоящая причина сбоя обмена у Дмитрия неизвестна — нужен текст ошибки с его телефона (окно при запуске или строка под «Сервером»), по нему — отдельная правка.

Шаг **3.9х «Напомнить с» в листе ожидания** выполнен 27.10.2026 (просьба Дмитрия: клиенты уезжают на две недели или месяц — отложить их до дня, с которого напомнить записать, до этого можно скрыть, комментарий остаётся; ТЗ 4.16, 5.8, 5.2). Расширен лист «Ждут время», нового списка нет: в форме «+ В ожидание» / «Изменить» — «Напомнить с» («Сразу» или день) и чип «Скрыть до этого дня». До дня строка в конце с пометкой «напомнить с 10.11» (или скрыта под «Скрыты до своего дня: N»), время ей не ищется; с этого дня — «Пора записать · с 10.11», пункт «Пора записать» на «Главной» и в вечерней сводке, пока не нажали «Написал» или не записали. База — **версия 13** (`wait_entry.remindFrom`, `hideUntilRemind`). **Изменено в ТЗ:** 4.16. Проверка на телефоне — «Шаг 3.9х подробно».

Шаг **3.9ф «Идущая тренировка на „Главной“»** выполнен 27.10.2026 (просьба Дмитрия: на тренировке посматривать, что сейчас отрабатывать с клиентом; ТЗ 5.2). «Ближайшая» показывает идущую тренировку и её план — «Сейчас · 15:00–15:50», справа «до конца 10 мин», кнопки «Проведено» и «Дневник» как прежде, — пока она не закончилась или её не отметили; потом и если идущей нет — следующую. Раньше идущая ПТ сразу уступала место следующей. База не менялась. Остальное из того же сообщения — состав групп списком (3.9т, готов) и «Не ходят в группу 30 дней» (3.9у, готов). Подробно — «Шаг 3.9ф подробно».

Шаг **3.9т «Состав группы — просто список»** выполнен 27.10.2026 (просьба Дмитрия: добавлять в группу без начального числа и без «исключить с даты» — только добавить или убрать; ТЗ 5.10). «+ В состав» — без поля даты; в строках состава нет дат; нажатие на ребёнка — «Убрать из группы» с «Отменить»; окна дат, «Добавлен по ошибке» и раздела «Ушли» нет. Даты в базе ставит приложение (добавили — с сегодня, убрали — последний день вчера), поэтому прошедшие тренировки и дети «на раз» считаются как прежде. База не менялась. **Изменено в ТЗ:** 5.10. Проверка на телефоне — «Шаг 3.9т подробно». **Следующий — 3.9у «Не ходят в группу 30 дней»** (вторая часть той же просьбы).

Шаг **3.9у «Не ходят в группу 30 дней»** выполнен 27.10.2026 (вторая часть просьбы Дмитрия о группах; ТЗ 5.10, 5.2, 3.5). Ребёнок в составе, который 30 дней и больше не был на группе (а она проходила), — в карточке группы в блоке «Не ходят 30 дней» с «не была с 19.09» и кнопками «В архив», «Убрать из группы», «Оставить» (у всех — «Отменить»). «Оставить» — спросить ещё раз через 30 дней, после второго — больше никогда. На «Главной» — пункт «Не ходят в группу» в «Нужно сделать». **База — версия 12** (`group_member.absenceKeptOn`, `absenceKeeps`), составы при обновлении не меняются; сервер выкладывается сам после сборки `main`. **Изменено в ТЗ:** 5.10, 5.2, 3.5. Проверка на телефоне — «Шаг 3.9у подробно». **Следующий** — по очереди Дмитрия; 5.1 (iPhone) ждёт Mac, 5.2а — решения о платности.

Шаг **3.9т «Состав группы — просто список»** выполнен 27.10.2026 (просьба Дмитрия: добавлять в группу без начального числа и без «исключить с даты» — только добавить или убрать; ТЗ 5.10). «+ В состав» — без поля даты; в строках состава нет дат; нажатие на ребёнка — «Убрать из группы» с «Отменить»; окна дат, «Добавлен по ошибке» и раздела «Ушли» нет. Даты в базе ставит приложение (добавили — с сегодня, убрали — последний день вчера), поэтому прошедшие тренировки и дети «на раз» считаются как прежде. База не менялась. **Изменено в ТЗ:** 5.10. Проверка на телефоне — «Шаг 3.9т подробно». Следующий — 3.9у (сделан).

Шаг **3.9с «Акцент на деньгах на „Главной“»** выполнен 27.10.2026 (просьба Дмитрия: открыв приложение, сразу видеть, идёт ли месяц по плану и на какой ступени бонусов; из трёх вариантов выбрал «Заряженную полосу»; ТЗ 5.2). В «Деньгах» у заголовка — плашка ступени: «Ступень 1 · до бонуса 61 ПТ», «⚡ Ступень 2 · бонус», «⚡⚡ Ступень 3 · максимум». Полоса плана со 101-й ПТ зелёная, со 151-й — с косыми штрихами. Под полосой оценка с точкой: «Хорошо идёте: прогноз 105 % плана», «План выполнен: 104 %» или янтарная «Поднажать: до плана ещё 20 ПТ». Строка ступени под линией и «60 % плана · прогноз 97 %» убраны. Колонки «Сегодня» / «За месяц», ПТ и отмены не менялись. Оранжевый не добавлен. База и сервер не менялись. **Изменено в ТЗ:** 5.2. Проверка на телефоне — «Шаг 3.9с подробно».

Шаг **3.9р «Дни рождения клиентов»** выполнен 27.10.2026 (просьба Дмитрия: видеть, у кого из клиентов сегодня ДР, и значок торта на тренировке в день рождения; ТЗ 5.2, 5.3, 5.4). На «Главной» между «Ближайшей» и «Нужно сделать» — блок **«День рождения сегодня»** с тортом: строки «Ковалёв Артём · 9 лет» (сколько исполняется), по фамилии, только занимающиеся; нажатие открывает карточку клиента. Нет именинников — блока нет (10.7); в счётчик дел он не входит: это не дело, которое можно закрыть. На блоке календаря и в строках «Месяца» и «Списка» — **торт** основным цветом, если у кого-то из записанных клиентов (не отменившего себя) в этот день ДР; по важности — после точки «нет дневника», до «слоёв» и галочки, поэтому на низком блоке виден и у проведённой. В карточке тренировки — строка «День рождения · Ковалёв А. · 9 лет». У отменённой тренировки торта нет. Родившийся 29.02 в невисокосный год — 01.03 (в этот день возраст и прибавляется). Оранжевый не используется. База и сервер не менялись. **Изменено в ТЗ:** 5.2, 5.3, 5.4. Проверка на телефоне — «Шаг 3.9р подробно».

Шаг **3.13а «Аватарки по возрасту и тренеру»** выполнен 27.10.2026 (просьба Дмитрия; ТЗ 5.8, 5.16). Рисованных аватарок больше, и они заметно различаются: малыш до 3 лет (соска, крупное лицо), ребёнок 4–11 (улыбка во весь рот), подросток 12–17 (очки на шапочке, веснушки), взрослый 18+ (вытянутое лицо), с 60 — очки и седина. Пол виден: у мальчиков и мужчин — уши и виски, у девочек и женщин — бант (малышка), хвостики, хвост или длинные волосы, ресницы. Тренер — в кепке с надписью «ТРЕНЕР» и футболке (свисток убран по просьбе Дмитрия: не читался), мужчина или женщина по отчеству и фамилии. **База не менялась.** Подробно и что проверить на телефоне — «Шаг 3.13а подробно».

Шаг **4.3а «Слоты по помещениям»** выполнен 27.10.2026 (просьба Дмитрия: «Свободные слоты» не учитывали запреты из расписания; ТЗ 4.13, 5.13). Причина: при «Любом» месте время считалось закрытым, только если запрет стоит во всех бассейнах сразу, — запрет одного ДБ не мешал, ведь «можно в ББ». Теперь место «Все» ищет окна в каждом помещении отдельно, со своими запретами (запрет «на все места» закрывает каждое), и под днём — строка на помещение: «ББ 07:00–10:00, 11:00–23:00», «ДБ 11:00–23:00». Нажатие на окно ставит тренировку в его помещение, «ждёт» — только у записей этого помещения (или любого), в тексте для клиента — «Ср 21.10: ББ …; ДБ …». Выбранное одно помещение — как было. База и сервер не менялись. **Изменено в ТЗ:** 4.13, 5.13. Проверка на телефоне — «Шаг 4.3а подробно».

Шаг **5.2 «Коллеги»** выполнен 26.10.2026 (очередь Дмитрия 26.10.2026: 4.3 → 5.1 → 5.2; ТЗ 1.5, 5.17, 7.3, 7.1). У администратора в «Ещё» появился пункт **«Клуб»**, в нём — **«Тренеры»**: все, кто зарегистрировался на сервере, — имя, почта, последний обмен («Обмен сегодня», «Обмен чт 22.10»), число открытых кабинетов, «Почта не подтверждена» или «Доступ приостановлен». Нажатие на коллегу — «Приостановить» / «Возобновить»: у приостановленного стоят синхронизация и кабинеты его клиентов, войти с нового телефона нельзя, данные в его телефоне и на сервере не трогаются; в его «Аккаунте» — строка «Доступ к серверу приостановлен администратором — данные в телефоне целы». Себя и других администраторов приостановить нельзя. Сервер отдаёт только аккаунты — данных коллег (клиентов, тренировок) администратор не видит. У остальных тренеров пункта «Клуб» нет. Коллега регистрируется сам (с 2.8). Сервер: `GET /api/v1/admin/coaches`, `POST /api/v1/admin/coaches/{id}/suspend` и `/resume` (ТЗ 7.1); таблицы сервера и база телефона (версия 11) не менялись. Платные возможности с датами «до» — шаг 5.2а, ждёт решения Дмитрия о платности копии. **Изменено в ТЗ:** 1.5, 5.17, 7.1. Проверка на телефоне — «Шаг 5.2 подробно». **Следующий по очереди — 5.3 «Раздел „Клуб“»** (общие места, запреты, ставки); 5.1 ждёт Mac, 5.2а — решения Дмитрия, 4.4 — приёмка Дмитрием.

Шаг **5.1а «Вход = копия на сервере»** выполнен 26.10.2026 (решение Дмитрия 26.10.2026, очередь 4.3 → 5.1 → 5.2; «5.1» прочитано как 5.1а — сборке для iPhone нужен Mac Дмитрия; ТЗ 1.5, 7.2, 7.3, 5.16, 5.18). «Подключить сервер» с галочкой больше нет: вход в аккаунт с открытой «Копией на сервере» сам включает копию, условия — одной строкой у формы входа. Пустой телефон берёт данные с сервера сам (на первом запуске — без кнопки «Загрузить данные»), телефон с данными этого аккаунта заново отправляет всю базу (копия снова полная), телефон, где сервер не подключали, выгружает свои данные или, если у аккаунта на сервере уже есть данные, предлагает «Взять данные с сервера» / «Не входить». «Выйти» сначала отправляет все правки: всё ушло — можно галочкой убрать данные с телефона, не всё — выйти можно, стереть нельзя. Вход в другой аккаунт на телефоне с чужими данными: «Убрать их и загрузить ваши?» — только если копия того аккаунта полная, иначе «войдите в … и выйдите». «Отключиться от сервера» стало «Удалить копию с сервера» (аккаунт выходит на всех телефонах). **Ограничение 2.10а снято** (повторный вход отправляет всю базу). База (версия 11) и сервер не менялись. **Платность копии (5.2а) не решалась — ждёт Дмитрия**, вопрос — в «Открытых вопросах». **Изменено в ТЗ:** 1.5, 7.2, 7.3, 5.16, 5.18. Проверка на телефоне — «Шаг 5.1а подробно». **Следующий — 5.2 «Коллеги»** (по очереди Дмитрия); 5.1 «Сборка для iPhone» ждёт Mac, 4.4 — приёмка Дмитрием.

Шаг **4.2г «Услуги и имена из 1С»** выполнен 26.10.2026 (просьба Дмитрия, ТЗ 5.14, 8.3): в «Ещё → Сверки», карточка «Отчёт 1С», появилась строка «Услуги и имена из 1С» — всё, что тренер ответил при загрузке отчёта. Услугу можно перевыбрать (тип и место), у имени — выбрать другого клиента или убрать неверную пару «Нет такого клиента». Сохранённые сверки сами не пересчитываются (в базе нет строк отчёта целиком): после правки отчёт загружается ещё раз. Имена, которые совпали с клиентом сами (точное совпадение), в списке не видны — менять там нечего. База и сервер не менялись. **Изменено в ТЗ:** 5.14. Проверка на телефоне — «Шаг 4.2г подробно». **Следующий — 5.1 «Сборка для iPhone»** (по очереди Дмитрия), 4.4 — приёмка Дмитрием.

Шаг **4.3 «Свободные слоты»** выполнен 26.10.2026 (очередь Дмитрия 26.10.2026: 4.3 → 5.1 → 5.2; ТЗ 4.13, 5.13): в «Ещё → Свободные слоты» приложение показывает свободные окна по дням — «Пн 02.11: 07:00–09:00, 10:00–14:00». Параметры: период (неделя, 2 недели, месяц), место, длительность, перерыв («до 1 ч» — только окна рядом со своими тренировками и дежурствами, без ожидания по 2 часа), а под «Дни, время, запреты» — дни недели, утро/день/вечер и три переключателя. Последние параметры запоминаются. Нажатие на окно открывает новую тренировку на его начало. «Скопировать список» и «Поделиться» дают текст для клиента без имён. Окно, которое подходит кому-то из листа ожидания, помечено «ждёт: Петров К.». Тот же экран открывается из «Зарплаты» («Найти свободные слоты» под «До плана не хватает…»), из меню вида календаря и из «⋮ → Найти время» у записи «Ждут время» — тогда дни, время, место и длительность берутся из записи, а нажатие на окно сразу записывает этого клиента. База и сервер не менялись (параметры — в настройках телефона). **Изменено в ТЗ:** 4.13, 5.13. Проверка на телефоне — «Шаг 4.3 подробно». **Следующий — 5.1 «Сборка для iPhone»** (по очереди Дмитрия), 4.4 — приёмка Дмитрием.

Шаг **4.2в «Сверка с 1С: расхождения»** выполнен 26.10.2026 — шаг 4.2 «Сверка с 1С» закончен целиком (4.2, 4.2а, 4.2б, 4.2в; ТЗ 8.3, 8.4, 5.2, 5.14). После загрузки отчёта открывается экран сверки: «Совпало N · Расхождений M» и три списка — «Только в 1С», «Только в приложении», «Статус или услуга расходятся». У пункта — «Добавить в приложение» или «Исправить в приложении», «Написал администратору», «Игнорировать». «Отправить администратору» одним нажатием собирает текст по всем пунктам для администратора («08.10 09:00, группа, Пестов Егор — был на тренировке, в 1С «Отменил». Прошу исправить») и отмечает их. На «Главной» в «Нужно сделать» — «Расхождения с 1С», «Написал администратору» напоминает о себе через 3 дня. Повторная загрузка отчёта сама закрывает исправленное. **Изменено в ТЗ:** 8.4. Проверка на телефоне — «Шаг 4.2в подробно» (вместе с 4.2б). **Следующий — 4.3 «Свободные слоты»**.

Шаг **4.2б «Сверка с 1С: загрузка»** выполнен 26.10.2026 (третья часть 4.2, ТЗ 5.14, 8.2, 8.3): в «Ещё → Сверки» появилась карточка «Отчёт 1С» с кнопкой «Загрузить отчёт» и историей сверок. PDF можно выбрать в телефоне или прислать в «Персоналку» через «Поделиться» из почты и мессенджера — приложение само откроет «Сверки». Новые услуги спрашиваются по одной («Укажите тип и место», подсказка уже выбрана), похожие имена — «Кто это?», ответ запоминается. Повторная загрузка сверяет сразу. Экрана расхождений ещё нет — пока видна сводка «Совпало N · Расхождений M». **Изменено в ТЗ:** 5.14. Проверка на телефоне — «Шаг 4.2б подробно». **Следующий — 4.2в «Сверка с 1С: расхождения»**, 3.11 ждёт Дмитрия.

Шаги **2.16 «Приёмка этапа 2»** и **3.11 «Приёмка этапа 3»** закрыты 26.10.2026 по слову Дмитрия: все проверки на телефоне за сегодняшние шаги (3.7в–3.9п, 3.12, 3.13 и исправления вне плана) прошли, ставки введены, зарплата считается правильно. Критерии [ТЗ 11.2](docs/tz/11.2.md) и [ТЗ 11.3](docs/tz/11.3.md) отмечены по его слову, отдельного прогона по списку не было — как и в 1.19. Списки «Проверить на телефоне» в разделах шагов ниже считаются пройденными. Заметка «для себя» в выгрузке Excel (3.8в, лист «Клиенты», последний столбец) остаётся — решение Дмитрия 26.10.2026, при надобности поменяем. Следующий по плану — 4.2б «Сверка с 1С: загрузка», затем 4.2в и 4.3.

Шаг **4.2а «Сверка с 1С: хранение»** выполнен 26.10.2026 (вторая часть 4.2, ТЗ 3.7, 8.3, 8.4): база версии 11 — четыре новые таблицы сверки с 1С (услуги, имена, сверки, пункты), они синхронизируются и входят в копию. Приложение умеет спросить, каких услуг и имён оно не знает, запомнить ответ один раз, сверить отчёт с тренировками из базы и сохранить пункты. Повторная загрузка того же периода обновляет ту же сверку: «Написал администратору» и «Игнорировать» сохраняются, исправленный пункт закрывается сам. Экрана ещё нет. Сервер принимает версию 11 (и 10 — от телефонов со старой сборкой). **Изменено в ТЗ:** 3.7. Проверки на телефоне у шага нет. **Следующий — 4.2б «Сверка с 1С: загрузка»**, 3.11 ждёт Дмитрия.

Шаг **4.2 «Сверка с 1С: правила»** выполнен 26.10.2026 (первая часть шага 4.2, «газ» Дмитрия на все шаги 1С по очереди, ТЗ 8.3, 8.4): приложение умеет сравнить прочитанный отчёт 1С со своими тренировками — найти клиента по фамилии и имени (сохранённая связь, точное совпадение, похожие на выбор, неизвестный), сопоставить услугу с типом и местом, подобрать каждой строке ближайшую тренировку того же клиента в тот же день в пределах 1,5 часа и найти расхождения: «Только в 1С», «Только в приложении», «Статус или услуга расходятся». На присланном отчёте за 1–17 октября три ребёнка, отмеченные пришедшими вопреки «Отменил» в 1С, дают ровно 3 расхождения, остальные 200 строк совпадают. Повторная сверка сама закрывает исправленное. Экрана ещё нет. Шаг 4.2 разделён: 4.2а — хранение (база версии 11), 4.2б — загрузка отчёта и предварительные шаги, 4.2в — экран расхождений и действия. База и сервер не менялись. **Изменено в ТЗ:** 8.3, 8.4 (уточнения шага 4.2). Проверки на телефоне у шага нет. **Следующий — 4.2а «Сверка с 1С: хранение»**, 3.11 ждёт Дмитрия.

Шаг **4.1 «Разбор PDF из 1С»** выполнен 26.10.2026 (Дмитрий прислал выгрузку 1С за октябрь и дал «газ» на этап 4 до приёмки 3.11, ТЗ 8.1, 8.2): приложение умеет прочитать PDF «Отчет по тренировкам» прямо на телефоне — ФИО тренера, период, каждую строку (дата и время, услуга, название услуги, клиент, статус, количество, стоимость) и сверить число строк с «Итого». Выгрузка за 1–25 октября читается целиком: 9 страниц, 289 строк, 281 «Пришел», 7 «Отменил», 1 «Не пришел», сумма 406 510 ₽ — как в итогах отчёта. Экрана ещё нет — карточка «Отчёт 1С» в «Сверках» и само сопоставление будут на шаге 4.2. База и сервер не менялись. **Изменено в ТЗ:** 8.1, 8.2, 8.4 (пример — с придуманным именем). Проверки на телефоне у шага нет. **Следующий — 4.2 «Сверка с 1С»** (Дмитрий разрешил делать подряд), 3.11 ждёт Дмитрия.

Шаг **3.9п «Цвета плашки «кто ведёт»»** выполнен 26.10.2026 (просьба Дмитрия к 3.9л, ТЗ 5.3, 10.4): с совместным ведением плашка «кто ведёт» теперь у каждой группы и своим цветом — своя «Один» зелёная, своя «Вдвоём · Лена» янтарная, группа коллеги («Вдвоём · числится Лена», «Один · числится Лена») пурпурная, «Ведёт Лена» (тренера на ней нет) сланцевая. По цвету сразу видно, так ли стоит группа. В светлой теме — тёмная заливка и белый текст, в тёмной — светлая заливка и тёмный текст, контраст 5,4–8,7 : 1; оранжевого нет. База и сервер не менялись. **Изменено в ТЗ:** 5.3. Проверка на телефоне — «Шаг 3.9п подробно». **Следующий — 3.11 «Приёмка этапа 3» (Дмитрий)**, затем 4.1.

Шаг **3.9о «Без дублей клиентов»** выполнен 26.10.2026 (просьба Дмитрия, ТЗ 5.8): проверка «Похожий клиент уже есть» была только в форме клиента и в форме тренировки (там — без архивных), а «В состав» группы, «на раз», «+ В ожидание» и новый родственник заводили клиента молча. Теперь все шесть мест спрашивают одним окном: имя, дата рождения, телефон, «в архиве» и «Да, выбрать» / «Нет, это другой человек» — полные тёзки заводятся, но только осознанно. Архивные тоже ищутся и по «Да, выбрать» возвращаются. Базы не касается. **Изменено в ТЗ:** 5.8. Нужна проверка Дмитрия на телефоне — «Шаг 3.9о подробно». **Следующий — 3.11 «Приёмка этапа 3» (Дмитрий)**, затем 4.1.

Шаг **3.9н «Убрать из „Не записаны дальше“»** выполнен 26.10.2026 (просьба Дмитрия, ТЗ 4.15, 5.8): ребёнок пришёл на ПТ, потом стал ходить в группу — он висел в «Не записаны дальше», и убрать его можно было только в архив. Теперь в меню «⋮» строки — «Убрать из списка»: ребёнок уходит из списка и без метки «Нет записи» в карточке, остаётся активным, с «Отменить» на 5 секунд. Вернётся он сам, только если снова придёт на ПТ, сплит или СПТ и не будет записан дальше. База — версия 10 (`client.followupDismissedAt`). **Изменено в ТЗ:** 4.15, 5.8. Нужна проверка Дмитрия на телефоне — «Шаг 3.9н подробно». **Следующий — 3.11 «Приёмка этапа 3» (Дмитрий)**, затем 4.1.

Шаг **3.9м «Удалённый клиент в составе»** выполнен 26.10.2026 (вопрос Дмитрия, ТЗ 5.4, 5.9): Дмитрий отметил ребёнка на группе, удалил его полностью и добавил другого — группа считала удалённого (число детей в названии, «пришли N из M», зарплата за группу), а в составе его не было. Причина: «Удалить полностью» по ТЗ 5.9 оставляет клиента в прошедших и уже начавшихся тренировках для зарплаты (без имени), а карточка тренировки пропускала строки без имени. Теперь это строка «Удалённый клиент» в конце состава с пометкой «на раз»: «×» убирает его отметку (с «Отменить»), и счёт с зарплатой сразу уменьшаются. Ребёнок, который действительно был, остаётся в зарплате, как и было. Данные не переписываются, базы не касается. Сборка `main` 286, APK 0.1.286. Подробно — ниже, «Шаг 3.9м подробно». **Следующий — 3.11 «Приёмка этапа 3» (Дмитрий)**, затем 4.1.

Шаг **3.9л «Кто ведёт группу — на блоке календаря»** выполнен 26.10.2026 (просьба Дмитрия, ТЗ 5.3): при включённом «Совместном ведении групп» на блоке групповой тренировки, которую тренер ведёт не один или которая числится на коллеге, сразу под названием — тёмная плашка «Вдвоём · Лена», «Ведёт Лена» или «Один · числится Лена»; в узком блоке — «Вдвоём», «Один». Плашка — цвета блока наоборот, поэтому заметнее «ПТ» и «ББ», но в той же гамме; она важнее времени, типа и места. В «Месяце» и «Списке» — в конце строки: «Группа · ББ · вдвоём · Лена». Своя группа «веду один», отменённая и выключенное совместное ведение — без изменений. База и сервер не менялись. **Изменено в ТЗ:** 5.3. Нужна проверка Дмитрия на телефоне — «Шаг 3.9л подробно». **Следующий — 3.11 «Приёмка этапа 3» (Дмитрий)**, затем 4.1.

Шаг **3.9к «Удалить эту и все следующие»** выполнен 26.10.2026 (вопрос Дмитрия, ТЗ 5.4, 4.4): тренировки постоянного расписания в карточке удалялись только по одной, «Завершить» серию было только в карточке клиента (и не было у групп и дежурств). Теперь «… → Удалить» у будущей тренировки серии спрашивает «Только эту — вт 27.10» или «Эту и все следующие»; второе — окно с числом тренировок, серия заканчивается накануне. Расписанное раньше этой тренировки не меняется. Базы не касается. Подробно — ниже, «Шаг 3.9к подробно». **Следующий — 3.11 «Приёмка этапа 3» (Дмитрий)**, затем 4.1.

Шаг **3.9и «Отмены на «Главной»»** выполнен 26.10.2026 (просьба Дмитрия, ТЗ 5.2): в блоке «Деньги» под строкой ПТ в колонке «Сегодня» — сколько тренировок отменено сегодня («1 отмена»), в колонке «За месяц» — за месяц («3 отмены»). Считаются тренировки со статусом «Отменена»; дежурства и отмена одного клиента в группе — нет. Отмен нет — строки нет. База и сервер не менялись. Сборка `main` 274, APK 0.1.274. **Изменено в ТЗ:** 5.2. Нужна проверка Дмитрия на телефоне — «Шаг 3.9и подробно». **Следующий — 3.11 «Приёмка этапа 3» (Дмитрий)**, затем 4.1.

Шаг **3.9з «Правка и удаление результатов»** выполнен 26.10.2026 (просьба Дмитрия, ТЗ 5.11, 5.9): Дмитрий внёс результат не с той датой и не нашёл, как его поправить. Править уже было можно — нажатием на строку «Всех результатов», — но это не было видно, а строки «Личных рекордов» не нажимались. Теперь у каждой строки обоих списков справа стрелка, нажатие открывает форму «Результат» (дата, стиль, дистанция, время, где показан), под «Все результаты» — подсказка. «Удалить» спрашивает: окно «Удалить результат?» с дистанцией, временем и датой; после — «Результат удалён» с «Отменить». Базы не касается. Подробно — ниже, «Шаг 3.9з подробно». **Следующий — 3.11 «Приёмка этапа 3» (Дмитрий)**, затем 4.1.

Шаг **3.9ж «Написать в Макс»** выполнен 26.10.2026 (просьба Дмитрия, ТЗ 5.9): в карточке клиента у телефона «Для связи» слева от «Позвонить» — кнопка Макса. Ссылки, которая открывает чат по номеру (как wa.me у WhatsApp), у Макса нет, поэтому кнопка кладёт номер в буфер обмена и открывает Макс; внизу экрана подсказка, куда его вставить. Макс не установлен — кнопки нет. Базы не касается. Подробно — ниже, «Шаг 3.9ж подробно». **Следующий — 3.11 «Приёмка этапа 3» (Дмитрий)**, затем 4.1.

Шаг **3.9е «Цвет дежурства»** выполнен 26.10.2026 (просьба Дмитрия, ТЗ 3.3, 5.3, 5.16): дежурство красилось цветом своего помещения и сливалось с тренировками того же бассейна. Теперь в «Настройки → Места и типы → Дежурство» есть «Цвет дежурства»: «Как у помещения» (по умолчанию — как было) или любой из 16 цветов, ниже образец «Так будет в календаре». Выбранным цветом красятся заливка дежурства, полоска у края и строка дежурства в «Месяце» и «Списке». База — **версия 9** (`training_type.dutyColor`). Подробно — ниже, «Шаг 3.9е подробно». **Следующий — 3.11 «Приёмка этапа 3» (Дмитрий)**, затем 4.1.

Шаг **3.9д «Блоки календаря: полное имя, тип и место»** выполнен 26.10.2026 (просьба Дмитрия, ТЗ 5.3): на блоке тренировки — фамилия и имя полностью («Соколова Вероника», у сплита «Ковалёв Илья / Ковалёва Мира»), имя переносится только между словами; под ним время и плашки короткого типа и места — «15:00–15:50 [ПТ] [ББ]». Плашки — текст цвета блока на полупрозрачной подложке цвета фона: заметны, но не спорят с цветом места. В узком блоке сначала уходит конец времени, затем время, затем тип — место видно всегда, где есть хоть одна строка под именем. Блок на 50 минут теперь вмещает три строки (отступ сверху 3 dp вместо 4). То же полное имя — в «Месяце», «Списке» и списке «+N»; на «Главной» имена прежние, короткие. Базы не касается. Подробно — ниже, «Шаг 3.9д подробно». **Следующий — 3.11 «Приёмка этапа 3» (Дмитрий)**, затем 4.1.

Шаг **3.13 «Аватарки»** выполнен 26.10.2026 (просьба Дмитрия; ТЗ 5.8, 5.9, 5.16, 6.1, 10.3). У каждого клиента в списке и в карточке и у тренера в «Профиле» — аватарка. Нажатие на аватарку в карточке или в «Профиле» — «Выбрать фото» из галереи телефона, «Другое фото», «Убрать фото». Без фото — рисованный пловец в шапочке: инициалы «имя + фамилия», цвет по ФИО, фигура по возрасту (ребёнок, подросток, взрослый, 60+) и полу, у тренера — свисток. Фото хранится только в телефоне: не на сервере, не в кабинете, не в копиях. Без согласия на фото (6.1) фото стирается, и выбрать новое нельзя. **База не менялась** (версия 8). Подробно и что проверить на телефоне — «Шаг 3.13 подробно». Следующий — по-прежнему 3.11 «Приёмка этапа 3» (Дмитрий).

Шаг **3.9г «Дневник выключен по умолчанию»** выполнен 26.10.2026 (вопрос и просьба Дмитрия; ТЗ 3.2, 5.16, 5.9). У нового тренера «Вести дневник» теперь выключен: большинству тренеров он не нужен, кому нужен — включит в «Настройки → Дневник и напоминания». У Дмитрия настройка уже записана в базе телефона и остаётся как была. Выключение ничего не стирает: план, факт и поведение лежат в тренировках, остаются в копии на сервере и в резервной копии, видны в карточке клиента, в кабинете родителя (решение Дмитрия — оставить) и в выгрузке Excel; пропадают только экран дневника, «Без дневника» в «Нужно сделать» и сводке и оранжевая точка. Исправлено: в истории карточки клиента точка «нет дневника» горела и при выключенном дневнике — теперь `ClientTrainingRow.noDiary` считает репозиторий через `DiaryRules.missing`. Таблицы не менялись (значение по умолчанию только в Kotlin), версия базы прежняя. **Изменено в ТЗ:** 3.2, 5.16. Проверка на телефоне: выключить дневник — в карточке клиента у проведённой без факта нет точки «нет дневника», раскрытая тренировка показывает прежние записи; включить — точка и экран дневника вернулись. Следующий — по-прежнему 3.11 «Приёмка этапа 3».

Шаг **3.9в «Раздел «Сверки»»** выполнен 26.10.2026 (просьба Дмитрия: сверок будет несколько видов — зарплата, дежурства за месяц, 1С; ТЗ 5.14, 5.1, 5.12, 3.6): в «Ещё» вместо «Сверки с 1С» — **«Сверки»**: месяц со стрелками и карточки видов. «Зарплата за месяц» — «Заработано …» и кнопка «Месяц сверен» (перенесена из «Зарплаты», там у сверенного осталась только отметка и «Снять сверку — в «Ещё → Сверки»»). «Дежурства» — дежурства месяца строками (дата, время, место, часы, «за кого», «по расписанию»), «Проведено 24 ч · 4 800 ₽» тем же расчётом, что «Зарплата», «Поделиться» — список для администратора без денег, «Дежурства сверены» запоминает часы; изменились — «Сверены на 24 ч, потом часы изменились — теперь 26 ч». База — **версия 8** (`month_record.dutiesCheckedMin`; версию 7 занял «Отпуск» 3.12). Сверка с 1С (4.1–4.2) станет третьей карточкой здесь же — план и ТЗ 8, 5.14 поправлены. Подробно — ниже, «Шаг 3.9в подробно». **Следующий — 3.11 «Приёмка этапа 3» (Дмитрий)**, затем 4.1.

Шаг **3.12 «Защита «Отпуска»»** выполнен 26.10.2026 (ТЗ 5.16, 5.2, 3.4; замечание Дмитрия: отпуск удалял тренировки разом, и потом было неясно, кого предупреждать). В окне «Отпуск» под датами теперь «Кого предупредить» — клиенты с числом и днями пропадающих тренировок (у группы — каждый ребёнок), «Дежурства» последней строкой; главная кнопка — «Удалить N тренировок». После записи на «Главной» в «Нужно сделать» вторым пунктом — «Предупредить об отпуске»: окно со списком, «Предупредил» у каждого (с «Отменить») и «Скопировать список» для мессенджера. Пункт уходит, когда предупреждены все или отпуск кончился; «Отменить» отпуск убирает и его. **База — версия 7** (таблица `vacation_notice`, синхронизируется; сервер принимает версии 6 и 7 и выкладывается сам). **Изменено в ТЗ:** 5.16, 5.2, 3.4. Нужна проверка Дмитрия на телефоне — «Шаг 3.12 подробно». Следующий — по-прежнему 3.11 «Приёмка этапа 3».

Шаг **3.9а «Главная: деньги наверху, сегодня и ПТ»** выполнен 26.10.2026 по просьбе Дмитрия (ТЗ 5.2): «Деньги» — первый блок «Главной», в нём две колонки «Сегодня» и «За месяц»: заработано, «будет ≈ …», если всё запланированное пройдёт (тренировки и дежурства), и ПТ «2 ПТ · будет 5». Ниже полоса плана и строка ступени «Ступень 1 · до 101 ещё 98 ПТ». «Нужно сделать» в колокольчик не перенесено (почему — ТЗ 5.2, шаг 3.9а). База (версия 6) и сервер не менялись. Сборки 233 (ветка) и 237 (`main`), APK 0.1.237 — в релизе «Последняя сборка». **Изменено в ТЗ:** 5.2. Нужна проверка Дмитрия на телефоне — «Шаг 3.9а подробно». Следующий шаг — 3.11 «Приёмка этапа 3».

Шаг **3.9б «Сервер не смешивает аккаунты»** выполнен 26.10.2026 (ТЗ 7.3, 1.5) по вопросу Дмитрия «не потеряю ли данные, если выйду и войду»: данные тренера живут в базе телефона, выход из аккаунта их не трогает — это было и раньше. Нашлась дыра: после «Выйти» сервер на телефоне оставался подключённым, и вход в **другой** аккаунт продолжал обмен — правки телефона ушли бы в чужой аккаунт, а его данные пришли бы в этот телефон. Теперь телефон помнит почту аккаунта, для которого подключён сервер; вошли в другой — обмен стоит («Сервер подключён для другого аккаунта…» в «Данные → Сервер»), «Отключиться от сервера» не срабатывает (стёрло бы данные чужого аккаунта), данные телефона и обоих аккаунтов на сервере не трогаются. Вернулись в свой — обмен идёт дальше без нового подключения, правки, сделанные за это время, уходят в свой аккаунт. База и сервер не менялись. Сборки 245 (ветка) и 248 (`main`) зелёные, APK 0.1.248 — в релизе «Последняя сборка», APK — из сборки `main` после переноса. **Изменено в ТЗ:** 7.3. Проверка на телефоне — «Шаг 3.9б подробно». Решение Дмитрия 26.10.2026: упростить вход «как в обычных приложениях» на этапе 5, до коллег — шаг 5.1а в плане, ТЗ 1.5. Следующий шаг — 3.11 «Приёмка этапа 3».

Шаг **3.9 «Главная: деньги»** выполнен 25.10.2026 (ТЗ 5.2, 5.19): на «Главной» под «Нужно сделать» — карточка «Деньги»: «Деньги · октябрь», заработано за месяц, полоса плана с «60 % плана» и «прогноз 97 %», строка ступени «94 ПТ · ступень 1 · по расписанию будет 2» или «102 ПТ · ступень 2 · до 151 ещё 49 ПТ»; нажатие — «Зарплата». Цифры — тем же расчётом, что вкладка «Месяц». Зарплата не настроена — «Настроить зарплату». С 25-го, пока сумма аванса не введена, в «Нужно сделать» пункт «Введите сумму аванса» — нажатие сразу открывает окно аванса в «Выплатах»; 25-го в 19:00 приходит уведомление «Аванс» (выключается в «Дневник и напоминания»). База (версия 6) и сервер не менялись. Сборки 229 (ветка) и 230 (`main`) зелёные, APK 0.1.230 — в релизе «Последняя сборка». **Изменено в ТЗ:** 5.2, 5.19. Нужна проверка Дмитрия на телефоне — «Шаг 3.9 подробно». Следующий шаг — 3.11 «Приёмка этапа 3» (3.10 отменён).

Шаг **3.8в «Выгрузка в Excel»** выполнен 25.10.2026 (ТЗ 7.6, 5.16): в «Настройки → Данные» в блоке «Выгрузки» под календарём — «Выгрузить в Excel». Файл `trener-data-ГГГГММДД.xlsx` уходит через «Поделиться» (Google Таблицы, Excel, почта, мессенджер); в нём четыре листа — «Клиенты», «Тренировки», «Результаты», «Зарплата по месяцам». Зарплата считается тем же расчётом, что вкладка «Год», поэтому суммы месяцев и «Итого» совпадают с приложением до копейки. Книга .xlsx собирается на чистом Kotlin без библиотек; проверено, что её читают openpyxl и LibreOffice. База (версия 6) и сервер не менялись. Сборки 227 (ветка) и 228 (`main`) зелёные, APK 0.1.228 — в релизе «Последняя сборка». **Изменено в ТЗ:** 7.6, 5.16. Нужна проверка Дмитрия на телефоне — «Шаг 3.8в подробно». Следующий шаг — 3.9 «Главная: деньги».

Шаг **3.8а «Зарплата на разложенном Fold»** выполнен 25.10.2026 (ТЗ 5.12): на разложенном Fold «Зарплата» — две части. Слева год со своими стрелками, «Заработано за 2026», «план выполнен в M из N месяцев» и месяцы года от текущего к раннему с процентом плана, суммой и полоской выполнения (у текущего — прогноз серым); выбранный месяц — на карточке. Справа — выбранный месяц с вкладками «Месяц», «Выплаты», «Коллеги» (вкладки «Год» на разложенном нет — её заменяет левая колонка). Нажатие на месяц слева меняет правую часть, вкладка остаётся; сложение не сбрасывает месяц, вкладку и прокрутку. База (версия 6) и сервер не менялись. Сборки 224, 225 (ветка) и 226 (`main`), APK 0.1.226 — в релизе «Последняя сборка». **Изменено в ТЗ:** 5.12. Нужна проверка Дмитрия на телефоне — «Шаг 3.8а подробно». Следующий шаг — 3.8в «Выгрузка в Excel», затем 3.9.

Шаг **3.8б «Зарплата: год»** выполнен 25.10.2026 (ТЗ 5.12, 3.6): в «Зарплате» четвёртая вкладка «Год» — сверху год со стрелками, «Заработано за 2026», «план выполнен в M из N месяцев · октябрь идёт», плитки «на руки», «налог», «ПТ», дети в группах и часы дежурств; столбцы января–декабря с чертой плана (у текущего — сделано и прогноз); список месяцев от текущего к раннему: заработано, процент плана, ПТ, дети, дежурства, налог, на руки. Нажатие на месяц открывает его «Месяц». Каждый месяц считается тем же расчётом, что вкладка «Месяц», поэтому октябрь совпадает до копейки, а итог года — сумма строк. База (версия 6) и сервер не менялись. Сборки 221, 222 (ветка) и 223 (`main`), APK 0.1.223 — в релизе «Последняя сборка». **Изменено в ТЗ:** 5.12. Нужна проверка Дмитрия на телефоне — «Шаг 3.8б подробно». Следующий шаг — 3.8а «Зарплата на разложенном Fold», затем 3.8в «Выгрузка в Excel».

Шаг **3.8 «Зарплата: коллеги»** выполнен 25.10.2026 (ТЗ 5.12, 4.8, 4.11, 3.6): шаг разделён — «Год» вынесен в **3.8б** (перед 3.8а «Разложенный Fold»: левой колонке нужны суммы месяцев года), выгрузка в Excel — в **3.8в** (после 3.8а: листу «Зарплата по месяцам» нужен «Год»). В «Зарплате» при включённом «Совместном ведении групп» — третья вкладка «Коллеги»: по каждому коллеге случаи групп 4.8 с суммами, нажатие раскрывает тренировки и как считается доля, итог «Лена отдаёт вам …», итог по расписанию, «Рассчитались» (запоминает сумму; изменился расчёт — показывает разницу) и «Поделиться» — текст коллеге с датами, числом детей и суммами, без имён детей. **База — версия 6** (новая таблица `colleague_settlement`, переход 5→6 только добавляет; перед ним — копия базы 2.7б). Сборки 218 (ветка) и 219 (`main`), APK 0.1.219. **Изменено в ТЗ:** 5.12, 3.6, 4.11, 7.6. Нужна проверка Дмитрия на телефоне — «Шаг 3.8 подробно». Следующий шаг — 3.8б «Зарплата: год», затем 3.8а и 3.8в.

Шаг **3.7г «Совместные группы: коллеги, группа, карточка»** выполнен 25.10.2026 (ТЗ 5.16, 5.10, 5.4, 3.5, 4.8): при включённом «Совместном ведении групп» в «Профиле» в «Настройках» появляется раздел «Коллеги» (имя и схема выплат коллеги с месяца, архив); в форме группы — «На ком числится» и «Кто обычно ведёт» с выбором коллеги, правка переходит на будущие неотмеченные тренировки группы; в карточке групповой тренировки — строка «Числится на: я · Проводим: …», нажатие — окно «Кто ведёт» с «Отменить». Всё пишется в поля группы и тренировки, которые с шага 3.3 уже идут в расчёт: «с коллегой» — заработано G / 2. Выключено — ничего из этого не видно. База (версия 5) и сервер не менялись. Сборки 216 (ветка) и 217 (`main`) зелёные, APK 0.1.217 — в релизе «Последняя сборка». **Изменено в ТЗ:** 5.16, 5.10, 5.4. Нужна проверка Дмитрия на телефоне — «Шаг 3.7г подробно». Следующий шаг — 3.8 «Зарплата: коллеги и год».

Шаг **3.7в «Заработок за день и за период»** выполнен 25.10.2026 (ТЗ 5.12, просьба Дмитрия): в «Зарплате» → «Месяц» нажатие на день графика «По дням» показывает под графиком, сколько заработано в этот день и за что (тренировки со временем, местом и клиентами, доплаты); кнопка «Период» в заголовке графика открывает «Заработок за период» с датами «С» и «По»: сумма, по месяцам и разбивка. Ступень не пересчитывается — каждая тренировка по ступени своего месяца, поэтому сумма дней месяца равна «Заработано», а период через два месяца — сумме их частей. База (версия 5) и сервер не менялись. Сборки 213, 214 (ветка, вторая — после перебазирования на 3.7г в плане) и 215 (`main`) зелёные, APK 0.1.215 — в релизе «Последняя сборка». **Изменено в ТЗ:** 5.12. Нужна проверка Дмитрия на телефоне — там же. Следующий шаг — 3.7г «Совместные группы: коллеги, группа, карточка» (добавлен в план 25.10.2026), затем 3.8 «Зарплата: коллеги и год» и 3.8а.

Шаг **3.7б «Зарплата: график и сверка»** выполнен 25.10.2026 (ТЗ 5.12, 4.1): шаг разделён — разложенный Fold с месяцами года слева вынесен в новый шаг **3.8а** (после 3.8: левой колонке нужны суммы месяцев года). Во вкладке «Месяц» появилась карточка «По дням» — график накопления: заработано сплошной линией до сегодня (последняя точка — ровно «Заработано»), прогноз пунктиром до конца месяца (последняя точка — ровно прогноз), темп плана прямой к плану. Под разбивкой — «Месяц сверен»; в карточке тренировки сверенного месяца первая правка спрашивает «Изменится зарплата за закрытый месяц» («Изменить» / «Не менять»). База (версия 5) и сервер не менялись. Сборки 204, 208, 211 (ветка) и 212 (`main`) зелёные, APK 0.1.212. Нужна проверка Дмитрия на телефоне — там же. Следующий шаг — 3.7в «Заработок за день и за период» (просьба Дмитрия 25.10.2026, добавлен в план), затем 3.8 «Зарплата: коллеги и год» и 3.8а.

Исправление **«Пароль от 8 знаков»** 25.10.2026 (вне плана, по сообщению Дмитрия: при регистрации требовали 10 знаков, а обычно везде 8; ТЗ 7.3). Минимальная длина пароля аккаунта — 8 знаков вместо 10: одно правило `AccountRules.PASSWORD_MIN` проверяет и форма в приложении (регистрация, новый пароль по коду), и сервер; подсказка под полем — «Не короче 8 знаков», ошибка — «Пароль — не короче 8 знаков». Кабинет родителя пароля не спрашивает, пароль копии (6 знаков, ТЗ 7.6) не менялся. База и схема сервера не менялись; уже заведённые пароли продолжают работать. Сборка 207 (ветка) зелёная. Тесты: `AccountRulesTest`, `AuthTest`, `AccountRepositoryTest`, `AccountUiTest`. **Изменено в ТЗ:** 7.3. **Проверка Дмитрия на телефоне:** «Ещё → Настройки → Данные → Аккаунт → Регистрация» — под паролем «Не короче 8 знаков»; пароль из 7 знаков → «Пароль — не короче 8 знаков», из 8 — принимается.

Исправление **«Снять «Проведено»»** 25.10.2026 (вне плана, по сообщению Дмитрия: проведённую нельзя было сделать не проведённой; ТЗ 4.1, 5.4). В меню «…» проведённой — первым пунктом «Снять «Проведено»»: тренировка снова «Запланировано», пришедшие и «не пришли» — снова ожидаются, отменённые заранее остаются; сообщение «Отметка «Проведено» снята» с «Отменить». Пункта нет у дежурства и у закончившихся ПТ, сплита, СПТ и «Другого» при включённом «Проведено само» — их тут же закрыло бы само, такая тренировка не прошла, значит «Отменить». Списание, зарплата, кабинет и дело СПТ считаются от статусов (дело СПТ сверяется в `change()`), поэтому откатываются сами; база и сервер не менялись. Сборки 203 (ветка) и 206 (`main`) зелёные, APK 0.1.206 — в релизе «Последняя сборка». Код: `StatusRules.canUnmarkDone/unmarkDone`, `CardMenu.UNMARK_DONE`, `TrainingCardRepository.unmarkDone`, значок `PIcons.Undo`; тесты в `StatusRulesTest`, `TrainingCardTest`, `TrainingCardsTest`. **Проверка Дмитрия на телефоне:** отметить ПТ «Проведено» до её конца → «…» → «Снять «Проведено»» → статус «Запланировано», в «Зарплате» ПТ ушла из заработанного; у проведённой группы после конца — дети снова не отмечены, группа в «Нужно сделать».

Шаг **3.7а «СПТ в приложении»** выполнен 25.10.2026 (ТЗ 4.9, 5.2, 5.9, 5.4): шаг добавлен в план с согласия Дмитрия (вопрос из шага 3.4 закрыт). Проведённая СПТ сама получает дело «ждём покупку блока» с окном до той же даты следующего месяца — после «Проведено», «Вернуть», «Удалить», «Отменить» и вместе с закрытием прошедших; окно прошло — «не куплен». В «Инфо» клиента — блок «Стартовая тренировка» со статусом и кнопкой «Купил блок со скидкой» (окно с датой покупки, доплатой и «Снять отметку» у закрытой). На первой оплаченной ПТ или сплите после СПТ в карточке тренировки — строка «Засчитать СПТ закрытой?» («Блок был куплен со скидкой до …?» после окна). На «Главной» — «СПТ ждут покупки» с ближайшим сроком, нажатие открывает «Инфо» клиента; в вечерней сводке — за 3 дня до конца окна. Доплата за покупку (140 ₽) теперь попадает в «Зарплату» месяца покупки. База (версия 5) и сервер не менялись. Сборки 195 и 197 (ветка, вторая — после перебазирования на 3.6в) и 198 (`main`) зелёные, APK 0.1.198 — в релизе «Последняя сборка». Нужна проверка Дмитрия на телефоне — «Шаг 3.7а подробно». Следующий шаг — 3.7б «Зарплата: график, сверка, Fold».

Шаг **3.6в «Схема выплат»** (решение Дмитрия 25.10.2026, ТЗ 4.11, 5.18, 5.16, 1.5, 3.2): у всех одна схема — «Вся сумма, без аванса» (100 % по ставкам одной выплатой 10-го); «Половина официально» переименована в «Официально с налогом 6,5 %» и остаётся скрытой возможностью аккаунта, которую открывает только Дмитрий (у него самого открыта после входа в аккаунт); «Полностью официально» и «ИП» больше не выбираются. У скрытой схемы — «С какого месяца»: до него пишется «Вся сумма», с него — новая схема. Без возможности шага схемы в мастере нет, строки «Схема выплат» в «Профиле» тоже. База и сервер не менялись. Проверка Дмитрия — «Шаг 3.6в подробно».

Шаг **3.7 «Зарплата: месяц и выплаты»** выполнен 25.10.2026 (ТЗ 5.12, 4.10–4.12, 4.8): шаг разделён — 3.7 (вкладки «Месяц» и «Выплаты») и 3.7б (график по дням, «Месяц сверен», разложенный Fold). «Зарплата» после мастера — месяц со стрелками и «Ставки и ступени»; «Месяц»: заработано, сегодня и впереди, план с правкой, прогноз, «не хватает … — это K ПТ», ступень с полосой и подсказками, разбивка 4.10, доплаты и удержания; «Выплаты»: начислено, официальная часть, НДФЛ (оценка), когда что придёт с вводом аванса, взаиморасчёт с коллегами («Лена отдаёт вам …»), на руки и «если всё пройдёт по расписанию». База (версия 5) не менялась, сервер тоже. Сборки 191 (ветка) и 192 (`main`) зелёные, APK 0.1.192 — в релизе «Последняя сборка». Нужна проверка Дмитрия на телефоне и сверка цифр октября — там же. Следующий шаг по очереди — 3.7а «СПТ в приложении» (если план его ещё не содержит — см. «Открытые вопросы»), затем 3.7б.

Шаг **3.6б «Мастер «Настроить зарплату» и профиль»** выполнен 25.10.2026 (ТЗ 5.18, 5.16, 1.5, 4.11, 3.3): при первом открытии «Зарплаты» — мастер из четырёх шагов (категория → схема выплат → ставки ПТ, сплита и грудничкового из сетки клуба с проверкой → ступени), «Готово» пишет всё с 1 января; «Половина официально» видна только с открытой возможностью аккаунта. Таблица клуба «Мотивация тренеров» (Дмитрий прислал 25.10.2026) встроена целиком — `ClubRateGrid`. В «Профиле» — категория и схема выплат с датой, ожидаемый аванс (в схеме), «Совместное ведение групп». База (версия 5) и сервер не менялись. Сборки 189 (ветка) и 190 (`main`) зелёные, APK 0.1.190 — в релизе «Последняя сборка». Нужна проверка Дмитрия на телефоне — «Шаг 3.6б подробно». Следующий шаг — 3.7 «Зарплата: месяц и выплаты».

Шаг **3.6а «Ставки и ступени»** выполнен 25.10.2026 (ТЗ 5.16, 3.3): шаг 3.6 разделён на 3.6а (ставки и ступени) и 3.6б (мастер «Настроить зарплату» и профиль). В «Настройках» после «Мест и типов» — раздел «Ставки и ступени»: ставки каждого типа по местам с датой «Действуют с» (первая — с 1 января), прежние ставки, «Надбавки как у ПТ», доплата за покупку блока у СПТ, одна ставка дежурства на любое место; ступени с месяца — выключатель, пороги и галочки «Считать как ПТ». База (версия 5) и сервер не менялись. Сборки 187 (ветка) и 188 (`main`) зелёные, APK 0.1.188 — в релизе «Последняя сборка». Нужна проверка Дмитрия на телефоне — там же. Следующий шаг — 3.6б «Мастер «Настроить зарплату» и профиль».

Шаг **3.5 «Расчёт: месяц, выплаты, план, прогноз»** выполнен 25.10.2026 (ТЗ 4.10–4.12): в `shared/domain/money` — итоги месяца E, A, S, R (доплаты и удержания месяца — `PayAdjustment`: все в «Заработано» и прогноз, с `in_club_accrual` — в «Начислено»), `Payouts` — выплаты по схеме на 1-е число: официальная часть, НДФЛ (до копейки), на карту, наличные, аванс (`advance_actual`, до ввода — `advance_default`), остаток на карту с предупреждением, если он меньше нуля, даты (аванс 25-го, остальное 10-го следующего; ИП и без схемы — одна выплата 10-го), вопрос об авансе с дня аванса; `SalaryPlan` — план (новый месяц берёт план прошлого), выполнение в процентах и «До плана не хватает X ₽ — это K ПТ» с пересчётом ступени (строка — `SalaryFormat.shortfall`). Прогноз группы ждёт среднее число детей по 4 последним проведённым. Примеры 17, 18 и 26 ТЗ 12 проходят (`MonthTest`, 13 тестов). Только расчёт: приложение, база (версия 5) и сервер не менялись, экранов нет — проверять на телефоне нечего. Сборки 185 (ветка) и 186 (`main`) зелёные, APK 0.1.186 — в релизе «Последняя сборка». Подробно — «Шаг 3.5 подробно» ниже. Следующий шаг — 3.6 «Настройки денег» (экран — проверка на телефоне).

Шаг **3.4 «Расчёт: СПТ»** выполнен 25.10.2026 (ТЗ 4.9): в `shared/domain/money` — `SptRules`: окно до той же даты следующего месяца (31.01 → 28/29.02), «Купил блок со скидкой» с проверкой даты (не раньше СПТ, не позже конца окна), статусы `OPEN` / `CLOSED` / `NOT_CLOSED` на день (окно прошло — `NOT_CLOSED`), закрытие задним числом, вопрос на первой оплаченной ПТ после СПТ («Засчитать закрытой?» в окне, «Был ли куплен до …?» после), напоминание за 3 дня, доплата `spt_close_bonus` в месяц покупки (`PayRules.month(spt = …)` → `MonthPay.sptBonus`, входит в заработано, начислено и прогноз) и конверсия за период. Примеры 20–22 ТЗ 12 проходят (`SptTest`, 14 тестов). Только расчёт: приложение, база (версия 5) и сервер не менялись, экранов нет — проверять на телефоне нечего. Сборки 183 (ветка) и 184 (`main`) зелёные, APK 0.1.184 — в релизе «Последняя сборка». Подробно — «Шаг 3.4 подробно» ниже. Следующий шаг — 3.5.

Шаг **3.3 «Расчёт: группы, дежурства, совместное ведение»** выполнен 25.10.2026 (ТЗ 4.7, 4.8): в `shared/domain/money` группа делится с коллегами — у тренировки для расчёта есть владелец и кто провёл, `PayRules.share` даёт для каждой группы заработано мной, начислено клубом и взаиморасчёт с коллегой (доля на руки G × (1 − w(O)) / |C|, w — по схеме владельца на день тренировки), `PayRules.month` — начислено за месяц, итог взаиморасчёта по каждому коллеге, оплаченные дети в группах и минуты дежурств. Мини-группа — группа со своей ставкой, дежурства — по часам (как в 3.2). Примеры 8–16 ТЗ 12 проходят (`GroupShareTest`, 12 тестов). Только расчёт: приложение, база (версия 5) и сервер не менялись, экранов нет — проверять на телефоне нечего. Сборки 181 (ветка) и 182 (`main`) зелёные, APK 0.1.182 — в релизе «Последняя сборка», выкладка сервера прошла (тот же сервер). Подробно — «Шаг 3.3 подробно» ниже. Следующий шаг — 3.4.

Шаг **3.2 «Расчёт: ступени, ПТ, сплиты»** выполнен 25.10.2026 (ТЗ 4.6, 4.7): в `shared/domain/money` — `PayRules`: счётчик ПТ месяца по списку типов версии ступеней (тренировка с хотя бы одним оплаченным клиентом, сплит = 1, место не важно), ступень по версии на 1-е число и на весь месяц, текущая и прогнозная ступень, оплата одной тренировки по формату (ПТ, сплит — «как ПТ» или «пол-сплита», СПТ — базовая ставка, группа — p × ставка, дежурство — по часам, `OTHER` — по `pay_unit`), округление до копейки половиной вверх, «нет ставки» — 0 и признак для «Нужно сделать». Примеры 1–7 и 23–25 ТЗ 12 проходят (16 тестов). Только расчёт: приложение, база (версия 5) и сервер не менялись, экранов нет — проверять на телефоне нечего. Деление групп с коллегами — 3.3, доплата за закрытие СПТ — 3.4. Сборки 178 (упала на гонке в чужом тесте кабинета, исправлено), 179 (ветка) и 180 (`main`) зелёные, APK 0.1.180 — в релизе «Последняя сборка», выкладка сервера прошла (тот же сервер). Подробно — «Шаг 3.2 подробно» ниже. Следующий шаг — 3.3.

Шаг **3.1 «База для денег»** выполнен 25.10.2026 (ТЗ 3.2, 3.3, 3.6): база телефона — версия 5. Новые таблицы ТЗ 3.6: коллеги (`colleague`) и их схемы выплат по датам (`colleague_scheme_version`), данные месяца (`month_record` — план, полученный аванс, «закрыт»), доплаты и удержания (`month_adjustment`), итоги прошлых месяцев (`archived_month`, пустая — импорт отменён). У ставки — услуга сетки клуба (`club_service`), которой не хватало в ТЗ 3.3. Версии ставок, категории, схемы выплат и ступеней уже были с шага 1.1; правило «какая версия действует в этот день» и выбор ставки тренировки (место → любое место → «нет ставки») — `Versions` в `shared/domain/money`. Переход 4→5 только добавляет: данные этапов 1–2 не меняются (тест на базе версии 4 с тренировкой, дневником, ставкой и очередью изменений). Экранов нет — они в 3.6–3.8. Сборки 176 (ветка) и 177 (`main`) зелёные, APK 0.1.177 — в релизе «Последняя сборка», сервер выложен сам: `/health` — «ok / версия 0.1.177 / схема 5» (схема сервера не менялась, он принимает телефоны с базой 4 и 5). **Проверить на телефоне (Дмитрий)** — список в «Шаг 3.1 подробно» ниже: это и первая настоящая проверка копии перед обновлением (2.7б).

Шаг **2.14 «Серверные копии»** выполнен 25.10.2026 (ТЗ 7.5): каждую ночь в 03:30 по Тюмени сервер делает дамп базы `trener`, шифрует его открытым ключом age Дмитрия и отправляет письмом в ящик Planovo — тема «Персоналка: копия базы 25.10.2026 [personalka-backup]», большая копия — несколькими письмами по 15 МБ. На сервере — 7 последних зашифрованных копий. Письма копий старше 30 дней удаляются из всех папок ящика по IMAP (письма Planovo не трогаются). По воскресеньям — проба: дамп разворачивается во временную базу и число записей в каждой таблице сверяется с дампом. Любой сбой — письмо администратору. Приложение не менялось; сервер — только `deploy/` (скрипты и таймер systemd). Сборки 173–174 (ветка) и 175 (`main`) зелёные, сервер выложен сам — `/health` «версия 0.1.175». Первую копию выкладка сделала сразу: `trener-20261025-0503.dump.age` (45 КБ, одна часть) отправлена, чистка ящика по IMAP прошла без ошибок, проба восстановления прошла (12 таблиц, 7 записей — тренеров с сервером пока нет). **Проверить (Дмитрий)** — список в «Шаг 2.14 подробно» ниже.

Шаг **2.13б «Кабинет: „Как видит родитель“»** выполнен 24.10.2026 (ТЗ 6.4, 5.9, 7.1): в окне «Кабинет» над «Выпустить новую ссылку» — строка «Как видит родитель» со значком глаза (у взрослого — «Как видит клиент»). Нажатие отправляет правки на сервер, затем открывает тот же кабинет во встроенном браузере на месте окна; если часть правок не ушла — плашка «Родитель пока не видит 3 последних изменения»; без связи — «Нужен интернет». Признак предпросмотра — короткий токен на 15 минут, который сервер выдаёт только по сессии тренера (`POST /api/v1/cabinets/{client}/preview`), страница — `/p/<токен>`: без кода и согласия, «Последний раз открывали» не меняется, согласие не записывается, «Отозвать согласие» не нажимается. Согласия ещё нет — кабинет как после согласия без фото (вписано в ТЗ 6.4). Миграций нет: база телефона — версия 4, схема сервера — 5. Сборки 171 (ветка) и 172 (`main`) зелёные, APK 0.1.172 — в релизе «Последняя сборка», сервер выложен сам (выкладка 10d0fee прошла). **Проверить на телефоне (Дмитрий)** — список в «Шаг 2.13б подробно» ниже.

Шаг **2.13а «Кабинет: отметки согласия»** выполнен 24.10.2026 (ТЗ 6.1, 5.9, 5.2) **без «Как видит родитель» — шаг разделён:** предпросмотр кабинета — **2.13б** (сервер, встроенный браузер и тесты вместе — больше одной сессии). В «Инфо» карточки под ссылкой «Фото и видео» — красная пометка «Нет согласия на фото», когда родитель отметил согласие без фото или отозвал его. На «Главной» в «Нужно сделать» — «Удалить данные клиента» с именем и оставшимся сроком («Соколов П. · осталось 12 дней»), нажатие открывает карточку; «Удалить полностью» пункт убирает. Согласия приходят из `GET /api/v1/cabinets` после каждой синхронизации и при открытии окна «Кабинет»; последний ответ телефон помнит в защищённом хранилище, поэтому пункт виден и без связи. Сервер и база телефона не менялись (версия 4). Сборки 169 (ветка) и 170 (`main`) зелёные, APK 0.1.170 — в релизе «Последняя сборка», сервер выложен сам (тот же код). **Проверить на телефоне (Дмитрий)** — список в «Шаг 2.13а подробно» ниже.

Шаг **2.13 «Кабинет в приложении»** выполнен 24.10.2026 (ТЗ 5.9, 5.16, 6.1, 7.1) **без «Как видит родитель» и отметок согласия в «Инфо» и «Нужно сделать» — шаг разделён:** они — **2.13а**. В «Настройках» появился раздел «Кабинеты» (выключатель и контакт для родителей; без контакта не включаются), в карточке клиента — третья кнопка «Кабинет»: окно с «Кабинет открыт», отметкой согласия, ссылкой, «Отправить» и «Скопировать» (ссылка и код одним текстом), «Код доступа», «Выпустить новую ссылку» и «Последний раз открывали». Токен ссылки создаёт телефон и хранит под ключом Android Keystore вместе с кодом, на сервер уходит только SHA-256. На сервере — новый адрес смены кода у той же ссылки. Всё видно только «С сервером» и с открытыми «Кабинетами». База телефона не менялась (версия 4). Сборки 167 (ветка) и 168 (`main`) зелёные, APK 0.1.168 — в релизе «Последняя сборка», сервер выложен сам: `/health` — «ok / версия 0.1.168 / схема 5». **Проверить на телефоне и в браузере (Дмитрий)** — список в «Шаг 2.13 подробно» ниже; там же — что проверить по шагам 2.11–2.12.

Шаг **2.12 «Кабинет: согласие»** выполнен 24.10.2026 (ТЗ 6.1, 3.7, 10.3): перед кабинетом при первом открытии — экран согласия с текстом из `docs/legal` (редакция 1 от 24.10.2026) отдельной карточкой, полем «Ваши фамилия и имя» у ребёнка (у взрослого его нет), галочкой согласия и галочкой «Фото и видео — по желанию»; без галочки или имени — тот же экран с подсказкой, без JavaScript. Сервер записывает время, редакцию, отмеченные пункты, имя родителя, IP и браузер. В кабинете — «Фото и видео» (только при ссылке в карточке и согласии на фото) и подвал: «Согласие на обработку данных дано …», политика (страница `/policy/<id тренера>`, открыта всем) и «Отозвать согласие» → подтверждение → «Согласие отозвано» с датой удаления; дальше ссылка не действует, новая спрашивает согласие снова. Бумажного согласия нет. Приложение не менялось: отметки «Согласие получено», «Нет согласия на фото» и «Удалить данные клиента» — в 2.13. Сборки 165 (ветка) и 166 (`main`) зелёные, APK 0.1.166 — в релизе (приложение то же), сервер выложен сам: `/health` — «ok / версия 0.1.166 / схема 5», `/policy/<неизвестный>` отвечает 404. **Проверить в браузере (Дмитрий)** — после 2.13, список в «Шаг 2.12 подробно» ниже.

Шаг **2.11а «Кабинет: результаты»** выполнен 24.10.2026 (ТЗ 6.3, п. 6): в кабинете между «Историей» и подвалом появился раздел «Результаты» — «Личные рекорды · бассейн 25 м» (и 50 м, если есть), карточка «Время по дистанции» с графиком SVG, который рисует сервер, и чипами-ссылками выбора дистанции (`?d=50-freestyle-25`, без JavaScript), «Все результаты · N» свёрнутыми. Рекорды и график — те же `ResultRules.records` / `chart`, что во вкладке приложения. Нет результатов — нет раздела; заметка тренера к результату в кабинет не попадает. Приложение не менялось. Сборки 163 (ветка) и 164 (`main`) зелёные, APK 0.1.164 — в релизе (приложение то же), сервер выложен сам: `/health` — «ok / версия 0.1.164 / схема 4». **Проверить в браузере (Дмитрий)** — после 2.13, список в «Шаг 2.11а подробно» ниже.

Шаг **2.11 «Кабинет: страница»** выполнен 24.10.2026 (ТЗ 6.2, 6.3, 6.1) **без раздела «Результаты» — шаг разделён:** рекорды и график — **2.11а**. На сервере открывается кабинет по ссылке `https://trener.planovo-app.ru/c/<токен>`: код доступа из 4 цифр (5 неверных — блокировка на 15 минут, верный — cookie на 30 дней), одинаковый ответ «Ссылка больше не действует» для любой причины, заголовки защиты, `robots.txt`, предел 30 запросов в минуту с IP, токен в журнале замаскирован. На странице — шапка («Тренер: …», «Данные на …»), «Ближайшие» с отменёнными заранее, «Посещения» (месяц / всего), правило отмены, «История» (текущий месяц раскрыт, прошлые — в «Ранее»). Проверено тестом: в кабинете ребёнка из группы в 12 человек нет чужих имён, названия группы, заметки и телефона. Приложение не менялось: ссылки выпускает приложение в шаге 2.13 (адреса `/api/v1/cabinets` уже есть), согласие перед кабинетом — 2.12. Сборки 161 (ветка) и 162 (`main`) зелёные, сервер выложен сам: `/health` — «ok / версия 0.1.162 / схема 4», Planovo отвечает. **Проверить в браузере (Дмитрий)** — после 2.13, список в «Шаг 2.11 подробно» ниже.

Шаг **2.10а «Синхронизация: экраны и фон»** выполнен 24.10.2026 (ТЗ 7.2, 1.5, 5.16, 5.18, 5.2): в «Настройки → Данные» появился раздел «Сервер» — «Подключить сервер» с условиями и галочкой, полоса первой выгрузки, строка «Синхронизировано сегодня в 14:05 · ждут отправки 3» с причиной, если обмен не идёт, «Синхронизировать» и «Отключиться от сервера» с подтверждением. На первом запуске — «Войти»: вход в аккаунт и «Загрузить данные» с сервера. Обмен идёт сам: при запуске, через 5 секунд после правки, при каждом возврате в приложение, раз в 15 минут, а при закрытом приложении — фоновая задача Android раз в 15 минут, когда есть сеть. На «Главной» при подключённом сервере вместо напоминаний о копии — «Изменения не отправлены больше суток». База не менялась (версия 4). Сборки 159 (ветка) и 160 (`main`) зелёные, APK 0.1.160 — в релизе «Последняя сборка»; сервер не менялся (выкладка идёт сама). **Проверить на телефоне (Дмитрий)** — список в «Шаг 2.10а подробно» ниже.

Шаг **2.10 «Синхронизация: приложение»** выполнен 24.10.2026 (ТЗ 7.2, 1.5) **без экранов — шаг разделён:** экраны и фон — **2.10а**. Сделано всё, что под ними: очередь изменений в базе телефона (триггеры SQLite — в неё попадает любая правка, включая «Удалить полностью»), отправка пачками по 500 и получение страницами, «последнее изменение побеждает», полная синхронизация после 410, ответы 426 / 503 / 403 / 401, подключение (выгрузка всей базы или, для нового телефона, данные с сервера), «Отключиться от сервера» и расписание обменов (5 секунд после правки, 15 минут, повтор с паузой до 15 минут). Проверено тестами на двух телефонах с сервером в памяти, с обрывом сети и потерянным ответом. Сборки 156 (ветка) и 157 (`main`) зелёные, APK 0.1.157 — в релизе; сервер выложен сам: `/health` — «ok / версия 0.1.157 / схема 3» (схема базы сервера не менялась, он принимает версии базы телефона 3 и 4). **База телефона — версия 4** (таблица `sync_outbox`): это первый переход после 2.7б, поэтому на телефоне уже есть что проверить — список в «Шаг 2.10 подробно» ниже. Подробно — там же.

Шаг **2.9 «Синхронизация: сервер»** выполнен 24.10.2026 (ТЗ 7.2, 7.1): сервер принимает изменения телефона (`POST /api/v1/sync/push`, до 500 за раз) и отдаёт их другим устройствам (`GET /api/v1/sync/pull`), «последнее изменение побеждает», удалённые хранятся 90 дней, старое приложение получает 426 «обновите». Есть и «Отключиться от сервера» (`DELETE /api/v1/account/data`). Только сервер — проверки на телефоне нет, в приложении ничего не изменилось; синхронизация в приложении — шаг 2.10. Сборки 154 (ветка) и 155 (`main`) зелёные, выкладка 0.1.155 прошла: `/health` — «ok / версия 0.1.155 / схема 3», `/api/v1/sync/pull` без входа отвечает 401. Подробно — «Шаг 2.9 подробно» ниже.

Шаг **2.8а «Вход в приложении»** выполнен 24.10.2026 (ТЗ 7.3, 5.16, 1.5): в «Настройки → Данные» сверху — строка «Аккаунт», за ней экран входа: регистрация (имя, почта, пароль → код из письма), вход, «Забыли пароль?» (код → новый пароль); после входа — имя, почта, открытые возможности, устройства с «Выйти на этом устройстве» и «Выйти». Токен — под ключом Android Keystore, не в базе и не в копии. Тесты здесь зелёные, сервер не менялся. **Проверить на телефоне (Дмитрий)** — список в «Шаг 2.8а подробно» ниже.

Шаг **2.8 «Сервер: вход»** выполнен 24.10.2026 (ТЗ 7.3, 7.1): на сервере работают открытая регистрация по почте и паролю с подтверждением почты кодом из письма, вход, сброс пароля кодом на почту, сессии устройств и «Выйти на этом устройстве»; у аккаунта — открытые возможности с датой «до» (у администратора — всё без срока). Письма — через ящик Planovo. Экранов в приложении ещё нет: шаг разделён, вход в приложении — **2.8а**. Сборки 150 (ветка) и 151 (`main`) зелёные, выкладка 0.1.151 прошла: `https://trener.planovo-app.ru/health` — «ok / версия 0.1.151 / схема 2», вход с чужой почтой отвечает «Неверная почта или пароль»; в итогах выкладки — «письма с кодами — ящик smtp.mail.ru (ap***@mail.ru); администратор — ak***@gmail.com», Planovo отвечает. Подробно — «Шаг 2.8 подробно» ниже.

Шаг **2.7б «Копия базы перед обновлением»** выполнен 24.10.2026 (ТЗ 10.2): когда новая сборка открывает базу прежней версии, приложение само делает копию всех таблиц до перехода — в свою папку на телефоне и, если папка для копий выбрана, туда тоже. Копия не сохранилась — переход не начинается, база остаётся прежней. 30 дней после обновления в «Настройки → Данные» видна кнопка «Вернуть данные до обновления». Копия старой версии при восстановлении проходит те же переходы, что база, — пересчитанное ими не теряется. Подробно — «Шаг 2.7б подробно» ниже. **Проверить на телефоне** удастся только при следующем переходе базы (2.10 или 3.1): после установки той сборки в «Данных» появится кнопка, а в папке для копий — копия.

Шаг **2.7а «Сервер: установка на VPS»** выполнен 24.10.2026: сервер работает — `https://trener.planovo-app.ru/health` отвечает «ok / версия 0.1.145 / схема 1», Planovo работает как раньше. Выкладка — по секретам Дмитрия `PERSONALKA_SERVER` и `PERSONALKA_SSH_KEY` по образцу Planovo: вход `root`, `deploy/setup.sh` сам ставит и обновляет пользователя `trener`, базу, службу и блок Caddy, `server.sh` включает версию. Первую выкладку (0.1.142) Дмитрий нажал сам, вторая (0.1.145) ушла сама после сборки `main`.

Шаг **2.7 «Сервер: каркас»** выполнен 24.10.2026 без выкладки: сервер на Ktor 3.1.3 читает настройки из окружения, при запуске проводит миграции Flyway в PostgreSQL 16 и отвечает на `/health` версией сборки и схемы. Всё для VPS лежит в [`deploy/`](deploy/README.md): служба `trener.service`, письмо о падениях, образец настроек, роль и база, блок Caddy, скрипт переключения версии с автоматическим откатом; в Actions — «Выкладка сервера» после зелёной сборки `main` и кнопка «Откат сервера». Пока на GitHub не задан адрес VPS, обе пропускаются. Установка на VPS выделена в шаг **2.7а**. Тесты сервера — 11 (на PostgreSQL 16); `personalka-server.jar` кладётся в релиз «Последняя сборка» рядом с APK.

Шаг **2.6 «Тексты согласия и политики»** выполнен 24.10.2026: Дмитрий согласовал тексты в [`docs/legal/`](docs/legal/README.md) — согласие (ребёнок и взрослый) простыми словами и политику обработки. Шаги 2.5 «Уведомления» и 2.5а «За кого» Дмитрий проверил на телефоне 24.10.2026 — работают.

## Шаг 2.5а «За кого» у дежурства — 24.10.2026

Просьба Дмитрия: дежурство бывает за коллегу, и об этом надо помнить для отчёта. В форме дежурства последним полем — необязательное **«За кого»** («Необязательно, например: Александра»): имя пишется так, как тренер скажет в отчёте, «за» в начале не нужно. Пометка видна на заливке — «Дежурство · ББ · за Александра», в окне по нажатию — «ББ 11:00–15:00 — дежурство за Александра», в «Месяце» и «Списке» — «ББ · до 15:00 · за Александра», в настройках «Календаря» — «ББ 11:00–15:00 · за Александра». **Проверено Дмитрием на телефоне 24.10.2026:** новое дежурство с «За кого», нажатие на заливку, «Месяц»; потом «Изменить» — имя на месте, перенос его не стирает.

- **Решения:** поле только у разового дежурства — при «Каждую неделю» и у дежурства серии его нет (подмена не повторяется; иначе продление серии теряло бы пометку). Текст свободный, до 40 знаков, без списка коллег — список появится с группами коллег, если понадобится. Деньги не меняются: дежурство за коллегу оплачивается как своё. В «Зарплате» (этап 3) дежурства за коллег — отдельными строками с датой и «за кого» (внесено в ТЗ 4.10).
- **База — версия 3:** столбец `training.coverFor` (`Migration2To3`, `ALTER TABLE … ADD COLUMN`), прежние дежурства — без пометки. Схема `3.json` записана сборкой; копия старой версии восстанавливается как раньше — недостающий столбец пустой.
- **Где что:** правило `TrainingFormRules.coverFor` (обрезка, «за» в начале, у повтора — пусто), строки — `ZoneFormat.coverFor/duty/dutyLabel`, `CalendarFormat.dutyLine`, `CalendarSettingsFormat.duty`; запись — `TrainingRepository.create/update`; зона — `CalendarZone.coverFor`; поле — `DutyFields` (`FORM_COVER_FOR_TAG`).
- **ТЗ изменено:** 3.5 (поле `cover_for`), 5.5 (поле «За кого» в форме дежурства), 4.10 (строки дежурств за коллег в разбивке месяца).
- **Накладка с дежурством — только в другом месте** (там же, просьба Дмитрия): значок «слои» и строка «Поверх дежурства · ББ 11:00–15:00» — у тренировки в ДБ или в зале во время дежурства в ББ; у тренировки в том же ББ их больше нет. Правило — `RestrictionRules.dutyOverlaps` (сравнивает место). ТЗ изменено: 4.5, 5.3. **На телефоне:** дежурство ББ 11:00–15:00, ПТ ББ 12:00 — без значка, ПТ ДБ 13:00 — со значком.
- **Тесты:** `shared/domain` — 337, `shared/data` — 140, `shared/ui` — 156 (`./gradlew check :androidApp:assembleDebug` здесь зелёный). Сборки 138 (ветка) и 139 (`main`) зелёные, APK 0.1.139 — в релизе «Последняя сборка».
- **Минуты GitHub Actions:** 24.10.2026 бесплатные 2000 минут октября кончились (около $12 «Gross», к оплате $0), сборки не запускались («recent account payments have failed or your spending limit needs to be increased»). Дмитрий сделал репозиторий **публичным** — у открытых репозиториев сборки бесплатные. Если репозиторий снова станет приватным, лимит — 2000 минут в месяц на все репозитории аккаунта (вместе с Planovo), обнуляется 1-го числа. Экономия на будущее (не сделано): `main` пересобирает тот же коммит, что ветка шага, — можно брать готовый APK из сборки ветки.

## Решение 23.10.2026: импорт из таблиц отменён

Утилита на таблицах Дмитрия (шаг 1.17) прочитала 37 файлов, но групп не нашла и дала 1618 проблем. Дмитрий решил не чинить импорт, а внести клиентов, серии и группы вручную — заодно проверить приложение в работе. История до этого дня (тренировки, результаты, дневник этапа 1, архив зарплаты) остаётся в Google-таблицах. Шаги 1.18, 2.15, 3.10 вычеркнуты; изменены ТЗ 9 (пометка во всех подразделах), 1.4, 3.6, 5.12, 11.1, 11.2, 11.3. `tools/import` и `ImportRules` остаются как есть; `ArchivedMonth` в базе — пустая.

## Шаг 1.19 «Приёмка этапа 1» — 24.10.2026

Дмитрий закрыл этап 1: клиенты, серии и группы внесены вручную, приложение используется в работе, всё в порядке. Критерии [ТЗ 11.1](docs/tz/11.1.md) отмечены по его слову, отдельного прогона по списку не было. Что он заметит в работе, исправляем отдельными правками.

## Следующий шаг — 3.2 «Расчёт: ступени, ПТ, сплиты» (2.16 ждёт Дмитрия)

- **3.2** — строка 3.2 в [`docs/plan.md`](docs/plan.md) (ТЗ 4.6, 4.7): счётчик ПТ, ступень на месяц, оплата по ставкам; примеры 1–7, 23–25 ТЗ 12. Ставка тренировки — `Versions.rateFor`, ступени месяца — `Versions.activeIn` над `ReferenceDao.tierSchemeVersions`. Расчёт — только в `shared/domain`, деньги — копейки.
- **2.16 «Приёмка этапа 2»** — строка 2.16 в [`docs/plan.md`](docs/plan.md) (ТЗ 11, этап 2 — [`docs/tz/11.2.md`](docs/tz/11.2.md)): пройти критерии этапа 2 с Дмитрием; нужны его проверки на телефоне за шаги 2.8а–2.14 (списки «Проверить» в разделах шагов ниже). Без Дмитрия шаг не делается.

## Решения и данные для этапа 2 (из подготовки шага 2.8)

- **Строка `import` в Caddyfile Planovo — сделана 24.10.2026** (коммит `7efb26f` в `main` Planovo, `deploy/setup.sh` пишет `import /etc/caddy/sites/*.caddy` в конце Caddyfile; проверено Caddy 2.6.2 с файлом `trener.caddy` и без папки `sites`; строка в `STATUS.md` Planovo). Сборки Planovo на этот коммит не запустились: репозиторий приватный, минуты Actions октября кончились. Правка вступит в силу при следующей выкладке Planovo (с 1 ноября или раньше, если поднять лимит) — сразу после неё проверить `https://trener.planovo-app.ru/health` и `https://planovo-app.ru/health`. В 2.8 ничего в Planovo делать не нужно.
- **Решения Дмитрия 24.10.2026 — аккаунты и платные возможности** (вписать в ТЗ в начале 2.8: 1.5, 7.3, 4.11/5.18; план уже поправлен):
  1. **Закрытые возможности у аккаунта:** «Половина официально» (схема выплат 4.11), «Кабинеты родителей», «Копия на сервере» (синхронизация, второй телефон, восстановление). Каждая включается **отдельно**, со своей датой «открыто до»; список будет пополняться — на сервере это строки «тренер — возможность — до», новая возможность не требует переделки таблиц. Закрытое в приложении **не видно вообще** (ТЗ 10.7). Конец срока — данные не удаляются: перестаёт работать только сама возможность, за 7 дней — напоминание тренеру. У Дмитрия открыто всё.
  2. **Зависимости (приняты Дмитрием):** кабинет показывает данные с сервера, поэтому включение «Кабинетов» включает и «Копию на сервере»; «Копия на сервере» и «Половина официально» включаются сами по себе.
  2а. **Фото и видео на сервер не загружаются** (решение Дмитрия 24.10.2026, диск VPS — 20 ГБ): тренер хранит их в своём облаке (у Дмитрия — Яндекс Диск), в кабинете — кнопка-ссылка из карточки клиента при галочке согласия на фото (6.1, 6.3; шаги 2.11–2.12). Шаги 5.4 и 5.5 отменены, ТЗ 11.5 поправлено; платной возможности «Фото и видео» нет.
  3. **Оплата — вручную:** перевод Дмитрию, чек в «Мой налог», дата «до» на экране «Тренеры». Оплата в приложении — потом; в RuStore пока не выкладывать (шаг 5.6 отложен).
  4. **Надёжно закрыть можно только серверное** (кабинеты, синхронизация, фото); «Половина официально» считается в телефоне — её можно скрыть, но не защитить от того, кто соберёт приложение из кода. Тренеры без аккаунта закрытое не получают.
  5. **Репозиторий остаётся открытым** (решение Дмитрия 26.10.2026, меняет прежнее «приватный с ноября»): сборки бесплатные. Закрытие и экономия минут (APK из сборки ветки, а не новая сборка `main`) — последний шаг плана **5.8**, когда приложение готово.
- **Вход и регистрация — ответы Дмитрия 24.10.2026** (меняют ТЗ 1.5 и 7.3 — вписать в начале 2.8):
  1. **Почта и пароль; сброс пароля — кодом на почту** (вместо кода сброса от администратора в 7.3). Пароль — как в 7.3 (от 8 символов — до 25.10.2026 было 10; Argon2id); код сброса — одноразовый, короткоживущий, с пределом попыток, как коды входа Planovo (`Logins.kt`).
  2. **Регистрация открытая**, без кода приглашения и без одобрения: тренер сам вводит имя, почту и пароль, почта подтверждается кодом из письма (иначе сброс пароля уйдёт не туда). Дмитрий сам ставит коллегам приложение. Безопасно, потому что все возможности сервера у нового аккаунта закрыты: без «Копии на сервере» посторонний не занимает ни места, ни памяти — у него только аккаунт. Учётная запись Дмитрия — тоже через регистрацию, «администратор» — отметкой на сервере (команда или адрес в секрете), а не отдельный путь. Код приглашения из 1.5 и 5.2 больше не нужен.
  3. **Письма — пока через ящик Planovo.** Чтобы Дмитрию ничего не добавлять на GitHub, `setup.sh` берёт `MAIL_USER`, `MAIL_PASSWORD`, `SMTP_*` из `/etc/planovo/ops.env` того же сервера и пишет их в `trener.env`; если позже появятся свои секреты «Персоналки» (`MAIL_USER`, `MAIL_PASSWORD`) — они главнее. Отправитель — адрес ящика Planovo (чужой адрес Mail.ru не примет), имя в письме — «Персоналка». Клиент SMTP — взять `Smtp.kt` Planovo.
  4. **Шаг 2.8 может оказаться больше 1–2 часов** (регистрация, подтверждение почты, сброс, сессии, письма, возможности) — тогда разделить: 2.8 — аккаунты, пароль, сессии и возможности; 2.8а — письма: подтверждение почты и сброс пароля.
- **Для 2.14 «Серверные копии» — подготовлено Дмитрием 24.10.2026, шаг идёт без него:**
  - Открытый ключ age для шифрования копий: `age1uqjxefhjwg4a7dh6pnyea9ademkcqgqt5qth3pyj6a5fj4mcxu0q8vxwuf` (не секретный, можно хранить в репозитории, например в `deploy/`). Закрытый ключ `personalka-backup.key` — только у Дмитрия, в двух местах; на сервер и в репозиторий он не попадает. Проба восстановления раз в неделю (7.5, п. 4) без закрытого ключа не расшифрует копию — проверять на сервере можно только целостность и число записей в дампе до шифрования; как быть с полной пробой — решить в шаге.
  - Почта: копии — в ящик Planovo на Mail.ru (туда же, куда ночные копии Planovo; тема письма своя, чтобы чистка 30 дней не трогала письма Planovo). Для удаления писем старше 30 дней нужен IMAP: Дмитрий создал пароль приложения Mail.ru для ящика Planovo с полным доступом к почте (SMTP и IMAP) и положил в секреты GitHub репозитория `personalka` под именем `MAIL_PASSWORD`. Своего `MAIL_USER` у «Персоналки» нет: адрес ящика берётся из `/etc/planovo/ops.env`, пароль — из секрета (он главнее пароля Planovo, см. пункт 3 выше). Передать секрет в выкладку — в шаге 2.8 (письма) или 2.14, кто первый.
- **2.8:** ТЗ [7.3](docs/tz/7.3.md), [7.1](docs/tz/7.1.md); код и тесты — на локальном PostgreSQL. С этого шага каждая сборка `main` с изменённым приложением сама выкладывает сервер.
- **Сервер (ответ Дмитрия 24.10.2026):** `planovo-app.ru`, VPS `195.24.71.37` в Рег.облаке, Москва — данные в России. 1 ядро, 2 ГБ памяти + 1 ГБ подкачки, 20 ГБ диска; доступно 1364 МБ, диск свободно 16 ГБ; Ubuntu 24.04.3. Поддомен `trener.planovo-app.ru` (A-запись в Beget), ссылка родителю `https://trener.planovo-app.ru/c/<токен>`. Ключ выкладки `personalka_deploy` — в `/root/.ssh/authorized_keys`. Из облачной сессии SSH закрыт — всё через выкладку.
- **Вопросы из 2.6 — ответы Дмитрия 24.10.2026:**
  1. Уведомление Роскомнадзора (152-ФЗ, ст. 22) — **подано**.
  2. Клиенты без кабинета — **отдельного согласия от тренера не берётся, ни в приложении, ни на бумаге**: они подписывают согласие в клубе вместе с договором, второе вводило бы в заблуждение. Согласие тренера — только электронное, галочкой в кабинете: «на бумаге» убрано из политики (`docs/legal/policy.md`, разделы 4 и 5) и из ТЗ 6.1, 3.5, 10.3, 13. В коде значение `ConsentSource.PAPER` осталось (удалять — менять базу), экрана для него нет и не будет. Замечание, сказанное Дмитрию: согласие клуба выдано клубу как оператору, а оператор приложения по ТЗ 10.3 — сам тренер; решение за Дмитрием.
  3. Серверные копии (7.5) — **только дневные за последние 30 дней**, письма старше удаляются сами в шаге 2.14; месячных копий нет — иначе нарушается обещание политики удалить данные за 30 дней, включая копии. Журналы сервера — не дольше 30 дней. ТЗ 7.5 и строка 2.14 в плане поправлены.
  4. Автокопия телефона (7.6) — **не в Google Диск**; сейчас у Дмитрия она идёт в память телефона, облако не подключено. Если подключать облако — папка Яндекс Диска.
  5. VPS в России — да, Рег.облако, Москва.

## Шаг 2.6 подробно

- **Тексты:** [`docs/legal/consent.md`](docs/legal/consent.md) — согласие, варианты «Ребёнок» и «Взрослый»; [`docs/legal/policy.md`](docs/legal/policy.md) — политика; что подставляет сервер и как ведутся редакции — [`docs/legal/README.md`](docs/legal/README.md). Редакция 1; дата редакции ставится при запуске кабинетов (2.12).
- **Основа** — текст с макета согласия 0.7. Список данных дополнен по модели (3.5): отчество, пол, причины отмен, заметки тренера, родственные связи, сверка с отчётом клуба, время, IP и браузер при согласии.
- **Решения Дмитрия 24.10.2026:** тон спокойный и простой, документ на «вы», «даю согласие» — в галочке; у спорных пунктов сразу сказано зачем (заметки в кабинет не попадают, IP и браузер — вместо подписи, клубу тренер данные не передаёт); юридический список действий заменён на «записывает, хранит, исправляет, использует и удаляет». Первым пунктом — «Для кого эти данные»: тренер ведёт их сам и открывает только клиенту или его родителю, больше никому — ни клубу, ни другим родителям, ни рекламе.
- **ТЗ:** в 10.3 — ссылка на `docs/legal`.

## Сделано

| Шаг | Дата | Итог |
| --- | --- | --- |
| 0.1 Название и иконка | 18.10.2026 | «Персоналка», пакет `com.akenory.personalka`, монограмма «П»: кремовый #F3EFE6, графит #15171A, оранжевый #FF5A1F — [`icon/`](docs/mockups/icon/README.md) |
| 0.2 Оформление | 18.10.2026 | Палитра двух тем, 16 цветов типов, шрифты, отступы, 15 элементов; 178 пар контраста проверены — [`design-system/`](docs/mockups/design-system/README.md) |
| 0.3 Макет календаря | 18.10.2026 | 9 макетов; сетка 07:00–23:00, строки блока по высоте 56 / 40 dp — [`calendar/`](docs/mockups/calendar/README.md) |
| 0.4 Макеты тренировки | 21.10.2026 | 16 макетов; длительность по умолчанию 50 мин, ПТ ДБ 830 ₽, кнопки карточки по состоянию — [`training/`](docs/mockups/training/README.md) |
| 0.5 Макеты клиентов | 22.10.2026 | 22 макета; «Без записи» с листом ожидания, родственники, первый запуск, конструктор типа — [`clients/`](docs/mockups/clients/README.md) |
| 0.6 Макеты главной и зарплаты | 22.10.2026 | 11 макетов; цифры октября сходятся до копейки; 4.12 «это K ПТ» — подбором, пример 26 — [`home-salary/`](docs/mockups/home-salary/README.md) |
| 0.7 Макет кабинета | 22.10.2026 | 8 макетов; без чипа «Болезнь», ФИО тренера в согласии, имена не склоняются — [`cabinet/`](docs/mockups/cabinet/README.md) |
| 0.8 Проверка всех макетов | 22.10.2026 | 13 действий 10.7 в лимите, «бюджет экрана», упрощения «Денег» и фильтров — [`mockups/README.md`](docs/mockups/README.md) |
| 0.9 Репозиторий и ТЗ в нём | 22.10.2026 | Этот репозиторий: ТЗ по подразделам (101 файл), план, макеты с картинками в обеих темах и исходниками, `CLAUDE.md`, этот файл |
| 0.10 Каркас и сборка | 22.10.2026 | Модули ТЗ 2.2, пустой экран в теме 0.2, иконка 0.1; тесты пояса клуба и контраста темы; сборка в GitHub Actions, APK в релизе «Последняя сборка» |
| 1.1 База данных | 22.10.2026 | Room 3: 21 таблица ТЗ 3.2–3.5, 5 DAO, схема v1 в `shared/data/schemas`; UUID v7; 13 тестов базы и 6 тестов id |
| 1.2 Правила: статусы, отмены, даты | 22.10.2026 | `StatusRules`, `ChargeRule`, `ClubTime`, `TrainingTime` в `shared/domain`; пример 19 и все переходы 4.1–4.2 — 60 тестов модуля |
| 1.3 Серии | 22.10.2026 | `SeriesRules` в `shared/domain/series`: продление на 8 недель, «Только эту / Эту и следующие», «Изменить с даты», пропуск, отпуск, конец, архив, состав группы — 36 тестов |
| 1.4 Запреты и дежурства (логика) | 22.10.2026 | `RestrictionRules` в `shared/domain/restriction`: только то же место, окно при постановке под запрет, одно окно на серию, пересчёт флага, накладка с дежурством — 16 тестов |
| 1.5 Оболочка приложения | 22.10.2026 | Нижняя и боковая панель, «Ещё», «+», сообщение «Отменить» на 5 с, форматы 10.6 в `shared/domain/format`; экранные тесты на JVM: сложение и разложение не теряет экран и прокрутку |
| 1.6 Первый запуск, места и типы | 22.10.2026 | ФИО → места и типы → «Календарь»; «Настройки»: «Профиль», «Места и типы» с перетаскиванием мест и архивом; конструктор типа на одном экране; база открывается на телефоне — схема v1 закреплена |
| 1.7 Клиенты | 22.10.2026 | Список с поиском и фильтрами, новый клиент с проверкой похожих, карточка («Инфо», «Тренировки», счётчики), архив, объединение, удаление с вводом фамилии, родственники с обеих сторон; на разложенном — список и карточка рядом |
| 1.8 Группы | 22.10.2026 | «Ещё → Группы»: список, форма, карточка с составом с датами и тренировками; «В состав» с даты, «Не ходит с», ушедшие; будущие неотмеченные тренировки меняются сами, прошлые — нет; ребёнок «на раз» в данных; уход из групп при архиве с «Отменить» |
| 1.9 Календарь: сетка и блоки | 22.10.2026 | Вид «День»: строка недели, сетка на Canvas, прошлое и линия «сейчас», блоки по высоте, отменённые, наложения с «+N»; прокрутка, щипок с запоминанием, свайп по дням; пример дня через «+» до 1.13 |
| 1.10 Календарь: запреты, дежурства, значки | 22.10.2026 | Дежурства — заливка, запреты — штриховка под тренировками, полоски зон, окно зоны с «Пропустить этот день» и пересчётом флага, значки по важности, правило «нет дневника» |
| 1.11 Календарь: жесты | 23.10.2026 | Длительное нажатие: на пустом месте — время вниз до шага, на тренировке — меню; перетаскивание с призраком, подсказкой, привязкой к шагу, автопрокруткой и сменой дня у края; перенос в базе с окном запрета, флагом и «Отменить»; вопрос для серии — в 1.13 |
| 1.12 Календарь: несколько дней | 23.10.2026 | 3, 5 или 7 колонок с той же сеткой и листанием по дню, строка дней над колонками, перенос между колонками; переключатель вида с памятью по Fold, фильтр мест меню и чипами, показ отменённых; шаг 1.12 разделён — месяц и список в 1.12а |
| 1.12а Календарь: месяц и список | 23.10.2026 | «Месяц» с числом и точками (цвет места оттенком типа), список дня под сеткой и справа на разложенном; «Список» по дням с подгрузкой; мини-календарь по «▾»; один выбранный день на все виды |
| 1.13 Создание и изменение тренировки | 23.10.2026 | Форма тренировки поверх приложения из «+», удержания, меню и нажатия на блок; серии в базе с продлением; вопрос «Только эту / Эту и следующие» в форме и при переносе; окно запрета на всю серию; «Вставить скопированную»; «Отменить» после сохранения; дежурство и запрет — в 1.13а |
| 1.13в Правки после проверки на телефоне | 23.10.2026 | Цвет у места и оттенок 1–4 у типа — база версии 2 с переходом; пунктирный блок при удержании на пустом месте; свайп по строке дней — неделями; следующий «Новый клиент» — пустой |
| 1.13а Дежурство и запрет | 23.10.2026 | Переключатель «Тренировка / Дежурство / Запрет» в форме новой записи; дежурство серией через ту же запись, запрет по макету с пересчётом флага, «Удалить запрет»; «Изменить» в окне зоны; пример дня убран; раздел «Календарь» в настройках — шаг 1.13г |
| 1.13б Расписание в карточке клиента | 23.10.2026 | «+ Тренировка» с этим клиентом; вкладка «Расписание»: серии клиента, «Изменить с даты…» в форме тренировки, «Завершить» с последним днём и «Отменить», «+ Серия» с «Каждую неделю»; завершённые — без кнопок |
| 1.13г Настройки календаря | 23.10.2026 | Раздел «Календарь»: часы работы, шаг перетаскивания, горизонт серий (больший сразу продлевает серии) — без «Сохранить»; «Отпуск с … по …» для всех серий с «Отменить»; списки своих запретов, запретов клуба и дежурств |
| 1.13д Заметка, запрет на несколько мест, архив | 23.10.2026 | Заметка «только для себя» в форме клиента и в «Инфо»; новый запрет на несколько мест и «Все места»; серии клиента заканчиваются при архиве, «Отменить» возвращает их |
| 1.14 Карточка тренировки и отмена | 23.10.2026 | Карточка по нажатию на тренировку: статус словом, «Проведено», отметка детей и «Все пришли», отмена со списанием или без, «Вернуть», «Удалить», «Пропустить дату серии»; закрытие в конце; порог отмены в настройках; «Добавить на раз» — шаг 1.14а |
| 1.14а Ребёнок «на раз» в карточке группы | 23.10.2026 | «Добавить на раз» в карточке группы: поиск клиента, «Новый клиент», гость сразу «пришёл», когда отмечать уже можно; «на раз» и «Убрать» в строке, «Отменить»; состав и другие тренировки не меняются |
| 1.15 Резервная копия | 23.10.2026 | «Настройки → Данные»: копия zip с JSON всех таблиц, пароль (AES-256-GCM + Argon2id), автокопия в папку с 10 последними, «Поделиться», восстановление с предпросмотром, .ics; новый ребёнок в идущей группе, дети группы по алфавиту |
| 1.17 Импорт: чтение таблиц | 23.10.2026 | `tools/import`: `java -jar personalka-import.jar <папка>` → `отчёт-импорта.txt` и `сопоставление.txt`; столбцы по заголовкам; правила ТЗ 9.2 — `ImportRules` в `shared/domain`; jar — в релизе рядом с APK |
| 1.16 Главная без денег | 23.10.2026 | «Ближайшая» с «Проведено» / «Все пришли» с −15 мин и «Ещё сегодня», «Сегодня всё» с завтрашней; «Нужно сделать»: группы без отметки и копия, счётчик дел на значке; расписание дня на разложенном; карточка — прямо на «Главной» |
| 2.1 Дневник | 23.10.2026 | Экран дневника: поля по типу, черновик при каждом вводе, «План на следующую» в следующую тренировку или `pending_plan`, «Следующая без дневника», микрофон; «Дневник» в карточке и «Ближайшей», пункт «Без дневника»; таблицы базы не менялись |
| 2.2 Перенос плана | 23.10.2026 | План отменённой — на следующую молча, с вопросом «Добавить / Заменить / Оставить как есть» или в `pending_plan`; подстановка отложенного в первую новую тренировку; откат при «Вернуть» с вопросом, если план правили; «Отменить» возвращает и отмену, и перенос; таблицы базы не менялись |
| 2.3 Результаты | 23.10.2026 | Ввод цифрами подряд, «1:03,17» = «10317»; дистанции по стилю; «Личный рекорд, − 7,00» при наборе и в сообщении; вкладка с рекордами по бассейну, графиком и списком с правкой; «Добавить результат» в «…» карточки тренировки |
| 2.4 Клиенты без записи | 24.10.2026 | Чип «Без записи · N» и раздел «Не записаны дальше» (4.15): «после СПТ» первыми, «писали 16.10»; «Записать» — форма с тем же типом, местом, днём недели и временем; «Написал» на 3 дня, «Пауза до…», «Больше не ходит»; метка «Нет записи»; пункт «Нужно сделать» |
| 2.4а Лист ожидания | 24.10.2026 | «Ждут время» над «Не записаны дальше», «+ В ожидание» по макету ClWaitAdd (клиент чипом или поиском, новый клиент, постоянно / разово до, дни, «Утро / День / Вечер / Точнее…», место, тип, заметка голосом); «Записать» с подписью «Из листа ожидания»; запись закрывает серия или срок; «Больше не ждёт» с «Удалить и карточку?»; метка «Ждёт» |
| 2.4б Освободившееся время | 24.10.2026 | Совпадения после отмены, удаления, пропуска, переноса, конца серии и архива; «Это время ждут: Смирнова И. (разово)» в отмене, удалении и «Завершить»; «Освободилось пн 08:00» и «Не подходит» в строке; пункт «Освободилось … · ждут N» |
| 1.19 Приёмка этапа 1 | 24.10.2026 | Этап 1 принят Дмитрием: данные внесены вручную, приложение в работе; критерии ТЗ 11.1 отмечены |
| 2.5а «За кого» у дежурства | 24.10.2026 | Необязательное поле «За кого» у разового дежурства; «за Александра» на заливке, в окне, «Месяце», «Списке» и настройках; версия 3 базы; накладка с дежурством — только в другом месте |
| 2.5 Уведомления | 24.10.2026 | Вечерняя сводка — «Нужно сделать» одним уведомлением, без дел не приходит, кнопка «Дневник»; «Дневник сразу», «Группа сразу», «План на день» — выключены; раздел «Дневник и напоминания»; будильник после перезагрузки, разрешение Android 13+ |
| 2.6 Тексты согласия и политики | 24.10.2026 | Согласие (ребёнок и взрослый) простыми словами и политика обработки, редакция 1; данные — только тренеру и самому клиенту или его родителю — [`docs/legal/`](docs/legal/README.md) |
| 2.7 Сервер: каркас | 24.10.2026 | Ktor 3.1.3 + PostgreSQL 16 + Flyway, настройки из окружения, `/health`; `deploy/`: служба, Caddy, база, `server.sh` с откатом; «Выкладка сервера» и «Откат сервера» в Actions ждут адреса VPS; установка — шаг 2.7а |
| 2.7а Сервер: установка на VPS | 24.10.2026 | `https://trener.planovo-app.ru` работает рядом с Planovo; выкладка по секретам `PERSONALKA_SERVER`/`PERSONALKA_SSH_KEY` сама ставит пользователя, базу, службу и блок Caddy (`deploy/setup.sh`), проверка установки на чистой Ubuntu |
| 2.7б Копия базы перед обновлением | 24.10.2026 | Перед переходом базы на новую версию — копия всех таблиц в папку приложения и в папку для копий; нет копии — нет перехода; «Вернуть данные до обновления» 30 дней; старая копия при восстановлении проходит переходы базы |
| 2.8 Сервер: вход | 24.10.2026 | Открытая регистрация с кодом из письма, вход (5 попыток в минуту), сброс пароля кодом, сессии на 180 дней, «Выйти на этом устройстве», возможности «до» (`AccountRules`); письма через ящик Planovo; экраны — 2.8а |
| 2.8а Вход в приложении | 24.10.2026 | «Данные → Аккаунт»: регистрация с кодом из письма, вход, «Забыли пароль?», устройства с «Выйти на этом устройстве», «Выйти»; токен — под ключом Android Keystore; клиент Ktor; проверка на телефоне — за Дмитрием |
| 2.10 Синхронизация: приложение | 24.10.2026 | Без экранов (они — 2.10а): очередь изменений триггерами SQLite (база версии 4), отправка по 500 и получение страницами, «позже побеждает», 410 — всё заново, 426/503/403/401, подключение выгрузкой или данными с сервера, «Отключиться», расписание обменов; тесты двух телефонов с обрывом сети |
| 2.11а Кабинет: результаты | 24.10.2026 | Рекорды по бассейнам, график SVG с сервера с чипами-ссылками `?d=`, «Все результаты» свёрнуты; текст графика 16 px на любой ширине |
| 2.13а Кабинет: отметки согласия | 24.10.2026 | «Нет согласия на фото» в «Инфо», «Удалить данные клиента» со сроком в «Нужно сделать»; согласия с сервера телефон помнит; «Как видит родитель» — 2.13б |
| 2.14 Серверные копии | 25.10.2026 | Ночью в 03:30 по Тюмени — дамп, age, письмо в ящик Planovo частями до 15 МБ, 7 копий на сервере, чистка писем старше 30 дней по IMAP, проба восстановления по воскресеньям, письмо о сбое; `deploy/backup.sh`, таймер `trener-backup` |

## Шаг 3.14а–б подробно

- **Выключатель:** `CoachSettingsEntity.reliabilityEnabled` (по умолчанию и у прежних — включён), `ReminderSettingsRepository.saveReliability`, строка в «Дневник и напоминания». `ClientReliability.enabled`; выключен — `observe`, `observeGroups`, `confirm` пустые, а карточка тренировки без процентов.
- **Блок календаря:** `CalendarTraining.reliability` — у запланированной ПТ и сплита самая низкая из ждущих клиентов (без «новых»); `BlockInfo.reliability` — плашка цвета уровня последней в строке плашек, только если входит; в описании дня для TalkBack — «Надёжность 60 %».
- **Группы:** `ReliabilityRules.ofGroup` — последние 50 тренировок этой группы, где ждали ребёнка; `ClientReliability.observeGroups` (по группе и ребёнку, `ReliabilityRow.groupId`). В карточке группы и мини-группы — плашка у каждого ребёнка. `GroupAbsence.askRare` + `ReliabilityRules.rareInGroup` (меньше 50 % из 10+) — в `GroupRepository.absent` вслед за «30 дней», `Absence.rarePercent`; «Оставить» — те же `absenceKeptOn` / `absenceKeeps`.
- **Мини-группа в карточке тренировки** теперь показывает посещаемость этой группы, а не общую надёжность клиента (как просил Дмитрий: «вероятность, что придёт» на эту группу). В карточке клиента и на «Главной» мини-группы считаются вместе с ПТ, как в 3.14.
- **Тесты:** `ReliabilityTest.groupAttendanceAndRareKids`, `MigrationTest.version13KeepsSettingsAndGetsReliabilityOn`, `HomeUiTest.reliabilityOnCalendarBlockAndSwitchedOff`, `GroupsUiTest.rareChildOfferedAndPercentInTrainingCard`.
- **Проверить на телефоне (Дмитрий):**
  1. Приложение открывается, данные на месте (база обновилась до 14).
  2. Календарь: на блоке запланированной ПТ — «NN %» цветом (если клиент не новый и блок не слишком узкий).
  3. Сегодняшняя группа → карточка: у каждого ребёнка процент.
  4. «Ещё → Группы → группа»: если кто-то ходит реже половины занятий — «Не ходят или ходят редко», «ходит на NN % занятий из N» и три кнопки.
  5. «Настройки → Дневник и напоминания → Надёжность клиентов» выключить — проценты пропадают отовсюду, включить — возвращаются.

## Шаг 3.14 подробно

- **Правило** (`ReliabilityRules`, `Reliability`, shared/domain): последние 50 тренировок по началу, где клиент пришёл или отменил; процент вниз до целого (89,6 % — 89, жёлтый). Считаются `PERSONAL` (ПТ, грудничковое, гидро, кинезио), `SPLIT` и мини-группы. **Мини-группа** — тип `GROUP`, чьё имя или короткое имя начинается с «Мини»: отдельного признака у типа нет, мини-группа и группа различаются только именем (3.3). Если Дмитрий переименует тип «Мини-группа» — надёжность по нему считаться перестанет; тогда нужен признак у типа (новая версия базы).
- **Не считаются:** причина «По инициативе тренера» / «По инициативе клуба» (у участия или у всей тренировки), мини-группа, отменённая целиком, запланированные. «Не пришёл» на проведённую мини-группу и «Отмена со списанием» — отмены.
- **Данные:** `TrainingDao.observeReliabilityRows` (участие в ПТ, сплитах и группах с типом и причинами), `ClientReliability.observe` (карта по клиентам) и `confirm(now)` — для «Главной»; доступна как `ClientRepository.reliability` и `TrainingCardRepository.reliability`. `TrainingCard.reliable` / `reliability`.
- **Экраны:** `ReliabilityChip` (ui/components) — цвета «Проведено» (зелёный), «Со списанием» (жёлтый), ошибки (красный), контраст уже проверен; «новый» — нейтральный. Карточка клиента — строка под счётчиками. Карточка тренировки — у одного клиента строка «Надёжность [84 %] 8 отмен из 50», у сплита и мини-группы — плашка в строке клиента; только у запланированной. «Главная» — пункт `TodoKind.CONFIRM_VISIT` первым в «Нужно сделать», нажатие — карточка первого клиента. В вечерней сводке пункта нет (он про сегодня).
- **Не попадает** в кабинет, «Как видит родитель» и выгрузку Excel — их код не менялся.
- **Тесты:** `ReliabilityTest` (пример 50/8 = 84 %, 100 %, окно 50, границы и округление, «новый», отмены тренера и клуба, мини-группа и большая группа, подпись пункта), `HomeUiTest.unreliableClientTodayAskedToConfirm` (пункт, карточка тренировки, карточка клиента).
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. Карточка клиента, который ходит на ПТ давно: под счётчиками «Надёжность NN %» цветом и «N отмен из 50». Клиент только из большой группы — строки нет.
  2. Карточка запланированной ПТ: строка «Надёжность» под статусом; у сплита и мини-группы — плашка у каждого клиента. У проведённой — нет.
  3. Если сегодня ещё будет клиент с красной надёжностью — на «Главной» первый пункт «Уточнить, придёт ли» с именем и временем; нажатие — его карточка с «Позвонить» и Максом.
  4. Кабинет («Как видит родитель») — надёжности нет.

## Шаг 3.9х подробно

- **Почему лист ожидания, а не «Пауза до…»:** «Пауза до…» в «Не записаны дальше» (4.15) возвращает клиента, только если его последнее посещение не старше 14 дней — после месяца отъезда он не вернулся бы; причина паузы видна только в её окне. В «Ждут время» запись держится, пока клиента не записали, и заметка видна в строке.
- **Код:** `WaitWant.remindFrom` / `hideUntil`, `WaitRules.deferred`, `hidden`, `remindDue` (shared/domain); `WaitMatch.order` — «Освободилось», «Пора записать», обычные, отложенные по дню. `ClientWaitList.observe` — `WaitRow.deferred`, `hidden`, `due`; `waitingFor` пропускает отложенных. Пункт «Нужно сделать» — `TodoKind.WAIT_REMIND`, нажатие — «Клиенты» → «Без записи». `DatePickerPanel(clearText)` — «Сразу» вместо «Бессрочно».
- **База:** версия 13, `Migration12To13`, `SyncRules.SCHEMA_VERSION` = 13; сервер хранит строки целиком, его таблицы не менялись. Телефон с версией 13 и сервер со старой версией не обмениваются, пока сервер не обновится (выкладка идёт сама после зелёной сборки `main`).
- **Тесты:** `WaitRulesTest.remindFromDefersHidesAndReminds`, `ClientWaitListTest.remindFromHidesSkipsMatchesAndRemindsOnTheDay`, `MigrationTest.version12KeepsWaitEntriesAndGetsRemindFrom`, `WaitUiTest.remindFromHidesUntilDayAndRemindsOnHome`.
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. Приложение открывается, лист ожидания на месте (база обновилась до версии 13).
  2. «Клиенты» → «Без записи» → «+ В ожидание» (или «⋮ → Изменить» у того, кто уже ждёт): «Напомнить с» → выбрать день, включить «Скрыть до этого дня», в заметке — «уехали до …». Сохранить.
  3. Клиента нет в списке, под разделом — «Скрыты до своего дня: 1»; нажатие показывает его с «напомнить с …» и заметкой.
  4. Без «Скрыть» строка видна в конце раздела с той же пометкой.
  5. Поставить день — сегодня: строка наверху с «Пора записать», на «Главной» — пункт «Пора записать» с именем; «⋮ → Написал» снимает пункт.

## Шаг 3.9ф подробно

- **Код:** `HomeRules.nearest` — не отменена, не отмечена и `end > now` (прежде у ПТ — `start > now`); `HomeFormat.nearest(start, end, now)` — «Сейчас ·» у идущей, `HomeFormat.startsIn(now, start, end)` — «до конца N мин». В расписании дня на разложенном у выделенной та же подпись.
- **Тесты:** `HomeRulesTest.ongoingPtStaysUntilItsEnd`, `nearestIsNextByStart`, `ongoingGroupStaysUntilMarked`; `HomeUiTest.ongoingTrainingStaysWithItsPlan`.
- **Проверить на телефоне (Дмитрий):**
  1. Во время ПТ «Главная» показывает её: «Сейчас · …», «до конца N мин», план; ниже «Ещё сегодня».
  2. Нажать «Проведено» до конца — на «Главной» сразу следующая.
  3. После конца ПТ (она отметилась сама) — следующая, «через N мин».

## Шаг 3.9у подробно

- **Правило** (`GroupAbsence.ask`, shared/domain): отсчёт — от самого позднего из трёх дней: пришёл в группу, последний раз пришёл на проведённую тренировку группы, последнее «Оставить»; спросить, если прошло 30 дней и больше и в этом промежутке группа хоть раз была проведена. После двух «Оставить» (`KEEPS`) — никогда. Отмена ребёнка («не пришёл», «отменил») — не посещение.
- **Данные:** `GroupRepository.absent(today)` — по всем группам (тренировки и участие всех групп — два новых запроса `TrainingDao`), только действующие клиенты и только начавшиеся места в составе; `keep` / `undoKeep`. «Оставить» пишется во все текущие записи ребёнка в этой группе. «Убрать из группы» — `leave` из шага 3.9т; «В архив» — `ClientRepository.archive` (уходит из всех групп).
- **Экран:** блок `AbsentList` в карточке группы над составом, кнопки в `FlowRow` (на сложенном Fold переносятся). Пункт «Нужно сделать» — `TodoKind.GROUP_ABSENT`, `HomeTodo.groupId`, нажатие — `onGroup`. В вечерней сводке пункта нет: `Reminders` не видит групп; если нужно — отдельный маленький шаг.
- **База:** версия 12, `Migration11To12`, `SyncRules.SCHEMA_VERSION` = 12. Телефон с версией 12 и сервер со старой версией 11 не обмениваются, пока сервер не обновится (выкладка идёт сама после зелёной сборки `main`).
- **Номер шага:** 3.9т и 3.9у — свободные в `main` на момент работы.
- **Тесты:** `GroupAbsenceTest` (30 дней, ни разу не был, каникулы, два «Оставить», строки), `MigrationTest.version11KeepsGroupMembersAndGetsKeeps`, `GroupsUiTest.absentChildKeptTwiceThenNeverAsked` (и пункт «Главной»), `absentChildRemovedOrArchived`.
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. Приложение открывается, группы и их составы на месте (база обновилась до версии 12, перед этим сделана копия).
  2. Если кто-то из детей не был на группе 30 дней и больше — на «Главной» в «Нужно сделать» есть «Не ходят в группу» с именами; нажатие открывает группу.
  3. В карточке группы над составом — «Не ходят 30 дней»: имя, «не был(а) с …» и три кнопки. «Оставить» — ребёнок уходит из блока, остаётся в составе, сообщение «Спрошу ещё раз через 30 дней».
  4. «Убрать из группы» — ребёнок уходит из состава; «В архив» — в архив; «Отменить» возвращает.

## Шаг 3.9т подробно

- **Почему даты остались в базе:** по ним считаются дети «на раз» в прошедших тренировках, «пришли 5 из 12» и зарплата за группу. Убрали бы даты — ушедший ребёнок стал бы «на раз» во всей своей истории, а новый — «членом» прошлых занятий. Поэтому тренер дат не видит, а приложение ставит их само. Таблицы не менялись, миграция не нужна, прежние составы целы.
- **Убрать:** `GroupRepository.leave(groupId, clientId)` — все текущие места ребёнка в группе по `GroupRules.leave` с последним днём «вчера»: начавшееся заканчивается, не начавшееся (добавили сегодня или прежде «с будущей даты») убирается; будущие неотмеченные тренировки его больше не ждут, идущая и прошедшие не меняются (1.15, 4.4). `undoLeave` возвращает записи как были.
- **Убрано:** `MemberForm`, маршрут `group/…/member/…`, `GroupRules.memberProblems`, `lastDay`, `notFrom`, `MemberField`, `GroupFormat.membership`. `GroupRepository.updateMember` оставлен (тесты правил состава с датами).
- **Ребёнок «на раз»** в карточке тренировки не трогался: «без разовых» в просьбе прочитано как «без дат в составе»; отметку одной тренировки Дмитрий не просил убирать.
- **Тесты:** `GroupRepositoryTest.leaveEndsYesterdayAndUndoReturns`, `GroupsUiTest.removedFromGroupWithUndo`, `addedTodayRemovedLeavesNoRecord`, `newGroupAndFirstChild` (поля даты нет).
- **Проверить на телефоне (Дмитрий):**
  1. «Ещё → Группы → группа»: у детей в составе нет дат, раздела «Ушли» нет.
  2. «+ В состав» — выбрать ребёнка и «Сохранить», поля даты нет; ребёнок в списке и в ближайшей тренировке группы.
  3. Нажать на ребёнка → «Убрать из группы»: его нет в списке и в следующих тренировках, в прошедших — остался; «Отменить» возвращает.

## Шаг 3.9с подробно

- **Код:** `SalaryPlan.pace` → `PlanPace` (DONE / ON_TRACK / BEHIND), `HomeFormat.tierChip` и `HomeFormat.pace` (вместо `tierLine` и `forecastPercent`); «Главная» — `TierChip` (`MONEY_TIER_TAG`), `ChargedBar` со `Sparks`; значок `PIcons.Bolt` (Material Symbols «bolt»). Вкладка «Месяц» «Зарплаты» не менялась (там прежний `TwoPartBar`).
- **Сначала предлагалось** выделить «Ближайшую» цветом места — Дмитрию не подошло: акцент нужен на заработке, плане и ступени. Варианты — `/mnt/project-files/home-accents/dengi-varianty.png`, итог — `variant2-glavnaya.png`.
- **Тесты:** `HomeMoneyFormatTest.tierChip`, `pace`; `HomeMoneyUiTest.earnedPlanAndTier` — плашка, «Поднажать: до плана ещё 1 ПТ», «Хорошо идёте: прогноз 138 % плана», «План выполнен: 122 %».
- **Проверить на телефоне (Дмитрий):**
  1. «Главная» → у «Деньги · октябрь» плашка ступени с числом ПТ до бонуса (или зелёная с молнией).
  2. «Зарплата» → «Месяц» → поставить план выше прогноза — на «Главной» янтарная точка и «Поднажать: до плана ещё N ПТ»; N совпадает со строкой «До плана не хватает … — это N ПТ» во вкладке.
  3. План ниже прогноза — зелёная точка «Хорошо идёте: прогноз … % плана»; ниже заработанного — «План выполнен».
  4. В тёмной теме плашка и полоса читаются.

## Шаг 3.9р подробно

- **Код:** `ClientRules.isBirthday` (29.02 → 01.03 в невисокосный год), `ClientFormat.birthday`/`cardBirthday`, `CalendarBadge.BIRTHDAY` и `BadgeFacts.birthday` (после `NO_DIARY`, у отменённой нет); `CalendarRepository.trainings` — торт по датам рождения неотменивших клиентов; `TrainingCard.birthdays`; `ClientRepository.birthdays(day)` → `Birthday`; «Главная» — `BirthdayBlock` (`BIRTHDAYS_TAG`), читается только пока «Главная» открыта; значки `PIcons.Cake`, `PIcons.BadgeCake` (Material Symbols «cake»).
- **Тесты:** `ClientRulesTest.birthdayIsSameDayAndMonthAnyYear`, `leapDayBirthdayIsFirstOfMarchInOrdinaryYear`; `CalendarBadgesTest.birthdayBeforeDutyAndCheckButNotOnCancelled`; `CalendarRepositoryTest.birthdayCakeOnTrainingOfThatDayOnly` (сплит, отменивший себя, архив); `HomeUiTest.birthdayBlockAndCakeLineInCard`, `noBirthdayNoBlock`.
- **Проверить на телефоне (Дмитрий):**
  1. У клиента с тренировкой сегодня поставить дату рождения с сегодняшним числом и месяцем — на «Главной» появился блок «День рождения сегодня» с именем и возрастом; нажатие открывает его карточку.
  2. В «Календаре» на блоке его тренировки — торт; в «Месяце»/«Списке» — тоже.
  3. Открыть тренировку — строка «День рождения · Фамилия И. · N лет».
  4. Отменить тренировку — торт и строка пропадают; «Вернуть» — возвращаются.
  5. Именинника в архив — из блока «Главной» он уходит.

## Шаг 3.9н подробно

- **Попадает ли в список тот, кто ходит в группу:** по ТЗ 4.15 (уточнено на шаге 2.4) — да, если за 14 дней у него была ПТ, а следующей ПТ нет: группы не считаются ни посещением, ни записью, потому что тренеру важно не потерять ПТ у тех, кто ходит и туда и туда. Убирать таких автоматически нельзя — приложение не отличит «перешёл в группу» от «ходит в группу и пропустил ПТ». Поэтому решает тренер одной кнопкой.
- **Как работает:** «⋮ → Убрать из списка» сохраняет момент нажатия. Клиент скрыт, пока его последняя ПТ, сплит или СПТ не позже этого момента. Пришёл на новую индивидуальную и не записан дальше — снова в списке и с меткой «Нет записи» (это новая ситуация). Группы, отмены и будущие групповые тренировки его не возвращают. «Отменить» возвращает как было. Архив и статус клиента не трогаются.
- **Если ребёнок потом пропадёт из расписания** (бросил группу): в «Не записаны дальше» он не вернётся — этот список только о тех, кто ходит на ПТ; без «Убрать» он бы тоже ушёл сам через 14 дней после последней ПТ. Следить за ушедшими из групп список не умеет — если понадобится, это отдельный шаг (например, «не был в группе N дней»).
- **Код:** `FollowupInput.dismissedAt`, правило — `FollowupRules.notBooked` (shared/domain); `ClientFollowup.dismiss`, `undo` возвращает и это поле; пункт меню и сообщение «Захаров Никита — убрали из списка» — `ui/clients/FollowupList.kt`, `FollowupFormat.DISMISS`, `dismissedMessage`. Кнопок на карточке строки не прибавилось (10.7): пункт — в меню «⋮» между «Пауза до…» и «Больше не ходит».
- **База:** версия 10, `Migration9To10` — столбец `client.followupDismissedAt` (момент UTC, пусто у прежних клиентов); `SyncRules.SCHEMA_VERSION` = 10. Номер шага: 3.9м — последний в `main` на момент работы.
- **Тесты:** `FollowupRulesTest.dismissedUntilNewIndividualVisit`, `ClientFollowupTest.dismissHidesUntilNextIndividualVisit` (группа впереди и проведённая группа не возвращают, новая ПТ возвращает, «Отменить»), `FollowupUiTest.dismissLeavesListWithoutArchive`, `MigrationTest.version9KeepsClientsAndGetsDismissed`.
- **Сборки:** здесь `check :androidApp:assembleDebug` без тестов сервера (нет PostgreSQL) — зелёная, с зеркалом Maven Central (`-I`); в Actions — зелёные сборка ветки `claude/project-thread-ltujit` 289 и 290 (`main`), APK 0.1.290.
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. Приложение открывается, клиенты и тренировки на месте (база обновилась до версии 10, перед этим сделана копия).
  2. «Клиенты → Без записи»: у ребёнка, который перешёл в группу, «⋮ → Убрать из списка» — строка исчезла, внизу «… — убрали из списка» с «Отменить»; число на чипе «Без записи» уменьшилось.
  3. Карточка этого ребёнка: он не в архиве, метки «Нет записи» под именем нет.
  4. «Отменить» сразу после нажатия возвращает его в список.
  5. Если такой ребёнок потом снова придёт на ПТ и его не запишут дальше — он снова появится в списке.

## Шаг 3.9о подробно

- **Код:** `ClientRules.similar` — имя и фамилия наоборот тоже похожий; `similarClient` и `unarchiveClient` (`ClientRepository.kt`) — ближайший похожий среди всех клиентов, и в архиве, и возврат из архива; `ClientRepository.similar(name, except)`, у карточки тренировки — `TrainingCardRepository.similarGuest`, `client`, `addSimilarGuest`. Окно — `ui/clients/SimilarClient.kt` (`SimilarClientPanel`), тексты — `ClientFormat` (`SIMILAR_*`, `similarQuestion`, `similarDetail`). Вызывают его `ClientEditor`, `TrainingForm`, `AddMemberForm` (`GroupCard.kt`), «на раз» в `TrainingCard`, `WaitEditor`, `RelativeEditor`.
- **Решения** (вписаны в ТЗ 5.8):
  - Почему появлялись дубли: проверка была только в форме клиента; в форме тренировки — только среди действующих (архивный заводился второй раз); «В состав», «на раз», лист ожидания и родственники заводили клиента без проверки. У брата и сестры одна мама — во второй карточке её заводили второй раз.
  - Тёзки: запрета нет, есть вопрос. Кнопка теперь «Нет, это другой человек» (было «Нет, создать нового») — так понятнее, что второй с тем же именем — это нормально, если он правда другой. Чтобы различить, под именем похожего — дата рождения с возрастом, телефон и «в архиве».
  - «Да, выбрать» вне формы клиента берёт найденного вместо нового; архивный возвращается в действующие (он снова ходит). Родственник из архива не возвращается — связь не значит, что он ходит. В «В состав» уже состоящий в группе не добавляется второй раз.
  - Пока идёт проверка, второе нажатие «Сохранить» / «Добавить» ничего не делает — двойное нажатие не заводит двоих.
  - Уже заведённые дубли проверка не трогает — их сливает «Объединить с…» в меню карточки (было и раньше).
  - Про удалённого ребёнка в группе — шаг 3.9м, этот шаг его не касается.
- **Тесты:** `ClientRulesTest.similarFindsNameTypedTheOtherWayRound`; `ClientRepositoryTest.similarLooksAtArchivedButNotErased`; `ClientsUiTest.similarClientIsCaughtBeforeSaving` (дата рождения в окне), `similarClientCanStillBeCreated` («Нет, это другой человек»), `newRelativeWhoIsAlreadyClientIsNotDuplicated`; `GroupsUiTest.similarClientInsteadOfDuplicate` (архивная в «В состав» — возвращается, дубля нет); `TrainingFormUiTest.archivedClientIsFoundInsteadOfDuplicate`; `TrainingCardUiTest.guestOnceInGroup` (набрали заново — «Да, выбрать»).
- **Сборки:** здесь тесты `shared:domain`, `ClientRepositoryTest`, `ClientsUiTest`, `GroupsUiTest`, `TrainingCardUiTest`, `TrainingFormUiTest` — с зеркалом Maven Central (`-I`). Номера 3.9л, 3.9м и 3.9н заняли параллельные шаги («Кто ведёт группу», «Удалённый клиент в составе», «Убрать из „Не записаны дальше“») — шаг стал 3.9о. В Actions зелёные сборки ветки `claude/project-thread-k8uzyf` 284, 287, 288, 291 (три перебазирования на свежий main) и 292 (`main`), APK 0.1.292.
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка». Лучше на тестовых именах:
  1. «Клиенты» → «+» → ввести фамилию и имя уже существующего клиента (можно с ошибкой в букву) → «Сохранить»: окно «Похожий клиент уже есть», под именем дата рождения и телефон. «Да, выбрать» — открылась его карточка, нового нет.
  2. То же, но «Нет, это другой человек» — появился второй клиент с тем же именем (полный тёзка). Лишнего потом удалить или «Объединить с…».
  3. Группа → «+ В состав» → «Новый клиент…» → имя ребёнка, который уже есть → «Сохранить»: то же окно; «Да, выбрать» — в составе он, второго в «Клиентах» нет.
  4. Групповая тренировка → «Добавить на раз» → «Новый клиент» с уже существующим именем → «Добавить»: окно, «Да, выбрать» — добавлен он.
  5. Клиент в архиве: в форме тренировки набрать его имя → «Новый клиент «…»» → окно с «в архиве» → «Да, выбрать»: выбран он и снова в «Активных».
  6. Карточка ребёнка → «+ Родственник» → новый: мама, которая уже есть у брата или сестры → «Сохранить»: окно, «Да, выбрать» — связь с ней, второй мамы нет.

## Шаг 3.9м подробно

- **Причина:** `ClientRepository.erase` (5.9) у прошедших и начавшихся тренировок оставляет запись участия (стирает только поведение и причину отмены) — так задумано для зарплаты. Счёт детей в названии, «пришли N из M», «Деньги» на главной и зарплата (`PayRules.paidClients`) её видели, а `TrainingCardRepository.card` строил строки через `mapNotNull` по именам — удалённого не было видно и убрать его было нельзя.
- **Код:** `CardClient.erased`; строка без карточки клиента — `TrainingCardFormat.ERASED_CLIENT` «Удалённый клиент», у группы — в конце (сортировка `nullsLast`). Сообщения «Убрали: …», «Вернуть: …» для него — тоже «Удалённый клиент». В `ui/training/TrainingCard.kt` строка удалённого не ведёт в карточку клиента (без стрелки), у одиночной ПТ шапка тоже не ссылается. В окне «Удалить клиента полностью?» (`ui/clients/ClientCard.kt`) — подсказка про строку «Удалённый клиент».
- **Решения** (вписаны в ТЗ 5.4, 5.9): отметки у прошедших групп автоматически не стираются — удалённый мог быть настоящим ребёнком, который ходил, и зарплата за прошлое не должна меняться сама. Ошибочную отметку тренер убирает «×» — одно нажатие. Для дублей — «Объединить с…». Номер шага: 3.9л занял параллельный тред («Кто ведёт группу»).
- **Данные Дмитрия:** не меняются. Его случай — группа, где отмечен удалённый: после обновления в её карточке видна строка «Удалённый клиент», «×» её убирает.
- **Тесты:** `TrainingCardsTest.erasedChildStaysAsRowAndIsRemovable` — отметили, удалили полностью, добавили другого: строка «Удалённый клиент» последней, «пришёл», «×» убирает.
- **Сборки:** здесь `check :androidApp:assembleDebug` без тестов сервера (нет PostgreSQL) — зелёная, с зеркалом Maven Central (`-I`); в Actions зелёные сборки ветки `claude/project-thread-62h27d` 282 и 285 (после перебазирования: 3.9л занял параллельный тред) и 286 (`main`), APK 0.1.286.
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. Открыть ту группу, где был отмечен удалённый ребёнок: в составе внизу строка «Удалённый клиент · на раз», число детей совпадает со строками.
  2. Нажать «×» в его строке — строка исчезла, внизу «Убрали: Удалённый клиент» с «Отменить»; число детей в названии группы в календаре уменьшилось на 1.
  3. «Зарплата» за октябрь: детей в группах на одного меньше, сумма — меньше на ставку за одного ребёнка.
  4. Нажатие на строку «Удалённый клиент» не открывает карточку клиента.

## Шаг 5.1 подробно

- **Gradle:** у трёх общих модулей цели `iosArm64` и `iosSimulatorArm64`; `shared/ui` собирает статический фреймворк `PersonalkaUI`; Room — KSP и для iOS (`kspIosArm64`, `kspIosSimulatorArm64`); сеть на iPhone — `ktor-client-darwin`. В «Сборке» добавлен `:shared:ui:compileKotlinIosArm64` — Linux собирает klib для iOS, ошибки `commonMain`/`iosMain` видны в CI.
- **`shared/data/src/iosMain`:** база — `personalkaDatabase(folder)` в Application Support; настройки телефона — `NSUserDefaults` (ключи `personalka.*`); токен и секреты кабинетов — Связка ключей (`KeychainBox`, «после первой разблокировки, только этот телефон»); `iosAccount`, `iosSync`, `iosCabinets`; копии — `BackupPlatform`: SHA-256 и блок AES из CommonCrypto, случайные байты — `SecRandomCopyBytes`, **AES-GCM свой** (`Gcm.kt`: в открытом CommonCrypto режима GCM нет), **zip свой** (`Zip.kt`: deflate и CRC из zlib, чтение по центральному каталогу — Java пишет размеры после данных). Папка копий на iPhone — папка из «Файлов» (iCloud Drive, «На iPhone»), адрес — закладка (bookmark) в base64 (`IosBookmarks`, `bookmarkFolder()`).
- **`shared/ui/src/iosMain/.../ios`:** `IosApp` — репозитории, как `PersonalkaApplication`; `MainViewController.kt` — входы для Swift (`startPersonalka`, `onAppActive`, `openLink`, `openUrl`, `MainViewController`); `IosFiles` — окно «Файлов» (папка, файл копии, PDF 1С), «Поделиться», буфер; PDF, открытый в «Персоналке» из почты или «Файлов», — в «Сверки» (`Info.plist`: тип PDF); `IosPhotos` — PHPicker, квадрат 384 px JPEG 85 %; `IosNotifications` — см. ниже. Разбор PDF 1С — общий (`shared/domain/report1c`), PDFKit не понадобился.
- **Уведомления на iPhone:** будильника, который разбудит приложение в нужную минуту, у iPhone нет. Поэтому `Reminders.upcoming()` считает уведомления наперёд (до 40 — у iOS предел 64 ожидающих) по данным на сейчас, и они ставятся в систему заново при запуске, возврате в приложение и каждой правке тренировок и настроек. При возврате в приложение делается обычная `check()` — закрывает прошедшие и продлевает серии (то, что на Android делает будильник). Ограничение: сводка «Нужно сделать» посчитана заранее — если приложение не открывали с утра, в ней нет тренировок, которые прошли за день без дневника; «Дневник сразу» считает каждую будущую тренировку «без дневника» (как и проверка в её время, если дневник не заполнят). Кнопка «Дневник» у сводки — действие уведомления.
- **Кабинет** родителя на iPhone открывается в Safari (своего браузера в приложении пока нет); «Макс» и голосовой ввод на iPhone не подключены — кнопок нет (выключенное не показывается, ТЗ 10.7).
- **`iosApp`:** проект Xcode без генераторов (`project.pbxproj` вручную, одна цель), iOS 16+, только iPhone, портрет; фаза «Compile Kotlin Framework» — `./gradlew :shared:ui:embedAndSignAppleFrameworkForXcode`, «Build Number» — число коммитов (как в Planovo); команда Apple — `TEAM_ID` в `Configuration/Config.xcconfig` (та же, что у Planovo); значок рисует `iosApp/tools/icon.swift` из `icon-master.svg`; манифест приватности — почта и данные тренера только при входе. Сборка из Терминала — `iosApp/README.md`.
- **Общий код:** `RateSettings` — `toSortedMap` (только JVM) заменён сортировкой списка; `Reminders.check` разделён на расчёт уведомлений (`notices`) и проверку, добавлен `upcoming`.
- **Mac Дмитрия:** для сборки поставлены JDK 21 (Amazon Corretto, `~/tools/amazon-corretto-21.jdk`, путь — в `~/.gradle/gradle.properties`), Android SDK (`~/Library/Android/sdk`, платформа 37; `local.properties` в репозитории не хранится) и Kotlin/Native 2.4.21. Сеть до services.gradle.org и Adoptium на Mac медленная (первая сборка — ~50 минут на скачивание).
- **Тесты:** `BackupPlatformTest` (общий, 8): GCM по векторам NIST, неверный ключ и порча, SHA-256, zip туда-обратно, чужой zip (Python), не zip — проходит и на JVM, и в симуляторе iPhone (`:shared:data:iosSimulatorArm64Test`), то есть копия с iPhone открывается на Android и наоборот. `RemindersTest` +1 (`upcomingForIphoneAhead`: в 10:00 — группа 14:15, дневник 15:05, сводка 21:00; расчёт наперёд ничего не меняет).
- **Нестабильный тест.** `TrainingCardUiTest.sixtyOneMinutesBeforeIsNotChargedSwitchChangesIt` упал в Actions на сборке этой ветки (локально — 3 из 3 зелёные): «Отменить» нажималось, пока карточка ещё выезжала. Тест теперь ждёт кнопку.
- **Проверить (Дмитрий), на Mac:** открыть `iosApp/iosApp.xcodeproj` в Xcode → симулятор iPhone → ▶︎. Пройти первый запуск, завести клиента и тренировку на сегодня через 20 минут, включить «Дневник и напоминания → Дневник сразу», свернуть приложение — уведомление должно прийти через 15 минут после конца тренировки. «Данные → Поделиться копией» → «Сохранить в Файлах», потом «Восстановить из копии» этим файлом. Копию с Android (`trener-backup-….zip`) перетащить в симулятор и восстановить — данные Android должны открыться на iPhone.
- **Для 5.1б (TestFlight) нужно от Дмитрия:** в App Store Connect → «Приложения» → «+» → «Новое приложение»: платформа iOS, имя «Персоналка» (если занято — «Персоналка тренера»), язык русский, Bundle ID `com.akenory.personalka` (если его нет в списке — сначала developer.apple.com → Certificates, IDs & Profiles → Identifiers → «+» → App IDs → `com.akenory.personalka`), SKU — `personalka`. Дальше архив и выгрузка из Xcode (Product → Archive → Distribute App → TestFlight), «Экспортное шифрование» уже отвечено в `Info.plist`.

## Шаг 5.2 подробно

- **Код:** сервер — `server/.../AdminRoutes.kt` (`GET /admin/coaches`, `POST /admin/coaches/{id}/suspend|resume`, не администратору — 403 `admin_only`), `Accounts.summaries` (последний обмен — `coach.synced_at`, кабинеты — действующие `cabinet_access`) и `setSuspended` (меняет только `coach.status`); то, что приостановленному закрыты обмен, вход и кабинеты, было с этапа 2 (`SyncRoutes`, `AuthRoutes`, `Cabinets`). Телефон — `AccountApi.coaches`/`setSuspended`, `AccountRepository.coaches()`/`setSuspended()` → `CoachesResult`, `ClubCoach`; `Account.suspended` из `/me`. Экран — `ui/club/ClubScreen.kt`, пункт `MoreItem.CLUB` (виден, только если `account.admin`). Строки — `ClubFormat`. `FakeServer` знает адреса администратора и `suspended`.
- **Решения:** пункт называется «Клуб», как в ТЗ 5.1, — на шаге 5.3 туда добавятся общие места, запреты и ставки; сейчас в нём только «Тренеры». Сессии приостановленного не закрываются: телефон узнаёт о приостановке из `/me` и обмена, а после «Возобновить» продолжает без нового входа. Администраторы — первыми, дальше по имени; неподтверждённые аккаунты тоже видны («Почта не подтверждена»). «Приглашения» из ТЗ 5.17 не делаются — коды отменены 24.10.2026.
- **Тесты:** `AdminTest` (4: только администратору; список без данных тренеров и с числом кабинетов; приостановка останавливает обмен и вход, записи на месте, «Возобновить» возвращает; администратора не приостановить), `ClubUiTest` (2: приостановить и возобновить коллегу; у коллеги «Клуба» нет), `ClubFormatTest` (2). Первая сборка ветки упала на `SyncUiTest.turnOnCopyLaterThenSyncAndDeleteIt` (не связан с шагом): тест проверял, что раздела «Сервер» нет, раньше, чем экран перерисовался после выхода; теперь он ждёт этого до 5 секунд.
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка» и выкладки сервера:
  1. «Ещё» → внизу списка пункт «Клуб» (вы вошли как администратор). В нём «Тренеры»: первая строка «Дмитрий · вы», ниже — тестовые аккаунты, если есть; под строкой — почта и «Обмен сегодня».
  2. Если коллег нет — подсказка «Коллег пока нет…». Для проверки можно зарегистрировать тестовый аккаунт на втором телефоне (другая почта) — он появится в списке.
  3. Нажать на тестовый аккаунт → «Приостановить» → «Доступ приостановлен», в строке — «Доступ приостановлен». На втором телефоне в «Аккаунте» — строка о приостановке, «Синхронизировать» отвечает «Доступ к серверу приостановлен — данные в телефоне целы».
  4. Нажать снова → «Возобновить» → второй телефон снова синхронизируется без нового входа.
  5. На втором телефоне (не администратор) в «Ещё» пункта «Клуб» нет.

## Шаг 5.1а подробно

- **Код:** `shared/data/.../sync/SyncRepository.kt` — `attach()` → `Attach` (`Done`, `ServerHasData`, `OtherAccount(email, complete)`, `Failed`), `beforeSignOut()` → `SignOutCheck` (`NO_COPY`, `SENT`, `NOT_SENT`), `wipePhone()`; ключ `sync.sent` (при последнем «Выйти» всё ушло); `disconnect()` больше не забывает `sync.owner`. Экраны — `ui/settings/SyncSettings.kt`: `turnOnCopy`, окна `SyncPanel` (sealed) в `SyncPanels`, открытое окно — `SyncTools.panel` (переживает пересборку экрана после входа); `AccountScreen` — `SignInForm(onSignedIn)`, «Выйти» через `beforeSignOut`; `FirstRun.SignInPage` — загрузка сама после входа. Строки — `SyncFormat` (`otherAccount`, `notSent`, «Удалить копию с сервера»), `AccountFormat.WHY` (условия одной строкой), `SENDING`.
- **Решения:** раздел «Сервер» — только после входа; «Включить копию» — для тех, кто вошёл до 5.1а или кому копию открыли позже (вход уже был). Отказ от выбора после входа («Не входить», смахнуть окно, «Понятно») — выход: аккаунт = копия. «Полная копия» другого аккаунта = при его «Выйти» всё ушло + сервер подключён + очередь пуста; выход без связи или 401 (копию стёрли с другого телефона) — не полная, стирать нельзя. «Удалить копию с сервера» оставляет телефону память, чьи данные: вход в тот же аккаунт соберёт копию, вход в другой — не уберёт данные (их больше нигде нет). Отдельных баз под аккаунт нет (решение 26.10.2026). Платность — не решалась.
- **Тесты:** `SyncRepositoryTest` +4 (пустой телефон берёт с сервера; своё «ничьё» не сливается; копия, стёртая с другого телефона, собирается заново — ограничение 2.10а; «Выйти» и стирание только после отправки, полная/неполная копия другого аккаунта), `SyncUiTest` переписан (8: вход включает копию и «Выйти» с «Убрать данные»; выход без связи; «Включить копию», «Синхронизировать», «Удалить копию»; данные на сервере с другого телефона; данные другого аккаунта заменяются; первый запуск грузит сам; копия закрыта; пункт «Нужно сделать»).
- **Проверить на телефоне (Дмитрий)** — нужны два телефона (второй — любой Android 10+). **Перед проверкой — «Данные → Создать копию сейчас».**
  1. Поставить APK поверх прежней. «Ещё → Настройки → Данные → Аккаунт»: вы вошли — всё как было, в «Сервере» статус синхронизации (если копия была подключена) или «Включить копию».
  2. «Выйти» → «Отправляем правки…» → окно «Все правки — на сервере» с галочкой «Убрать данные с этого телефона». Галочку НЕ ставить → «Выйти». Данные в телефоне на месте, раздела «Сервер» нет.
  3. Войти снова → «Копия на сервере включена», обмен идёт, ничего не задвоилось.
  4. Второй телефон: «Войти» на приветствии → почта и пароль → данные загружаются сами, приложение открывается на «Главной».
  5. На втором: «Выйти» → поставить галочку «Убрать данные» → «Выйти» → телефон снова на приветствии. На первом всё на месте.
  6. По желанию: на втором телефоне войти в другой (тестовый) аккаунт после шага 4 без стирания — окно «На телефоне данные аккаунта … Убрать их и загрузить ваши?» → «Не входить» — данные остаются.
  7. «Удалить копию с сервера» — только если хотите проверить: копия удалится, оба телефона выйдут; потом войти на первом — копия соберётся заново.
## Шаг 4.2г подробно

- **Код:** `ui/reconcile/Report1cMappings.kt` — `Report1cMappings` (состояние над разметкой: список, окно услуги, окно имени) и `Report1cMappingsPanel`; окна выбора `ServiceStep` и `NameStep` в `Report1cCard.kt` стали общими (подсказка, подпись главной кнопки, «выбрано сейчас»). Данные — `Report1cRepository.mappings()` (`Mappings1c`, `Service1cView`, `Alias1cView`), `aliasChoices`, `deleteAlias` (мягкое удаление пары); `Report1cDao.observeServices`, `observeAliases`. Строки — `ReconcileFormat.MAPPINGS_*`, `mappingsNote`, `aliasNote`, `name1c`.
- **Решения** (вписаны в ТЗ 5.14): ФИО в списке — «ФИО как в 1С» клиента, иначе ключ имени с заглавных; пары с удалёнными клиентами не показываются (они и так не действуют); услугу не удаляем — только меняем (без услуги строки всё равно спросятся при загрузке).
- **Тесты:** `Report1cUiTest.mappingsCanBeChanged` (место услуги, другой клиент у имени, «Нет такого клиента»), `ReconcileFormatTest`.
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. «Ещё → Сверки» → октябрь → в карточке «Отчёт 1С» строка «Услуги и имена из 1С» с числом услуг и имён.
  2. Нажать → список «Услуги» и «Имена». Нажать на услугу → тип и место выбраны как сейчас; поменять → «Сохранить» → сообщение «Сохранено — загрузите отчёт ещё раз…».
  3. Нажать на имя → вверху клиент с пометкой «выбрано сейчас», ниже похожие; выбрать другого или «Нет такого клиента» — пара пропадает из списка.
  4. Загрузить отчёт ещё раз → сверка пересчитана с новыми ответами (убранное имя спросится снова, если есть похожие).

## Шаг 4.3б подробно

- **Код:** `FreeSlots.STEP` = 30; `FreeSlots.starts` (начала в окне), `byPlace` → `PlaceStarts` / `DayStarts`; `SlotParams.fromDate`/`toDate` и `custom`; `SlotFormat.start` («8.00»), `dayLong` («Вторник (27.10.2026)»), `copyText(places, placeShort)`; `SlotResult(places, waiting)` — пометки по дню и помещению; экран — заголовки помещений, дни, плашки времени (`slotStartTag`), «Свои даты» и «С … По …» (`DatePickerPanel`).
- **Решения:** время в тексте — как написал Дмитрий, «8.00» через точку, без нуля впереди; помещения — по порядку справочника, между ними пустая строка; строка «Свободное время:» убрана; при выборе одного помещения заголовок «ББ:» остаётся — клиенту понятно, о каком бассейне речь; окна выравниваются по 30 мин (конец тренировки 9:50 → следующее начало 10.00).
- **Тесты:** `FreeSlotsTest.startsOnHalfHours`, `copyTextByPlaceWithStartTimes`, остальные пересчитаны на шаг 30; `SlotsUiTest` (5) — на плашки времени.
- **Проверить на телефоне (Дмитрий):**
  1. «Ещё → Свободные слоты»: «ББ:», под ним дни «Вторник (27.10.2026)» и время 7.00, 7.30 …; перед тренировкой в 9:00 последнее — 8.00.
  2. «Свои даты» → выбрать «С» и «По» — список только за эти дни; «Неделя» возвращает обычный период.
  3. Выбрать «ДБ» — только ДБ.
  4. «Скопировать список» → вставить в мессенджер: как в примере Дмитрия, по помещениям.
  5. Нажать на время — новая тренировка на него в этом помещении.

- **Нестабильный тест.** `HomeMoneyUiTest.earnedPlanAndTier` через раз падал и на `main` (здесь — 2 из 4 прогонов, в Actions — на сборке этой ветки): после нажатия на «Деньги» месяц «Зарплаты» не успевал посчитаться. Тест теперь ждёт заголовок месяца — переход проверяется, сам «Заработано» проверяют тесты «Зарплаты». Если на телефоне «Зарплата» с «Главной» откроется пустой — смотреть сюда.

## Шаг 4.3а подробно

- **Код:** `FreeSlots.find` — при `locationId == null` окна по каждому месту из `places` (`day` с этим местом), `FreeWindow.locationId`; запреты в `day` — только своего места, «все места» — уже запрет в каждом; `FreeSlots.suits` — по месту окна; `SlotFormat.copyText(days, placeShort)`, чип «Все»; экран — строки помещений в `Day`, `slotWindowTag` с местом, окно открывает форму со своим местом.
- **Тесты:** `FreeSlotsTest.allPlacesSearchEachPlaceWithItsRestrictions` (запрет ДБ, «все места», повторяющийся по понедельникам), `waitListMarks` и `copyTextHasNoNames` по помещениям; `SlotsUiTest.eachPlaceWithItsRestriction`.
- **Проверить на телефоне (Дмитрий):**
  1. «Ещё → Свободные слоты», место «Все»: под каждым днём строки «ББ» и «ДБ» со своими окнами; в часы запрета ДБ окон ДБ нет, а ББ — есть.
  2. Запрет «на все места» — в эти часы окон нет ни в одном помещении.
  3. Выбрать «ДБ» — только окна ДБ, запреты ДБ учтены.
  4. Нажать на окно в строке «ДБ» — в форме тренировки место ДБ.
  5. «Скопировать список» при «Все» — «Ср 21.10: ББ …; ДБ …»; при одном помещении — без названия.

## Шаг 4.3 подробно

- **Код:** расчёт — `domain/calendar/FreeSlots.kt` (`SlotQuery`, `SlotBusy`, `FreeWindow`, `SlotDay`, `FreeSlots.find`/`day` по минутам: занятое, рамки дня, выравнивание по шагу 15, прошлое сегодня, промежутки начала, Gmax по опорам; `FreeSlots.suits` — пометка листа ожидания; `SlotParams` — запоминаемые параметры, `encode`/`decode`); строки — `format/SlotFormat.kt`; данные — `data/calendar/FreeSlotRepository.kt` (`CalendarRepository.slots`: тренировки, дежурства, запреты, лист ожидания; `forWait` для «Найти время»); экран — `ui/slots/SlotsScreen.kt` (`SlotsRoute` в стопке «Ещё»: `slots` и `slots:wait:<id>`); входы — `SectionScreens` (`openSlots`), `SalaryMonth.EarnedCard`, `CalendarHeader` (меню вида), `FollowupList.WaitItem` (⋮).
- **Решения** (вписаны в ТЗ 4.13, 5.13): параметры — в настройках телефона (`DevicePrefs`, ключ `slots.params`), база не менялась; группа, которую ведёт коллега без тренера, не занимает время; при «любом месте» запрет закрывает время, только если запрещено во всех местах; окно — от первого начала по сетке до конца слота с последнего, обе границы по шагу; с Gmax куски окна могут перекрываться («15:00–16:30, 16:15–21:45»); дни без тренировок по умолчанию не показываются (переключатель «Дни без тренировок»); рамки дня — часы работы календаря; из «Найти время» запомненные параметры не меняются, окно записывает клиента как «Записать».
- **Тесты:** `FreeSlotsTest` (10: окна дня, дежурство занятым, «нет окон с ожиданием 2 часа», промежутки начала, пустые дни, прошлое сегодня, запреты места и всех мест, длительность и дни недели, пометки листа ожидания, текст без имён), `SlotParamsTest` (2), `SlotsUiTest` (4: окна, перерыв, нажатие → форма; копирование; меню календаря; «Найти время» с пометкой и записью клиента).
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. «Ещё → Свободные слоты»: окна на 2 недели по дням с тренировками. Сверить один день с календарём — окна между тренировками, начало после тренировки округлено до 15 минут.
  2. «Перерыв → до 1 ч»: длинные «дыры» посреди дня исчезают, остаются окна рядом с тренировками.
  3. Нажать на окно → новая тренировка на его начало; сохранить — окно пропадает.
  4. «Скопировать список» → вставить в мессенджер: «Свободное время:» и строки по дням, без имён.
  5. Закрыть и открыть экран — параметры те же.
  6. «Зарплата» (если до плана не хватает) → «Найти свободные слоты»; календарь → меню вида → «Свободные слоты».
  7. «Клиенты → Без записи → Ждут время» → «⋮ → Найти время» у записи: дни и время как в записи, окна с пометкой «ждёт»; нажатие на окно — форма с этим клиентом.

## Шаг 4.2в подробно

- **Код:** экран — `ui/reconcile/Report1cResult.kt` (`Report1cResultScreen`, маршрут `Report1cRoute` в стопке «Ещё»); данные — `Report1cRepository.view` (`Report1cItemView`: имя, «ПТ · ББ», слово для администратора, пункт с нынешним статусом), `addFromReport`, `fixInApp`; «Нужно сделать» — `homeTodos(…, report1c)`, `TodoKind.RECONCILE`, `Reconcile1cRules.remind` (3 дня); строки — `ReconcileFormat.itemTitle`, `itemNote`, `appStatus`, `todoNote` и подписи кнопок.
- **Решения** (вписаны в ТЗ 8.4): «Отправить администратору» — все открытые пункты для администратора одним нажатием вместо галочек; «Добавить» кладёт клиента в уже существующую группу того же времени; «Исправить» у «Только в приложении» — отмена без списания; правки пишутся прямо в участие и тренировку (без «Отменить»), дело СПТ пересчитывается.
- **Тесты:** `Report1cRepositoryTest.addAndFixInApp` (в группу, новый клиент и тренировка, статус, лишняя, услуга, повторная сверка — пусто), `Report1cResultUiTest` (2: списки, текст администратору, «Исправить», «Игнорировать»; «Нужно сделать» с 3 днями).
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка» (сначала шаги 1–4 из «Шаг 4.2б подробно»):
  1. После загрузки отчёта октября открывается экран сверки: «Совпало N · Расхождений M». Сверить с ручной сверкой за 1–17 октября: те 3 расхождения статусов — в «Статус или услуга расходятся». Если найдено больше — посмотреть, какие: возможно, в приложении не всё отмечено, или нужна правка правил.
  2. Нажать на пункт → «Исправить в приложении» → пункт исчез; в календаре у тренировки статус как в 1С.
  3. «Отправить администратору» → выбрать мессенджер → текст по строке на пункт; пункты остались с подписью «написал администратору 26.10».
  4. «Главная» → «Нужно сделать» → «Расхождения с 1С»; нажатие открывает «Сверки».
  5. Через 3 дня после «Написал администратору», если в 1С не исправили, пункт снова в «Нужно сделать». Исправили — загрузить свежий отчёт: пункт закроется сам.

## Шаг 4.2б подробно

- **Код:** `ui/reconcile/Report1cCard.kt` — `Report1cLoad` (разбор файла в фоне, «другой тренер», вопросы по одному, сверка), `Report1cCard` (история, «Загрузить отчёт», присланный файл), `Report1cSteps` (окна вопросов); `ReconcileScreen` получил `files`. `PlatformFiles.openReport`, `incoming`, `takeIncoming`, `SharedFile`; Android — `AndroidFiles.receive` и выбор PDF, `intent-filter` `SEND` и `VIEW` для `application/pdf`, `AppLink.Report1c` открывает «Сверки». Подсказки услуг — `Reconcile1cRules.guessType`, `guessPlace`; `Report1cRepository.coachName1c`, `rememberCoach`, `clients`.
- **Решения** (вписаны в ТЗ 5.14): вопросы только про услуги и похожие имена — совсем неизвестных 75 имён не спрашиваем по одному, их строки уйдут в «Только в 1С» с «Добавить в приложение» (4.2в); неполный отчёт не сверяется; «ФИО в 1С» запоминается из первой сверки.
- **Тесты:** `Report1cUiTest` (2: тестовый отчёт — шесть услуг и одно похожее имя, второй раз без вопросов; другой тренер и не тот присланный файл), `Reconcile1cGuessTest` (шесть услуг октября).
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. «Ещё → Сверки» → октябрь: карточка «Отчёт 1С» и кнопка «Загрузить отчёт».
  2. Нажать, выбрать PDF выгрузки 1С → окна «Шаг 1 из N»: «Укажите тип и место для «Персональная тренировка. ББ»» — ПТ и ББ уже выбраны; проверить и «Дальше». Так — для каждой из шести услуг (у «Стартовой тренировки бассейн» место выбрать самому).
  3. Если кто-то в 1С записан чуть иначе, чем в приложении, — «Кто это — «…»?»: выбрать клиента или «Нет такого клиента».
  4. В конце сообщение «Совпало N · Расхождений M», в карточке строка «01.10–31.10.2026 · выгрузка …».
  5. В почте открыть письмо с отчётом → «Поделиться» → «Персоналка»: приложение открывает «Сверки» и сверяет сразу, без вопросов.

## Шаг 4.2а подробно

- **Код:** таблицы — `data/db/entity/Report1cEntities.kt` (`ServiceMapping1cEntity`, `ClientAlias1cEntity`, `ReconciliationEntity`, `ReconciliationItemEntity`), запросы — `Report1cDao`, переход — `Migration10To11`, список синхронизации — `SyncRules.ENTITIES`, `SCHEMA_VERSION = 11`. Логика — `data/reconcile/Report1cRepository.kt`: `questions(report)` (неизвестные услуги и имена), `saveService`, `saveAlias`, `check(report, fileName)` (сверка и сохранение, одна сверка на период), `history`, `reconciliation`, `items`, `unresolved` (открытые и «Написал администратору»), `resolve`.
- **Решения** (вписаны в ТЗ 3.7): одна сверка на период; строка 1С — колонками, а не JSON; пункт без пары после повторной сверки — `FIXED_IN_APP` с моментом закрытия, а не удаление (видно, что исправилось).
- **Тесты:** `Report1cRepositoryTest` (2: услуги и имена спрашиваются один раз; сверка из базы — выгрузка 18.10 10:48, группа коллеги не сверяется, повторная сверка закрывает исправленный статус и сохраняет решения, поздняя выгрузка захватывает новую тренировку), `MigrationTest.version10KeepsClientsAndGetsReport1c`, `newDatabaseIsVersion11`.

## Шаг 4.2 подробно

- **Код:** `shared/domain/.../report1c/Reconcile1c.kt` — модели `AppVisit` (участие из приложения), `Client1c`, `ServiceTarget`, `NameMatch` (`Found` / `Ask` / `Unknown`), `Diff1c` (вид, строка, участие, что разошлось, `key` для повторной сверки), `Reconcile1c` (совпало, расхождения, три списка); правила `Reconcile1cRules`: `match` и `names` (имена), `unknownServices`, `until` и `visitsToCheck` (что сверяется), `compare` (пары и статусы), `sameStatus`, `appStatus` («Добавить» и «Исправить как в 1С»), `carry` (повторная сверка). Перечисления базы — `ReconcileItemKind`, `ReconcileResolution` в `model/Enums.kt`. Строки — `ReconcileFormat`: `summary`, `status1c`, `adminLine`, `adminText`, заголовки списков и проверок файла.
- **Решения** (вписаны в ТЗ 8.3, 8.4): отмены без пары с обеих сторон — не расхождение (денег нет); пары — от самых близких по времени; услуга сравнивается и по типу, и по месту; полные тёзки — выбор, а не «само»; без времени выгрузки сверяется до момента сверки; строки с неизвестным клиентом или услугой в пары не идут.
- **Что выяснилось:** в 1–17 октября в отчёте 203 строки (а не 189 + 4 из примера ТЗ: тот был по выгрузке 18.10 с 204 строками), 5 отмен: 08.10, 10.10, 13.10, 17.10 — детская группа, 11.10 — мини-группа. Какие три из них разошлись у Дмитрия в ручной сверке, в Claude не записано — тест берёт три из них (08.10, 10.10, 13.10); настоящее совпадение проверится, когда Дмитрий загрузит отчёт на шаге 4.2б.
- **Тесты:** `Reconcile1cRulesTest` (9: имена, ближайшая пара, другой день, статусы и услуга, отмены без пары, неизвестные, что сверяется, повторная сверка, строки для администратора), `Reconcile1cFileTest` (3, на тестовом PDF: 3 расхождения за 1–17 октября, весь отчёт сам с собой — 289 совпало, 76 клиентов и 6 услуг).

## Шаг 4.1 подробно

- **Код:** `shared/domain/.../report1c/` — `Inflate` (распаковка Deflate, RFC 1950/1951), `PdfText.pages(bytes)` (страницы → куски текста с координатами: объекты, потоки `FlateDecode`, дерево страниц с наследованием ресурсов, шрифты `Type0`/`Identity-H` с `ToUnicode`, операторы `cm q Q BT Tf Td TD Tm T* TL Tj TJ ' "`), `Report1cParser.parse(bytes | pages)` → `Report1cRead.Read` / `Incomplete(report, expected)` / `NotAReport`, `Report1cParser.otherCoach(report, name1c)` (ТЗ 8.2, п. 5), `Report1cParser.exportedAt(имя файла)`, `Names1c.key` (фамилия + имя, ё → е, для 4.2). Модели: `Row1c`, `Report1c`, `Service1c`, `Status1c`; деньги — копейки.
- **Решения:**
  - PDF читается своим кодом на чистом Kotlin, без PdfBox (≈ 10 МБ к APK) и без `PdfRenderer` Android (текст отдаёт только с Android 15): работает на Android 10+ и без изменений соберётся для iPhone на шаге 5.1. Поддержано ровно то, что пишет 1С (нет потоков объектов `ObjStm` и других сжатий) — другой файл честно получает «Это не похоже на отчёт 1С».
  - Заголовок таблицы у 1С есть не на каждой странице (вверху, внизу или нигде) — страница без заголовка берёт колонки предыдущей; строки заголовка в ячейки не попадают (ТЗ 8.2 поправлен).
  - Строчка привязывается к ближайшей дате не дальше 12 пт — шапка и итоги не попадают в первую и последнюю строку.
  - В отчёте за 1–25 октября шесть названий услуг, а не четыре: ещё «Сплит. ББ» и «Стартовая тренировка бассейн» — 4.2 спросит их тип один раз (ТЗ 8.3).
- **Тестовый файл:** `shared/domain/src/jvmTest/resources/report1c/otchet-oktyabr-2026.pdf` — присланная выгрузка, где ФИО тренера («Тренеров Иван Петрович») и 76 клиентов заменены на придуманные прямо в PDF (тот же шрифт, страницы и итоги). Настоящий файл в репозиторий не попал; на нём те же тесты по числам проходят.
- **Тесты:** `Report1cFileTest` (9, на файле: 289 строк, итоги, статусы, сумма, многострочные ячейки, страница без заголовка, обрезанный файл; распаковка против `java.util.zip`), `Report1cParserTest` (8), `PdfTextTest` (2).
- **Сборки:** здесь `:shared:domain:check :androidApp:assembleDebug` — с зеркалом Maven Central (`-I`).

## Шаг 3.9п подробно

- **Код:** `WhoKind` и `BlockWho.kind` (domain, `CoCoachingFormat.blockWho` — теперь не `null` и у своей «один»); цвета — `whoTone` в `ui/theme/Color.kt`; `BlockInfo.whoKind`, `drawMeta` рисует плашку цветом `WhoTone`.
- **Решения** (вписаны в ТЗ 5.3): цвет — по случаю, который Дмитрий назвал: своя один, своя вдвоём, группа коллеги вдвоём. Группа коллеги, где тренер ведёт один (замена), — тем же пурпурным: группа не его, слова различают. «Ведёт коллега» — сланцевый: тренера на тренировке нет. Цвета не из палитры мест, а свои, тёмные в светлой теме: на светлых блоках ББ и ДБ плашка видна сразу.
- **Картинки** (окно тестов): `/mnt/project-files/calendar-blocks/who-colors-day.png`, `who-colors-dark.png`, `who-colors-wide.png`.
- **Тесты:** `CoCoachingTest.blockShowsWhoLeadsTheGroup`, `ColleagueRepositoryTest.calendarShowsWhoLeadsOnlyWithCoCoaching`, `CalendarUiTest.groupBlocksShowWhoLeads` — обновлены.
- **Проверить на телефоне (Дмитрий):** с включённым совместным ведением у своих групп — зелёная «Один», у группы «с коллегой» — янтарная «Вдвоём · Лена», у группы коллеги — пурпурная, при «Коллега (замена)» — серая «Ведёт Лена»; в тёмной теме плашки светлые и читаются. Выключить совместное ведение — плашек нет.

## Шаг 3.9л подробно

- **Код:** слова — `CoCoachingFormat.blockWho` → `BlockWho(full, short)` (domain); строка «Месяца» и «Списка» — `CalendarFormat.listLine(…, who)`. Данные — `CalendarRepository.trainings`: `CalendarTraining.who` из полей тренировки (`TrainingEntity.sharing()`) и имён коллег, только с `coCoachingEnabled`, у типа GROUP и не отменённой — то же условие, что у строки «Проводим» карточки. Блок — `ui/calendar/DayGrid.kt`: `BlockInfo.who`/`whoShort` (в `lines` — второй строкой), `MetaLine.who`, раскладка в `measureBlock`, рисование в `drawMeta` (подложка — цвет текста блока, текст — цвет заливки).
- **Решения** (вписаны в ТЗ 5.3):
  - Своя группа, которую тренер ведёт один, — без плашки: так выглядят все группы без совместного ведения, плашка на каждой группе стала бы шумом (10.7). Заметна только та, что отличается.
  - Плашка важнее времени, типа и места: своей строкой под именем; именно её потеря в узком блоке привела бы к ошибке. Место всё равно видно по цвету блока.
  - Слова без падежа (пол коллеги не хранится, как в 3.7г): «Вдвоём · Лена», «Ведёт Лена», «Один · числится Лена».
  - Новых цветов нет: плашка — пара цветов самого блока наоборот, контраст тот же, что у текста блока (10.4), оранжевый не тронут.
- **Картинки** (окно тестов, светлая тема; в репозиторий не входят): `/mnt/project-files/calendar-blocks/who-day.png` — «День» на сложенном, `who-three.png` — разложенный, узкие колонки.
- **Тесты:** `CoCoachingTest.blockShowsWhoLeadsTheGroup` (domain), `ColleagueRepositoryTest.calendarShowsWhoLeadsOnlyWithCoCoaching` (data), `CalendarUiTest.groupBlocksShowWhoLeads` (ui).
- **Сборки:** здесь `check :androidApp:assembleDebug` без тестов сервера (сервер не менялся); в Actions зелёные 278 и 280 (ветка `claude/project-thread-rzeqoe`, вторая — после перебазирования на 3.9к), затем сборка `main` после переноса — её APK в релизе «Последняя сборка».
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. «Профиль» → «Совместное ведение групп» выключено: в календаре группы выглядят как раньше.
  2. Включить. Группа, которую ведёте один, — без изменений. Открыть тренировку группы → «Кто ведёт» → «С коллегой» · Лена → «Сохранить»: на её блоке под названием тёмная плашка «Вдвоём · Лена».
  3. Поменять на «Коллега (замена)» — «Ведёт Лена»; в группе, которая числится на коллеге, — «Один · числится Лена».
  4. «3 дня» и разложенный Fold: в узком блоке плашка короче — «Вдвоём», «Один», но видна. Тёмная тема: плашка светлая на тёмном блоке, читается.
  5. «Месяц» и «Список»: у такой группы строка «Группа · ББ · вдвоём · Лена».
  6. Плашка мешает или её мало — сказать: можно, например, показывать «Один» и у своих групп.

## Шаг 3.9и подробно

- **Код:** `SalaryMonth.todayCancelled` (только у текущего месяца) и `monthCancelled` — отменённые тренировки месяца без типов «Дежурство», считаются в `SalaryMonthRules.build`. Строка — `HomeFormat.cancelledLine` («1 отмена», «3 отмены», «5 отмен», ноль — `null`). В `MoneyColumn` (`ui/home/HomeScreen.kt`) — четвёртой строкой мелким приглушённым шрифтом, только если не `null`.
- **Решения** (вписаны в ТЗ 5.2): отмена — статус тренировки «Отменена», со списанием тоже; дежурства не считаются; отмена одного клиента в состоявшейся группе — не отмена; пустое не показывается (10.7). Карточка остаётся одной кнопкой — бюджет экрана не растёт.
- **Тесты:** `SalaryMonthTest.cancelledTodayAndMonth` — сегодня ПТ и группа, 12-го ПТ; дежурство и сентябрь не считаются; у прошедшего месяца нет «сегодня». `HomeMoneyFormatTest` — склонение и `null`. `HomeMoneyUiTest.todayColumn` — «1 отмена» в «Сегодня», «2 отмены» в «За месяц».
- **Сборки:** здесь `check :androidApp:assembleDebug` без тестов сервера — зелёная (зеркало Maven Central через `-I`); номер шага дважды сдвигался из-за параллельных шагов (3.9ж «Макс», 3.9з «Правка результатов»); в Actions зелёные сборки 273 (ветка `claude/project-thread-kl5wta`) и 274 (`main`), APK 0.1.274.
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. «Главная», «Деньги»: если в этом месяце уже были отмены — в колонке «За месяц» под строкой ПТ строка «N отмен».
  2. Отменить сегодняшнюю тренировку — в обеих колонках число отмен растёт на 1, сумма «будет ≈» уменьшается, заработано не меняется.
  3. «Вернуть» её — число отмен уменьшается обратно; когда отмен нет, строки нет.
  4. Отменить дежурство — отмены не меняются.

## Шаг 3.9з подробно

- **Код:** `ui/results/ResultsTab.kt` — `ResultLine` всегда нажимается, стрелка `ChevronRight` после времени, у рекорда свой тег `recordRowTag`; подсказка `ResultFormat.EDIT_HINT` под «Все результаты». `ui/results/ResultForm.kt` — «Удалить» открывает окно `ResultFormat.DELETE_TITLE` со строкой `ResultFormat.deleteLine` («50 м вольный стиль · 39,62 · 10.10.2026»), красная «Удалить» (`RESULT_DELETE_CONFIRM_TAG`) и «Отмена». Хранение и `ResultRepository.save/delete/undo` не менялись — правка даты шла и раньше.
- **Решения** (вписаны в ТЗ 5.11): окно подтверждения поверх «Отменить», а не вместо: случайное нажатие не стирает, а удалённое по ошибке всё равно возвращается. Подсказка — словами тренера, одна строка; стрелка — как у остальных нажимаемых строк приложения.
- **Тесты:** `ResultsUiTest.editDeleteAndUndo` — окно, строка, до «Удалить» ничего не стёрто; `ResultsUiTest.editFromRecord` — рекорд открывает форму, время меняется у той же записи; `ResultRulesTest.lines` — `deleteLine`.
- **Сборки:** здесь `check :androidApp:assembleDebug` без тестов сервера — с зеркалом Maven Central (`-I`); в Actions зелёные сборки 261 и 264 (ветка `claude/project-thread-ocd68z`, 264 — после слияния с main, где 3.9ж занял Макс) и 267 (`main`), APK 0.1.267.
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. Карточка клиента с результатом → «Результаты»: у строк «Личных рекордов» и «Всех результатов» справа стрелка, под «Все результаты» — подсказка.
  2. Нажать на результат с неверной датой → «Дата» → выбрать верный день → «Сохранить»: в списке дата новая, запись не задвоилась.
  3. Нажать на рекорд — открывается та же форма.
  4. В форме «Удалить» → окно «Удалить результат?» с дистанцией, временем и датой; «Отмена» — результат на месте. Снова «Удалить» → «Удалить» — результат исчез, «Отменить» в сообщении возвращает его.

## Шаг 3.13а подробно

- **Правила:** `AvatarAge` получил `BABY`; `AvatarRules.BABY_UNTIL = 4` — до 3 лет включительно малыш. Без даты рождения — как раньше: «Взрослый» → взрослый, иначе ребёнок.
- **Рисунок** (`Swimmer` в `shared/ui/.../components/Avatar.kt`): всё в квадрате 100 × 100, цвета шапочек и белые инициалы прежние (контраст 4,5 : 1 — тот же тест). Волосы — один каштановый цвет, у 60+ — седой. Тренер — кепка цвета человека с тёмным козырьком и надписью «ТРЕНЕР» (`AvatarFormat.COACH_CAP`), футболка того же цвета и белый ворот.
- **Тест** `AvatarUiTest.everyFigureDrawsAndDiffers`: 6 возрастов × мужской, женский, не указан — рисуются и все 18 картинок разные. С `AVATAR_SHEET=путь.png` тест сохраняет лист всех рисунков вдвое крупнее (так сделан `avatars/avatarki-po-vozrastu.png` в общей папке проекта).
- **Проверить на телефоне:**
  1. «Клиенты»: у малышей — соска, у девочек 4–11 — хвостики, у подростков — веснушки и очки на шапочке, у взрослых женщин — длинные волосы и серьги, у мужчин — уши и виски.
  2. «Ещё → Настройки → Профиль»: тренер в кепке с надписью «ТРЕНЕР»; с отчеством «…ович» — мужчина, «…овна» — женщина.

## Шаг 3.13 подробно

- **Код:** правила — `shared/domain/.../client/Avatar.kt` (`AvatarRules`: `initials` — первые буквы имени и фамилии, «?» без обеих; `tone` — своя сумма по ФИО, не `hashCode`, 12 цветов; `age` — `KID` до 12 или без даты и без «Взрослый», `TEEN` 12–17, `ADULT`, `SENIOR` с 60; `client` — пол из карточки или `ClientRules.guessSex`; `coach` — фигура `COACH`), строки — `format/AvatarFormat.kt`. Экран — `shared/ui/.../components/Avatar.kt`: `Avatar` (фото или рисунок на `Canvas` в квадрате 100 × 100 условных точек), `EditableAvatar` (меню), `AvatarPhotos` (какие фото есть, раскодированные — в памяти, `forbid` и `keepOnly`), `PlatformPhotos` (платформа), `ProvideAvatarPhotos` — `MainActivity` оборачивает им `App`, поэтому `App` не менялся. Android — `androidApp/.../AndroidPhotos.kt`: системное окно фото (`PickVisualMedia`, разрешений нет), `ImageDecoder` (поворот по EXIF, уменьшение сразу), квадрат по центру 384 px, JPEG 85 % — около 30 КБ, папка `files/avatars/<id клиента>.jpg`, у тренера — `coach.jpg`. `ClientRepository.ids` — id клиентов для стирания лишних фото, `ClientEntity.avatar(today)` — рисунок клиента.
- **Где видно:** строка списка «Клиенты» (40 dp, слева), шапка карточки клиента (64 dp, слева от имени, со значком карандаша), «Настройки → Профиль» (72 dp над ФИО, рисунок меняется вместе с набранным ФИО). В других списках (родственники, форма тренировки, карточка тренировки) аватарок нет — бюджет экрана; можно добавить позже.
- **Решения:**
  - Фото не синхронизируются и не уходят на сервер (ТЗ 11.5: диск VPS), поэтому на втором телефоне и после «Загрузить данные» на новом телефоне фото нет — только рисунки; копия (7.6) их тоже не содержит. Таблицы не менялись.
  - Согласие (6.1): если последнее согласие клиента из кабинета без галочки фото или отозвано — фото стирается само, в меню только «Нет согласия на фото». Согласия нет совсем (режим «Только телефон», кабинет не открыт) — фото можно: клиенты без кабинета подписывают согласие клуба (10.3).
  - Фото удалённых («Удалить полностью») и объединённых клиентов стираются при следующем изменении списка клиентов; фото тренера остаётся всегда.
  - Цвета — тона мест без красного, оранжевого и янтарного (оранжевый — ровно в пяти местах, 10.4); шапочка — между полосой места и его тёмным текстом, белые буквы на ней — не ниже 4,5 : 1 (тест `ThemeContrastTest.avatarInitialsReadOnEveryCap`). Рисунок одинаков в обеих темах, как фото. Пример всех фигур — `/mnt/project-files/avatars/avatarki-po-umolchaniyu.png`.
- **ТЗ изменено:** 5.8, 5.9, 5.16, 10.3 — уточнения шага 3.13. План: добавлен 3.13.
- **Тесты:** `AvatarRulesTest` (domain, 6: инициалы, цвет, возраст по дате и без неё, пол угадывается, тренер); `AvatarUiTest` (ui, 4: выбрать и убрать фото, без согласия фото стёрто и не выбирается, фото удалённых стираются, а тренера — нет, без фото меню нет); `ThemeContrastTest` +1.
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. **«Клиенты»** — у каждого слева рисованная аватарка: у девочек пучок под шапочкой, у малышей румянец, у взрослых очки для плавания на шапочке; инициалы — имя и фамилия; у одного человека цвет не меняется после перезапуска.
  2. Открыть карточку → нажать на аватарку → «Выбрать фото» → выбрать фото в галерее → фото в карточке и в списке, лицом вверх (не повёрнуто).
  3. Ещё раз нажать → «Другое фото» и «Убрать фото» → «Убрать фото» → снова рисунок.
  4. **«Ещё → Настройки → Профиль»** — аватарка тренера со свистком; поставить своё фото → после перезапуска приложения фото на месте.
  5. На сложенном и разложенном Fold аватарки в списке и карточке одинаковые, ничего не наезжает на имя.
  6. Если есть тестовый клиент с кабинетом и согласием без фото (проверка 2.13а): поставить ему фото → после синхронизации фото пропадает, в меню — «Нет согласия на фото».
## Шаг 3.9к подробно

- **Код:** `SeriesRules.deleteFollowing` — проверка, что тренировка будущая и без отметок, дальше `end` с последним днём накануне; `TrainingCards.deleteFollowing` и `followingCount` (сколько удалит, для окна; меньше двух — выбора нет); в `TrainingCard` подтверждение удаления у тренировки серии — три кнопки, затем окно «Удалить эту и все следующие?». Тексты — `TrainingCardFormat` (`deleteOnly`, `DELETE_FOLLOWING`, `followingText`, `deleteFollowing`, `deletedFollowing`).
- **Решения** (вписаны в ТЗ 5.4 и 4.4):
  - «Эту и все следующие» = «Завершить» накануне: удаляются эта и все следующие тренировки серии, и перенесённые «Только эту»; проведённые, начатые, с фактом или поведением и со списанием остаются (4.4 «прошлое серия не меняет»). Серия не продлевается дальше.
  - План удалённых — в отложенный план клиента (у группы — группы): следующей тренировки серии уже нет, план встанет в первую новую. Дневник есть только у прошедших, их не трогаем.
  - «Только эту» — как было до шага: одна тренировка, дата остаётся пропущенной, план не переносится. Чтобы план перешёл на следующую — «Пропустить дату серии».
  - Второе окно с числом — потому что удаление массовое; «Отменить» в сообщении возвращает тренировки и серию.
  - Работает у ПТ, сплитов, групп и дежурств; раньше у групп и дежурств закончить серию было негде.
- **Тесты:** `SeriesRulesTest.deleteFollowingEndsSeriesTheDayBefore`, `deleteFollowingOnlyFromFuture`; `TrainingCardsTest.deleteFollowingEndsSeriesAndKeepsPast` (прошедшая остаётся, продление не возвращает, «Отменить» возвращает все); `TrainingCardUiTest.deleteSeriesTrainingAndFollowing`.
- **Сборки:** здесь тесты `shared:domain`, `shared:data`, `TrainingCardUiTest` — с зеркалом Maven Central (`-I`); в Actions зелёные сборки ветки `claude/project-thread-2b72c6` 269, 272, 275, 276, 277 (после двух перебазирований на свежий main; номер 3.9и заняли «Отмены на главной», шаг стал 3.9к) и 279 (`main`), APK 0.1.279. Добавлены тесты `PlanAnchorTest.deleteFollowingSendsCarriedPlanToPendingOnce` и `TrainingCardsTest.deleteFollowingWorksForGroupSeries`.
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка». Лучше на тестовом клиенте, чтобы не трогать настоящее расписание:
  1. Создать тестовому клиенту тренировку с повтором (например, каждый пн и чт).
  2. Открыть его тренировку через неделю → «…» → «Удалить»: три кнопки — «Только эту — дата», «Эту и все следующие», «Не удалять».
  3. «Только эту» → удалена одна, остальные на месте (как раньше).
  4. Ещё раз у другой будущей → «Удалить» → «Эту и все следующие» → окно с числом тренировок → «Удалить N тренировок»: эта и все дальше пропали, раньше неё — на месте; сообщение «Удалено: N тренировок с …».
  5. Нажать «Отменить» в сообщении → всё вернулось.
  6. У разовой тренировки «Удалить» спрашивает как раньше — «Удалить» / «Не удалять».
  7. Настоящие тренировки клиентов не изменились.

## Шаг 3.9ж подробно

- **Код:** `ui/clients/MaxMessenger.kt` — `MaxMessenger` (`installed()`, `open(phone)`) и `LocalMaxMessenger` (по умолчанию `null` — кнопки нет: тесты, iPhone); кнопка — в `ClientCard` рядом со звонком, значок `PIcons.Chat`. Android — `AndroidMax`: пакет `ru.oneme.app`, назван в `<queries>` манифеста (иначе с Android 11 не виден), номер — в буфер, Макс — через `getLaunchIntentForPackage`; `MainActivity` подаёт его через `CompositionLocalProvider`.
- **Решения** (вписаны в ТЗ 5.9):
  - Ссылки на чат по номеру у Макса нет: в dev.max.ru/help/deeplinks — только `max.ru/<бот>?start=`, `?startapp=` и `max.ru/:share?text=`; личная ссылка `max.ru/u/…` — хеш, по номеру её не получить. Поэтому — буфер обмена и открытый Макс, дальше «Контакты» → «+» → «Найти по номеру» → вставить. Если у родителя в Максе запрещён поиск по номеру — найти не выйдет, это настройка самого Макса.
  - Макс не установлен — кнопки нет, а не «Установите Макс»: выключенное не показывается (10.7). Поставили Макс — кнопка появится при следующем открытии карточки.
  - Кнопка только в карточке клиента; в «Без записи» и «Ждут время» — по-прежнему звонок (не больше трёх кнопок, 10.7).
- **Тесты:** `ClientsUiTest.maxButtonNextToCall` — без Макса кнопки нет, с Максом есть, нажатие отдаёт номер `+79199224108` и показывает подсказку.
- **Сборки:** здесь `check :androidApp:assembleDebug` без тестов сервера — с зеркалом Maven Central (`-I`); в Actions зелёные сборки 262 (ветка `claude/project-thread-491pco`) и 263 (`main`), APK 0.1.263.
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. Открыть клиента с телефоном «Для связи» → «Инфо»: справа от номера два значка — чат (Макс) и трубка.
  2. Нажать значок чата — открылся Макс, внизу в «Персоналке» мелькнула подсказка про «Найти по номеру».
  3. В Максе «Контакты» → «+» → «Найти по номеру» → долгое нажатие в поле → «Вставить»: номер встал, найден нужный человек.
  4. Трубка по-прежнему открывает звонок.

## Шаг 3.9е подробно

- **Код:** поле `TrainingTypeEntity.dutyColor` и `TypeDraft.dutyColor` (пишется только у вида DUTY — `SettingsRepository`), переход `Migration8To9`, `SyncRules.SCHEMA_VERSION = 9` (сервер принимает 8 и 9; телефон со старой сборкой новое поле пропускает). Зона дежурства берёт `type.dutyColor ?: place.color` (`CalendarRepository.zones`) — от неё красятся сетка, «Месяц» и «Список». Форма — `ui/setup/TypeEditor.kt`: раздел «Цвет дежурства» (чип «Как у помещения» и `ColorPalette`) и `DutyPreview`; кружок типа в «Местах и типах» — `SettingsScreens`.
- **Решения** (вписаны в ТЗ 3.3, 5.3, 5.16):
  - Цвет — у типа «Дежурство», а не в «Календаре» настроек: у тренировок цвет задаёт место, у дежурства — сам тип, и тренер ищет его там же, где оттенки типов.
  - По умолчанию цвета нет — «Как у помещения»: у Дмитрия ничего не меняется без его выбора. Предлагаю сланцевый (серый) или янтарный: оба не совпадают с ББ и ДБ.
  - Палитра та же, что у мест, — новых цветов и проверок контраста не нужно; заливка — те же 20 %.
- **Картинки** (`/mnt/project-files/calendar-blocks/`): `duty-place.png` — дежурство цвета ББ сливается с блоками, `duty-slate.png` — сланцевым видно, `duty-editor.png` — форма.
- **Тесты:** `MigrationTest.version8KeepsTypesAndGetsDutyColor`, `newDatabaseIsVersion9`; `CalendarRepositoryTest.zonesOfDays` — свой цвет и возврат к цвету места; `SettingsUiTest.dutyOwnColor` — выбор, сохранение, «Как у помещения», у ПТ раздела нет.
- **Сборки:** здесь `check :androidApp:assembleDebug` без тестов сервера — с зеркалом Maven Central (`-I`); в Actions зелёные сборки 258 (ветка `claude/project-thread-w6ich6`, с тестами сервера) и 259 (`main`), APK 0.1.259; выкладка сервера 52 запущена следом — сервер с версией схемы 9 нужен телефону с этой сборкой для обмена.
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. «Ещё → Настройки → Места и типы → Дежурство»: под «Как работает» — «Цвет дежурства», выбран «Как у помещения».
  2. Выбрать, например, сланцевый — образец ниже показывает заливку с блоком ПТ поверх. «Сохранить» — кружок у «Дежурства» в списке стал этого цвета.
  3. «Календарь»: дежурства закрашены новым цветом, полоска у края — тоже; тренировки поверх видны отдельно. В «Месяце» и «Списке» полоса строки «Дежурство» — новым цветом.
  4. Снова открыть «Дежурство» → «Как у помещения» → «Сохранить» — всё как раньше.
  5. Если подключён сервер — на втором телефоне после обмена цвет тот же.

## Шаг 3.9д подробно

- **Код:** имя — `CalendarFormat.blockName` (domain, `ClientName.short` через « / »; группа и тренировка без клиентов — как `title`); в `CalendarTraining` новое поле `name` (у `title` прежний смысл — короткое имя для «Главной»). Блок — `ui/calendar/DayGrid.kt`: `BlockInfo` хранит имя, время, начало, тип и место (`lines` — для TalkBack и тестов), раскладку по ширине и высоте решает `measureBlock` при рисовании (замеры кэшируются по числу строк и значкам — щипок их не пересчитывает), рисуют `drawBlock` и `drawMeta`. «Месяц», «Список» (`CalendarAgenda.TrainingRow`) и список «+N» (`CalendarScreen.MorePanel`) показывают `name`.
- **Решения** (вписаны в ТЗ 5.3):
  - Строк — сколько входит по 16 dp, а не три вида по таблице 56/40 dp; таблица высот в ТЗ заменена. Число значков — по-прежнему по `BlockRows` (ниже 56 dp — один).
  - Плашки вместо значков-картинок: тип и место — слова тренера («ПТ», «ББ»), картинки пришлось бы угадывать. Подложка цвета фона на 60 % — светлее блока в светлой теме и темнее в тёмной, контраст текста не падает ниже, чем у самого блока (ТЗ 10.4). Новых цветов нет, оранжевый не тронут.
  - Порядок, в котором уходит лишнее: конец времени → время (видно по сетке) → тип; место остаётся дольше всего (ТЗ 5.3: по нему различают бассейны). В блоке в одну строку (30 минут) время и плашки — только если имя рядом с ними входит целиком: имя важнее.
  - Перенос имени — по словам, «/» остаётся в конце строки; слово шире строки — с многоточием (Compose иначе рвёт слово посреди: «Ники / тин»).
- **Картинки** (окно тестов, светлая и тёмная тема; в репозиторий не входят): `/mnt/project-files/calendar-blocks/` — «День» на сложенном, «3 дня» на сложенном, «5 дней» на разложенном 760 dp, «День» в тёмной теме.
- **Тесты:** `CalendarFormatTest.blockNamesInFull` (domain); в `CalendarUiTest`, `TrainingFormUiTest`, `TrainingCardUiTest`, `PlanCarryUiTest` имена блоков — полные, `lines` блока — имя, время, «тип · место».
- **Сборки:** здесь `check :androidApp:assembleDebug` без тестов сервера — с зеркалом Maven Central (`-I`); при перебазировании номер 3.9г оказался занят («Дневник выключен по умолчанию») — шаг стал 3.9д. В Actions зелёные сборки 256 (ветка `claude/project-thread-w6ich6`) и 257 (`main`), APK 0.1.257. `SalaryMonthUiTest.unfoldedMonthsOnTheLeft` один раз упал здесь в полном прогоне и прошёл отдельно и в Actions — нестабилен, к шагу не относится.
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. «Календарь» → «День» на сложенном: на блоках полные фамилия и имя, под ними время и две плашки — тип и помещение. Плашки читаются, но не бросаются в глаза; в тёмной теме тоже.
  2. Тренировка на 30 минут: в одну строку «Белова Ева 16:00 [Груд] [ДБ]», а если не входит — только имя.
  3. «3 дня» на сложенном: имя переносится на вторую строку (фамилия, ниже имя), слова не рвутся посередине; внизу — плашки, а время — если входит.
  4. Две тренировки в одно время (узкие половинки): видно хотя бы начало фамилии и плашку помещения.
  5. Разложить Fold: «5 дней» и «7 дней» — то же; сложить обратно — ничего не сбилось. Щипком увеличить час — у высоких блоков появляется полное время «15:00–15:50».
  6. «Месяц» и «Список»: имена тоже полные. На «Главной» имена прежние — «Иванов И.».
  7. Если какая-то плашка лишняя (например, тип «ПТ» на каждом блоке надоедает) — сказать, уберём или сделаем выключаемой.

## Шаг 3.12 подробно

- **Код:** правила — `shared/domain/.../calendar/VacationNotice.kt` (`VacationNoticeRules.days` — дни серии, которые забирает отпуск: удалённые тренировки с участниками и ещё не созданные дни; `touches` — строка на клиента со всеми его днями, дежурства в конце; `open`); строки — `CalendarSettingsFormat` (`vacationDelete`, `vacationDays`, `vacationTitle`, `noticeList`, `NOTICE_*`), `HomeFormat.names`, сводка — `ReminderFormat`. Данные — `CalendarSettingsRepository`: `vacationPreview`, `vacation` пишет строки `VacationNoticeEntity`, `undo(undo, notices)`, `notices(today)`, `notified(id, done)`; общий расчёт `plan` (у группы без созданной тренировки — состав на дату `membersOn`). База — версия 7, `Migration6To7`, `SyncRules.SCHEMA_VERSION = 7`, таблица в `SyncRules.ENTITIES`. Экраны — окно отпуска в `ui/settings/CalendarSettings.kt` (`InfoRow`), пункт `TodoKind.VACATION_NOTICE` в `homeTodos` и окно `ui/home/VacationNotices.kt`.
- **Решения** (вписаны в ТЗ 5.16, 5.2, 3.4):
  - Вариант выбрал Дмитрий: «Список + дело» — список до удаления и дело на «Главной» с отметкой по каждому.
  - Число на кнопке и в сообщении — все пропадающие тренировки, включая дни за горизонтом серий (раньше в сообщении — только уже созданные).
  - Дежурства показываются в списке, но в дело «Предупредить» не идут: предупреждать там некого.
  - В группе — каждый ребёнок отдельно: родителей предупреждают по одному.
  - Отпуск по-прежнему хранится пропусками дат в сериях; новая таблица — только список «кого предупредить».
- **Тесты:** `VacationNoticeRulesTest` (domain, 5); `CalendarSettingsTest` (data, +2: список до записи — ПТ, группа, дежурства, база не меняется; дело — «Предупредил», «Отменить», уходит после отпуска и после «Отменить» отпуска; дни за горизонтом); `MigrationTest` (+1: версия 6 → 7); `CalendarSettingsUiTest` (+1 и правка: строка «Орлова Ксения», кнопка «Удалить 1 тренировку», пункт на «Главной» и «Предупредил»). Здесь `check :androidApp:assembleDebug` без тестов сервера — зелёная (540 + 217 + 192), схема `7.json` записана сборкой. В Actions зелёные 241 (ветка) и 244 (`main`), APK 0.1.244.
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка» (база перейдёт на версию 7, перед переходом — копия):
  1. **«Ещё → Настройки → Календарь → Отпуск с … по …»** → выбрать неделю: под датами «Кого предупредить» — клиенты с днями, «Дежурства»; кнопка «Удалить N тренировок». «Отмена» — ничего не удалилось (проверка шага).
  2. Нажать «Удалить N тренировок» → сообщение с тем же числом и «Отменить».
  3. **«Главная»** → «Предупредить об отпуске» с именами и числом → окно: «Отпуск 02.11–08.11», строки клиентов, «Предупредил» у каждого. Отметить одного — строка ушла, число уменьшилось; «Отменить» в сообщении — вернулась.
  4. «Скопировать список» → вставить в мессенджер: «Отпуск …» и строки «Фамилия Имя — дни».
  5. Отметить всех — пункт исчез. Или: «Отменить» сразу после записи отпуска — тренировки на месте, пункта нет.
  6. Если телефон подключён к серверу — строки и отметки видны и на втором телефоне.

## Шаг 3.9а подробно

- **Код:** `SalaryMonth.todayPt` и `todayPtAhead` — ПТ сегодня, проведено и ещё запланировано (`PayRules.ptCount`, как у ступени); заработано сегодня и впереди — прежние `today` и `todayAhead`. Строки — `HomeFormat.TODAY`, `MONTH`, `willBe`, `ptLine`; `tierLine` теперь без числа ПТ («Ступень 1 · …») и `null` при выключенных ступенях. Карточка — `MoneyBlock` и новая `MoneyColumn` в `ui/home/HomeScreen.kt`, вызывается первой в `Blocks`.
- **Решения** (вписаны в ТЗ 5.2):
  - «Будет» — тот же прогноз, что во вкладке «Месяц» (запланированные считаются состоявшимися, дежурства — по часам), со знаком ≈, как везде у прогноза.
  - Строка «Прогноз ≈ …» без плана убрана: прогноз уже в колонке «За месяц».
  - «Нужно сделать» не в колокольчик: пункты — дела, а не уведомления; счётчик и так на значке «Главной».
- **Тесты:** `HomeMoneyFormatTest` (domain, 4) — `willBe`, `ptLine`, новая строка ступени. `HomeMoneyUiTest` (5) — колонки без тренировок сегодня («тренировок нет», «без ПТ»), `todayColumn`: утром ПТ проведена, вечером впереди — «920 ₽», «будет ≈ 1 840 ₽», «1 ПТ · будет 2», месяц «2 760 ₽», «будет ≈ 4 600 ₽», «3 ПТ · будет 5».
- **Сборки:** здесь `check :androidApp:assembleDebug` без тестов сервера — зелёная (зеркало Maven Central через `-I`); в Actions зелёная сборка 233 (ветка `claude/project-thread-ymohyu`), в `main` — 237, APK 0.1.237.
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. «Главная»: первым блоком «Деньги · октябрь», слева «Сегодня», справа «За месяц».
  2. «Сегодня» — сумма как «сегодня +… ₽» во вкладке «Месяц» «Зарплаты»; «будет ≈» — она же плюс «впереди ≈».
  3. «За месяц» — сумма как «Заработано», «будет ≈» — как «Прогноз».
  4. Отметить ПТ «Проведено» — в обеих колонках число ПТ растёт на 1, «будет» не меняется.
  5. Сложить и разложить Fold: на разложенном «Деньги» — первыми справа.

## Шаг 3.9в подробно

- **Код:** сверка дежурств — `DutyCheck`, `DutyRow`, `DutyCheckState`, `DutyCheckRules.build` в `shared/domain/.../money/DutyCheck.kt` (дежурства месяца без отменённых, деньги — из `MonthPay` того же месяца); строки — `ReconcileFormat`; в `SalaryMonthData` — поле `duties`, в `SalaryRepository` — `setDutiesChecked`; экран — `ui/reconcile/ReconcileScreen.kt`, пункт «Ещё» — `MoreItem.RECONCILE` («Сверки»); в «Зарплате» вместо кнопки — `ClosedMark`, `SalaryFormat.CLOSED_WHERE`.
- **База:** версия 8 — `month_record.dutiesCheckedMin INTEGER` (`Migration7To8`; версия 7 — «Отпуск» шага 3.12, пришёл в main параллельно), `SyncRules.SCHEMA_VERSION = 8`; сервер принимает 7 и 8, телефон со старой сборкой продолжает обмен (новое поле он пропускает).
- **Решения** (вписаны в ТЗ 5.14, 5.1, 5.12, 3.6, 4.1, 8):
  - «Месяц сверен» перенесён, а не продублирован: одна кнопка в одном месте (10.7). Отметка «Сверен» в «Зарплате» осталась — видно, почему правки спрашивают подтверждение.
  - «Дежурства сверены» хранит часы на момент отметки (как «Рассчитались» хранит сумму): изменение после сверки видно сразу. Отметка ничего не блокирует.
  - В тексте «Поделиться» денег нет: у клуба своя ставка, а сверяются часы. «За кого» — имя как написал тренер, без склонения: «за кого: Александра».
  - Вида сверки без данных нет (10.7): карточки «Дежурства» нет, если в месяце нет дежурств; будущий месяц — «Ноябрь ещё не начался — сверять нечего». Карточка «Отчёт 1С» появится на шаге 4.2.
  - Шаг вставлен в этап 3 как 3.9в (до приёмки 3.11; номера 3.9а и 3.9б заняли параллельные шаги): он про зарплату и дежурства, а 4.2 теперь лишь добавляет карточку 1С в готовый раздел.
- **Тесты:** `DutyCheckTest` (domain, 3) — порядок и состав строк, часы и деньги как в «Зарплате», текст для администратора, отметка и изменение часов, будущий месяц. `MigrationTest.version7KeepsMonthAndGetsDutyCheck` и `newDatabaseIsVersion8` (data). `ReconcileUiTest` (ui) — «Месяц сверен» в «Сверках», итог дежурств, «за кого», «Дежурства сверены» → 480 мин в базе, новое дежурство → «потом часы изменились», ноябрь — «сверять нечего». `SalaryMonthUiTest.chartAndCloseMonth` — в «Зарплате» кнопки нет, у сверенного отметка.
- **Сборки:** здесь `check :androidApp:assembleDebug` без тестов сервера — с зеркалом Maven Central (`-I`); в Actions зелёные сборки 234, 242, 246, 249 (ветка `claude/project-thread-246q3m`: параллельно в main пришли 3.9а, 3.9б и 3.12 — номер шага стал 3.9в, база — версия 8) и 250 (`main`), APK 0.1.250; выкладка сервера 48 зелёная.
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. «Ещё»: пункт называется «Сверки». Открыть — сверху «Октябрь 2026» со стрелками.
  2. Карточка «Зарплата за месяц»: «Заработано …» совпадает с «Зарплатой»; «Месяц сверен» → «Сверен» и «Снять сверку»; правка тренировки октября спрашивает подтверждение. В «Зарплате» кнопки больше нет, у сверенного — «Сверен» и «Снять сверку — в «Ещё → Сверки»».
  3. Карточка «Дежурства»: все дежурства октября, часы и «за кого» верные; «Проведено … ч · … ₽» совпадает с дежурствами в разбивке «Зарплаты».
  4. «Поделиться» — текст уходит в мессенджер, в нём даты, время, часы и «Итого», без денег.
  5. «Дежурства сверены» → «Сверены». Добавить или удалить проведённое дежурство — в карточке «Сверены на …, потом часы изменились — теперь …».
  6. Стрелка вперёд на ноябрь — «Ноябрь ещё не начался — сверять нечего». На разложенном Fold «Сверки» открываются справа от списка «Ещё», сложение не сбрасывает месяц.

## Шаг 3.9 подробно

- **Код:** аванс месяца — `AdvanceState` и `Payouts.advance` в `shared/domain/.../money/Month.kt` (`ask(today)` — с дня аванса, пока сумма не введена); строки карточки и пункта — `HomeFormat` (`moneyTitle`, `forecastPercent`, `tierLine`, `ADVANCE`, `advanceNote`, `SALARY_NOT_SET…`); уведомление — `Reminder.Advance`, `ReminderSettings.advance`, `ReminderRules.ADVANCE_TIME` и параметр `advance` (дни аванса без суммы) у `due`/`next`; строки — `ReminderFormat.ADVANCE_*`. Данные — `SalaryRepository.advance(month)`: только схемы и записи месяцев, без пересчёта зарплаты (пункт считается в `App` для счётчика дел в любом разделе). Карточка — `MoneyBlock` и `HomeMoney` в `ui/home/HomeScreen.kt`; месяц читается в `SectionScreen` только пока открыта «Главная» (`SalaryRepository.month` — тот же расчёт, что во вкладке «Месяц»). Окно аванса по просьбе — `advanceAsk` в `App` → `SalaryScreen` → `SalaryMonthScreen` (вкладка «Выплаты», этот месяц, окно); ссылка уведомления — `AppLink.Advance`. `Reminders` получил `salary` (`settings.months`) и настройку телефона `advance` (`reminders.advance`, по умолчанию вкл.), строка «Аванс» — в `ReminderSettings.kt`.
- **Решения** (вписаны в ТЗ 5.2, 5.19):
  - Без плана полосы нет, вместо неё «Прогноз ≈ … ₽»: полоса без конца ничего не показывает.
  - «до 151 ещё 49 ПТ» — по проведённым, как во вкладке «Месяц»; ступень 3 — без хвоста.
  - Текст приглашения сокращён до «Посчитаю заработок, ступень и выплаты по вашим тренировкам.» — в макете «Три шага», а в мастере их бывает четыре.
  - «Аванс» — настройка телефона (как «План на день»): новая версия базы ради выключателя не делалась. Стоит не под «Дополнительно», потому что включён по умолчанию.
  - Пункт «Введите сумму аванса» держится до конца месяца, пока сумма не введена; в сводке он тоже есть («введите аванс»).
- **Тесты:** `HomeMoneyFormatTest` (domain, 3) — строки ступени всех видов, «60 % плана», «прогноз 97 %», «Деньги · октябрь», аванс с 25-го и только без суммы, схема без аванса. `ReminderRulesTest.advanceAtSevenOnAdvanceDay` — 19:00 дня аванса, не повторяется, выключатель, будильник на следующий месяц. `RemindersTest.advanceOnAdvanceDayAtSeven` — уведомление из базы и ссылка на окно аванса. `HomeMoneyUiTest` (4) — «Настроить зарплату» ведёт в мастер; сумма, «Прогноз ≈ 2 760 ₽», строка ступени, после плана 3 680 ₽ — «50 % плана» и «прогноз 75 %», нажатие — «Зарплата»; 25.10 пункт → окно аванса с 10000 → «Сохранить» → «получен», пункт ушёл; 24.10 пункта нет.
- **Сборки:** здесь `check :androidApp:assembleDebug` без тестов сервера (сервер не менялся) — с зеркалом Maven Central (`-I`); в Actions зелёные сборки 229 (ветка `claude/project-thread-gbs8le`) и 230 (`main`), APK 0.1.230.
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. **«Главная»: карточка «Деньги» видна без прокрутки** (на сложенном Fold, проверка шага): «Деньги · октябрь», сумма как «Заработано» во вкладке «Месяц», полоса, «N % плана · прогноз M %», строка ступени.
  2. Сумма и проценты совпадают с «Зарплатой» до рубля; нажатие на карточку открывает «Зарплату».
  3. Сегодня 25-е: если в схеме есть аванс и сумма не введена — в «Нужно сделать» пункт «Введите сумму аванса» с ожидаемой суммой. Нажатие → сразу окно «Аванс 25.10» с суммой → «Сохранить»: пункт уходит, в «Выплатах» — «получен».
  4. В 19:00 25-го (если сумму ещё не ввели) приходит уведомление «Аванс · Введите сумму аванса»; нажатие открывает то же окно.
  5. «Ещё → Настройки → Дневник и напоминания»: строка «Аванс» включена; выключили — уведомление 25-го не приходит.
  6. На разложенном Fold «Деньги» — справа третьим блоком.
  7. Ввод ставок и сверка октября с таблицей — проверка Дмитрия (не делалась в шаге).

## Шаг 3.8в подробно

- **Код:** книга — `shared/domain/.../backup/Xlsx.kt` (`XlsxCell` — текст, целое, деньги в копейках, сотые, дата; `XlsxSheet`; `Xlsx.files` — файлы архива: `[Content_Types].xml`, связи, `workbook.xml`, `styles.xml`, листы; строки прямо в ячейках `inlineStr`, деньги и сотые — строкой из целых без `Double`, дата — число дней Excel со своим форматом `dd.mm.yyyy`, первая строка закреплена). Листы — `backup/ExcelExport.kt` (`ExcelClient`, `ExcelTraining`, `ExcelResult`; `ExcelExport.sheets`, `salarySheet` из `SalaryYear` со строкой «Итого ГГГГ» жирным). Строки — `format/ExcelFormat.kt`, имя файла — `BackupRules.excelFileName`, подпись блока — `BackupFormat.EXPORTS`. Данные — `BackupRepository.excel()`: клиенты, состав групп, тренировки, участие, результаты (новые запросы `TrainingDao.allTrainings/allParticipations/allResults`, таблицы не менялись), зарплата — `SalaryRepository.year` за годы с первой тренировки по нынешний; zip — тот же `BackupPlatform.zip`. Экран — кнопка `EXCEL_EXPORT_TAG` в `ui/settings/DataSettings.kt`, mime `Xlsx.MIME`.
- **Решения** (вписаны в ТЗ 7.6, 5.16):
  - .xlsx пишется сам, без Apache POI: POI — десятки мегабайт и только Java, а на iPhone нужен общий код. Формат простой: пять XML-файлов в zip.
  - Деньги, даты, количества и секунды результата — числами с форматом, а не текстом: в Таблицах их можно сложить и отсортировать. Время результата — двумя столбцами: «1:03,17» для глаз и 63,17 для сортировки.
  - Заметка «для себя» в файле есть: выгрузку получает сам тренер, как и копию; в кабинет она по-прежнему не попадает (6.2).
  - Пароля у выгрузки нет: это файл для чтения, а не копия. Без лишних окон — одно нажатие.
- **Тесты:** `ExcelExportTest` (domain, 4) — буквы столбцов, копейки строкой, дни Excel, экранирование XML; состав книги и закреплённая строка; строка тренировки (клиенты с отметками, «я и Лена»); зарплата: месяцы, прогноз только у идущего, «Итого 2026» = суммы «Года». `ExcelExportRepositoryTest` (data) — книга из базы: все XML читаются, четыре листа, клиенты по порядку с числом занятий и последней датой, тренировки, результат 1:03,17 и 63,17, заработано месяцев и итог = `SalaryRepository.year`. `DataSettingsUiTest` — «Выгрузить в Excel» отдаёт в «Поделиться» `trener-data-20261020.xlsx`. Вручную: файл из теста открыт openpyxl (форматы `#,##0.00` и `dd.mm.yyyy`) и LibreOffice (перевод в .ods и .csv без ошибок).
- **Сборки:** здесь `check :androidApp:assembleDebug` без тестов сервера (сервер не менялся) — с зеркалом Maven Central (`-I`); в Actions зелёные сборки 227 (ветка `claude/project-thread-bwvih6`) и 228 (`main`), APK 0.1.228.
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. «Ещё → Настройки → Данные» → внизу блок «Выгрузки»: «Выгрузить в календарь (.ics)» и «Выгрузить в Excel».
  2. «Выгрузить в Excel» → «Поделиться» → отправить себе в Telegram или открыть в Google Таблицах (или Excel) — **файл открывается** (проверка шага), четыре листа.
  3. «Клиенты»: все клиенты, сначала занимающиеся; даты — «22.10.2026»; «Был на тренировках» — число.
  4. «Тренировки»: прошлые и запланированные, клиенты с отметками отмены.
  5. «Результаты»: время «1:03,17» и секунды числом.
  6. **«Зарплата по месяцам»: сумма каждого месяца совпадает с вкладкой «Год»** в «Зарплате», «Итого 2026» — с «Заработано за 2026» (проверка шага).
  7. Ввод ставок и сверка октября с таблицей — проверка Дмитрия (не делалась в шаге).

## Шаг 3.8а подробно

- **Код:** экран — `ui/salary/SalaryMonth.kt` (`SalaryMonthScreen`): на широком (`LocalWide`) правая часть остаётся тем же деревом со сдвигом слева (как в `AppShell`), а слева поверх — `YearSide` из `ui/salary/SalaryYear.kt` (год со стрелками `SALARY_SIDE_PREV_TAG`/`NEXT`, итог года, строки `SideRow` с `TwoPartBar` высотой 4 dp). Ширина левой колонки — 45 % экрана, от 280 до 360 dp. Вкладка `YEAR` на широком не показывается, но выбранная вкладка хранится как была; год читается, пока открыт «Год» или экран разложен. Заголовок справа на разложенном — месяц без года (`SalaryFormat.monthName`), у заголовка появился тег `SALARY_TITLE_TAG`. Доли полоски — `YearMonthRow.planShareDone` и `planShareForecast` (domain), подпись для TalkBack — `SalaryFormat.yearSideDescription`, «без плана» — `SalaryFormat.YEAR_NO_PLAN`.
- **Решения** (вписаны в ТЗ 5.12):
  - Слева — те же строки месяцев, что во вкладке «Год» (тот же `SalaryYear`), поэтому суммы слева и в «Годе» всегда совпадают.
  - Стрелки месяца справа оставлены, хотя на макете PayUnfolded их нет: будущих месяцев слева нет, а план и прогноз следующего месяца нужны. Стрелки года — слева.
  - «Год» на разложенном не дублируется вкладкой. Сложили на «Годе» — снова «Год», разложили — «Месяц».
- **Тесты:** `SalaryYearTest.sideBarAndDescription` (domain) — доли полоски (60 %, прогноз упирается в план, без плана — 0, перевыполнение — 1) и подписи. `SalaryMonthUiTest.unfoldedMonthsOnTheLeft` — разложено 760 dp: слева сентябрь и октябрь, октябрь выбран, вкладки «Год» нет; на «Выплатах» выбрать сентябрь — заголовок «Сентябрь», вкладка остаётся, «Заработано» 920 ₽; сложить — «Сентябрь 2026», 920 ₽, левой колонки нет; разложить — сентябрь выбран; стрелка года назад — 2025 пуст.
- **Сборки:** здесь `check :androidApp:assembleDebug` без тестов сервера (сервер не менялся) — с зеркалом Maven Central (`-I`); в Actions зелёные сборки 224 и 225 (ветка `step-3.8а`), `main` — 226, APK 0.1.226.
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. Разложить Fold, открыть «Зарплату»: слева «2026», «Заработано за 2026» и месяцы с полосками, октябрь — на светлой карточке; справа «Октябрь» с вкладками «Месяц», «Выплаты» (и «Коллеги», если включено совместное ведение).
  2. **Выбор месяца слева меняет правую часть** (проверка шага): нажать «Сентябрь» (если есть) — справа сентябрь, открытая вкладка та же.
  3. **Сложение не сбрасывает выбор и прокрутку** (проверка шага): прокрутить «Месяц» вниз, сложить — тот же месяц и место; разложить — снова две части, выбран тот же месяц.
  4. Сумма октября слева равна «Заработано» справа; итог года — как во вкладке «Год» на сложенном.
  5. Стрелки слева листают годы, справа — месяцы (для плана следующего месяца).
  6. Ввод ставок и сверка октября с таблицей — проверка Дмитрия (не делалась в шаге).

## Шаг 3.8б подробно

- **Код:** расчёт — `shared/domain/.../money/SalaryYear.kt` (`YearMonthRow` — итоги месяца из `SalaryMonth`: заработано, прогноз у текущего, план, НДФЛ, на руки, ПТ, дети, дежурства, `percent`, `planMet`; `SalaryYear` — строки и суммы, `planMonths`/`planMetMonths`, `chartMax`; `SalaryYearRules.months` — какие месяцы считать, `build` — отбрасывает месяцы до первого с работой). Строки — `SalaryFormat` (раздел «Год»: `yearTitle`, `yearPlan`, `yearRow`, `yearCounts`, `monthShort`, `yearBarDescription`). База: `MoneyDao.observeAdjustmentsBetween` и `observeSettlementsBetween` (только запросы, таблицы не менялись); `SalaryRepository.month` теперь частный случай `months(list)` — одно чтение базы на все месяцы года, у каждого месяца своё окно тренировок (два месяца истории), как раньше; `SalaryRepository.year(year, today)`. Экран — `ui/salary/SalaryYear.kt` (`YearTab`: итог, плитки, `YearChart` на Canvas, строки месяцев), вкладка `SalaryTab.YEAR` в `SalaryMonth.kt`; на ней `MonthBar` показывает год и листает по 12 месяцев, год читается только пока открыта вкладка.
- **Решения** (вписаны в ТЗ 5.12):
  - Год не хранится отдельно: каждый месяц считается тем же `SalaryMonthRules.build`, что вкладка «Месяц». Так октябрь совпадает до копейки и ничего не надо пересчитывать при правках.
  - Месяцы — с первого, где есть заработок или тренировки, по текущий; будущих в списке нет (прогноз — в «Месяце»), на графике — пустые места. «План выполнен» считается только по закончившимся месяцам.
  - Стрелки на «Годе» листают годы, выбранный месяц сохраняется; нажатие на строку месяца открывает его «Месяц» — так из года можно попасть в любой месяц за два нажатия.
- **Тесты:** `SalaryYearTest` (domain, 5) — пустые месяцы до первой работы скрыты; октябрь в «Годе» = октябрь «Месяца» (заработано, прогноз, налог, на руки), итог года = сумма строк; план выполнен только у закончившихся месяцев, «в 1 из 2 месяцев», «из 21 месяца»; какие месяцы считать; строка месяца. `SalaryRepositoryTest.yearFromDatabase` (data) — сентябрь и октябрь из базы, доплаты каждого месяца — в своём, октябрь = вкладка «Месяц». `SalaryMonthUiTest.yearAndBackToMonth` — вкладка «Год», итог, «октябрь идёт», прошлый год пуст, нажатие на октябрь → «Месяц».
- **Сборки:** 221 и 222 (ветка `claude/project-thread-26p2vg`) и 223 (`main`) зелёные, APK 0.1.223 в релизе «Последняя сборка». Здесь тесты модулей, lint и APK — с зеркалом Maven Central (`-I`), без тестов сервера (сервер не менялся).
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. «Зарплата» → вкладка «Год» (последняя): сверху «2026», «Заработано за 2026».
  2. **Октябрь совпадает с «Месяцем»** (проверка шага): заработано в строке «Октябрь» — то же, что «Заработано» во вкладке «Месяц»; налог и на руки — как во «Выплатах».
  3. Итог года равен сумме строк месяцев (если месяцев несколько).
  4. Столбцы: октябрь — графит и серый прогноз сверху, черта плана, подпись «окт» жирная.
  5. Нажать на строку «Октябрь» — открывается «Месяц» октября. Стрелка «назад» на «Годе» — 2025 («В этом году заработка ещё нет»), «вперёд» — снова 2026.
  6. Сложить и разложить Fold на «Годе» — вкладка и прокрутка остаются (разложенный вид с месяцами слева — шаг 3.8а).
  7. Ввод ставок и сверка октября с таблицей — проверка Дмитрия (не делалась в шаге).

## Шаг 3.8 подробно

- **Код:** расчёт — `shared/domain/.../money/Settlements.kt` (`SettlementTraining`, `SettlementCase` — случай 4.8 одной группы с тренировками, `ColleagueSettlement` — итог, итог по расписанию, отметка, `isSettled`, `changedSince`; `SettlementRules.colleagues` из `MonthPay` по `TrainingPay.settlement` — тем же числам, что в «Выплатах»); `SalaryMonth.colleagues`, параметр `settled` у `SalaryMonthRules.build`. Строки и текст «Поделиться» — `format/SettlementFormat.kt`. База — `ColleagueSettlementEntity` (`colleague_settlement`), `MoneyDao.upsertSettlement/settlement/observeSettlements`, `Migration5To6`, `PersonalkaDatabase.VERSION = 6`, `SyncRules.SCHEMA_VERSION = 6` и таблица в `ENTITIES`; `SalaryRepository.settle`, у `SalaryMonthData` — `groups` и `colleagueSchemes`. Экран — `ui/salary/SalaryColleagues.kt` (`ColleaguesTab`), вкладка `SalaryTab.COLLEAGUES` в `SalaryMonth.kt` (видна только с `coCoaching`), раскрытые случаи — `rememberSaveable` над вкладками. «Поделиться» — новый параметр `shareText` у `App` → `SectionScreen` → `SalaryScreen`; Android отдаёт `MainActivity.share` (тот же, что у кабинета); без него текст копируется.
- **Решения** (вписаны в ТЗ 5.12, 3.6, 4.11, 7.6):
  - Шаг разделён по CLAUDE.md: «Коллеги» (с новой таблицей и переходом базы) — 3.8, «Год» — 3.8б, Excel — 3.8в. 3.8б идёт перед 3.8а: разложенному Fold нужны суммы месяцев года.
  - «Рассчитались» хранится отдельной таблицей, а не полем месяца: отметка своя у каждого коллеги, и в ней сумма — если после отметки отметили ещё одну замену, экран покажет «потом расчёт изменился на +…» и снова предложит «Рассчитались». Сервер менять не нужно: он хранит записи телефона как есть; телефон со старой версией (5) незнакомую таблицу с сервера пропускает.
  - Случаи — по группам, а не только по виду 4.8: «Моя группа · провели вместе» по субботам и по средам — разные строки, как в макете. Подписи без рода и без родительного падежа имени: «Группа коллеги · провели вы», «Моя группа · провели без вас».
  - Текст «Поделиться» — от первого лица на «ты» («я отдаю тебе», «ты отдаёшь мне»): его отправляют коллеге. Вместо названия группы — тип и место: название тренер мог дать любое.
  - Коллега в архиве остаётся во вкладке, если с ним есть расчёт в этом месяце.
- **Тесты:** `SettlementsTest` (domain, 5) — октябрь макета: −4 165,43 + 3 029,41 + 2 019,60 = Лена отдаёт 883,58 ₽, по каждой тренировке; итог по расписанию с ожидаемыми детьми (4.12); «Рассчитались» и изменение после; коллега только с запланированными или с отметкой; текст «Поделиться»; w «0,065». `SalaryRepositoryTest.colleaguesAndSettled` (data) — из базы, схема коллеги, отметка, повтор, снятие. `MigrationTest.version5KeepsMoneyAndGetsSettlements` — переход 5→6. `SalaryMonthUiTest.colleaguesTab` — вкладки нет без совместного ведения, итог, раскрытие, «Поделиться», «Рассчитались» → «Снять отметку».
- **Сборки:** 218 (ветка `claude/project-thread-lji2wy`) зелёная, `main` — следующая сборка после переноса, APK 0.1.219 в релизе «Последняя сборка». Здесь `check` и APK — с зеркалом Maven Central (`-I`), без тестов сервера (сервер не менялся, кроме общей `SyncRules`).
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка» (база перейдёт на версию 6, перед этим сама сделает копию):
  1. «Зарплата» → вкладок три: «Месяц», «Выплаты», «Коллеги» (если «Совместное ведение групп» в «Профиле» включено; выключено — «Коллег» нет).
  2. «Коллеги» → карточка Лены: «Итог за октябрь», крупно «Лена отдаёт вам …» (или «Вы отдаёте Лене …»), строки случаев. **Сверить с ручным расчётом** (проверка шага): каждая строка — сумма по тренировкам, итог совпадает со строкой взаиморасчёта во «Выплатах».
  3. Нажать на строку случая — даты, дети, сумма группы и доля по каждой тренировке, внизу «½ × (1 − 0,065) от каждой».
  4. «Поделиться» → отправить себе в Telegram: даты, время, число детей и суммы, ни одного имени ребёнка.
  5. «Рассчитались» → «Отмечено: рассчитались», кнопка стала «Снять отметку»; во «Выплатах» под взаиморасчётом — «рассчитались». «Снять отметку» → «Отметка снята».
  6. Сложить и разложить Fold на «Коллегах» с раскрытой строкой — строка остаётся раскрытой.
  7. Ввод ставок группы и сверка октября с таблицей — проверка Дмитрия (не делалась в шаге).

## Шаг 3.7г подробно

- **Код:** правила — `shared/domain/.../money/CoCoaching.kt` (`Sharing` — на ком числится и кто ведёт; `CoCoachingRules`: схемы коллеги, проверка имени, `normalize` — у группы коллеги коллега в тренировке её владелец, у «веду один» в своей коллеги нет, `problem` — «Выберите коллегу», `follows` — какие тренировки получают правку группы), слова — `format/CoCoachingFormat.kt`; `GroupDraft.sharing`. База — `data/money/ColleagueRepository.kt` (коллеги, версии схемы, архив; `SettingsRepository.colleagues`), `GroupRepository.create/update` (поля группы и перенос на будущие тренировки), `TrainingCardRepository.setSharing` и `TrainingCard.sharing` (`CardSharing`). Экраны — `ui/settings/ColleagueSettings.kt`, `ui/groups/SharingFields.kt` (общие поля формы группы и окна карточки), `ui/training/CardSharing.kt`, строки в `GroupsScreen`, `GroupCard`, `SettingsScreens`, `TrainingCard`.
- **Решения** (вписаны в ТЗ 5.16, 5.10, 5.4):
  - Схемы коллеги — «Вся сумма» и «Официально с налогом 6,5 %»; вторая видна всегда, хотя у самого тренера она скрытая: коллега, на ком числится группа, может быть с ней (например, сам Дмитрий для другого тренера).
  - Новый коллега — схема с 1 января; смена — «С какого месяца», как у своей схемы.
  - Коллегу не удаляют, а убирают в архив: прошлые тренировки и взаиморасчёт помнят имя. Уже выбранный архивный коллега остаётся в выборе у своей тренировки.
  - Правка группы переходит только на будущие неотмеченные тренировки, которые ещё по прежним значениям группы; изменённые в карточке не трогаются — так замену на одну дату не сотрёт правка группы.
  - Имя коллеги без падежа: «Числится на: Лена», «Проводим: с коллегой · Лена» — пол коллеги не хранится.
  - Выключатель только прячет: записанное с коллегами остаётся и считается в «Зарплате».
- **Тесты:** `CoCoachingTest` (domain, 6), `ColleagueRepositoryTest` (data, 3) — схема с января и с месяца, перенос правки группы на будущие и неизменённые тренировки, карточка без строки при выключенном, запись с «Отменить», архивный выбранный коллега; `CoCoachingUiTest` (3) — выключено ничего не видно, коллега в настройках, группа «с коллегой»; `TrainingCardUiTest.groupWithColleagueInCard`.
- **Сборки:** 216 (ветка `claude/project-thread-ahgmza`) и 217 (`main`) зелёные, APK 0.1.217. Здесь `check` и APK — с зеркалом Maven Central (429).
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. «Ещё → Настройки» — раздела «Коллеги» нет. «Профиль» → включить «Совместное ведение групп» → в «Настройках» появилась строка «Коллеги · Пока нет».
  2. «Коллеги» → «Новый коллега» → имя «Лена», схема «Вся сумма» → «Сохранить»; в списке «Лена · Вся сумма, без аванса».
  3. «Ещё → Группы» → группа → «…» → «Изменить»: под местом «На ком числится», «Кто обычно ведёт». Выбрать «С коллегой» — Лена выбрана сама → «Сохранить». В карточке группы: «Числится на: я · Кто обычно ведёт: с коллегой · Лена».
  4. Открыть в календаре ближайшую тренировку этой группы: строка «Числится на: я / Проводим: с коллегой · Лена». Нажать → «Коллега (замена)» → «Сохранить» → «Кто ведёт — сохранено», «Отменить» возвращает.
  5. «Зарплата» → «Месяц»: проведённая группа «с коллегой» даёт в «Заработано» половину суммы группы, в «Выплатах» — строка взаиморасчёта с Леной.
  6. Выключить «Совместное ведение» — строки в карточке, поля группы и «Коллеги» пропали.

## Шаг 3.7в подробно

- **Код:** расчёт — `shared/domain/.../money/SalaryDays.kt`: `DayItem` (что легло в день: тренировка, доплата СПТ, доплата месяца), `SalaryDaysRules.items` — раскладка месяца по дням (её же берёт график `SalaryChartRules.build`, поэтому точка дня и сумма дня сходятся), `day`, `period` → `SalaryPeriod` (части месяцев `PeriodPart`, сложенная разбивка, доплаты). `SalaryMonth.days`; `SalaryMonthRules.breakdown(input, pay, only)` — разбивка только по дням периода, порядок строк — `breakdownOrder`. Строки — `SalaryFormat` (`dayTitle`, `dayTraining`, `periodPart`, `periodRange`, `PERIOD_*`, `DAY_*`). Данные — `SalaryRepository.period(from, to, today)` (месяцы периода тем же `month()`), у `SalaryMonthData` — `input`, `trainings` и `whom` (клиенты или группа). Экраны — `ui/salary/SalaryDays.kt` (`DayDetails`, `PeriodPanel`), в `ChartCard` — нажатие, отметка дня и кнопка «Период»; подпись «с начала месяца» убрана ради кнопки.
- **Решения** (вписаны в ТЗ 5.12):
  - День показывается в той же карточке под графиком, а не отдельным окном: видно и линию, и цифры; выбор дня свой у месяца и переживает сложение Fold.
  - Период — окно поверх экрана, по умолчанию месяц экрана (у текущего — с 1-го по сегодня). Только проведённые: прогноз за период не считается. Не больше года — дальше это «Год» шага 3.8.
  - Одинаковые строки разбивки разных месяцев складываются, при разной ступени остаются разными («40 × 960 ₽» и «50 × 920 ₽»).
- **Тесты:** `SalaryDaysTest` (domain, 5) — сумма дней равна «Заработано» и шагам графика, СПТ и доплата без даты по дням, день по ступени своего месяца, период через два месяца — сумма частей с разными ступенями, целые месяцы, строки; `SalaryRepositoryTest.dayAndPeriod` (data) — день из базы и период 16.09–15.10; `SalaryMonthUiTest.dayAndPeriod` (ui) — нажатие на 15-е → «чт 15.10 — 920 ₽» и «09:00 ПТ · ББ», «Период» с 01.10 по 20.10 → 1 840 ₽. Здесь `check` и APK собраны с зеркалом Maven Central (`-I`), без тестов сервера (сервер не менялся).
- **Сборки:** 213 и 214 (ветка `claude/project-thread-66689s`) и 215 (`main`) зелёные, APK 0.1.215 — в релизе «Последняя сборка».
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. «Зарплата» → октябрь → «Месяц» → под графиком подсказка. Нажать на любой прошедший день — линия и точка на нём, под графиком «вт 20.10 — … ₽» и список тренировок с клиентами. Сумма вчерашнего и сегодняшнего дня на глаз совпадает со ступенькой линии.
  2. Нажать на день без тренировок — «В этот день ничего не заработано».
  3. «Период» → по умолчанию с 01.10 по сегодня, сумма равна «Заработано» (если доплат после сегодня нет). Поменять «С» на 21.09 — появятся «По месяцам» (сентябрь и октябрь со ступенями) и сумма из двух частей.
  4. «С» позже «По» — подсказка вместо суммы.
  5. Сложить и разложить Fold с выбранным днём — день остаётся выбранным.

## Шаг 3.7б подробно

- **Код:** расчёт — `shared/domain/.../money/SalaryChart.kt` (`SalaryChart`: точки заработано и прогноза по дням, темп плана `pace`, сетка `ticks`; `SalaryChartRules.build`, `step`); `SalaryMonth.chart`, `closed`, `canClose`; `SalaryMonthRules.closedMonths` — сверенные месяцы из записей (решает последняя изменённая). У `PayAdjustment` появилась дата `date` (день внесения доплаты — из `createdAt` в поясе клуба). Строки — `SalaryFormat` (график, «Месяц сверен», `axis`, `chartDescription` для TalkBack), `TrainingCardFormat.CLOSED_*`, `closedText`. Данные — `SalaryRepository.setClosed`, `TrainingCardRepository.closedMonths`. Экраны — `ChartCard` (Canvas) и `CloseMonth` в `ui/salary/SalaryMonth.kt`; в `TrainingCardHost` — `guarded { }` вокруг правок и окно `CLOSED_MONTH_TAG`. Таблицы не менялись: `MonthRecord.closed` был с шага 1.1.
- **Решения** (вписаны в ТЗ 5.12 и 4.1):
  - Разложенный Fold — отдельным шагом 3.8а после 3.8: слева нужны заработок и выполнение плана по всем месяцам года — это и есть вкладка «Год» шага 3.8; делать их дважды дороже.
  - Заработано по дням считается по ступени месяца, как сама сумма «Заработано»: с переходом на ступень 2 поднимается вся линия, иначе она не сошлась бы с итогом. Доплата месяца — днём внесения (дат у доплат нет, есть время записи).
  - Прогноз от сегодняшней точки растёт днями запланированных тренировок пропорционально их деньгам — так разница из-за перехода ступени по прогнозу не даёт скачка в один день и линия кончается ровно на прогнозе.
  - «Месяц сверен» без вопроса (снимается так же одной кнопкой «Снять сверку»), есть у прошедшего и текущего месяца — в макете кнопка стоит у текущего октября.
  - Вопрос о закрытом месяце — один на открытую карточку: после «Изменить» остальные правки в ней не спрашивают. «Отменить» спрашивает в момент отмены в панели (панель открывается и из меню блока календаря). Перетаскивание в календаре, «Главная» и карточка группы пока не спрашивают (записано в ТЗ 4.1).
- **Тесты:** `SalaryChartTest` (domain, 7) — заработано кончается на «Заработано» с одной ступенью на все дни, прогноз от сегодня до прогноза с переходом ступени на 28-е, СПТ и доплаты по дням (и доплата прошлого месяца — в 1-е), прошедший и будущий месяц, ровный прогноз без запланированных, сетка и подписи, сверенные месяцы и строки; `SalaryRepositoryTest.closedMonthAndChart` (data) — сверка и снятие, план не трогается, доплата 20.10 на графике; `SalaryMonthUiTest.chartAndCloseMonth` (ui) — описание графика, «Месяц сверен» → «Сверен» → «Снять сверку»; `TrainingCardUiTest.closedMonthAsksBeforeChange` (ui) — «Изменить» в сверенном октябре: «Не менять» оставляет карточку, «Изменить» открывает форму.
- **Сборки:** 204, 208 и 211 (ветка `claude/project-thread-8xj77e`; две последние — после перебазирования на «Снять «Проведено»» и «Пароль от 8 знаков») и 212 (`main`) зелёные, APK 0.1.212 — в релизе «Последняя сборка». Здесь `check` и APK — с зеркалом Maven Central (`-I`), без тестов сервера (сервер не менялся).
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. «Зарплата» → октябрь → «Месяц»: под «Ступенью» карточка «По дням». Сплошная линия кончается точкой на сегодня, её высота — сумма «Заработано»; пунктир доходит до прогноза; тонкая прямая — темп плана (если план задан). Сверить на глаз: где были выходные и пустые дни — линия ровная.
  2. Сентябрь: только сплошная линия до 30-го, без пунктира; ноябрь — только пунктир от нуля.
  3. Внизу «Месяц» нажать «Месяц сверен» — сообщение «Октябрь сверен», внизу «Сверен» и «Снять сверку».
  4. Календарь → любая тренировка октября → «Изменить» (или «Проведено», «Снять «Проведено»», «Отменить»): окно «Изменится зарплата за закрытый месяц». «Не менять» — ничего не меняется; «Изменить» — правка идёт, второй раз в этой карточке не спрашивает.
  5. «Зарплата» → «Снять сверку» — карточки тренировок октября снова правятся без вопроса.

## Шаг 3.7а подробно

- **Код:** расчёт — `shared/domain/.../money/Spt.kt`: `SptDone`, `SptChanges`, `SptRules.reconcile` (дела по проведённым СПТ: новые, перенесённые, убранные, повторы двух телефонов, `NOT_CLOSED` по окну), `isPaidPt`, `defaultPurchase`; строки — `format/SptFormat.kt`. Данные — `shared/data/.../money/SptRepository.kt` (`reconcile`, `ofClient`, `waiting`, `ask`, `close`, `reopen`, `undo`) и `PersonalkaDatabase.reconcileSpt` — его зовут `TrainingCardRepository` (`change`, `delete`, `undo`, `closeEnded`); доступ — `calendar.cards.spt` и `clients.spt`. Новые запросы DAO без изменения таблиц: `sptCases`, `sptCase`, `trainingsOfKind`, `participationsOfKind`. Экраны — `shared/ui/.../clients/SptPanel.kt` (`SptBlock`, `SptPurchasePanel`), блок в `ClientCard` «Инфо», строка-вопрос `SptAskRow` в `TrainingCard`, пункт в `homeTodos` и сводке `Reminders`; маршрут `ClientRoute.info` открывает карточку на «Инфо»; значок `PIcons.ShoppingBag`.
- **Решения** (вписаны в ТЗ 4.9, 5.2, 5.4, 5.9):
  - Дело создаётся сверкой, а не одной записью при нажатии: так его получает и СПТ, закрытая сама в конце, отмеченная на другом телефоне или перенесённая в форме, а «Отменить» и «Вернуть» его убирают. Убранное дело теряет отметку покупки — вернуть её можно той же кнопкой.
  - «Первая оплаченная ПТ» — ПТ или сплит, где клиент пришёл или отменил со списанием.
  - Вопрос — строка в карточке тренировки без отдельной кнопки (лимит трёх кнопок, 10.7) и без ответа «Нет»: он остаётся только на одной этой тренировке.
  - Кнопка — «Купил блок со скидкой», как в ТЗ 5.9 (в макете ClCardInfo — «Отметить покупку блока»).
  - На «Главной» — все ждущие СПТ (как в макете HomeEvening, срок 12.11 при дне 20.10); в вечерней сводке — только с окном 3 дня или меньше (5.19).
- **Тесты:** `SptTest` (domain, +6) — сверка: новое дело, убранное, перенос с покупкой в окне и вне его, окно прошло, повторы; оплаченная ПТ и дата по умолчанию; `SptFormatTest` (domain, 3); `SptRepositoryTest` (data, 3) — «Проведено» и «Отменить», вопрос на первой ПТ и не на второй, дата вне окна, закрытие, «Отменить» и «Снять отметку», окно прошло и вопрос задним числом, напоминание за 3 дня; `SptUiTest` (ui, 1) — пункт «Главной» → «Инфо» → «Купил блок со скидкой» → «Блок куплен 20.10».
- **Сборки:** 195 и 197 (ветка `claude/project-thread-xl4afp`, вторая — после перебазирования на 3.6в) и 198 (`main`) зелёные, APK 0.1.198 — в релизе «Последняя сборка». Здесь `check` и APK собирались с зеркалом Maven Central (`-I`), без тестов сервера.
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. Провести СПТ (или открыть приложение после уже проведённой): на «Главной» — «СПТ ждут покупки · ближайший срок …». Нажать — откроется «Инфо» клиента с блоком «Стартовая тренировка» и «Ждём покупку блока до …».
  2. «Купил блок со скидкой» → дата покупки (по умолчанию сегодня) → «Сохранить»: статус «Блок куплен …», пункт на «Главной» ушёл. Дата позже конца окна не сохраняется.
  3. «Зарплата» → месяц покупки: в «Заработано» и разбивке появилась доплата СПТ (140 ₽, если она вписана в ставку СПТ в «Ставках и ступенях»).
  4. Другому клиенту после СПТ провести первую ПТ — в её карточке строка «Засчитать СПТ закрытой?»; нажать, сохранить — СПТ закрыта.
  5. «Изменить покупку» → «Снять отметку» — СПТ снова ждёт покупки, доплата ушла.

## Шаг 3.6в подробно

- **Просьба Дмитрия 25.10.2026:** в «Как платит клуб» не было его схемы «официально с налогом 6,5 %» (он видел три варианта без неё); для всех — 100 % оплаты ставки без аванса, без вариантов про ИП; 6,5 % — скрытая функция для отдельных тренеров, включает её только Дмитрий; выбор, с какой даты считать переход.
- **Решения** (вписаны в ТЗ 4.11, 5.18, 5.16, 1.5, 3.2):
  - «Налог 6,5 %» — это прежняя `HALF_OFFICIAL`: половина официально × НДФЛ 13 % = 6,5 % всей суммы, аванс 25-го, остаток и наличные 10-го. Расчёт `Payouts` не менялся, поменялись название и доступ. Код возможности прежний — `half_official`, таблицы не трогали.
  - Почему Дмитрий её не видел: схема видна только после входа в аккаунт с открытой возможностью; у администратора открыто всё. Включать другим — строкой в базе сервера (`deploy/README.md`, «Открыть возможность тренеру»), экран «Тренеры» — этап 5. Скрыть можно, защитить нельзя: считается в телефоне (ТЗ 1.5).
  - Переход — месяцем, не днём: схема месяца — версия на 1-е число, налог и аванс считаются с начисленного за весь месяц.
  - `FULL_OFFICIAL` и `IP` остались в перечислении: уже записанные версии считаются, в «Профиле» их можно сменить.
- **Код:** `SalarySetupRules.schemes` (`NONE` + `HALF_OFFICIAL` при открытой), `schemeStep`, `schemeRow`, `wizardSchemes`; `SalarySetupDraft.schemeFrom`; `SalarySetupFormat.step(n, of)`, названия схем; мастер — шаги по номерам с пропуском второго, «С какого месяца» у скрытой схемы; «Профиль» — строка схемы по `schemeRow`.
- **Тесты:** `SalarySetupTest` (+ `wizardSchemeFromMonth`), `SalarySetupRepositoryTest` (переход с марта: две версии, повтор без дублей), `SalarySetupUiTest` (4: мастер из трёх шагов без аккаунта; с администратором — выбор из двух, аванс, январь; «Профиль» без строки схемы; «Профиль» с «налог 6,5 %»), `AccountFormatTest`, `AccountUiTest` — новое название.
- **Сборки:** 194 (ветка `claude/project-thread-ud5cls`) и 196 (`main`) зелёные; APK с этим шагом — 0.1.196 и новее.
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. «Настройки → Данные → Аккаунт»: войти в свой аккаунт администратора; строка «Открыто:» начинается с «Официально с налогом 6,5 %».
  2. «Настройки → Профиль → Схема выплат»: в выборе две схемы — «Вся сумма, без аванса» и «Официально с налогом 6,5 %».
  3. Мастер вы уже прошли в 0.1.190, и там с января стоит одна из старых схем. Сначала поставить «Вся сумма, без аванса» с января 2026 → «Сохранить». Потом «Официально с налогом 6,5 %», ожидаемый аванс и «С какого месяца» — месяц вашего перехода (по ТЗ 3.2 — март 2026) → «Сохранить». В строке — «Официально с налогом 6,5 % · аванс … · с 01.03.2026».
  4. «Зарплата → Выплаты» за октябрь: официальная часть 50 %, НДФЛ 13 % с неё, аванс 25-го; за февраль — вся сумма 10.03 без аванса.
  5. Открыть возможность другому тренеру — командой из `deploy/README.md` («Открыть возможность тренеру»); у него после открытия «Аккаунта» схема появится в «Профиле».

## Исправление 26.10.2026: «План на следующую» из дневника — на ближайшую тренировку

Сообщил Дмитрий: в дневнике последней тренировки написал «План на следующую» — он встал на ближайшую; потом добавили тренировку раньше — план остался на дальней. Теперь `DiaryRepository.saveNextPlan` пишет у следующей `planCarriedFromId` = тренировка дневника и `planCarriedText`, и `alignCarried` (исправление 25.10) ведёт такой план так же, как план отменённой: источник — любая не удалённая тренировка, клиенты — не отменённые в ней. ТЗ 4.3, уточнение 26.10.2026. База не менялась (поля те же).

- Уже расписанные планы не меняются: у записанных до исправления нет отметки, откуда план, — они стоят, где стоят; свои планы тренировок (форма, карточка) не двигаются; правленый после переноса текст тоже остаётся.
- Тесты — `PlanAnchorTest`: `diaryPlanForNextMovesToEarlierNewTraining`, `plansWrittenBeforeStayInPlace`, `editedDiaryPlanStays`. Сборки 268 (ветка) и 270 (`main`) зелёные, APK 0.1.270 — в релизе «Последняя сборка».

**Проверка Дмитрия на телефоне:** в дневнике проведённой тренировки написать «План на следующую»; поставить этому ребёнку тренировку раньше той, где план встал, — план должен оказаться на новой, на дальней — пропасть; «Отменить» в сообщении — план снова на дальней. Уже расписанные планы на неделю должны остаться на своих местах.

## Исправление 25.10.2026: перенесённый план — на ближайшую тренировку

Сообщил Дмитрий: отменил тренировку — план ушёл на следующую; потом поставил с этим ребёнком тренировку раньше — план остался на дальней, а ближайшая без плана. Теперь план отменённой после любой записи расписания встаёт на ближайшую тренировку (ТЗ 4.3, уточнение 25.10.2026; строка в 4.4).

- `shared/data/.../training/PlanAnchor.kt` — `Recorder.alignCarried` / `alignedUndo`: после записи смотрит тренировки, которые задела запись, и тех же клиентов и групп; у кого лежит перенесённый план (`planCarriedFromId`), сверяет с ближайшей (`nextTraining` с `after = max(отменённая, сейчас)`) и переносит текст вместе с полями отката. Вызывается перед `undo()` в создании и изменении тренировки (форма, перетаскивание, «Эту и следующие», «Изменить с даты…», «Завершить»), в «Удалить», «Пропустить дату» и «Отпуске», поэтому «Отменить» возвращает и перенос.
- Удалённая тренировка с планом: если удаление серии уже переложило план на тренировку серии, а ближайшая — другая тренировка клиента, план уходит с тренировки серии на ближайшую; если всё уже лежит в `pending_plan` — не дублируется.
- Не двигается: перенесённый текст правили; у ближайшей перенесённое другой отменённой. Отменённая тренировка с планом передаёт его обычным переносом при отмене.
- `PlanCarryRules.move` в `shared/domain` — что остаётся у прежней и какой план у новой; тесты — `PlanCarryRulesTest.movedToNearestTraining` и `PlanAnchorTest` (8 случаев).
- База и сервер не менялись. Сборки 200 (ветка) и 202 (`main`) зелёные, APK 0.1.202 — в релизе «Последняя сборка».

**Проверка Дмитрия на телефоне:** отменить тренировку с планом (план уходит, например, на вт); поставить тому же ребёнку тренировку раньше (чт) — план должен оказаться на чт, а на вт пропасть; «Отменить» в сообщении — план снова на вт. Ещё: удалить тренировку, куда перенёсся план, — он на следующей.

## Шаг 3.7 подробно

- **Код:** сборка экрана — `shared/domain/.../money/SalaryMonth.kt` (`SalaryMonthRules.build` → `SalaryMonth`: деньги месяца, выплаты по проведённым и по прогнозу, план, «не хватает», сегодня и впереди, `TierProgress` с `TierBeyond`, разбивка `BreakdownLine` по разделам `BreakdownSection` и случаям групп `GroupCase`; `ptPlace` — основное место ПТ). В `MonthPay` добавлены `forecastTrainings`, `forecastAccrued`, `forecastSettlements` (на руки по прогнозу), в `PayTraining` — `coverFor`; `SalaryPlan.withExtra` стал общим. Строки — `format/SalaryFormat.kt`, склонение имени — `RuText.dative`. Данные — `shared/data/.../money/SalaryRepository.kt` (`settings.months`: `month(месяц, сегодня)` → `SalaryMonthData`, `savePlan`, `saveAdvance`, `addAdjustment`, `updateAdjustment`, `deleteAdjustment` с возвратом; `TrainingEntity.pay`, `TrainingTypeEntity.payType`). Новые запросы DAO без изменения таблиц: `observeSptCases`, `observeColleagueSchemes`, `observeMonthRecords`, `adjustment`. Экран — `shared/ui/.../salary/SalaryMonth.kt` (`SalaryMonthScreen`, окна плана, доплаты и аванса); `SalaryScreen` после мастера открывает его.
- **Решения** (вписаны в ТЗ 5.12 и 4.8):
  - Шаг разделён по CLAUDE.md: график накопления по дням, «Месяц сверен» (подтверждение правок закрытого месяца, ТЗ 4.1) и разложенный Fold — шаг 3.7б. «Найти свободные слоты» — этап 4. Вкладок «Коллеги» и «Год» до 3.8 нет.
  - Пол коллеги не хранится — взаиморасчёт без рода: «Лена отдаёт вам …», «Вы отдаёте Лене …» (дательный падеж — по окончанию имени; женские имена на «ь» склоняются как мужские). Строки групп — «моя группа · вдвоём: Лена», «группа коллеги: Лена · замена».
  - Тренировки берутся и за 2 месяца до расчётного: история групп для прогноза (4.12) и тип и место СПТ для доплаты месяца покупки (4.9).
  - «Это K ПТ» и «+40 ₽ к каждой ПТ» — по ПТ в месте, где в месяце больше всего ПТ (нет — первое место тренера). «Ещё N ПТ сверх расписания» — только если до порога не больше 20.
  - План без своей записи — план последнего месяца с пометкой «как в прошлом месяце»; аванс — строка «ожидается / получен», нажатие — ввод суммы.
- **Тесты:** `SalaryMonthTest` (domain, 10) — подсказки ступени по макету (94 + 51 → «до 101 ещё 7 ПТ, +40 ₽»), прошлый месяц, сегодня и впереди, разбивка складывается в «Заработано» (ПТ, сплит как ПТ, СПТ с доплатой, три случая групп, дежурства и дежурство за коллегу), выплаты и взаиморасчёт замены у Лены 2 019,60 ₽, план прошлого месяца и «не хватает», дательный падеж; `SalaryRepositoryTest` (data, 2); `SalaryMonthUiTest` (ui, 2) — план, доплата с проверкой «За что», выплаты и ввод аванса. `SalarySetupUiTest` теперь после мастера ждёт «Заработано».
- **Сборки:** 191 (ветка `claude/project-thread-59nvj5`) и 192 (`main`) зелёные, APK 0.1.192 — в релизе «Последняя сборка». Сборка здесь — с зеркалом Maven Central (`-I`), как на шагах 3.2–3.6.
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. «Зарплата» → октябрь: «Заработано», «сегодня … · впереди ≈ …», прогноз. Сверить с вашим расчётом октября: заработано, ПТ в счёт ступени, ступень, разбивка по типам и местам, группы с Леной, дежурства. Расхождения записать — по ним видно, где не та ставка или отметка.
  2. Нажать на строку плана — вписать план октября; появятся «выполнено …%» и «До плана не хватает … — это K ПТ».
  3. «+ Доплата» — например судейство; «Заработано» и итог разбивки выросли. Нажать на доплату — её можно поправить или удалить.
  4. Вкладка «Выплаты»: начислено, официально, НДФЛ, аванс 25.10 (нажать — вписать пришедшую сумму), остаток на карту и наличные 10.11, взаиморасчёт с Леной, «На руки». Сверить с расчётным листком.
  5. Стрелки месяца: сентябрь — без прогноза, ноябрь — по расписанию.
  6. Если какие-то тренировки без ставки — внизу разбивки строка «… · нет ставки»: дописать ставку в «Ставках и ступенях» (значок справа вверху).

## Шаг 3.6б подробно

- **Код:** правила — `shared/domain/.../money/SalarySetup.kt` (`SalarySetupRules`: `needed`, `schemes(open)`, `scheme`, `start`, `tierMonth`, `prefill`, `edit` → `VersionEdit`; сетка — `ClubRateGrid` с `ClubService`), строки — `format/SalarySetupFormat.kt`. Данные — `shared/data/.../money/SalarySetupRepository.kt` (`settings.salary`: `categories`, `schemes`, `coCoaching`, `finish`, `saveCategory`, `saveScheme`, `saveCoCoaching`; `PaySchemeVersionEntity.payScheme()` — во вход `Payouts` для 3.7). `RatesRepository.saveRates` принимает `services` — услугу сетки по месту (`club_service`). В `CoachDao` — наблюдение категорий и схем (таблицы не менялись). Экраны — `shared/ui/.../salary/SalarySetup.kt` (`SalaryScreen`, мастер) и `settings/ProfileSalary.kt` (строки «Профиля», `CategoryEditor`, `SchemeEditor`, маршруты `settings/category`, `settings/scheme`).
- **Решения** (вписаны в ТЗ 5.18, 5.16, 3.3):
  - Мастер виден, пока нет категории; категория пишется последней — прерванная запись повторяется без двойных версий.
  - Всё из мастера — с 01.01 текущего года (как первая ставка 3.6а), чтобы октябрь посчитался целиком. Внесённые в 3.6а ставки и ступени главнее сетки и не дублируются.
  - Сетка: «Малый басс» = ДБ; ПТ и сплит в ББ и зале — по основным строкам; грудничковое — одна ставка на все места (место в таблице не указано). Названия категорий — «Персональный тренер», «Мастер тренер», «Элит тренер»; схема `NONE` — «Без официальной части».
  - Ожидаемый аванс хранится в версии схемы (ТЗ 3.2) — меняется новой версией с месяца. «ФИО в 1С» в «Профиле» пока не показывается (нужно со сверкой, этап 4).
- **Тесты:** `SalarySetupTest` (domain, 6), `SalarySetupRepositoryTest` (data, 2), `SalarySetupUiTest` (ui, 2) — мастер за четыре шага без «Половины официально», ставки Мастер тренера из сетки, правка ДБ без `club_service`, ступени с 01.01; «Профиль»: схема с авансом, совместное ведение.
- **Сборки:** 189 (ветка `step-3.6b`) и 190 (`main`) зелёные.
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. Открыть «Зарплату»: мастер. Выбрать «Мастер тренер» → схему (если вы вошли в аккаунт с открытой «Половиной официально» — она первая в списке) и ожидаемый аванс → проверить ставки: ПТ ББ 920 / 960 / 1 000, ДБ 830 / 860 / 900, сплит ББ 1 550 / 1 600 / 1 650, ДБ 1 400 / 1 450 / 1 520, грудничковое 670 / 700 / 730 → ступени 101 / 151 и галочки → «Готово». Засечь время: цель — минута.
  2. Если ставки уже вносили на шаге 3.6а, в мастере стоят ваши суммы, а не сетка.
  3. «Настройки → Профиль»: категория и схема «с 01.01.2026», аванс; «Совместное ведение групп» включается.
  4. «Настройки → Ставки и ступени»: ставки и ступени из мастера на месте, ставки Гидро, Кинезио, групп, СПТ и дежурства — дописать там.

## Шаг 3.6а подробно

- **Код:** `shared/domain/.../money/Rates.kt` — `RateRules` (сумма из поля, дата по умолчанию, `changes` → `RateChange.Add` / `Replace` / `Remove`, `emptyProblem`, `likePt`, ступени: `tierDraft`, `threshold`, `tierProblem`), `RateAmounts`, `SavedRate`, `TierDraft`; строки — `format/RateFormat.kt`. Данные — `shared/data/.../money/RatesRepository.kt` (`settings.rates`: `rates`, `tiers`, `saveRates`, `saveTiers`, `ptTypeId`; `RateVersionEntity.pay()` и `TierSchemeVersionEntity.scheme()` — во входы расчёта 3.2 для шагов 3.7–3.9). В `ReferenceDao` — наблюдение ставок и ступеней (таблицы не менялись). Экран — `shared/ui/.../settings/RateSettings.kt` (`RatesScreen`, `RateEditor`, `TierEditor`), маршруты `settings/rates`, `settings/tiers`, `rate/<тип>`. `Field` с пустой ошибкой рисует только красную рамку — текст ошибки один под строкой полей.
- **Решения** (вписаны в ТЗ 5.16):
  - Первая ставка типа — с 01.01 текущего года: уже записанные тренировки тоже получают ставку. Следующие — с сегодняшнего дня, дата меняется.
  - Одна дата — одна версия: правка с той же датой меняет версию. Пустые поля стирают только версию этой даты; «убрать ставку с даты» нельзя.
  - Дежурство — одна ставка на любое место, остальные — по местам; «Любое место» у других типов — только если такая ставка уже есть.
  - «ПТ» для «Надбавок как у ПТ» — тип, в который превращается сплит (`ReferenceRules.splitFallback`); ставка ПТ берётся на ту же дату и место, нет — для любого места.
  - Ступени: пока версий нет, форма предлагает 101 / 151 и типы с «Считать как ПТ»; «Сохранить» пишет первую версию (5.18 предлагает её мастеру при первом открытии «Зарплаты» — шаг 3.6б).
  - Правка суммы снимает `club_service`: ставка уже не из сетки.
- **Тесты:** `RatesTest` (domain, 9) — ввод сумм, даты, версии и стирание, «Надбавки как у ПТ» (грудничковое 750 → 790 / 830), ступени, строки; `RatesRepositoryTest` (data, 3); `RateSettingsUiTest` (ui, 4) — первая ставка ПТ с 01.01 и ошибка «Впишите ступень 1», надбавки грудничкового, дежурство и доплата СПТ, ступени с ошибкой порогов и снятой галочкой.
- **Сборки:** 187 (ветка `step-3.6a`) и 188 (`main`) зелёные.
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. «Ещё → Настройки → Ставки и ступени»: внести свои ставки — ПТ (ББ, ДБ, Зал), сплит, мини-группа и группа (за клиента), СПТ с доплатой 140, дежурство за час, грудничковое и остальные через «Надбавки как у ПТ». Засечь время: цель — 5 минут.
  2. В строке каждого типа — ваши суммы по местам; строка раздела в «Настройках» перестала писать «Нет ставки…».
  3. «Ступени»: пороги 101 и 151, галочки «Считать как ПТ» — ПТ, сплит, грудничковое, гидро, кинезио; «Сохранить».
  4. Удобно ли вводить на сложенном и разложенном Fold, не мешает ли клавиатура кнопке «Сохранить».

## Шаг 3.5 подробно

- **Код:** `shared/domain/.../money/Month.kt` — `PayScheme` (вход расчёта как `pay_scheme_version`), `Payouts`: `scheme`, `advanceDate`, `salaryDate`, `of` → `MonthPayout` (`official`, `ndfl`, `card`, `cash`, `advance`, `cardRest`, `advanceExceedsCard`, `payouts` — список `Payout` с видом и датой), `totals` → `MonthTotals` (E, A, S, R), `askAdvance`; `MonthInput` — всё, из чего считается месяц (`pay()` = `PayRules.month`); `SalaryPlan`: `planFor`, `percent`, `shortfall` → `Shortfall` (`missing`, `pts`, `newTier`, `tierFrom`). В `Pay.kt`: `PayAdjustment` и параметр `adjustments` у `PayRules.month` (`MonthPay.adjustments`, `MonthPay.settlement` — S), `PayTraining.groupId` и `PayRules.expectedChildren`. Строка — `format/SalaryFormat.kt`.
- **Решения** (вписаны в ТЗ 4.10–4.12):
  - Официальная часть и НДФЛ округляются по очереди до копейки, половина вверх. Схемы на 1-е число нет — как `NONE`. День аванса 31 в коротком месяце — последний день.
  - Без официальной части (ИП, `NONE`) — аванса нет, одна выплата всей суммы 10-го (`PayoutKind.WHOLE`, сумма лежит в `cash`; экран называет её «Выплата», а не «наличные»).
  - Вопрос об авансе — с дня аванса, пока сумма не введена (напоминание на главной — 3.9).
  - Прогноз включает доплаты СПТ, доплаты и удержания. Ожидаемые дети группы — среднее по 4 последним проведённым до неё из любых месяцев, до целого: поэтому в `PayRules.month` можно передавать и прошлые месяцы.
  - K — бинарный поиск по пересчёту месяца с K добавочными ПТ (типа и места, которые передаёт экран, — ПТ · ББ) по ставке дня расчёта, не больше 500; нет ставки — строка без «это K ПТ».
  - Выполнение плана — проценты вниз до целого. Нет плана месяца — план последнего месяца, где он был.
  - НДФЛ «оценка» и формулировки экрана — на 3.7.
- **Тесты:** `MonthTest` — примеры 17, 18, 26; схема по 1-му числу и даты выплат (декабрь → 10.01, 31-е в феврале), аванс по умолчанию и отрицательный остаток, округление НДФЛ, вопрос об авансе, доплаты в E и A, R с взаиморасчётом, «не хватает» без перехода ступени, без ставки, план прошлого месяца и проценты, ожидаемые дети группы. Здесь `:shared:domain:check` зелёный (458 тестов).
- **ТЗ изменено:** 4.10, 4.11, 4.12 — уточнения шага 3.5.
- **Сборки:** 185 (ветка `step-3.5`) и 186 (`main`) зелёные.

## Шаг 3.4 подробно

- **Код:** `shared/domain/.../money/Spt.kt` — `SptCase` (вход расчёта: как запись `spt_case` плюс тип и место самой СПТ — по ним берётся доплата), `SptRules`: `windowUntil`, `open`, `purchaseProblem` / `close` / `reopen`, `statusOn`, `expired` (открытые дела с прошедшим окном — для записи `NOT_CLOSED`), `remind`, `prompt` → `SptPrompt.CloseNow` / `AskRetro`, `bonus` / `bonusIn`, `conversion` → `SptConversion` (`percent` — `null`, если решённых нет). `PayRate.sptCloseBonus` — новое поле; `PayRules.month(..., spt = …)` и `MonthPay.sptBonus`. Базовая ставка СПТ — по-прежнему в `PayRules.pay` (3.2).
- **Решения** (вписаны в ТЗ 4.9):
  - Дата покупки — от дня СПТ до `window_until` включительно; раньше СПТ — тоже нельзя сохранить (`BEFORE_SPT`).
  - Доплата — по ставке СПТ (тип и место), действующей в день СПТ, а не покупки; нет суммы в ставке — 0 (без пункта «нет ставки»: базовая ставка его уже даёт).
  - Доплата входит в «Заработано», «Начислено» и прогноз месяца покупки.
  - Статус на день считается, а не только читается из базы: окно прошло — `NOT_CLOSED`, слой данных переписывает запись по `expired`. Закрыть задним числом можно и `NOT_CLOSED`; снятая покупка — снова `OPEN` или `NOT_CLOSED` по окну.
  - Вопрос — только на первой оплаченной ПТ клиента в день СПТ или позже (дни оплаченных ПТ передаёт слой данных); напоминание — с `window_until` − 3 по `window_until`.
  - Конверсия — по СПТ, проведённым в периоде, со статусом на сегодня; открытые не считаются.
- **Тесты:** `SptTest` — примеры 20–22, окно в феврале (обычный и високосный год), последний день окна, раньше СПТ, смена статуса и `expired`, закрытие задним числом, снятие покупки, напоминание, вопросы на ПТ, доплата по ставке дня СПТ и без суммы, СПТ со списанием, конверсия. Здесь `:shared:domain:check` зелёный (445 тестов, Maven Central — через зеркало Google, `-I`).
- **ТЗ изменено:** 4.9 — уточнения шага 3.4.
- **Нестыковка плана:** в плане нет шага, где СПТ появляется в приложении — запись `spt_case` при «Проведено», кнопка «Купил блок со скидкой», вопрос на ПТ, напоминание и пункт «СПТ ждут покупки» на главной (ТЗ 5.2). Предложение — отдельный шаг 3.7а «СПТ в приложении» (карточка тренировки и клиента, главная) перед 3.9; см. «Открытые вопросы».

## Шаг 3.3 подробно

- **Код:** `shared/domain/.../money/Pay.kt` — у `PayTraining` поля `owner`, `ownerColleagueId`, `conductedBy`, `colleagueId` (как у тренировки в базе, ТЗ 3.4); схемы владельцев — `OwnerSchemes` (`self` — версии схемы тренера с долей и НДФЛ, `colleagues` — по id коллеги, `OwnerScheme.of(дата, вид)`). `TrainingPay`: `amount` — по-прежнему G по 4.7, новые `earned`, `accrued`, `colleagueId`, `settlement` (больше нуля — коллега отдаёт мне). `MonthPay`: `earned` теперь сумма `earned` (у не-групп она равна `amount`), новые `accrued`, `settlements`, `groupChildren`, `dutyMinutes`. Слой данных переводит в это свои записи в шагах 3.7–3.9.
- **Решения** (вписаны в ТЗ 4.8):
  - Делится только `GROUP` (мини-группа — тоже `GROUP`); у остальных форматов владелец и «кто провёл» не учитываются — всё моё.
  - w хранится точно: доля официальной части × НДФЛ (в десятитысячных каждая), без промежуточного округления. Нет версии схемы владельца на дату — w = 0.
  - «Заработано» при совместном ведении — G / 2, до копейки половиной вверх; доля на руки — тоже по каждой тренировке.
  - Коллега во взаиморасчёте — владелец, если группа его; иначе тот, кто провёл со мной или вместо меня. Группа коллеги, которую провёл коллега, — 0 во всех трёх столбцах.
  - Прогноз месяца тоже считается с делением (запланированная совместная группа — G / 2).
  - Дети в группах за месяц — оплаченные клиенты групп, которые я вёл один или вместе (замена коллегой не считается); часы дежурств — только проведённые, в минутах.
  - Строка «Лена должна вам …» не собрана: нужны род и падеж имени коллеги — решается вместе с экраном (3.7), функция — в `format`.
- **Тесты:** `GroupShareTest` — примеры 8–16, схема владельца по дате (ИП → половина официально), полностью официально (0,13), дети и дежурства месяца, прогноз с делением. `PayRulesTest` (16) не менялся и проходит. Здесь `:shared:domain:check` зелёный (Maven Central — через зеркало Google, `-I`).
- **ТЗ изменено:** 4.8 — уточнения шага 3.3.

## Шаг 3.2 подробно

- **Код:** `shared/domain/.../money/Pay.kt` — входные данные расчёта (`PayType`, `PayRate`, `TierScheme`, `PayTraining`) отдельно от таблиц Room: слой данных переводит в них свои записи (в шагах 3.7–3.9). Итог месяца — `PayRules.month(...)` → `MonthPay`: `ptCount`/`tier` по проведённым, `forecastPtCount`/`forecastTier`, `earned` (по текущей ступени), `forecast` (по прогнозной, запланированные — как состоявшиеся), оплата каждой тренировки и `missingRate`. Тесты — `PayRulesTest` (примеры 1–7, 23–25 и края).
- **Решения** (вписаны в ТЗ 4.6 и 4.7):
  - Версии ступеней ещё нет — ступень 1, счётчик по отметкам «Считать как ПТ» типов.
  - Отменённая тренировка с клиентом «со списанием» идёт в счётчик ПТ (как в примере 5).
  - У ставки нет суммы нужной ступени — берётся ступень ниже (ПТ · ДБ без ступени 3 — по ступени 2).
  - СПТ оплачивается и при отмене со списанием; дежурство и `OTHER` без клиентов — только проведённые (`DONE`), в прогнозе — все неотменённые.
  - Сплит с одним клиентом, если для его «ПТ» в этом месте нет ставки, — «нет ставки», а не ставка сплита.
  - Группа здесь — p × ставка за клиента без деления с коллегами: деление 4.8 — шаг 3.3.
- **Ставки грудничкового и гидрореабилитации в тесте придуманы** (600/640/680 и 1 000/1 040/1 080): в ТЗ их нет, пример 24 проверяет только то, что берётся ступень 2.
- **Сборка 178 (ветка) упала на чужом тесте:** `CabinetUiTest.previewOpens…` нажал «Клиенты» раньше, чем появилось нижнее меню. В `openCard` теста добавлено ожидание меню — как в `openSettings`.
- **Сборка здесь:** Maven Central отдавал 404 — собирал через зеркало `maven-central.storage-download.googleapis.com` init-скриптом, подменяющим адрес `repo.maven.apache.org` в репозиториях (а не добавляющим зеркало: иначе Gradle ищет jar там же, где нашёл pom).

## Шаг 3.1 подробно

- **Таблицы версии 5** (`shared/data/.../db/entity/MoneyEntities.kt`, DAO — `MoneyDao`, `db.moneyDao()`):

| Таблица | Поля (кроме служебных 3.1) |
| --- | --- |
| `colleague` | `name`, `linkedCoachId?`, `archived` |
| `colleague_scheme_version` | `colleagueId`, `validFrom`, `kind` (`PaySchemeKind`) |
| `month_record` | `month` («2026-10»), `planAmount?`, `advanceActual?`, `closed` |
| `month_adjustment` | `month`, `amount` (копейки, удержание — меньше нуля), `comment`, `inClubAccrual` (по умолчанию да) |
| `archived_month` | `month`, `earned`, `tax`, `received`, `plan?`, `ptCount`, `splitCount`, `groupChildren`, `dutyMinutes` |
| `rate_version` | + `clubService?` — услуга сетки клуба, по которой заполнена ставка |

- **Решения:**
  - **Месяц — `kotlinx.datetime.YearMonth`**, в базе текстом «2026-10» (конвертер в `Converters`): сортируется как месяц, виден в копии.
  - **Данные месяца — без уникального индекса по месяцу:** два телефона без связи могут завести запись одного месяца каждый, синхронизация не должна падать на ограничении. `MoneyDao.monthRecord(month)` берёт последнюю изменённую. Вписано в ТЗ 3.6.
  - **Часы дежурств в итогах прошлых месяцев — минутами** (`dutyMinutes`), как все длительности (ТЗ 3.1). Вписано в ТЗ 3.6.
  - **Услуга сетки — у ставки** (`RateVersion.clubService`), а не отдельной таблицей: ставка заполняется из строки сетки (3.6), и при смене категории или сетки новая версия ставки ищется по типу, месту и этой услуге. Закрыт открытый вопрос шага 1.1; вписано в ТЗ 3.3. Прежние ставки — без услуги (свои).
  - **У схемы коллеги — только вид** (ТЗ 3.6): доля официальной части — `Versions.officialShareBp(kind)` (5000 / 10000 / 0 / 0), НДФЛ — `Versions.NDFL_BP` (1300); доля налога владельца группы (4.8) — их произведение.
  - **Версии по датам** — `Versions.activeOn(list, date) { it.validFrom }`: последняя версия с началом не позже дня, при двух с одной датой — последняя в списке; до первой — ничего. Для месяца (схема выплат, ступени) — `activeIn(list, month)`, по 1-му числу. Ставка — `Versions.rateFor`: своё место → пустое место → `null` («нет ставки», ТЗ 3.3). Все ставки — `ReferenceDao.allRateVersions()`.
  - **Синхронизация и копия:** новые таблицы — в `SyncRules.ENTITIES`, `SCHEMA_VERSION = 5`; триггеры очереди ставятся сами. Сервер принимает версии 4 и 5 — телефон со старой сборкой продолжает обмен, новые таблицы он пропускает (как и `clubService`: незнакомые столбцы не пишутся). Копия берёт новые таблицы сама; копия версии 4 при восстановлении проходит переход 4→5.
- **Тесты:** `VersionsTest` (domain, 4) — версии по датам (схема Дмитрия NONE → HALF_OFFICIAL), месяц, ставка места / любого места / нет ставки, доли коллеги; `PersonalkaDatabaseTest.moneyIsReadBack` и `rateKeepsClubServiceAndAllRatesAreRead`; `MigrationTest.version4KeepsEverythingAndGetsMoneyTables` — база версии 4 с местом, типом, ставкой, проведённой тренировкой с дневником и правкой в очереди открывается версией 5 без потерь, новые таблицы пустые и пишут в очередь. `UpdateBackupTest` (версия 2 → 5) проходит весь путь переходов с копией. Полная сборка здесь зелёная (Maven Central — через зеркало Google, `-I`); в Actions — server 75, data 186, domain 403, ui 169, import 7, «Схема в репозитории совпадает со сборкой».
- **ТЗ изменено:** 3.3 — поле `club_service` у ставки; 3.6 — месяц не уникален, `duty_minutes`.
- **Проверить на телефоне (Дмитрий)** — после установки APK из релиза «Последняя сборка»:
  1. Приложение открывается, клиенты, календарь, дневники и результаты — на месте (переход базы 4 → 5).
  2. «Настройки → Данные» — появилась кнопка «Вернуть данные до обновления» (видна 30 дней), а если выбрана папка для копий — в ней копия «до обновления». Нажимать не нужно: это проверка шага 2.7б, которую можно было сделать только при переходе базы.
  3. Если сервер подключён — «Синхронизировано …» без ошибки.

## Шаг 2.14 подробно

- **Файлы** (`deploy/`): `backup.sh` — сама копия; `backup_mail.py` — письма (SMTP), чистка ящика (IMAP) и письмо о сбое, только стандартный Python; `backup.pub` — открытый ключ age; `trener-backup.service` + `trener-backup.timer` — запуск в 03:30 `Asia/Yekaterinburg`, `Persistent=true`. `setup.sh` ставит `age` и `python3`, кладёт всё в `/opt/trener/bin` и `/etc/systemd/system`, включает таймер; в строке «Сервер настроен» — итог последней копии. Как устроено и как восстановить — [`deploy/README.md`](deploy/README.md), «Копии базы».
- **Решения:**
  - **Проба восстановления без закрытого ключа** (вопрос из подготовки): на сервере восстанавливается дамп до шифрования, а число записей сверяется с самим дампом, а не с живой базой (она меняется за время копии — была бы ложная тревога). То, что зашифрован именно этот дамп и ключ открывается, проверяется: в CI при каждой выкладке — весь путь тестовым ключом (письма → склейка частей → `age --decrypt` → `pg_restore`); у Дмитрия — один раз своим ключом (ниже). SHA-256 дампа — в каждом письме.
  - **Чистка 30 дней** — остаются сегодняшняя и 29 прошлых копий; удаляются только письма с меткой `[personalka-backup]` в теме (тему проверяет сам скрипт, а не только поиск сервера), во всех папках — так копии не остаются в «Отправленных» и «Корзине».
  - **Письма о сбое** — своим ящиком на `TRENER_ADMIN_EMAIL`, не вышло — через `planovo-alert`. Отметка для «Клуб → Сервер» (7.5, п. 5) — строка `/var/lib/trener/backup-status`; экран — на этапе 5 (5.2а/5.3).
  - **Первая копия** — выкладка делает сама сразу после установки, если отметки ещё нет; итог — в итогах сборки «Первая копия базы».
- **ТЗ изменено:** 7.5 — как сделано (часовой пояс, метка, части, проба без ключа, отметка).
- **Тесты:** `deploy/test_backup_mail.py` — чистка на поддельном IMAP (граница 30 дней, папки, чужие письма, \Noselect); «Проверка установки» в CI — копия с пробой, права папки копий, временная база удалена, письма частями расшифровываются тестовым ключом, сбой шифрования → письмо администратору и «ошибка».
- **Проверить (Дмитрий):**
  1. В ящике Planovo — письмо «Персоналка: копия базы … [personalka-backup]» с вложением `trener-….dump.age` (первое — сразу после выкладки, дальше — каждую ночь около 03:30 по Тюмени). Если вместо него пришло «Персоналка: копия базы не сделана» — прислать текст письма.
  2. Один раз проверить свой ключ на компьютере: скачать вложение, `age --decrypt --identity personalka-backup.key trener-….dump.age > trener.dump`, затем `pg_restore --list trener.dump` (список таблиц) — команды в `deploy/README.md`, «Копии базы». Открылось — ключ и копии в порядке.
  3. Через 31 день — писем копий в ящике не больше 30.

## Шаг 2.13б подробно

- **Где видно:** строка «Как видит родитель» — в окне «Кабинет», когда кабинет открыт и ссылка выпущена (в том числе на другом телефоне — токен ссылки предпросмотру не нужен); без связи она тоже есть, нажатие отвечает «Нужен интернет» (6.4). Плашка — только когда после обмена в очереди остались правки (`SyncRepository.pendingNow`), склонение — `CabinetLinkFormat.notSeen`.
- **Порядок нажатия** (`CabinetRepository.preview`): сообщение «Отправляем изменения…» → `SyncRepository.sync()` → `POST /api/v1/cabinets/{client}/preview` → адрес `/p/<токен>` (`CabinetLinkRules.previewUrl`) и число неотправленных правок. Обмен не прошёл, а сервер отвечает (например, обновляется) — кабинет всё равно открывается, с плашкой. Нет связи — `AccountException.OFFLINE` → «Нужен интернет».
- **Сервер:** `Cabinets.preview` — 32 случайных байта в base64url, в памяти только SHA-256 с id тренера и клиента и сроком 15 минут (просроченные чистятся при выдаче нового); `previewAccess` — токен не просрочен и кабинет открыт по тем же правилам, что `/c/` (`openFor` / `isOpen` выделены из `open`). `GET /p/{токен}` — предел 30 запросов в минуту, те же заголовки защиты, чипы графика `?d=` работают; `opened` не вызывается, согласие не записывается; в подвале «Отозвать согласие» — текстом без ссылки (`CabinetLinks.revoke = null`, стиль `.ft span.dng`). Закрыт кабинет или нет ссылки — 404 `cabinet_closed` («Кабинет закрыт или ссылки нет — родитель его не видит»). `robots.txt` — ещё и `Disallow: /p/`; `maskCabinet` маскирует и `/p/`. Перезапуск сервера стирает токены — тренер просто нажмёт ещё раз.
- **Android:** `AndroidBrowser` — `WebView` без JavaScript, доступа к файлам и кэша; адреса своего сервера — внутри, остальные (папка «Фото и видео») — в браузере телефона; «Назад» — назад по страницам, с первой — к окну «Кабинет». В общем коде — `CabinetBrowser` в `CabinetTools` (`browser`, `sync`) и `CabinetPreviewScreen` в `CabinetPanel.kt`; для iOS браузер добавится на этапе 5.
- **ТЗ изменено:** 6.4 — как устроен предпросмотр, клиент без согласия, «Как видит клиент» у взрослого; 5.9 — строка в окне «Кабинет»; 7.1 — адрес `POST /cabinets/{client_id}/preview` и страница `/p/`.
- **Тесты:** `shared/domain` — `CabinetLinksTest.previewStrings` (адрес, подписи, склонение 1 / 3 / 12 / 21); `shared/data` — `CabinetRepositoryTest.previewSyncsFirstAndCountsWhatParentDoesNotSee` (правки уходят до токена, без связи — «Нужен интернет», без ссылки — ошибка сервера); `shared/ui` — `CabinetUiTest.previewOpensTheCabinetAndTellsWhatParentDoesNotSee` (плашка с числом, крестик, без плашки после обмена, «Нужен интернет»); сервер — `CabinetTest.previewDoesNotChangeLastOpened` (тот же кабинет без кода и согласия, `last_opened_at` пуст, согласий в базе нет) и `previewTokenIsForCoachOnly` (без входа — 401, ссылка родителя и выдуманный токен на `/p/` — «Ссылка больше не действует», 15 минут, закрытый кабинет, чужой тренер). Всего: `shared/domain` — 399, `shared/data` — 183, `shared/ui` — 169, сервер — 75; `./gradlew check :androidApp:assembleDebug` здесь зелёный.
- **Проверить на телефоне (Дмитрий):** установить APK этой сборки → карточка тестового клиента-ребёнка с открытым кабинетом → «Кабинет» → «Как видит родитель». Внизу мелькнёт «Отправляем изменения…», через пару секунд — кабинет на весь экран, сверху «Как видит родитель» и крестик; кабинет такой же, как в браузере по ссылке, но без кода и без экрана согласия. Пролистать, нажать чип дистанции в «Результатах» (если есть) — страница остаётся внутри приложения. «Назад» телефона — снова окно «Кабинет»; строка «Последний раз открывали» не изменилась. Поменять что-нибудь у клиента, включить режим полёта, нажать «Как видит родитель» — «Нужен интернет». Сложить и разложить Fold с открытым предпросмотром — он остаётся на месте. Тёмная тема — кабинет тоже тёмный.

## Шаг 2.13а подробно

- **Где видно:** пометка «Нет согласия на фото» — там же, где кнопка «Кабинет» (сервер подключён, «Кабинеты» открыты у аккаунта и включены в настройках) и только при ссылке «Фото и видео»; согласия ещё нет — пометки нет (10.7). Пункт «Удалить данные клиента» — по последнему ответу сервера, который помнит телефон: он не пропадает без связи, после перезапуска и после конца срока «Кабинетов» (обязанность удалить данные остаётся).
- **Правила** (`CabinetLinkRules`, `.../cabinet/CabinetLinks.kt`): `noPhoto` — согласие без фото или отозвано; `deleteBy` — 30 дней от дня отзыва по часам клуба; `due` — отозванные согласия клиентов, которые есть в телефоне, ближайший срок первым (`ConsentDue`). Строки — `CabinetLinkFormat.NO_PHOTO`, `deleteData` («клиента» / «клиентов»), `deleteNote`, `left` («остался 1 день», «осталось 12 дней», «сегодня последний день», «срок прошёл 23.11»).
- **Данные** (`CabinetRepository`): `consents` — последнее согласие каждого клиента; обновляет его любой ответ `GET /api/v1/cabinets` (`refresh()` после каждой синхронизации при открытых «Кабинетах» — `LaunchedEffect` по `lastSync` в `App`, и `status()` окна «Кабинет»); JSON-массив `consents` как пришёл — в `SecretStore` под ключом `cabinet-consents` (Android Keystore, не база и не копия). Пустой ответ стирает память. `due` — `consents` вместе с `observeAllClients()`: «Удалить полностью» (стирание строки клиента) убирает пункт сразу.
- **Экраны:** `homeTodos(…, consents)` → `TodoKind.CONSENT_REVOKED` (значок корзины), у `HomeTodo` новое поле `clientId` — нажатие открывает карточку клиента; в `InfoTab` у `InfoLine` новые `warning` и `tag` (`CLIENT_NO_PHOTO_TAG`), цвет `colors.error` (контраст по палитре — не ниже 4,5 : 1).
- **Не сделано:** в вечерней сводке (`Reminders`) пункта нет — как и пункта о синхронизации; ТЗ 5.2 это отмечает.
- **ТЗ изменено:** 5.9, 5.2, 6.1 — уточнения шага 2.13а. План: 2.13а — отметки согласия, добавлен 2.13б «Как видит родитель».
- **Тесты:** `shared/domain` — в `CabinetLinksTest` пометка фото, пункты к удалению (порядок, срок, клиент удалён), «осталось N дней»; `shared/data` — в `CabinetRepositoryTest` пункт после ответа, без связи и после перезапуска, «Удалить полностью» убирает, пустой ответ стирает память; `shared/ui` — в `CabinetUiTest` пункт на «Главной» ведёт в карточку, пометка в «Инфо». Всего: `shared/domain` — 398, `shared/data` — 182, `shared/ui` — 168, сервер — 73 (не менялся); `./gradlew check :androidApp:assembleDebug` здесь зелёный без тестов сервера (здесь нет PostgreSQL), они — в Actions.
- **Проверить на телефоне (Дмитрий):** нужен тестовый клиент-ребёнок с кабинетом (шаг 2.13) и ссылкой на Яндекс Диск в карточке. 1) Открыть его ссылку в браузере, дать согласие **без** галочки фото → через минуту (или после «Синхронизировать» в «Данных») в карточке → «Инфо» под ссылкой «Фото и видео» — красное «Нет согласия на фото». 2) В браузере «Отозвать согласие» → на «Главной» в «Нужно сделать» — «Удалить данные клиента», подпись «Фамилия И. · осталось 30 дней», число 1; нажатие открывает карточку. 3) Включить режим полёта, закрыть и открыть приложение — пункт на месте. 4) «…» → «Удалить полностью» у этого клиента — пункт исчез.

## Шаг 2.13 подробно

- **Где видно** (10.7): раздел «Кабинеты» в настройках и кнопка «Кабинет» — только если сервер подключён на этом телефоне и у аккаунта открыты «Кабинеты» (`AccountRules.open`); кнопка — ещё и при включённых кабинетах. Иначе их нет совсем.
- **«Настройки → Кабинеты»** (5.16): выключатель «Кабинеты родителей» (`coach_settings.cabinetsEnabled`) и «Контакт для родителей» (`coach.contactForParents`, до 100 знаков) — сервер берёт их из синхронизации (контакт — в согласие и политику, 2.12). Пустой контакт выключает кабинеты. Код по умолчанию и приветствие не сделаны (решение шага): новая ссылка выходит с кодом, приветствия в кабинете нет.
- **Окно «Кабинет»** (5.9, макет ClCabinet): окно по центру, как все окна приложения (в макете — лист снизу). «Кабинет открыт» — `client.cabinetEnabled` (уходит синхронизацией через 5 секунд); первое открытие сразу выпускает ссылку с кодом. Закрыт — только выключатель, ссылка хранится. Отметка согласия — зелёная «Согласие получено 05.09, отмечено в кабинете» (без фото — «· без фото и видео»), серая «Согласия пока нет…», красная «Согласие отозвано … — удалите данные клиента до …». «Отправить» — системное «Поделиться», «Скопировать» — тот же текст в буфер: «Здравствуйте! Здесь расписание и итоги тренировок: ссылка» и «Код для входа: 4719» строкой ниже (у взрослого — «итоги ваших тренировок»; имени в тексте нет — без склонения). «Код доступа» — новый случайный код у той же ссылки или без кода; «Выпустить новую ссылку» — старая перестаёт открываться, код остаётся как был. Без связи — ссылка и код из памяти телефона и причина; код и новую ссылку не поменять. Ссылку выпустил другой телефон — подсказка и «Выпустить новую ссылку».
- **Токен и код** (3.7): 32 случайных байта в base64url (43 знака), код — 4 цифры из 4 случайных байтов; оба — в `KeystoreSecrets` (файл `personalka-cabinets`, ключ Android Keystore тот же, что у токена входа: общий `KeystoreBox`), не в базе и не в копии. На сервер — только SHA-256 токена; код сервер хэширует Argon2id. Сервер отозвал ссылку (отзыв согласия, «Отключиться от сервера») — телефон забывает её при следующем открытии окна.
- **Сервер:** `PUT /api/v1/cabinets/{client}/pin` `{pin?}` — сменить или убрать код той же ссылки (попытки и блокировка обнуляются, прежние пропуски по коду удаляются — новый код спросится у всех); ссылки нет — 404 `no_link`. В `GET /api/v1/cabinets` у ссылки — `pin` (есть ли код) и `token_hash` (телефон узнаёт свою ссылку). Миграции нет (схема 5).
- **Где что:** правила — `CabinetLinkRules`, `ConsentInfo` (`shared/domain/.../cabinet/CabinetLinks.kt`), строки — `CabinetLinkFormat`; данные — `CabinetApi`, `CabinetRepository` (`shared/data/.../cabinet`), Android — `KeystoreSecrets`, `androidCabinets`; `SettingsRepository.cabinetsEnabled/saveCabinets`; экраны — `CabinetPanel` (+ `CabinetTools`: «Поделиться» и буфер от платформы, `MainActivity.share/copy`), `CabinetSettingsScreen`, значок `PIcons.Share`; сервер — `Cabinets.changePin`, `CabinetRoutes`.
- **ТЗ изменено:** 5.9 и 5.16 — уточнения шага 2.13; 7.1 — адрес смены кода, `pin` и `token_hash` в списке.
- **Тесты:** `shared/domain` — новый `CabinetLinksTest` (код из байтов, текст «Отправить», контакт, строки согласия, «Последний раз открывали»); `shared/data` — новый `CabinetRepositoryTest` (открытие выпускает ссылку с кодом и на сервер уходит только хэш, закрытие не теряет ссылку, новая заменяет старую, код без новой ссылки, без связи — ссылка из памяти, второй телефон, отозванная забывается, закрытые «Кабинеты»); `shared/ui` — новый `CabinetUiTest` (настройки с контактом, выпуск, «Отправить», «Скопировать», код, новая ссылка; без «Кабинетов» нет ни раздела, ни кнопки); сервер — `CabinetTest.newLinkClosesTheOldOne` (старая ссылка после замены отвечает «Ссылка больше не действует»), `codeChangesWithoutNewLink`. Всего: `shared/domain` — 395, `shared/data` — 181, `shared/ui` — 167, сервер — 73; `./gradlew check :androidApp:assembleDebug` здесь зелёный.
- **Проверить на телефоне и в браузере (Дмитрий):** установить APK этой сборки → «Ещё → Настройки» → строка «Кабинеты» (если её нет — сервер не подключён или «Кабинеты» не открыты у аккаунта) → включить, вписать телефон или почту → «Сохранить». Открыть тестового клиента-ребёнка → кнопка «Кабинет» → «Кабинет открыт»: через пару секунд — ссылка, «Согласия пока нет», «Код доступа» с четырьмя цифрами. «Отправить» — открылось «Поделиться», текст со ссылкой и кодом; отправить себе. Подождать 10 секунд (синхронизация) и открыть ссылку в браузере телефона — дальше проверки шагов 2.11, 2.11а и 2.12 (их списки ниже): код, согласие, кабинет. Вернуться в окно «Кабинет» — «Согласие получено …» и «Последний раз открывали: сегодня, …». Выключить код — ссылка та же, в браузере код больше не спрашивается (страницу обновить). «Выпустить новую ссылку» — старая в браузере отвечает «Ссылка больше не действует», новая открывается без нового согласия. Выключить «Кабинет открыт» — ссылка не открывается; включить — снова открывается.

## Шаг 2.12 подробно

- **Порядок входа** (6.1): ссылка → код (если включён) → согласие (если у клиента нет действующего) → кабинет. Согласие — у клиента, а не у ссылки: «Выпустить новую ссылку» без отзыва его не сбрасывает. Действующее — последнее неотозванное с редакцией не ниже `LegalText.ASK_AGAIN_FROM` (новая редакция с новыми целями — поднять этот номер, и экран покажется снова).
- **Экран** (макет `KbConsent`): имя, «Тренер: …», вступление (ребёнок / взрослый), карточка документа — полный согласованный текст из `docs/legal/consent.md` (в макете был сокращённый, верен текст 2.6), оператор — ФИО тренера полностью, контакт — `contactForParents` из профиля (нет его — «сообщением тренеру напрямую»); «Подробнее — в Политике…» ссылкой; поле имени у ребёнка (взрослый — по `ClientRules.isAdult` от даты рождения или отметки); две галочки; «Продолжить» всегда активна; `POST /c/{токен}/consent` — без галочки «Чтобы открыть кабинет, отметьте согласие.», без имени «Впишите ваши фамилию и имя.», введённое не теряется; верно — запись и 303 на кабинет. Без верного кода форма не принимается.
- **Запись** (3.7): миграция `V5__consent.sql`, таблица `consent_record` — `accepted_at`, `text_version`, `items` (`personal_data`, `photo_video`), `given_by_name` (у взрослого пусто), `ip`, `user_agent` (до 500 знаков), `revoked_at`. «Отключиться от сервера» стирает и согласия.
- **Отзыв:** «Отозвать согласие» в подвале → `GET /c/{токен}/revoke` — «Отозвать согласие?» (макет `KbRevoke`), красная кнопка — `POST` → «Согласие отозвано», «Тренер удалит данные ребёнка до …» (+30 дней по часам клуба). Согласие помечается отозванным, ссылка клиента отзывается — дальше одинаковый 404.
- **Кабинет:** «Фото и видео» перед подвалом — ссылка `mediaUrl` клиента, только http(s) и только с галочкой фото, «Откроется Яндекс Диск» / «Облако Mail.ru» / «Google Диск» / адрес сайта; открывается в новой вкладке без `Referer`. Подвал — «По всем вопросам…», «Согласие на обработку данных дано 20.10.2026», «Политика обработки персональных данных», «Отозвать согласие» (красным).
- **Политика:** `GET /policy/<id тренера>` — для всех, без токена (152-ФЗ, ст. 18.1), текст `docs/legal/policy.md` со своими ФИО и контактом; нет тренера, приостановлен или нет профиля — 404 «Страница не найдена». Заголовки защиты те же, предел запросов тот же.
- **Для приложения (2.13):** `GET /api/v1/cabinets` дополнительно отдаёт `consents` — последнее согласие каждого клиента: `client_id`, `accepted_at`, `photo`, `given_by_name`, `revoked_at` (мс UTC).
- **Где что:** тексты — `LegalText` (`shared/domain/.../format`), правила — `ConsentRules`, `CabinetMediaRules` (`.../cabinet/CabinetConsent.kt`), строки экранов — `CabinetFormat`; сервер — `Cabinets` (`consent`, `accept`, `withdraw`, `consents`, `policy`), `CabinetRoutes`, `CabinetHtml` (`consent`, `revoke`, `revoked`, `policy`), стили — конец `cabinet.css`.
- **ТЗ и документы изменены:** 6.1 — уточнение (согласие у клиента, отзыв закрывает ссылку, адрес политики, `consents` для приложения, стирание при отключении); 3.7 — таблица и пункты; `docs/legal` — дата редакции 24.10.2026, из «Что тренер делает с данными» убрано «а бумажное согласие — вручную» (бумажного согласия нет — решение Дмитрия), редакция осталась 1: текст ещё никто не подписывал. План: в 2.13 добавлены отметки согласия в приложении.
- **Проверено:** снимки в Chromium — согласие 390 px (пусто и с подсказкой) и 320 px тёмная, кабинет с «Фото и видео» и подвалом в обеих темах, отзыв в обеих темах, «Согласие отозвано», политика на 320 px: как макеты, без горизонтальной прокрутки, самый мелкий текст — 16 px.
- **Тесты:** `shared/domain` — 389 (новый `CabinetConsentTest`: экран ребёнка и взрослого, нет контакта, без галочки, без имени, редакции и дата удаления, фото только с согласием и http(s), страница с фото и датой); сервер — 71 (новые в `CabinetTest`: согласие перед кабинетом и запись, фото только с галочкой, взрослый без имени, отзыв закрывает и спрашивает снова, код раньше согласия, политика; прежние тесты дают согласие в `setUp`); `shared/data` — 175, `shared/ui` — 161. `./gradlew check :androidApp:assembleDebug` здесь зелёный.
- **Проверить в браузере (Дмитрий), после шага 2.13:** у тестового клиента-ребёнка вписать в карточке ссылку на Яндекс Диск и выпустить ссылку → открыть на телефоне: экран согласия с вашим ФИО полностью и контактом; «Продолжить» без галочки — подсказка; с именем и галочкой без фото — кабинет без «Фото и видео», внизу дата согласия; «Политика…» открывается; «Отозвать согласие» → «Вернуться в кабинет» возвращает, а «Отозвать согласие» — «Согласие отозвано» с датой через 30 дней, ссылка больше не открывается; новая ссылка — снова согласие, теперь с галочкой фото — «Фото и видео» есть и открывает Диск. У взрослого клиента поля имени нет.

## Шаг 2.11а подробно

- **Раздел «Результаты»** (6.3, п. 6; макет `KbCabinet`): «Личные рекорды · бассейн 25 м», ниже — 50 м, если в нём есть результаты; строка — дистанция, «соревнования · 10.10» (или название старта), время. «Время по дистанции» — только если на какой-то дистанции два результата и больше (как во вкладке приложения); чипы — все такие дистанции, при двух бассейнах — с «· бассейн 50 м»; одна дистанция — подпись без чипа. По умолчанию — дистанция, где результатов больше всего (сначала 25 м), неизвестное `?d=` — тоже по умолчанию, из адреса на страницу ничего не попадает. «Все результаты · N» — свёрнуты, от новых к старым, при двух бассейнах в строке есть бассейн.
- **График:** рисует сервер (`ChartSvg`), две картинки рядом — подписи времени шириной 44 px и сам график на всю ширину. По ширине точки в процентах, по высоте — в пикселях, `viewBox` нет: график растягивается под экран, а текст остаётся 16 px и на 320 px (с `viewBox` он сжимался бы до 13 px — ТЗ 6.3 требует 16 для всего текста). Соревнования — залитые точки, тренировки — пустые; линия по точкам; пунктир — начало месяца; время лучшего — у его точки; подписи месяцев посередине своего куска, у краёв — по краю; месяцев больше трёх — «сен», «окт», и подпись, которая налезла бы на соседнюю на самом узком графике, пропускается. Для чтения с экрана — `role="img"` и «50 м вольный стиль: 6 результатов, с 44,10 03.09.2026 до 40,30 15.10.2026, лучшее 39,62». Цвета — классами `cabinet.css`, обе темы.
- **Где что:** правила и положения на графике — `CabinetResultRules` (`shared/domain/.../cabinet/CabinetResults.kt`), строки — `CabinetFormat`; `CabinetRules.page(input, chartKey)`; сервер — `Cabinets.input` читает записи `result` только этого клиента (`clientId`), без `note`; `CabinetRoutes` — `?d=` до 32 знаков; разметка — `CabinetHtml.results`, `ChartSvg`; стили — в конце `cabinet.css`.
- **Проверено:** снимки раздела в Chromium на 390 px (светлая, тёмная) и 320 px (тёмная, светлая) — как макет, без горизонтальной прокрутки, самый мелкий текст в разделе — 16 px.
- **Тесты:** `shared/domain` — новый `CabinetResultsTest` (6: нет результатов — нет раздела, рекорды и список по макету, график и чипы, выбор и неизвестная дистанция, два бассейна, одна точка — без графика, подписи 12 месяцев не налезают); сервер — `CabinetTest.resultsWithChartChosenByChips` (порядок разделов, чужой результат и заметка не видны, чипы-ссылки, точки, `?d=`), в кабинете группы без результатов раздела нет. Всего: `shared/domain` — 380, `shared/data` — 175, `shared/ui` — 161, сервер — 65; `./gradlew check :androidApp:assembleDebug` здесь зелёный.
- **Проверить в браузере (Дмитрий), после шага 2.13:** у тестового клиента внести в приложении 3–4 результата на одной дистанции (один — «Соревнования») и один на другой → открыть его кабинет на телефоне: рекорды, график с залитой точкой у соревнований, под графиком «Чем ниже точка, тем быстрее.»; нажать чип другой дистанции — график сменился, страница осталась на «Результатах»; «Все результаты» раскрываются; тёмная тема телефона — график виден; у клиента без результатов раздела нет.

## Шаг 2.11 подробно

- **Адрес и порядок входа** (6.1): `GET /c/{токен}` → код, если включён (`POST /c/{токен}/pin`, после верного — 303 на страницу) → кабинет. Ссылка действует, только если она не отозвана, тренер не приостановлен, у него открыты «Кабинеты» (`AccountRules`), в настройках тренера `cabinetsEnabled`, клиент не удалён и у него `cabinetEnabled`; иначе — 404 «Ссылка больше не действует. Попросите тренера прислать новую.» одинаково для любой причины. До верного кода на странице нет ни имени ребёнка, ни тренера.
- **Код:** Argon2id на сервере (как пароль); 5 неверных подряд — блокировка на 15 минут, под ней не проходит и верный код; верный — cookie `kb` (HttpOnly, Secure, SameSite=Lax, 30 дней, `Path=/c/<токен>` — у двух детей на одном телефоне свои cookie), на сервере только SHA-256 её значения (`cabinet_pass`).
- **Защита** (6.2): `Content-Security-Policy: default-src 'self'`, `X-Robots-Tag: noindex, nofollow`, `Referrer-Policy: no-referrer`, `Cache-Control: private, no-store`, ещё `nosniff` и `X-Frame-Options: DENY`; стили — файлом `/cabinet.css` (встроенные CSP запрещает), скриптов и внешних шрифтов нет; `robots.txt` запрещает `/c/`; 30 запросов в минуту с IP (`RateLimit`, в памяти сервера; адрес — последний в `X-Forwarded-For` от Caddy), сверх — 429 «Слишком много запросов». В журнале запросов токен обрезан до 4 знаков (`maskCabinet`), у Caddy журнала запросов нет.
- **Только данные одного клиента** (6.2): `Cabinets.input` читает из `sync_row` запись клиента, его участия (`participation.clientId`), тренировки только этих участий, их типы и места, профиль и настройки тренера. Чужие участия, группа, состав, заметки, телефон, коллеги на страницу попасть не могут — их нет во входных данных `CabinetInput`.
- **Содержимое** (6.3, макеты `KbCabinet`, `KbGroup`): шапка; «Ближайшие» — `upcomingInCard` запланированных, план только у первой, отменённые заранее из того же промежутка — серой меткой с причиной (если запланированных меньше — все будущие отмены); «Посещения» — «Октябрь / Всего» по «Проведено», «Отменено», «Отмена со списанием», считается только то, что уже началось; правило отмены со склонением («1 час 30 минут»); «История» — текущий месяц раскрыт, прошлые — в «Ранее · N тренировок», внутри — месяцы; строка — дата · время, метка, «Тип · Место» полными названиями, План / Факт / Поведение по полям типа и только заполненные, у отмены — причина, у отмены со списанием — «предупредили за 40 мин». Подвал пока — только «По всем вопросам пишите тренеру напрямую.» Тема — по настройке устройства; без JavaScript (`<details>`).
- **Где что:** правила и строки — `CabinetRules` (`shared/domain/.../cabinet`) и `CabinetFormat`; сервер — `Cabinets.kt` (ссылки, код, чтение данных), `CabinetRoutes.kt` (адреса, заголовки, `RateLimit`), `CabinetHtml.kt` (kotlinx.html через `ktor-server-html-builder`), стили — `server/src/main/resources/cabinet/cabinet.css` (цвета макетов 0.7). Миграция `V4__cabinet.sql`: `cabinet_access`, `cabinet_pass`, `coach.synced_at` — его ставят `/sync/push` и `/sync/pull`, из него «Данные на …». «Отключиться от сервера» стирает и ссылки.
- **Адреса для приложения (2.13):** `PUT /api/v1/cabinets/{client_id}` `{token_hash, pin?}` — новая ссылка, прежняя отзывается; токен создаёт телефон (32 байта, base64url), на сервер уходит только его SHA-256 в base64url; `DELETE /api/v1/cabinets/{client_id}` — отозвать; `GET /api/v1/cabinets` — `client_id`, `created_at`, `last_opened_at` (мс UTC). Выпуск — только с открытыми «Кабинетами», отзыв — всегда.
- **ТЗ изменено:** 7.1 — ссылки кабинетов своими адресами, а не синхронизацией (CabinetAccess только на сервере, код хэширует сервер, «последний раз открывали» пишет сервер; таблица и версия базы в телефоне не нужны). Решение техническое, на работу тренера и родителей не влияет.
- **Пока нет (по плану):** согласие перед кабинетом, «Фото и видео», дата согласия, политика и «Отозвать согласие» в подвале — 2.12; результаты — 2.11а; выпуск ссылки, код и «Как видит родитель» в приложении — 2.13. Пока приложение не выпускает ссылки, родители кабинет открыть не могут — показать без согласия некому.
- **Проверено:** снимки страницы в Chromium на 390 px (светлая) и 320 px (тёмная) — как макет, без горизонтальной прокрутки; размер страницы группы — около 6 КБ.
- **Тесты:** `shared/domain` — 374 (новый `CabinetRulesTest`), `shared/data` — 175, `shared/ui` — 165, сервер — 64 (новый `CabinetTest`: чужие имена в группе из 12, порядок разделов, заголовки и `robots.txt`, недействительные ссылки, выключенные кабинеты, код и cookie, блокировка, предел запросов, «последний раз открывали», маска в журнале). `./gradlew check :androidApp:assembleDebug` здесь зелёный.
- **Проверить в браузере (Дмитрий), после шага 2.13:** выпустить ссылку с кодом своему тестовому клиенту → открыть на телефоне: сначала «Введите код», без имён; неверный код — «Осталось 4 попытки»; верный — кабинет, повторное открытие код не спрашивает; новая ссылка в приложении — старая отвечает «Ссылка больше не действует»; тёмная тема телефона — тёмная страница.

## Шаг 2.10а подробно

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../format/SyncFormat.kt` | Все строки: раздел «Сервер», условия, «Выгружено N из M», «Синхронизировано сегодня в 14:05 · ждут отправки 3», причины `SyncProblem`, отключение, первый запуск, пункт «Нужно сделать» |
| `shared/domain/.../sync/SyncRules.kt`, `SyncProblem.kt` | `late` — изменения ждут больше суток, `isClub` — запись клуба; `SyncProblem` переехал сюда из `shared/data` (его строки — в `SyncFormat`) |
| `shared/data/.../sync/SyncRepository.kt` | `checkServer()` → `ServerData` (`EMPTY` / `HAS_DATA` / `FAILED`), `oldestPending`; `SyncDao.observeOldest` |
| `shared/data/src/androidMain/.../sync/SyncAndroid.kt` | `androidSync(...)` — тот же клиент Ktor (`serverClient()`), адрес и токен Keystore, что у входа |
| `shared/ui/.../settings/SyncSettings.kt` | `SyncTools` (состояние и «обменяться сейчас»), `SyncSection` в «Данных», окна `SyncPanels` (условия, данные на сервере, отключение), `UploadProgress` |
| `shared/ui/.../setup/FirstRun.kt` | «Войти» на приветствии, страница `SIGN_IN` (форма входа — `SignInForm` из `AccountScreen.kt`) |
| `shared/ui/.../home/HomeScreen.kt`, `App.kt` | `SyncTodo` — пункт «Изменения не отправлены больше суток» вместо копии |
| `androidApp/.../PersonalkaApplication.kt`, `MainActivity.kt`, `SyncJob.kt` | `sync`, `syncRunner.start` при запуске процесса, `now()` при возврате (`onStart`, кроме первого), `SyncJob` — JobScheduler раз в 15 минут с сетью, ставится и снимается по `state.connected`; служба в манифесте |

**Решения:**

- **Данные на сервере при подключении** («решить в шаге» из 2.10): перед подключением телефон смотрит выдачу с начала; есть данные тренера (не клуба) — предлагается только «Взять данные с сервера» (данные телефона заменятся). Выгрузить свои поверх нельзя: слияние двух первых запусков дало бы двойные типы и места, а «стереть сервер и выгрузить» через `DELETE /account/data` закрыло бы и сессии, то есть и сам вход. Чтобы главными стали данные этого телефона, — «Отключиться от сервера» на том телефоне, потом «Подключить» здесь (подсказка в окне).
- **Фон — JobScheduler, а не WorkManager:** на Android 10+ он делает то же (раз в 15 минут, «есть сеть», переживает перезагрузку) без лишней библиотеки и второй базы Room внутри неё. Задача стоит, только пока сервер подключён; уже стоящая не переставляется, чтобы не сбивать период.
- **Раздел «Сервер» виден** после входа с открытой «Копией на сервере» или когда сервер уже подключён (отключиться можно и после конца срока, 1.5); иначе не виден (10.7). Режим живёт в настройках телефона (`sync.connected`, шаг 2.10), `coach.mode` не трогается.
- **«Войти» на первом запуске** — `connect(takeFromServer = true)`; приложение открывается само, когда в базе появляется тренер (поток `settings.coach`). На сервере пусто — «Начать на телефоне», сервер уже подключён, внесённое уйдёт само. Копия закрыта — «Начать на телефоне».
- **Пункт «Нужно сделать»:** при подключённом сервере пунктов о копии нет (5.2: они — для «Только телефон»); «больше суток» — и самая давняя правка в очереди, и последний полный обмен старше 24 часов.
- **Не сделано:** «Потянуть вниз — синхронизация» на «Главной» (5.2) — обмен и так идёт сам и кнопкой в «Данных»; поле адреса сервера (10.7) — пока не нужно.

**Тесты:** `shared/domain` — +`SyncFormatTest` 3, `SyncRulesTest` +2 (`late`, `isClub`); `shared/data` — `SyncRepositoryTest` +2 (`checkServer`: только сетка клуба — пусто, данные первого телефона — есть, без связи — ошибка; `oldestPending`); `shared/ui` — `SyncUiTest` 5 (подключение с галочкой, первая выгрузка на сервер, без связи — причина на экране, «Отключиться» стирает сервер и оставляет телефон; данные с другого телефона — «Взять данные с сервера», тренер стал тем же, второго на сервере нет; «Войти» на первом запуске — данные пришли, приложение открылось; копия закрыта — «Начать на телефоне»; пункт «Нужно сделать» вместо копии). Всего: `shared/domain` — 366, `shared/data` — 175, `shared/ui` — 161 (у шага 2.10 записано 160 — расхождение не разбиралось). `./gradlew check :androidApp:assembleDebug` здесь зелёная (сервер не менялся, его тесты здесь не запускались; в Actions — на `postgres:16`).

**ТЗ изменено:** 5.16 (раздел «Сервер»), 5.18 («Войти»), 5.2 (пункт «Изменения не отправлены больше суток», «потянуть вниз» — не сделано), 7.2 (когда обмен на Android, проверка сервера перед подключением).

**Проверка на телефоне (Дмитрий)** — нужны два телефона (второй — любой Android 10+) и аккаунт с открытой «Копией на сервере» (у администратора открыто всё):

1. Поставить APK поверх прежней. «Ещё → Настройки → Данные»: под «Аккаунтом» — «Сервер» (если вход выполнен). Без входа раздела нет.
2. «Подключить сервер» → условия, «Подключить» не нажимается без галочки → галочка → «Подключить». Мелькнёт полоса «Выгружено N из M», потом «Синхронизировано сегодня в …».
3. Второй телефон: поставить APK, на приветствии «Войти» → почта и пароль → «Загрузить данные». Приложение открывается сразу на «Главной» с клиентами, календарём и дневником первого телефона.
4. Правка на одном телефоне (заметка у клиента, новая тренировка) — на другом появится в течение 5–10 секунд, если он открыт, или сразу после возврата в приложение; «Синхронизировать» — сразу.
5. Обрыв сети: на первом телефоне режим полёта, сделать 2–3 правки → в «Данных» «ждут отправки 3» и «Нет связи с сервером — обмен повторится сам». Выключить режим полёта → через полминуты–минуту (или «Синхронизировать») правки уходят и появляются на втором. Ничего не потерялось и не задвоилось.
6. Фон: закрыть приложение на втором телефоне (смахнуть), сделать правку на первом, подождать 15–20 минут, открыть второй в режиме полёта — правка уже там.
7. Сложить и разложить Fold в окне условий — галочка и окно остаются или окно закрывается без последствий.
8. По желанию, в конце: «Отключиться от сервера» на одном телефоне → предупреждение → «Отключиться»; данные в телефоне на месте, раздел снова «Подключить сервер». Потом отключить и второй (см. ограничение ниже).

**Ограничение (на будущее):** «Отключиться» на одном телефоне стирает данные на сервере, но другой подключённый телефон об этом не узнаёт и дальше отправляет только новые правки — на сервере оказывается неполная копия. Если потом подключить первый телефон, он увидит «на сервере уже есть данные» и предложит взять эту неполную копию. Пока телефонов два и отключают оба — не мешает. Исправить вместе с приостановкой и экраном «Тренеры» (этап 5): сервер помнит момент стирания, и телефоны с более ранним обменом получают «сервер отключён».

## Шаг 2.10 подробно

**Шаг разделён:** движок синхронизации и экраны с фоном вместе — больше одной сессии. Сделан движок со всеми правилами 7.2 и тестами на двух телефонах; экраны («Подключить сервер», «Войти» на первом запуске, индикатор, «Синхронизировать», «Отключиться») и обмен при запуске, возврате и в фоне на Android — **2.10а**. В приложении движок пока не включён: без экрана подключить сервер нельзя, обмен не идёт.

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/data/.../db/entity/SyncEntities.kt`, `dao/SyncDao.kt` | `sync_outbox` (`entity`, `rowId`, `updatedAt`, ключ — таблица и id), чтение очереди, «отправлено» — только если запись не менялась |
| `shared/data/.../sync/SyncOutbox.kt` | Триггеры на вставку, изменение и стирание у каждой таблицы `SyncRules.ENTITIES` (ставятся при каждом открытии базы, `IF NOT EXISTS`); вся база в очередь (`requeueAll`); чтение и запись строки таблицы как в копии |
| `shared/data/.../sync/SyncApi.kt` | Клиент `POST /sync/push`, `GET /sync/pull`, `DELETE /account/data`; запрос и ошибки — общий `serverCall` из `AccountApi.kt` |
| `shared/data/.../sync/SyncRepository.kt` | `connect(takeFromServer)`, `sync()`, `disconnect()`, `state` (`SyncState`: подключён, идёт, прогресс, последний обмен, `SyncProblem`, ошибок подряд), `pending`, `device` |
| `shared/data/.../sync/SyncRunner.kt` | Когда обмениваться, пока приложение открыто: сразу, через 5 секунд после правки, раз в 15 минут, `now()`; повтор после ошибки — `SyncRules.nextPause` |
| `shared/domain/.../sync/SyncRules.kt` | `SCHEMA_VERSION = 4`, `applyIncoming` (что применять у себя), `retryDelay` (30 с → 15 минут), `nextPause`, `QUIET_MS`, `PERIOD_MS` |
| `Migrations.kt` | `Migration3To4` — пустая `sync_outbox` |
| `BackupTables.kt`, `BackupRepository.kt` | Таблицы `sync_…` не входят в копию; восстановление кладёт всю базу в очередь заново и начинает получение с начала |
| `shared/data/src/fakeServer` | Сервер в памяти умеет синхронизацию с правилами 2.9: «позже побеждает», повтор без дубля, данные клуба, 410 после чистки, 426/503, `feature_closed`; обрыв ответа (`loseAnswers`) и правка посреди обмена (`beforePull`) |

**Решения:**

- **Очередь пишут триггеры SQLite**, а не репозитории: правок в коде десятки мест, а триггер в той же транзакции не пропустит ни одной. Повторные правки склеиваются (ключ — таблица и id), отправляется запись такой, какая она в момент отправки. Room триггеры не хранит — они ставятся при каждом открытии базы.
- **«Удалить полностью»** (`DELETE`) уходит удалением с пустыми данными `{}` и моментом на миллисекунду позже последней правки записи (иначе сервер принял бы удаление в ту же миллисекунду за повтор). Другой телефон, получив пустые данные, стирает запись совсем.
- **Своё назад не отправляется:** пришедшее с сервера записывается в таблицу, триггер ставит его в очередь — и запись тут же из очереди убирается в той же транзакции.
- **Что применять у себя** (`SyncRules.applyIncoming`): своя правка ждёт отправки — правило сервера (позже побеждает, при равенстве — большее устройство); уже отправлена — сервер решил, применяется всё не старше своей. Стёртая у себя запись, удаление которой ещё не ушло, не воскрешается.
- **Подключение:** обычное — вся база в очередь, выгрузка пачками с полосой (`progress`), потом получение с нуля. Новое устройство — `takeFromServer`: телефон стирается только после первой страницы от сервера (без связи и без открытой копии данные целы). Отказ сервера при подключении — не подключается. Слияние двух первых запусков не делается: у второго телефона свои типы, места и тренер — получились бы двойные.
- **Получение после 410** — с начала, своё отправлено перед этим. Ограничение: запись, удалённую на сервере больше 90 дней назад, долго не синхронизировавшийся телефон не узнает — она останется у него.
- **Уникальные пары** (участие «тренировка — клиент», «серия — клиент», родственная связь): если два телефона без связи создали одну пару с разными id, пришедшая заменяет свою (SQLite убирает свою строку), а своя, если ещё не ушла, уходит на сервер удалением. Отдельно не тестировалось.
- **Ошибки:** нет связи, чужой ответ (страница Caddy во время выкладки), 503 — повтор 30 с, 1, 2, 4, 8, потом 15 минут; 426, 403, 401 — обмен ждёт обычные 15 минут, очередь не трогается. Через 5 секунд после правки обмен идёт, только пока ошибок нет.
- **Состояние синхронизации — в настройках телефона** (`sync.connected`, `sync.since`, `sync.last`, `sync.device`), не в базе: в копию и на другой телефон не попадает. Id устройства — UUID v7, создаётся один раз.
- **Восстановление из копии с сервером** — слияние: вся восстановленная база в очередь, получение с начала; что новее на сервере, вернётся с сервера.

**Тесты:** `shared/domain` — 361 (+`SyncRulesTest` 3: что применять у себя, пауза повтора, следующий обмен), `shared/data` — 173 (+`SyncRepositoryTest` 13: каждая правка в очереди одной строкой и «Удалить полностью» тоже; два телефона видят правки друг друга, своё назад не уходит, новое устройство берёт данные с сервера; поздняя правка побеждает, кто бы ни отправил первым; правка посреди обмена не перезаписывается старой; обрыв сети — правка ждёт, ошибки считаются, после связи уходит; потерянный ответ — повтор без дубля; стёртый клиент исчезает на втором телефоне и не воскресает; 410 после чистки — всё заново; 1200 записей пачками с прогрессом и страницами; 503 / 426 / закрытая копия не трогают очередь; без открытой копии не подключается и телефон не стирается; сетка клуба от тренера уходит из очереди; «Отключиться» стирает сервер и оставляет телефон; id устройства один. `MigrationTest` +1 — база версии 3 переходит с пустой очередью, правка после перехода в ней. `BackupRepositoryTest` — восстановление кладёт базу в очередь без удалений и начинает получение с начала), `shared/ui` — 160, сервер — 54 (на PostgreSQL 16 здесь, сервер не менялся, кроме `SyncRules.SCHEMA_VERSION` = 4: принимает версии 3 и 4). `./gradlew check :androidApp:assembleDebug` здесь зелёная, схема `4.json` записана сборкой здесь.

**ТЗ изменено:** 7.2 (уточнения телефона: очередь, отправка, получение, подключение, ошибки, восстановление, отключение), 3.8 (Outbox — `sync_outbox`, SyncState — настройки телефона). План: 2.10 разделён, добавлен 2.10а.

**Проверка на телефоне (Дмитрий)** — только переход базы на версию 4, синхронизации на экране ещё нет:

1. Поставить APK этой сборки поверх прежней. Приложение открывается, клиенты, календарь, дневник — на месте.
2. «Настройки → Данные»: появилась кнопка «Вернуть данные до обновления» (копия перед переходом с версии 3, шаг 2.7б), а в папке для копий — новая копия `trener-backup-…zip`.
3. Если хочется проверить саму кнопку: сделать любую правку (например, заметку у клиента), нажать «Вернуть данные до обновления» — правка пропала, остальное на месте.

## Шаг 2.9 подробно

**API** (`/api/v1`, форматы — конец [ТЗ 7.2](docs/tz/7.2.md)): `POST /sync/push` `{schema_version, device_id, changes}` → `results` (`accepted` с `seq` / `stale` / `club_only`); `GET /sync/pull?since=&limit=&schema_version=` → `changes`, `last_seq`, `has_more`, стёртые удаления — 410 `full_sync`; `DELETE /account/data` — записи и сессии тренера стираются. Ошибки доступа: 401 без входа, 426 `update_required` — схема старше предыдущей, 503 `server_outdated` — новее сервера, 403 `feature_closed` — «Копия на сервере» не открыта (или срок вышел), 403 `suspended`.

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../sync/SyncRules.kt` | `SCHEMA_VERSION` (= версия базы телефона, 3), `ENTITIES` — 21 таблица телефона, `CLUB_ENTITIES`, пределы (500 / 500–1000 / 5 минут / 90 дней), `order` — «последнее побеждает», при равенстве — большее `device`; `acceptedAt`, `schemaProblem`, `purgeBefore` |
| `server/.../Sync.kt` | `Sync`: `owner` (тренер или клуб `''`), `push`, `pull`, `purge`, `deleteCoachData`; часы — параметр (в тестах свои) |
| `server/.../SyncRoutes.kt` | Маршруты, разбор пачки (`changes`), проверка доступа (`syncCoach`) |
| `server/.../Main.kt` | `trener(…, sync = Sync())`, `purgeDaily` — чистка при запуске и раз в сутки (только в службе, не в тестах) |
| `V3__sync.sql` | `sync_seq`, `sync_row` (ключ — владелец, таблица, id) |
| `shared/data/.../sync/SyncTablesTest.kt` | Сверяет `SyncRules` с базой телефона: версия и список таблиц |

**Решения:**

- **Сервер хранит строки телефона как есть** (`data` JSONB) и сравнивает только служебные поля. Так новая таблица или столбец телефона не требуют миграции сервера, а кабинет (2.11) прочитает поля из JSON. Сервер принимает только таблицы из `SyncRules.ENTITIES`.
- **Отдельного журнала изменений (ChangeLog 3.8) нет:** у записи хранится её последний `seq`; устройству нужно последнее состояние, а не каждая правка. ТЗ 3.8 поправлено.
- **Номера `seq` в порядке записи:** отправки идут по одной на весь сервер (`pg_advisory_xact_lock`), иначе при двух одновременных отправках выдача могла бы пропустить номер. Для одного клуба нагрузка ничтожна.
- **Повтор отправки** (тот же момент и устройство) — `accepted` с прежним номером, без новой записи: телефон, не получивший ответа, отправит ещё раз.
- **Момент из будущего** больше чем на 5 минут заменяется временем сервера; тогда повтор той же отправки запишется ещё раз (с телефона момент «новее») — безвредно.
- **Данные клуба** (`club_rate_grid` и `scope = CLUB`) — общие для всех тренеров с копией на сервере: клуб пока один. Пишет их только администратор, от остальных — `club_only` (без ошибки, чтобы очередь телефона не застревала). Своя запись тренера с тем же `id`, что у другого тренера, — отдельная: чужое не читается и не перезаписывается.
- **Версия схемы** — номер версии базы телефона, а не версия приложения: сервер выкладывается с каждой сборкой `main`, поэтому «новее сервера» бывает только несколько минут выкладки.
- **Плохая пачка отклоняется целиком** (400): телефон отправляет только то, что записал сам, — ошибка там значит ошибку в коде, и частичная запись её спрятала бы.
- **Полная синхронизация:** при чистке старых удалений сервер запоминает старший стёртый номер (`server_info.sync_purged_seq`); выдача с `since` меньше него — 410. Номер общий на сервер — проще и надёжнее, чем по тренеру.
- **«Отключиться от сервера»** работает всегда — и без открытой копии, и у приостановленного (право на удаление). Аккаунт остаётся, данные клуба — тоже.

**Тесты:** сервер — 54 (было 41): `SyncTest` (13) — приём и выдача по порядку, повтор отправки без дубля, позднее изменение побеждает в любом порядке прихода, равный момент — по устройству, момент из будущего, удаления 90 дней и 410 после чистки, тренеры не видят записей друг друга, данные клуба только от администратора и видны всем, страницы по `limit`, 426 и 503 по версии схемы, доступ (401, `feature_closed`, срок до вчера и до сегодня), плохая пачка отклоняется целиком (501 изменение, неизвестная таблица, нет устройства, нет момента), «Отключиться» стирает записи и сессии; схема сервера — версия 3. `shared/domain` — `SyncRulesTest` (5). `shared/data` — `SyncTablesTest` (1). Тесты сервера и `shared/domain` прогнаны здесь на PostgreSQL 16; в сборке 154: сервер 54, `shared/data` 159, `shared/domain` 358, `shared/ui` 160.

**ТЗ изменено:** 7.2 (уточнения сервера: форматы, ответы, область, версия схемы, хранение), 7.1 (адреса синхронизации работают, «Отключиться»), 3.8 (ChangeLog — `sync_row`).

## Шаг 2.8а подробно

**Что на экране** (описание — ТЗ 5.16, «Шаг 2.8а»): «Настройки → Данные» → строка «Аккаунт» («Не выполнен вход» / «Имя · почта») → экран «Аккаунт». Без входа — «Вход» / «Регистрация», код из письма, «Отправить код ещё раз», «Забыли пароль?»; ошибки сервера — его текстом. После входа — имя, почта, «Открыто: …» (только открытое), «Устройства», нажатие на чужое — «Выйти на этом устройстве», внизу «Выйти». Профиль обновляется при каждом открытии экрана; без связи виден сохранённый.

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/data/.../account/AccountApi.kt` | Клиент Ktor: адреса `/api/v1/auth/*`, `/me`, `/me/sessions/{id}`; JSON деревом; ошибка — `AccountException(code, message)`, без связи — `offline`, чужой ответ (страница Caddy) — `server_error` |
| `shared/data/.../account/AccountRepository.kt` | `account: StateFlow<Account?>`, `register / confirm / login / requestReset / reset / refresh / closeSession / logout` → `AccountResult` (`Done`, `CodeSent`, `Failed`); форма проверяется `AccountRules` до запроса; профиль (без секретов) — в `DevicePrefs` `account.profile`; `TokenStore` — где токен |
| `shared/data/src/androidMain/.../AccountAndroid.kt` | `KeystoreTokens` (AES-256-GCM, ключ `personalka-session` в Android Keystore, шифр — в `personalka-account`), `deviceName()`, `androidAccount(...)` — движок `ktor-client-android` (HttpURLConnection) с таймаутами 15/30 с |
| `shared/domain/.../format/AccountFormat.kt` | Все строки экрана: строка в «Данных», «Код ушёл на …», устройства «был чт 22.10», «Открыто: …» |
| `shared/ui/.../settings/AccountScreen.kt` | Экран (`SettingsRoute.ACCOUNT`), шаги формы `AccountStep`; строка — в `DataSettingsScreen` |
| `shared/data/src/fakeServer` | Сервер входа в памяти на `MockEngine` (те же ответы, что `AuthRoutes.kt`) — для тестов `shared/data` и `shared/ui` |
| `androidApp` | `PersonalkaApplication.account` (id тренера и `coach.serverUrl` из базы), разрешение `INTERNET` |

**Решения:**

- **Адрес сервера** — `coach.server_url`, пусто — `https://trener.planovo-app.ru` (`AccountApi.DEFAULT_URL`); поля на экране нет (10.7) — появится с «Подключить сервер» в 2.10, если понадобится.
- **Повтор кода:** после регистрации — повтор регистрации с теми же данными (сервер это разрешает до подтверждения), после входа с неподтверждённой почтой — повтор входа. Чаще раза в минуту сервер не шлёт — текст «Слишком часто…» показывается как есть.
- **«Выйти»** стирает токен сразу, даже без связи; сессию на сервере закрывает, если он ответит. «Выйти на этом устройстве» у своей строки — тот же выход (строка своего устройства не нажимается). 401 на любом запросе — телефон выходит сам.
- **Пароль и код** держатся только в памяти экрана, не в сохраняемом состоянии; шаг формы и почта — в `rememberSaveable`.
- **Имя** при регистрации подставлено из «Профиля» (имя тренера), его можно поправить.
- Возможности — только строкой «Открыто: …»; сами возможности появятся с 2.10 (копия), 2.13 (кабинеты), 3.x («Половина официально»).

**Тесты:** `shared/domain` — 353 (+`AccountFormatTest` 4), `shared/data` — 158 (+`AccountRepositoryTest` 13: регистрация и код, проверка формы до сервера, чужой пароль и чужая почта, вход до подтверждения, устройства и возможности администратора, профиль после перезапуска, выход второго устройства и уже вышедшее, выход без связи, сброс пароля, устаревший вход, без связи профиль остаётся, чужой ответ, адрес из настроек), `shared/ui` — 156 (+`AccountUiTest` 3: регистрация с неверным и верным кодом и выход; неверный пароль, вход администратора и «Выйти на этом устройстве»; сброс пароля). `./gradlew check :androidApp:assembleDebug` здесь — зелёная (сервер не менялся, его тесты не запускались). Проверено и с настоящим сервером: `GET /api/v1/me` без токена отвечает `401 {"code":"unauthorized",…}` — как ждёт клиент (POST из облачной сессии не проходит).

**Проверка на телефоне (Дмитрий):**

1. «Ещё → Настройки → Данные» — сверху «Аккаунт · Не выполнен вход». Открыть, «Регистрация»: имя подставлено, почта — та, что в `ALERT_EMAIL` Planovo (тогда аккаунт сразу администратор), пароль от 8 знаков → «Зарегистрироваться».
2. Письмо от «Персоналка <ящик Planovo>» (проверить «Спам»), ввести код → экран с именем, почтой, «Открыто: Половина официально, Кабинеты родителей, Копия на сервере», в «Устройствах» — этот телефон «· это устройство».
3. «Выйти» → снова «Вход». Войти с неверным паролем — «Неверная почта или пароль». Войти с верным — снова экран аккаунта.
4. «Забыли пароль?» → почта → код из письма и новый пароль → «Пароль сменён, другие устройства вышли».
5. Если есть второй телефон: войти на нём, на первом он появится в «Устройствах»; нажать на него → «Выйти на этом устройстве» — на втором при следующем открытии экрана «Вход устарел — войдите заново».
6. Сложить и разложить Fold на шаге кода — шаг и почта остаются.

## Шаг 2.8 подробно

**Шаг разделён:** сервер и экраны входа вместе — больше одной сессии (около 20 файлов). Сделан сервер со всеми правилами, экраны и хранение токена — **2.8а**. Разделение не по предложению «2.8а — письма» из подготовки: письма нужны самой регистрации (подтверждение почты), без них сервер не проверить; зато экраны требуют проверки на телефоне, которой ночью нет.

**API** (`/api/v1`, полностью — [ТЗ 7.1](docs/tz/7.1.md)): `POST /auth/register` → письмо с кодом; `POST /auth/confirm` (почта, пароль, код, устройство) → токен; `POST /auth/login` → токен, почта не подтверждена — новый код и 403 `email_not_confirmed`; `POST /auth/reset/request` → письмо с кодом (ответ одинаковый, есть аккаунт или нет); `POST /auth/reset` → новый пароль, остальные устройства выходят, токен; `POST /auth/logout`; `GET /me` — профиль, роль, статус, `features` (`code`, `until`), сессии с `current`; `DELETE /me/sessions/{id}`. Ошибки — `{"code", "message"}` по-русски, у 429 — `Retry-After`.

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../account/AccountRules.kt` | `Feature` (`half_official`, `cabinets`, `server_copy`; «Кабинеты» открывают «Копию»), `FeatureGrant`, `AccountRules`: почта, пароль (10–200), имя, `effective` / `open` / `endingSoon` (7 дней), `admin()` |
| `server/.../AuthRoutes.kt` | Маршруты входа, `Auth` (почта + аккаунты + коды), `bearer()` |
| `server/.../Accounts.kt` | Аккаунты, пароль, предел входа 5 в минуту на почту и на IP (`login_attempt`), сессии (токен 32 байта, в базе SHA-256, 180 дней с продлением), возможности |
| `server/.../MailCodes.kt` | Коды подтверждения и сброса — как `Logins.kt` Planovo: 6 цифр, 15 минут, 5 попыток, пределы писем (минута / 5 в час на адрес, 20 в час на IP, 200 в сутки) |
| `server/.../Passwords.kt` | Argon2id из Bouncy Castle (`bcprov-jdk18on` 1.85): m=19456, t=2, p=1, строка `$argon2id$v=19$…` |
| `server/.../Smtp.kt`, `Mail.kt` | Клиент SMTP — из Planovo; `SmtpMailer`, `NoMailer`, тексты писем `Letters` |
| `server/.../Api.kt`, `Sql.kt` | Ошибки (`Errors`, `StatusPages`), JSON деревом (без плагина сериализации), IP из `X-Forwarded-For` (последний — его дописывает Caddy); транзакции и запросы JDBC |
| `server/.../ServerConfig.kt` | `TRENER_SMTP_HOST/PORT/TLS/USER/PASSWORD`, `TRENER_MAIL_FROM`, `TRENER_ADMIN_EMAIL` (необязательные) |
| `V2__accounts.sql` | `coach` (id — строка UUID, как у тренера в телефоне), `coach_session`, `coach_feature` (тренер — возможность — до), `mail_code`, `mail_send`, `login_attempt` |
| `deploy/setup.sh`, `deploy.yml` | Ящик и SMTP — из `/etc/planovo/ops.env`; секреты `MAIL_PASSWORD` (есть), `MAIL_USER`, `PERSONALKA_ADMIN_EMAIL` (нет — не нужны) главнее; передаются файлом, который удаляется после установки; в итогах — ящик и администратор со звёздочками. «Проверка установки» проверяет, что пароль «Персоналки» главнее пароля Planovo |

**Решения:**

- **Администратор — по почте из настройки,** а не отдельной командой: `TRENER_ADMIN_EMAIL`, по умолчанию — `ALERT_EMAIL` Planovo (почта, куда приходят письма о сбоях, — Дмитрия). Роль считается при каждом запросе, в базе не хранится; у администратора все возможности открыты без срока.
- **Подтверждение кода требует и пароль:** пока почта не подтверждена, регистрацию на тот же адрес можно повторить (новое имя и пароль) — иначе опечатка в пароле заперла бы адрес. Чтобы чужой не подменил пароль до подтверждения, код принимается только вместе с паролем последней регистрации.
- **Вход неподтверждённого** — новый код и 403; если письмо уходило меньше минуты назад, нового нет, годится прежний.
- **Предел писем общий для подтверждения и сброса:** на один адрес — одно письмо в минуту, какое бы ни было.
- **Сброс пароля подтверждает почту** — код пришёл на неё. Приостановленный тренер (этап 5) пароль сменить может, войти — нет.
- **`coach_id` из телефона** сохраняется, если свободен (иначе сервер даёт свой): синхронизация пойдёт по тому же id.
- **Выдача возможностей другим тренерам** — пока только записью в `coach_feature` на сервере; кнопки — экран «Тренеры» (этап 5). Напоминание за 7 дней — `AccountRules.endingSoon`, показывает приложение (2.8а и дальше).

**Тесты:** сервер — 41 (было 11): `AuthTest` (22) — регистрация и письмо, подтверждение и токен, вход до подтверждения, неверный пароль и чужая почта отвечают одинаково, 5 попыток в минуту на почту и на IP, слабый пароль / неверная почта / нет имени / не JSON, занятая почта, счёт попыток кода и сгорание, код без пароля регистрации, просроченный код, повтор письма не чаще минуты, не ушедшее письмо не мешает повтору, сброс пароля и выход остальных устройств, сброс на чужую почту без письма, сброс подтверждает почту, выход и «Выйти на этом устройстве», чужую сессию не закрыть, продление и конец сессии, в базе только хэши, администратор, возможности из таблицы, `coach_id` из телефона, без почты — `mail_disabled`; `PasswordsTest` (3, в том числе эталонный хэш argon2-cffi), `SmtpTest` (3), `ServerConfigTest` (+2), схема — версия 2. `shared/domain` — `AccountRulesTest` (11). Проверен и сам `personalka-server.jar`: Argon2 в нём работает, недоступный ящик — `mail_failed` и строка в журнале без адреса тренера.

**ТЗ изменено:** 7.3 (переписан: открытая регистрация, сброс кодом, коды и письма), 7.1 (адреса входа), 1.5 (аккаунт, закрытые возможности, оплата вручную, порядок появления), 4.11 («Половина официально» — закрытая возможность), 5.18 (без «кода приглашения»), 11.2. План: 2.8 разделён, добавлен 2.8а.

## Шаг 2.7б подробно

Решение Дмитрия 24.10.2026 — сделать до 2.8: переходы на версии 2 (1.13в) и 3 (2.5а) прошли без копии, следующий будет в 2.10 или 3.1.

**Как устроено:**

- **Крючок в переходах:** `buildPersonalka(queryContext, beforeMigration)` оборачивает переходы (`migrationsWithCopy` в `Migrations.kt`): первый переход пути сначала зовёт `BeforeMigration.copy(connection, from)`. Room проходит путь от версии файла до нынешней одним открытием в одной транзакции, поэтому копия одна — версии, что была в телефоне. Исключение внутри — Room откатывает открытие, `user_version` и данные прежние (проверено тестом).
- **Копия:** `BackupRepository.beforeMigration` берёт все таблицы прямо с соединения перехода (`SQLiteConnection.dumpTables()` в `BackupTables.kt` — тот же снимок, что в 1.15, только без Room), упаковывает `BackupFile.pack` с версией схемы `from` и ключом телефона, если шифрование включено. Пишет в `UpdateCopies` — личную папку приложения `filesDir/update-backups` (`fileBackupFolder()` в `javaShared`, запись через `.part` и переименование), там 3 последних (`BackupRules.KEEP_UPDATES`); имя и время — в настройках телефона (`backup.updateName`, `backup.updateAt`). Если папка для копий выбрана и копия готова без вопроса (`ready`) — туда тоже, с чисткой до 10 и отметкой «Последняя копия». Ни туда, ни туда — `check` падает: переход не начат.
- **Без `busy`:** автокопия держит `Mutex` и может сама ждать открытия базы, которое зовёт переход, — копия перед переходом его не берёт, иначе взаимная блокировка.
- **Порядок в `PersonalkaApplication`:** `database` собирается с лямбдой, которая зовёт `backup.beforeMigration`; `backup` берёт `database`. Room открывает файл только при первом запросе, когда оба уже собраны, — круга нет.
- **Восстановление старой копии** (`BackupData.upgraded()`): таблицы копии создаются в SQLite в памяти без типов столбцов, строки вставляются как есть, затем идут переходы `PersonalkaMigrations` от версии копии; результат — обычная копия нынешней версии, дальше `replaceAll` как в 1.15. Так копия версии 1 получает цвета мест «ДБ — розовый, ББ — синий» и оттенки типов, а не цвет по умолчанию. **Правило на будущее:** переход должен работать и на таблицах без типов — пишем его обычным SQL (`ALTER`, `UPDATE`, `CREATE … AS`/`INSERT … SELECT`), а тест `UpdateBackupTest` проверяет копию прежней версии.
- **Экран:** в «Данных» под «Восстановить из копии» — «Вернуть данные до обновления» и подпись «Копию приложение сделало само сб 24.10 18:30, перед обновлением. Нужна, только если после обновления данные стали неверными.» — первые 30 дней (`BackupRules.showUpdateCopy`), потом не видна (ТЗ 10.7). Дальше — тот же предпросмотр и «Заменить данные»; если ключ телефона сменился — спросит пароль.

**Решения:**

- **Своя папка приложения — обязательно,** папка тренера — дополнительно: своя есть всегда и доступ к ней не отзовёшь, а папка тренера может быть не выбрана, облачной или пропасть. Без пароля копия в своей папке — открытой: она лежит там же, где сама база, и защищена так же. В папку тренера открытая копия не кладётся, если тренер включил шифрование, а пароля нет.
- **Не легла копия — приложение не откроет базу** (упадёт при первом запросе) и попробует снова при следующем запуске. Так бывает только без места в памяти телефона — тогда и сам переход не прошёл бы. Отдельного экрана для этого нет.
- **Копия при восстановлении проходит переходы** — для любой копии прежней версии, а не только копии перед обновлением.

**Где что:** `shared/data/.../db/Migrations.kt` (`BeforeMigration`, `migrationsWithCopy`), `PersonalkaDatabase.kt` (`buildPersonalka`), `DatabaseJvm.kt`/`DatabaseAndroid.kt` (параметр `beforeMigration`); `.../backup/BackupTables.kt` (снимок таблиц, `upgraded`, значения JSON — перенесены из `BackupRepository`), `BackupRepository.kt` (`UpdateCopies`, `beforeMigration`, `updateCopyBytes`, `showUpdateCopy`, `BackupFolder.read`, `BackupState.updateCopy`), `javaShared/.../FileBackupFolder.kt`; `shared/domain/.../BackupRules.kt` (`KEEP_UPDATES`, `showUpdateCopy`, `toDelete(keep)`), `BackupFormat.kt` (`UPDATE_COPY`, `updateCopyNote`); `shared/ui/.../DataSettings.kt` (кнопка, `UPDATE_COPY_TAG`); `androidApp/.../PersonalkaApplication.kt`.

**Тесты:** `UpdateBackupTest` (data, 5): база версии 2 открывается новой версией, копия в папке приложения и в папке для копий, порча данных и восстановление — все таблицы как сразу после перехода; копия шифруется ключом телефона и открывается без пароля; копия не записалась — база осталась версии 2 со всеми данными, потом переход проходит; новая база — без копии; копия версии 1 получает пересчитанные цвета мест и оттенки. `BackupRulesTest.updateCopiesKeepThreeAndShowThirtyDays`, `DataSettingsUiTest.copyBeforeUpdateIsRestoredFromAppFolder`. Помощники старых баз (`createVersion`, `place`, `type`) вынесены из `MigrationTest` в `OldVersions.kt`. Всего: `shared/domain` — 338, `shared/data` — 145, `shared/ui` — 153 (`./gradlew check :androidApp:assembleDebug` здесь зелёный, без тестов сервера — для них нужен PostgreSQL, сервер не менялся). Схема базы не менялась (версия 3).

**Сборка 146 в Actions** упала на `CalendarUiTest.tapOnBlockOpensCard` — не из-за шага: тест ждал только рамку карточки, а тренировка в ней читается из базы чуть позже, и на медленной машине Actions проверка строки успевала раньше. Теперь тест ждёт саму строку (`awaitNode(hasText(…))`).

**ТЗ изменено:** 10.2 (как сделана копия перед миграцией), 7.6 (восстановление старой копии через переходы).

## Шаг 2.7а подробно

**Где что:**

| Файл | Что |
| --- | --- |
| `deploy/setup.sh` | Установка и обновление от root, повторный запуск безопасен: пакеты — только если их нет (ждёт блокировку apt до 10 мин — выкладка Planovo и автообновления); пользователь `trener`, `/opt/trener`, ссылка `/opt/trener/java` на Java 21; роль и база `trener` (`REVOKE ALL … FROM PUBLIC`), пароль — `/etc/trener/db-password` (создаётся на сервере); `/etc/trener/trener.env`; `server.sh`, службы; блок `/etc/caddy/sites/trener.caddy` и строка `import` в Caddyfile; строка «ИТОГ» — система, Java, PostgreSQL, память, диск. `TRENER_TEST=1` — свой сертификат Caddy (CI) |
| `deploy/server.sh` | Как в 2.7, но от root (без `sudo`) и со сбросом `reset-failed` перед перезапуском — иначе после упавшей версии systemd не запустил бы и прежнюю (так у Planovo) |
| `deploy/trener.service` | Java — `/opt/trener/java` вместо `/usr/bin/java` |
| `deploy/trener-alert.service` | Письмо через `planovo-alert` (ящик Planovo, его `ALERT_EMAIL`); нет его — запись в журнал |
| `.github/workflows/deploy.yml` | «Проверка установки» (чистая Ubuntu 24.04, поддельный сайт Planovo в Caddy; и в ветках при правках `deploy/`) → «Выкладка» (только `main`, по секретам; без них — пропуск) → проверка `https://trener.planovo-app.ru/health` и `https://planovo-app.ru/health` снаружи |
| `.github/workflows/rollback.yml` | «Откат сервера» по тем же секретам |
| Удалены | `deploy/setup.sql`, `deploy/Caddyfile`, `deploy/trener.env.example` — всё внутри `setup.sh`; пользователь `trener-deploy`, переменные `TRENER_SSH_*` больше не нужны |

**Решения:**

- **По образцу Planovo, а не по инструкции 2.7:** вход `root` по ключу `personalka_deploy`, ключ сервера запоминается при первом входе (`accept-new`), установка — частью каждой выкладки. Отдельный пользователь выкладки с урезанным `sudo` не делается: ключ Planovo уже даёт root на том же сервере, выигрыша нет.
- **Caddy общий:** блок «Персоналки» — своим файлом, в Caddyfile одна строка `import /etc/caddy/sites/*.caddy`. Выкладка Planovo пишет Caddyfile целиком — нужна та же строка в его `setup.sh` (ждёт Дмитрия).
- **Planovo не трогается:** брандмауэр, подкачку, автообновления и SSH настраивает Planovo; пакеты ставятся, только если их нет; чужие базы и службы не меняются.
- **Письма о падениях — через ящик Planovo** (`planovo-alert`): своего ящика у «Персоналки» нет, а Дмитрию всё равно, из какого ящика письмо о сбое.
- **Порт 8090** закреплён в `setup.sh` (Planovo — 8080); переменная `TRENER_PORT` на GitHub больше не нужна.

**Проверено:** на VPS — выкладка 0.1.142 кнопкой и 0.1.145 сама после сборки `main`: «Сервер настроен» (Ubuntu 24.04.3, Java 21.0.12, PostgreSQL 16.15, письма — через ящик Planovo, свободно памяти 1229 МБ после запуска, диска 16 ГБ), `https://trener.planovo-app.ru/health` снаружи — ok, `https://planovo-app.ru/health` — отвечает. «Проверка установки» (Actions) — установка рядом с поддельным сайтом Planovo, включение 0.1.142 и ответ через Caddy по поддомену, повторная установка (тот же пароль, одна строка `import`), Caddyfile, переписанный «выкладкой Planovo», — поддомен остался; версия, ответившая не своим номером, — автоматический откат и отметка «упала»; откат без версии старше — ошибка; права `trener.env` 640 root:trener, `db-password` 600 root; чужая роль не подключается к базе `trener`; `trener-alert` без `planovo-alert` не падает; службы включены. Нарочные ошибки этой проверки (сломанная версия, откат без версии старше) не выносятся в итоги (`::stop-commands::`) — после первой выкладки Дмитрий увидел их красными и принял за сбой; теперь в итогах одна строка «всё как надо».

**Изменено в ТЗ:** ничего — 7.4 и 2.4 выполняются как есть (отдельные служба, пользователь, база и поддомен).

## Шаг 2.7 подробно

**Где что:**

| Файл | Что |
| --- | --- |
| `server/.../ServerConfig.kt` | Настройки из окружения (ТЗ 2.4): `TRENER_DB_URL`, `TRENER_DB_USER`, `TRENER_DB_PASSWORD`, `TRENER_DOMAIN` — обязательные; `TRENER_HOST` (127.0.0.1), `TRENER_PORT` (8090), `TRENER_BACKUP_PUBLIC_KEY` — нет. Все ошибки одним сообщением; пароль в журнал не пишется |
| `server/.../Database.kt` | Пул HikariCP на 5 соединений, Flyway при запуске (`db/migration`), `ping()` для `/health`, версия схемы |
| `server/.../Health.kt` | `/health`: 200 «ok / версия 0.1.N / схема M» или 503 «база не отвечает» |
| `server/.../Main.kt` | `Application.trener(database)` — всё приложение сервера (его же берут тесты); `main` — настройки → база → Netty; ошибка — выход с кодом 1 |
| `server/src/main/resources/db/migration/V1__start.sql` | Первая миграция: только `server_info` с датой создания базы. Выложенную миграцию не правят — новая следующим номером |
| `server/build.gradle.kts` | Версия 0.1.N — номер сборки Actions, в манифесте jar; `serverJar` → `personalka-server.jar` со сложенными списками служб (`mergedServices`) — без этого Flyway в jar не видит PostgreSQL |
| `deploy/` | `trener.service`, `trener-alert.service`, `trener.env.example`, `setup.sql`, `Caddyfile`, `server.sh`; [`README.md`](deploy/README.md) — как идёт выкладка и установка по шагам |
| `.github/workflows/build.yml` | Служба `postgres:16` для тестов сервера; `personalka-server.jar` — в релиз «Последняя сборка» |
| `.github/workflows/deploy.yml`, `rollback.yml` | «Выкладка сервера» (после зелёной «Сборки» в `main` и вручную) и «Откат сервера» (вручную); без переменной `TRENER_SSH_HOST` — пропускаются |
| Тесты | `ServerConfigTest` (5), `DatabaseTest` (2) — миграции при первом запуске и ничего при втором, `HealthTest` (3) — 200, 503 без базы, 404; `SharedDomainTest` (1) |

**Решения:**

- **Тесты сервера — на настоящем PostgreSQL 16**, а не на заменителе: в Actions — служба `postgres:16`, у себя — адрес в `TRENER_TEST_DB_URL` (и `_USER`, `_PASSWORD`). Без адреса тесты сервера падают с подсказкой — `./gradlew check` без PostgreSQL не проходит.
- **Выкладка берёт jar из релиза «Последняя сборка»**, а не собирает заново: тесты и сборка уже прошли в «Сборке», артефакты Actions не используются (квота). Выкладывается только jar той же сборки, что запустила выкладку; номер версии — из манифеста jar.
- **Переключение и откат — на самом VPS** (`server.sh`): версии в `/opt/trener/releases/<N>`, включённая — ссылка `current`; ждёт `/health` с нужным номером версии до 60 с, иначе включает прежнюю и помечает новую упавшей; «Откат сервера» на упавшую не возвращает. Хранятся 5 версий. Проверено на имитации службы: удачная версия, упавшая с автоматическим откатом, откат вручную в обход упавшей, нет версии старше.
- **Выкладка — отдельным пользователем `trener-deploy`** со своим ключом SSH и правом только на `systemctl restart trener` и журнал службы; ключ Planovo не используется.
- **Письмо о падениях** — `OnFailure` после 5 падений за 10 минут, через команду `mail`. Как Planovo отправляет почту, не известно — сверить на 2.7а.
- **Порт 8090** только на `127.0.0.1`; снаружи — Caddy по поддомену. Если порт занят Planovo — другой в `TRENER_PORT`, Caddyfile и переменной GitHub `TRENER_PORT`.
- **Шаг 2.7 разделён:** установка на VPS — 2.7а, ей нужны поддомен и доступ к серверу. Шаги 2.8–2.9 идут без неё — код сервера проверяется тестами на PostgreSQL.

**Проверено:** локально (облачная сессия) — 11 тестов сервера на PostgreSQL 16.15; `personalka-server.jar` запускается с настройками, проводит миграцию, `/health` — 200, повторный запуск миграций не повторяет; без настроек — сообщение со списком переменных. Полная сборка `./gradlew check :androidApp:assembleDebug :tools:import:importJar :server:serverJar` здесь — зелёная: 336 + 138 + 155 тестов, сервер 11, импорт 7; схема базы не менялась. Сборки 135 и 136 в Actions не запускались — кончились минуты Actions (см. шаг 2.5а); после того как репозиторий стал публичным, ветка слита с `main` (2.5а) и с веткой 2.6 (`ccr-c750079f-7at3a9`): сборки 140 и 141 в ветке зелёные (сервер — 11 тестов на `postgres:16`), 142 в `main` — зелёная, APK 0.1.142 и `personalka-server.jar` — в релизе; «Выкладка сервера» пропущена — нет `TRENER_SSH_HOST` (см. 2.7а). Maven Central отвечал здесь 429 — собиралось через его зеркало Google (`-I` с init-скриптом в папке сессии, в репозиторий не входит).

**Изменено в ТЗ:** ничего — каркас по 7.4 и 2.4.

## Шаг 2.5 подробно

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../reminder/ReminderRules.kt` | `ReminderSettings`, `Reminder` (сводка, план на день, «Дневник сразу», «Группа сразу»); `due(from, to, …)` — что наступило с прошлой проверки (не дальше 12 ч назад), `next(after, …)` — следующий будильник; `FOLLOWUP_DAYS` — чипы 7/14/21/30 |
| `.../format/ReminderFormat.kt` | Тексты уведомлений и раздела настроек: «Нужно сделать: 3», пункты сводки по `TodoKind`, «Сегодня 9 тренировок, первая в 08:00», «16:00–16:50 · заполните дневник», строка раздела «Дневник · сводка в 21:00» |
| `shared/data/.../reminders/ReminderSettingsRepository.kt` | `calendar.reminders`: `DiaryPrefs` из `coach_settings` и запись каждого поля сразу; `ready()` — первый запуск пройден. Таблицы не менялись — все поля были с шага 1.1 |
| `shared/ui/.../reminders/Reminders.kt` | Проверка по будильнику: закрывает прошедшие, продлевает серии, считает `homeTodos` (с листом ожидания) и решает, что показать (`Notice`); время прошлой проверки и «План на день» — в `DevicePrefs`; `nextCheck()` — следующий будильник при изменении настроек и тренировок |
| `.../reminders/AppLink.kt` | Куда ведёт уведомление: «Главная», первая без дневника, дневник, карточка; `NotificationAccess` — разрешение и «Включить» от платформы |
| `.../settings/ReminderSettings.kt` | Раздел «Дневник и напоминания» (строка в «Настройках» после «Календаря») |
| `.../App.kt` | `link` / `onLink` — открыть экран по нажатому уведомлению |
| `androidApp/.../AndroidReminders.kt`, `ReminderReceiver.kt` | Каналы «Вечерняя сводка» и «Напоминания», будильник `setAndAllowWhileIdle`, показ с кнопкой «Дневник»; приёмник будильника, перезагрузки, обновления, смены времени; `AndroidNotifications` — разрешение Android 13+ один раз, «Включить» — настройки уведомлений приложения |
| `androidApp/.../PersonalkaApplication.kt`, `MainActivity.kt`, манифест | Будильник следует за `nextCheck()`, пока процесс жив; ссылка из уведомления — в `onCreate` и `onNewIntent`; `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`; значок `ic_notification` |
| Тесты | `ReminderRulesTest` (domain, 10); `ReminderSettingsTest` (data, 3); `RemindersTest` (ui, 5) — до первого запуска ничего, **без дел сводки нет**, сводка с «Дневником» один раз за вечер, мгновенные, план на день; `ReminderSettingsUiTest` (4), `AppLinkUiTest` (3) |

**Решения** (внесены в ТЗ 5.19 и 5.16):

- **Сводка = «Нужно сделать» целиком**, с тем же числом, что на значке «Главной»; пункт про копию тоже входит.
- **Неточный будильник:** уведомление может прийти на несколько минут позже 21:00 — точный будильник требует отдельного разрешения в настройках телефона. Пропущенное за 12 часов (телефон был выключен) приходит при следующей проверке, сводка — один раз.
- **«План на день» — настройка телефона**, а не тренера: поля в базе нет, новая версия базы ради одного выключателя не делалась. «Аванс» — с зарплатой (этап 3).
- **«Дневник сразу» и о группе**, если детей уже отметили, а дневника нет.

**Что проверить на телефоне:**

1. Поставить APK из релиза «Последняя сборка» поверх прежнего и открыть: Android спросит разрешение на уведомления — «Разрешить».
2. «Ещё → Настройки → Дневник и напоминания»: всё включено, кроме «Дополнительно». Поставить время сводки на ближайшие 5–10 минут.
3. Если на «Главной» есть «Нужно сделать» — в это время (плюс несколько минут) придёт одно уведомление «Нужно сделать: N» с пунктами; если есть тренировки без дневника — кнопка «Дневник» открывает первую из них. Нажатие на уведомление — «Главная».
4. **Проверка шага:** когда «Нужно сделать» пусто, сводка не приходит.
5. «Дополнительно» → «Дневник сразу»: через 15 минут после конца тренировки без дневника — уведомление, нажатие открывает её дневник. Перезагрузить телефон — напоминания продолжают приходить.
6. Если запретить уведомления в настройках телефона — в разделе сверху «Уведомления «Персоналки» выключены…» и «Включить».
7. Вернуть время сводки на 21:00.

**Проверено:** GitHub Actions — сборка 130 зелёная до слияния с `main`, 132 — после (тесты, lint, APK); 125–129 падали на моих ошибках (`Hint` с тем же именем в «Данных», `waitUntil` без `timeoutMillis`, выбор чипа). Сеть сессии не пускала к Google Maven — локально не собиралось.

## Шаги 2.4а и 2.4б подробно

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../client/WaitList.kt` | `WaitWant` (что ждёт), `WaitDraft`, `WaitProblem`; `WaitRules`: чипы «Утро 07–12», «День 12–17», «Вечер 17–23», `problems`, `clean`, `daysWaiting`, `expired` (разовая — на следующий день после срока), `purge` (90 дней), `bookingStart` (без совпадения — ближайший подходящий день в начале промежутка) |
| `.../client/WaitMatch.kt` | `FreedSlot` (разовое или постоянное), `Busy`; `WaitMatch.matches` (вид, день, промежуток, место, срок, больше часа до начала, окно 4.13 вмещает длительность типа), `fits`, `nearest`, `current` (постоянное — на следующий такой день), `order` (с совпадением — выше, ближайшее первым, дальше — кто ждёт дольше) |
| `.../format/WaitFormat.kt` | «постоянно · пн, ср · 07–12 · ПТ · ББ», «ждёт 37 дней», заметка в кавычках, подписи формы и ошибки, «Это время ждут: …», «Освободилось пн 08:00», пункт «Главной» |
| `shared/data/.../clients/ClientWaitList.kt` | `clients.waitlist`: `observe(now)` → `WaitRow` с `match`, `choices`, `save` (одна запись на клиента), `close`, `bookedOnce`, `contacted`, `notSuitable`, `restore`, `hasTrainings`, `tidy`, `waitingForSeriesEnd`; `closeWaitForSeries` — из `TrainingRepository.create` |
| `.../clients/WaitFreed.kt` | `freedBy(undo)` — что освободило действие (по состоянию «до» из «Отменить»), `waitingFor`, `recordFreed`, `waitingLine`; вызывается из `TrainingCards` (`change` — отмена, `delete`, `skipDate`), `TrainingRepository` (`update`, `changeFrom`, `endSeries`) и `ClientRepository.archive` |
| `TrainingCards.waitingLine(id)` | Строка для панели отмены и подтверждения удаления |
| `shared/ui/.../clients/WaitEditor.kt` | «+ В ожидание» и «Изменить» (макет ClWaitAdd), маршруты `ClientRoute.waitNew` / `waitEdit` |
| `FollowupList.kt` | Раздел «Ждут время» сверху, `WaitItem`, общий `CallButton` |
| `ClientCard.kt`, `TrainingCard.kt`, `TrainingForm.kt` | Метка «Ждёт», пункт меню; `WAIT_LINE_TAG` — «Это время ждут» в «Завершить», отмене и удалении; `TrainingFormKey.new(…, waitId)`, подпись «Из листа ожидания», «Убран из листа ожидания» с «Вернуть» |
| `App.kt`, `HomeScreen.kt` | `waiting` считает `App`; пункт `TodoKind.FREED_TIME`; уборка листа раз в день |
| Тесты | `WaitRulesTest` (4), `WaitMatchTest` (6) — **отмена ПТ Орлова вт 17:00: ждёт Смирнова (разово), не Петров**, **конец серии вт 08:00: ждёт Морозов (постоянно)**, место, срок, час до начала, окно; `ClientWaitListTest` (data, 6) — одна запись на клиента, закрытие и возврат, серия закрывает «постоянно», уборка, **строка «Это время ждут» до отмены и совпадение после**, **конец серии с «Не подходит»**; `WaitUiTest` (ui, 3) — «+ В ожидание» → «Записать» с «Каждую неделю» → ушёл из листа, метка и «Удалить и карточку?», пункт «Освободилось» → «Записать» разово → «Убран из листа ожидания» |

**Решения** (внесены в ТЗ 4.16, 5.8, 5.9): освободившееся время — по состоянию «до» из «Отменить», без новых таблиц; место совпадения не хранится — «Записать» берёт место записи; одна ближайшая запись совпадения; разовая тренировка у записи «постоянно» только снимает совпадение; «Отменить» серии не возвращает закрытую запись; «Найти время» — с шагом 4.3; метка — короткая «Ждёт»; промежутки — часами. Шаг 2.4а и 2.4б шли в ветке `step-2.4`; по ошибке один раз была отправлена ветка `step-2.4a` — в ней то же, что в `step-2.4`, удалить её из облачной сессии нельзя.

**Проверить на телефоне (Дмитрий):**

1. «Клиенты» → «Без записи» → «+ В ожидание»: клиент, «Постоянное время», вт и чт, «Утро», «Сохранить» → строка «постоянно · вт, чт · 07–12 · ПТ», «ждёт с сегодня».
2. У клиента с серией на вт 08:00 — «Расписание» → «Завершить» → в окне **«Это время ждут: … (постоянно)»** (проверка шага). После «Завершить» в строке ждущего — «Освободилось вт 08:00», на «Главной» — пункт «Освободилось вт 08:00 · ждут 1».
3. Разовую запись («Разово», «Вечер») и отмену чьей-то вечерней тренировки: в панели отмены — **«Это время ждут: … (разово)»** (вторая проверка шага).
4. «Записать» у строки с «Освободилось» → форма на это время → «Сохранить»: разовая — «Убран из листа ожидания» с «Вернуть»; постоянная — серия закрывает запись сама.
5. «⋮» → «Не подходит», «Написал», «Изменить», «Больше не ждёт». Карточка клиента — метка «Ждёт» и пункт «Что ждёт».

## Шаг 2.4 подробно

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../client/Followup.kt` | `Visit`, `FollowupInput`, `NotBooked`; `FollowupRules`: `INDIVIDUAL` (ПТ, сплит, СПТ), `lastVisit`, `notBooked` (правило без скрытий — метка), `list` (скрытия «Написал» на 3 дня и «Пауза», порядок), `firstDay` (N дней с сегодняшним), `bookingStart` (ближайший такой же день недели и время) |
| `.../format/FollowupFormat.kt` | Чип «Без записи · 6», раздел и подпись, «была пн 12.10 · СПТ ББ», «после СПТ 12.10», «писали 16.10», «Нет записи», «Пауза до 01.11 · …», действия и сообщения, пункт «Главной» с «и ещё N» |
| `shared/data/.../clients/ClientFollowup.kt` | `clients.followup`: `observe(now)` → `Followup` (`rows`, `noBooking`, `days`) из тренировок, настроек (`followupEnabled`, `followupDays`) и листа ожидания; `contacted`, `pause`, `undo` |
| DAO | `TrainingDao.observeClientVisits` (`ClientVisit` — тренировка клиента с видом типа), `ClientDao.observeWaitEntries`. Таблицы не менялись — схема та же |
| `shared/ui/.../clients/FollowupList.kt` | Раздел «Не записаны дальше» (макет ClNoBooking), окно «Пауза», звонок с копированием номера долгим нажатием |
| `ClientList.kt`, `ClientsScreen.kt` | `ClientFilter.NO_BOOKING`, чип всегда виден; `rememberClientListState` — состояние списка поднято в `App` |
| `ClientCard.kt` | Метка «Нет записи» со значком в шапке |
| `home/HomeScreen.kt`, `App.kt`, `SectionScreens.kt`, `shell/ShellState.kt` | Пункт `TodoKind.NOT_BOOKED`; `followup` считает `App` (счётчик дел из любого раздела); нажатие — `selectRoot(CLIENTS)` и фильтр «Без записи» |
| `training/TrainingForm.kt` | `TrainingFormKey.new(..., typeId, locationId)` — форма сразу с типом и местом; ключ разбирается по меткам |
| `icons/PIcons.kt` | `Flag`, `PauseCircle` |
| Тесты | `FollowupRulesTest` (domain, 9) — макет ClNoBooking по порядку, окно 14 дней, группы не считаются, «Написал» и пауза, «Записать» на ближайший день, строки; `ClientFollowupTest` (data, 4); `FollowupUiTest` (ui, 4) — **после «Записать» клиент уходит из списка**, «после СПТ» и «Написал», «Пауза до…», метка в карточке и пункт «Главной». `HomeUiTest` 1.16 ищет имя в строке расписания дня: оно теперь есть и в пункте «Клиенты без записи» |

**Решения** (внесены в ТЗ 4.15, 5.8): будущая тренировка тоже считается только индивидуальная; «Написал» до последнего посещения не считается; пауза до дня — клиент возвращается в сам день; метка «Нет записи» — и у скрытых; «Написал» и «Пауза» — с «Отменить»; чип «Без записи» виден всегда; строка — «был пт 16.10 · ПТ ББ» через точку, как в макете; «Пауза до…» и «Больше не ходит» — в меню «⋮» (на карточке не больше трёх кнопок). Заметка «только для себя» сделана раньше (1.13д) — в шаге её не трогали.

**Проверено:** тесты `shared/domain` локально (компилятор Kotlin 2.4.21 с GitHub, kotlinx-datetime и JUnit с Maven Central; Google Maven из сессии закрыт). Сборка 118 упала на одном прежнем тесте `HomeUiTest` (имя нашлось дважды — в расписании дня и в новом пункте), сборка 119 зелёная. Пока шёл шаг, в `main` пришли 2.1–2.3 — ветка перенесена поверх них. Сборка 120 (после переноса) упала на прежнем `CalendarUiTest.miniCalendarOpensDayInCurrentView` — та же ошибка Compose «LayoutNode … not found in RectList», что в сборке 101; как и было записано в 1.16, нажатие на день мини-календаря в тесте теперь действием (`performSemanticsAction(OnClick)`), код календаря не менялся.

**Проверить на телефоне (Дмитрий):**

1. Поставить APK поверх прежнего. Нужен клиент, у которого за последние 14 дней была проведённая ПТ, а следующей нет.
2. «Клиенты» → чип «Без записи · N» → карточка клиента: «был … · ПТ ББ».
3. «Записать» → форма с этим клиентом, тем же типом и местом, в тот же день недели и время → «Сохранить» → **клиент ушёл из списка** (это проверка шага).
4. «Написал» — клиент пропал на 3 дня, «Отменить» возвращает. «⋮ → Пауза до…» — выбрать день и причину.
5. Долгое нажатие на трубку — «Номер скопирован». Карточка клиента — метка «Нет записи». «Главная» — пункт «Клиенты без записи» ведёт в этот список.

## Шаг 2.3 подробно

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../result/Results.kt` | `SwimEvent` (стиль, метры, бассейн), `ResultItem`; `ResultTime` — `digits`, `typed` (как видно в поле), `parse` (цифры подряд и «1:03,17» / «52,16»), `format`; `ResultRules` — `distances(style)`, `fitDistance`, `pools`, `records`, `recordGain`, `chartEvents`, `defaultChartEvent`, `defaultEvent`, `chart` → `ResultChart` (точки, ось с запасом 10 %, круглые подписи, месяцы) |
| `.../format/ResultFormat.kt` | «50 м вольный стиль», «Бассейн 25 м», «Личный рекорд, − 7,00», «соревнования · 10.10», «тренировка · чт 15.10», подписи оси «40» / «40,5» / «1:05», все слова формы и вкладки; `DateFormat.month` — «октябрь» |
| `.../training/TrainingCard.kt`, `format/TrainingCardFormat.kt` | `CardMenu.RESULT` — «Добавить результат» первым в «…», когда тренировку можно отметить или она проведена и в ней есть клиенты |
| `shared/data/.../results/ResultRepository.kt`, `db/dao/TrainingDao.kt` | `results(clientId)`, `save(draft, id)` → `ResultSaved` (сообщение с рекордом и `ResultUndo`), `delete`, `undo`. Доступ — `clients.results` и `calendar.results`. Таблица `result` была с шага 1.1 — схема базы не менялась |
| `shared/ui/.../results/ResultForm.kt` | `ResultFormPanel` — окно формы: кто (у группы и сплита), дата, стиль, дистанция, бассейн, время с `TimeTransformation` (в поле хранятся только цифры), тренировка / соревнования с названием старта; рекорд под полем, «Удалить» у изменяемого |
| `.../results/ResultsTab.kt` | `ResultsTab` — бассейн, «Личные рекорды», график на Canvas (`ChartCard`, выбор дистанции меню), «Все результаты» |
| `.../clients/ClientCard.kt` | «+ Тренировка» и «+ Результат» в ряд; `CardTab.RESULTS` — только когда результаты есть; после «Сохранить» открывается «Результаты» |
| `.../training/TrainingCard.kt`, `home/HomeScreen.kt`, `calendar/CalendarScreen.kt` | `TrainingCardHost` получил `results`; пункт «Добавить результат» открывает форму с днём тренировки и её клиентами |
| Тесты | `ResultRulesTest` (domain, 9) — примеры ТЗ 5.11 и макета ClCardResults (рекорды 17,84 / 39,62 / 21,90 / 47,15, ось 40–42–44); `TrainingCardTest` — пункт меню; `ResultRepositoryTest` (data, 3) — рекорд в сообщении, правка, удаление, «Отменить», объединение и «Удалить полностью»; `ResultsUiTest` (4): первый результат открывает вкладку, **«1:03,17» записывается как 1:03,17**, рекорд виден при наборе, удаление с «Отменить», «Добавить результат» из карточки тренировки |

**Решения** (внесены в ТЗ 5.11, 5.9, 5.4):

- **Дистанции по стилю:** вольным — все, на спине, брассом, баттерфляем — 25–200, комплексом — 100, 200, 400; лишних чипов нет. Новый результат — на дистанции и в бассейне последнего внесённого: чаще всего плавают одно и то же.
- **Первый результат на дистанции — не «Личный рекорд»:** сравнивать не с чем, надпись была бы на каждом первом. В «Личных рекордах» он всё равно стоит.
- **В карточке тренировки — пункт меню, а не кнопка:** кнопок не больше трёх (10.7). У группы клиент выбирается чипами, отменённые не предлагаются.
- **Правка и удаление:** нажатие на строку «Все результаты» — та же форма с «Удалить»; всё с «Отменить».
- **Переключатель бассейнов** — только когда результаты есть в обоих; список «Все результаты» — по выбранному бассейну.
- **На графике** — подписано время лучшей точки (как в макете), цвета — графит; оранжевого нет (10.5).

**Что проверить на телефоне:**

1. Поставить APK из релиза «Последняя сборка» поверх прежнего.
2. Карточка клиента → «+ Результат»: стиль и дистанция чипами, бассейн, время набрать цифрами «5216» — в поле сразу «52,16»; «10317» — «1:03,17». «Сохранить» — внизу «Результат сохранён», открылась вкладка «Результаты».
3. Ещё раз «+ Результат» — дистанция та же; набрать время быстрее — под полем «Личный рекорд, − …», после сохранения — то же внизу.
4. Два результата на одной дистанции — появился график; если дистанций с графиком несколько — выбор по нажатию на название.
5. Нажать на результат в «Все результаты» → «Удалить» → «Отменить» возвращает.
6. Карточка идущей или проведённой тренировки → «…» → «Добавить результат»: дата — день тренировки; у группы — выбрать ребёнка.
7. Разложить и сложить Fold с открытой вкладкой «Результаты» — вкладка на месте.

**Проверено:** правила `shared/domain` — здесь, отдельной JVM-сборкой из исходников модуля (Google Maven в этой сессии закрыт). Шаг сделан сначала от `main` до 2.1, потом перенесён на `main` с 2.1 и 2.2: в карточке тренировки «Дневник» (2.1) — кнопка, «Добавить результат» — первым в «…», вопрос о переносе плана (2.2) и форма результата — разные окна. Сборка 115 в ветке `step-2.3` зелёная: `shared/domain` 307, `shared/data` 125, `shared/ui` 136 (и 7 у утилиты, 1 у сервера), lint, APK 0.1.115, схема базы совпадает. Сборка 114 упала на новом `ResultsUiTest.editDeleteAndUndo`: вкладку нажимали раньше, чем результаты прочитались из базы, — тест теперь ждёт вкладку.

## Шаг 2.2 подробно

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../training/PlanCarryRules.kt` | `CarryStep` (при отмене: NONE, MOVE, ASK, PENDING), `CarryChoice` (ADD, REPLACE, KEEP), `ReturnStep` (при «Вернуть»: Nothing, Remove, Ask); `carried` — план следующей после ответа, `pending` — отложенный для новой тренировки, `join` |
| `.../format/TrainingCardFormat.kt` | «Отменено. План перенесён на вт 27.10», «Отменено. План — в первую новую тренировку», «Тренировка возвращена. План убран из вт 27.10», тексты обоих вопросов |
| `shared/data/.../training/NextTraining.kt` | `nextTraining` — «следующая» по `PlanRules.next`, общая для дневника и переноса (раньше была внутри `DiaryRepository`) |
| `.../training/TrainingCards.kt` | `cancel` и `restore` / `restoreClient` с переносом в той же записи (`change(..., follow)`); `carry(result, choice)` и `uncarry(result, remove)` — ответы на вопросы; `CardResult.carry` / `.uncarry` — `CarryAsk`, `UncarryAsk`; у карточки `carriedTo` |
| `.../training/TrainingRepository.kt` | `takePending` в `create`: отложенный план — в первую будущую новую тренировку с пустым планом (разовую или первую будущую серии) |
| `.../series/SeriesWriter.kt` | `Recorder.setPendingPlan` / `setGroupPendingPlan`; `Undo + Undo` — два действия как одно для «Отменить» |
| `.../db/dao/TrainingDao.kt` | `trainingsCarriedFrom` — запрос, схема та же |
| `shared/ui/.../training/TrainingCard.kt` | Окна вопросов (`CARRY_PANEL_TAG`, `PlanQuestion`), строка «План перенесён на …» у отменённой; вопрос ждёт ответа в `asked` и после закрытия карточки |
| Тесты | `PlanCarryRulesTest` (domain, 4 — по случаю 4.3 на каждый); `PlanCarryTest` (data, 5): **все 4 случая 4.3 через отмену и «Вернуть» в базе**, «Отменить» после каждого, группа — только при отмене всей; `PlanCarryUiTest` (ui, 1): отмена → вопрос → «Добавить с новой строки» → сообщение макета → «Вернуть» убирает перенесённое |

**Решения** (внесены в ТЗ 4.3, 5.6, README макетов тренировки):

- **Перенос — копия:** у отменённой план остаётся (история и кабинет не теряют текст), откат убирает копию из следующей. `plan_carried_text` — перенесённый текст, `plan_carried_from_id` — отменённая; связь снимается при «Вернуть».
- **Переносится, когда тренировка стала `CANCELLED`** — в том числе если отменили всех клиентов по одному. Отмена одного из сплита или группы план не трогает.
- **Одно сообщение** «Отменено. План перенесён на вт 27.10», как в макете; «Отменить» возвращает и отмену, и перенос (`Undo + Undo`). С вопросом сообщение показывается после ответа; закрыть окно мимо — «Оставить как есть».
- **«Не менялся»** = перенесённый текст — весь план следующей или его конец после новой строки: тогда при «Вернуть» он убирается молча. Если текст стоит в середине или его дописали — вопрос «План следующей тренировки уже правили»: «Оставить как есть» (главная) / «Убрать перенесённое». Текста там уже нет — вопроса нет.
- **После «Заменить» откат оставляет следующую с пустым планом** — прежний текст тренер сам заменил; хранить его негде без новой версии базы. Записать, если на телефоне это мешает.
- **Отложенный план** подставляется только в тренировки, созданные формой (разовую или серию — в первую будущую), не при продлении серий; в прошлое и в дежурство — нет. У сплита — тексты обоих клиентов без повторов. При «Вернуть» убирается из `pending_plan`, если ещё лежит там как был.
- **Шаг не делился:** 7 файлов кода, 3 файла тестов, документы.

**Что проверить на телефоне:**

1. Поставить APK из релиза «Последняя сборка» поверх прежнего — данные на месте.
2. **Молча:** у тренировки серии вписать план (в форме или дневнике), у следующей плана нет. «Отменить» → «Отменить тренировку» — внизу «Отменено. План перенесён на вт 27.10». В карточке отменённой — строка «План перенесён на …»; открыть следующую — план там.
3. **«Отменить»** в сообщении — тренировка снова запланирована, у следующей плана нет.
4. **Вопрос:** у следующей уже есть план — окно «У следующей тренировки уже есть план» с обоими текстами. Проверить все три кнопки: «Добавить с новой строки» — оба текста по строкам, «Заменить» — только перенесённый, «Оставить как есть» — не тронут.
5. **«Вернуть»** у отменённой — «Тренировка возвращена. План убран из …», у следующей перенесённого нет. Перед «Вернуть» дописать что-нибудь в план следующей — появится вопрос «План следующей тренировки уже правили».
6. **Следующей нет** (разовая тренировка): отмена — «Отменено. План — в первую новую тренировку». Создать новую тренировку этому клиенту без плана — план в ней.
7. **Группа:** отмена одного ребёнка план не переносит, отмена всей группы — переносит на следующую тренировку группы.

**Проверено:** Gradle в этой сессии не работал (Google Maven закрыт), всё проверено в GitHub Actions: сборка 109 в ветке `step-2.2` зелёная с первого раза — `shared/domain` 298, `shared/data` 122, `shared/ui` 132 теста (и 7 у утилиты, 1 у сервера), lint и APK; схема базы совпадает со сборкой — таблицы не менялись. Последний коммит шага (этот итог) пересобирает APK для `main`.

## Шаг 2.1 подробно

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../training/DiaryRules.kt` | `DiaryFields` и `fields` (поля по типу; у группы поведения нет, у дежурства — ничего), `available` (кнопка «Дневник»), `missing`, `left` и `next` («Следующая без дневника»); `PlanSlot` и `PlanRules.next` — «следующая тренировка» по 4.3 (группа — та же группа, сплит — та же серия, без серии — с теми же клиентами, ПТ и остальные — тот же клиент без групповых) |
| `.../training/TrainingCard.kt` | `CardAction.DIARY`; `buttons(..., keepsDiary)`: идущая — «Проведено», «Дневник», «Отменить»; проведённая — «Дневник», «Изменить», «Отменить» |
| `.../format/DiaryFormat.kt`, `HomeFormat.kt`, `TrainingCardFormat.kt` | Строки дневника («ещё 2 без дневника», «План на следующую · чт 22.10, 13:30», подсказки), пункт «Без дневника» с подписью «Ковалёв / Ковалёва 09:00 · Орлова К. 13:30 и ещё 1», «Поведение · Ковалёв Т.» |
| `shared/data/.../training/DiaryRepository.kt` | `calendar.diaries`: `diary(id)` — дневник при открытии, `savePlan` / `saveFact` / `saveBehavior` / `saveNextPlan` — правки по одной под `Mutex`, `missing` — проведённые без факта (Flow) |
| `.../db/dao/TrainingDao.kt` | `trainingsOfClient` (разово) и `observeDoneWithoutFact` — только запросы, схема та же |
| `.../training/TrainingCards.kt` | У карточки `keepsDiary`, у клиента — `behavior` |
| `shared/ui/.../training/DiaryScreen.kt` | `DiaryScreen` и `VoiceInput`; поле с микрофоном — `Field(trailing = …)` в `components/Controls.kt` |
| `.../App.kt` | Открытый дневник `diary` поверх всего, «Назад» закрывает его; `noDiary` — пункт «Нужно сделать»; параметр `voice` |
| `.../training/TrainingCard.kt`, `home/HomeScreen.kt`, `calendar/CalendarScreen.kt`, `screens/SectionScreens.kt` | Кнопка «Дневник», поведение в карточке, «Дневник» в «Ближайшей», пункт «Без дневника» (нажатие — дневник самой ранней), передача `onDiary` |
| `androidApp/.../AndroidVoice.kt`, `MainActivity.kt`, `AndroidManifest.xml` | Распознавание речи `RecognizerIntent` по-русски, `<queries>` для Android 11+; нет распознавания — `voice = null` |
| Тесты | `DiaryRulesTest` (domain, 5); `DiaryRepositoryTest` (data, 4): день подряд, поля и черновик, «План на следующую» в следующую и в `pending_plan`, отменённая без дневника; `DiaryUiTest` (ui, 3): **«Без дневника · 2» → дневник → «Следующая без дневника» → «Готово», пункт уходит сам**; сплит с поведением у каждого и микрофоном; группа без поведения с подсказкой. `HomeUiTest.unmarkedGroupIsTodoUntilAllCame` теперь ждёт, что после «Все пришли» группа переходит в «Без дневника» |

**Как устроено:**

- **Черновик = сама тренировка.** Каждая буква сразу пишется в `training.plan` / `training.fact` / `participation.behavior` (запись — в `scope` приложения, по порядку под `Mutex`). Поля читаются из базы один раз при открытии, дальше их ведёт экран — запись не двигает курсор. Отдельной таблицы черновиков нет, поэтому база осталась версии 2.
- **«Дневник заполнен» — по факту** (правило шага 1.10): ввели факт — точка в календаре, пункт «Без дневника» и число «ещё N» уходят сами.
- **«План на следующую»** — это поле плана самой следующей тренировки: что там уже было (из формы или перенесённое), то и видно. Следующей нет — поле правит `pending_plan` группы или каждого клиента.

**Решения** (внесены в ТЗ 5.7, 5.4):

- **Шаг не делился**, хотя файлов около 20: больше половины — передача одной кнопки через экраны (1–5 строк), сам шаг — четыре новых файла и тесты.
- **Отдельной таблицы черновиков нет** — правка сразу в тренировке. Так не нужна новая версия базы, и перед ней — копия (ТЗ 10.2); открытый вопрос «Копия перед переходом базы» остаётся до первого шага, который меняет таблицы.
- **«Следующая без дневника» — по всем дням**, а не только по сегодняшнему: после последней — самая ранняя. Иначе пропущенный вчерашний дневник терялся бы.
- **Пустой «План был» не показывается** (10.7); исправить можно непустой — карандашом.
- **Микрофон — системное распознавание речи** (`RecognizerIntent`), а не только клавиатура: это одно нажатие, и разрешение на микрофон приложению не нужно. На телефоне без распознавания — микрофонов нет.
- **«Дневник» есть и у идущей тренировки** (с начала минус 15 минут), как в макете «ПТ идёт», и в «Ближайшей» рядом с «Проведено», как в макете «День».
- **Подстановки `pending_plan` в новую тренировку пока нет** — это перенос плана, шаг 2.2. До него текст, записанный при «следующей нет», хранится у клиента, но в новую тренировку сам не попадает. На деле следующей почти всегда хватает: серии продлены на 8 недель вперёд.

**Что проверить на телефоне:**

1. Поставить APK из релиза «Последняя сборка» поверх прежнего — данные на месте.
2. **Проверка шага:** если сегодня уже прошли тренировки — на «Главной» пункт «Без дневника» с оранжевой точкой и числом. Нажать — открывается дневник самой ранней: «ещё N без дневника» справа вверху, «Без диагнозов…», поля.
3. Вписать факт → «Черновик сохранён». Нажать «Следующая без дневника» — следующая тренировка; так пройти все. После последней кнопки нет, «Готово» закрывает, пункт на «Главной» ушёл, оранжевые точки в календаре тоже.
4. **Черновик:** начать писать факт и закрыть «Назад» посреди фразы — открыть снова: текст на месте.
5. **Сплит:** «Поведение · Фамилия И.» у каждого ребёнка. **Группа:** поведения нет, под фактом «Видят родители всех детей — не пишите имён».
6. **План на следующую:** у серии — подпись с датой следующей («чт 22.10, 13:30»); вписать — открыть следующую тренировку в календаре: этот план в карточке.
7. **Микрофон** в любом поле: окно Google «Говорите», сказанное дописывается в конец поля. Если микрофонов нет — значит, на телефоне нет системного распознавания; голосовой ввод клавиатуры Samsung работает как обычно. Сообщить, если так.
8. **Карточка:** у идущей — «Проведено», «Дневник», «Отменить»; у проведённой без дневника «Дневник» — главная (графитовая). Помещаются ли три кнопки на сложенном Fold — посмотреть.
9. Разложить Fold с открытым дневником — текст и поля на месте.

**Проверено:** Gradle в этой сессии не работал (Google Maven закрыт), всё проверено в GitHub Actions: сборка 106 в ветке `step-2.1` зелёная с первого раза — `shared/domain` 294, `shared/data` 117, `shared/ui` 131 тест (и 7 у утилиты, 1 у сервера), lint и APK; схема базы совпадает со сборкой — таблицы не менялись. Последний коммит шага (этот итог) пересобирает APK для `main`.

## Шаг 1.16 подробно

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../home/HomeRules.kt` | `HomeSlot`; `nearest` (следующая по началу, идущая ПТ — нет, идущая группа — пока не отмечена), `laterToday`, `todayDone`, `day`, `isPast`, `isOngoing`, `tomorrow`, `unmarkedGroups`, `backup` → `BackupTodo`; `TodoKind` — все пункты 5.2 в порядке ТЗ |
| `.../format/HomeFormat.kt` | Строки: «Ближайшая · 16:00–16:50», «через 12 мин» / «идёт», «ждём 2 из 3», «Ещё сегодня: …», «Сегодня всё. …», строка следующей, «Показать прошедшие · 7», «Завтра: …», пункты и подписи «Нужно сделать» |
| `shared/data/.../calendar/CalendarRepository.kt`, `db/dao/TrainingDao.kt` | `homeTrainings(today)` — от самой ранней запланированной (`observeEarliestPlanned`) до `HOME_DAYS` = 62 дней вперёд; у `CalendarTraining` — `done` и `group`. Таблицы не менялись — схема та же |
| `shared/ui/.../home/HomeScreen.kt` | `HomeScreen`, `homeTodos` (пункты и их порядок), блоки «Ближайшая» и «Нужно сделать», расписание дня; карточка — тот же `TrainingCardHost`, что в календаре |
| `.../App.kt`, `screens/SectionScreens.kt` | Тренировки «Главной» и пункты считаются в `App` — счётчик дел на значке из любого раздела; `homeCard` — карточка, открытая с «Главной» («Назад» закрывает её); `calendarDay` — день, который «Главная» открывает в «Календаре» |
| `.../calendar/CalendarScreen.kt`, `CalendarAgenda.kt` | `goTo` / `onWent` — открыть день во всех видах; `EntryRow` стал `internal` и умеет `status` и `highlighted` — им рисуется расписание дня |
| `.../icons/PIcons.kt` | `FolderOpen`, `ExpandMore`, `ExpandLess` |
| Тесты | `HomeRulesTest` (domain, 10) — по макетам «День», «Вечер», «Разложенный Fold»; `CalendarRepositoryTest.homeTrainingsFromOldestUnmarkedGroupAndAhead`; `HomeUiTest` (7): ближайшая с планом и карточкой, «Ещё сегодня» и «Сегодня всё» открывают календарь, «Проведено» с «Главной», группа без отметки до «Все пришли», **пункт про копию появляется и уходит сам**, расписание дня переживает сложение |

**Как устроено:**

- **Один список на всё:** `homeTrainings` отдаёт тренировки от самой старой неотмеченной группы до двух месяцев вперёд — из него правила берут и «Ближайшую», и расписание дня, и группы без отметки. Прошедшие ПТ закрываются сами (`closeEnded`), поэтому запланированными в прошлом остаются только группы, и список не тянет всю историю.
- **Подробности ближайшей** (план, «каждый вт и чт», «ждём 2 из 3», можно ли «Проведено») — из `calendar.cards.card(id)`, той же карточки, что открывается по нажатию.
- **«Нужно сделать» считает `App`**, а не экран: число дел нужно на значке «Главной» в любом разделе. Новые пункты (дневник 2.1, лист ожидания и «без записи» 2.4, деньги этапа 3) добавляются в `homeTodos` — порядок держит `TodoKind`.

**Решения** (внесены в ТЗ 5.2):

- **Идущая группа остаётся «Ближайшей», пока никого не отметили** (ТЗ говорил только про ПТ): посещаемость отмечают на бортике. Сплит и СПТ — как ПТ.
- **Карточка открывается прямо на «Главной»**, а не переходом в «Календарь»: «Назад» возвращает на «Главную».
- **«Сегодня всё»** без завтрашних — «Следующая — пт 24.10 в 07:00»; впереди ничего за 2 месяца — «Впереди тренировок нет». Ближайшая последняя сегодня — строки «Ещё сегодня» нет.
- **Пункт про копию:** нет папки — «Выберите папку для копии»; папка есть, а копии нет больше 7 дней — «Нет копии больше 7 дней · последняя — 12.10.2026». Ведёт в «Настройки → Данные».
- **Пока без «Дневника» и пункта «Без дневника»:** дневника ещё нет (шаг 2.1), а пункт, который нечем закрыть, висел бы до 2.1 (10.7: выключенное не показывается). Точка «нет дневника» в календаре осталась, как была с 1.10. Остальные пункты — на своих шагах (2.4, этап 3, 6.1 — этап 2).
- **Значка синхронизации в шапке нет** — он для режима «С сервером» (2.10).

**Что проверить на телефоне:**

1. Поставить APK из релиза «Последняя сборка» поверх прежнего. Приложение открывается на «Главной».
2. **Ближайшая:** время, «через N мин», имя, «ПТ · ББ · каждый вт и чт», план (если вписан в форме). За 15 минут до начала появляется «Проведено» (у группы «Все пришли») — нажать: внизу «Отменить», ближайшей становится следующая.
3. Нажатие на имя — карточка тренировки прямо на «Главной»; «Назад» её закрывает. «Ещё сегодня: …» — календарь на сегодня.
4. **Вечером** после последней тренировки — «Сегодня всё. Завтра первая в …» и строка завтрашней; нажатие — завтрашний день в календаре.
5. **Группа без отметки:** не отметить группу до конца — на «Главной» «Группа без отметки», число у заголовка и на значке «Главной». Нажать — карточка группы — «Все пришли»: пункт и число уходят.
6. **Проверка шага — копия:** если папка не выбрана — пункт «Выберите папку для копии» → нажать → «Данные» → выбрать папку и сделать копию → на «Главной» пункт исчез сам.
7. **Разложить Fold:** слева расписание дня («Показать прошедшие · N», ближайшая выделена, идущая — «идёт», внизу «Завтра: …»), справа блоки; сложить — всё на месте.

**Проверено:** локально (Gradle и Android SDK в этой сессии работали) `./gradlew check :androidApp:assembleDebug` — зелёная: 289 + 113 + 128 тестов (и 7 у утилиты, 1 у сервера), lint и APK; картинки экрана из теста (сложенный и разложенный) — по макетам 0.6. Сборка 101 в ветке `ccr-a81ede01-j3n0z1` упала на старом тесте календаря `CalendarUiTest.miniCalendarOpensDayInCurrentView` с ошибкой внутри Compose «LayoutNode … not found in RectList»: нажатие на день мини-календаря закрывает всплывающее окно посреди обработки нажатия. Код 1.16 этот путь не трогает, на том же коммите тест прошёл локально 4 раза из 4; если повторится — переписать тест на нажатие действием (`performSemanticsAction(OnClick)`), как в `DataSettingsUiTest`. Последний коммит шага (этот итог) пересобирает APK для `main`.

## Шаг 1.17 подробно

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../importing/ImportRules.kt` | Правила ТЗ 9.2: статусы, время «10.00 / 9.30», даты текстом, стиль, дистанция, время результата и бассейн, метки групп Д / Д+Л / Л+Д, месяц и год листа, опечатка года, ФИО и ключ имени (8.3), деньги в копейках, серии (3 раза за 4 недели), состав группы |
| `tools/import/.../Sheets.kt` | xlsx через Apache POI → `Book` / `Sheet` / `Row` / `Cell` (текст, число, дата, ссылка); поиск строки заголовка по словам, значение по подписи, начало листа для отчёта |
| `.../Readers.kt` | `ClientReader` (листы «Общая информация», «Тренировки», «Результаты»), `SalaryReader` («<Месяц> группы», месячные листы, «Настройки»); `Issues` — проблемы и исправленное само |
| `.../Mapping.kt` | Файл сопоставления: разбор и запись с сохранением значений тренера |
| `.../Check.kt` | Режим проверки: сопоставление имён, похожие имена, тип и место, группы и составы, серии, дубли; `CheckResult` — то, что шаг 1.18 превратит в копию |
| `.../Report.kt`, `Main.kt` | Отчёт текстом и запуск: с папкой в команде — итог в консоль, двойным щелчком — окно выбора папки и итог в окне (на Mac jar без папки падал с «Не удалось запустить приложение Java»); `README.md` утилиты — инструкция для Дмитрия |
| `tools/import/build.gradle.kts` | POI 5.5.1, задача `importJar` (один jar ~31 МБ со всеми библиотеками), тестам — `LC_ALL=C.UTF-8` |
| `.github/workflows/build.yml` | Сборка собирает `:tools:import:importJar`, релиз «Последняя сборка» — APK и jar |
| Тесты | `ImportRulesTest` (domain, 12) — все примеры ТЗ 9.2; `ImportCheckTest` (tools/import, 7) — таблицы создаются через POI: клиент со статусами, временем числом и «датой 10 мая», результатами и проблемами; «Общая информация» заголовком и ФИО из имени файла; группы с объединённой датой, детьми на следующей строке, опечаткой 2023 и «Делфенурова» → «да» в сопоставлении; серия и «нет»; итоги месяца по дням, а не по «ИТОГО» до 28-го; неверные тип, место и месяц перехода; битый, временный и чужой xlsx |

**Как устроено:**

- **Столбцы — по заголовкам, не по номерам:** в первых 20 строках листа ищется строка, где больше всего ячеек начинаются со слов «дата», «время», «статус»…; синонимы — «дет|состав|ученик». Порядок столбцов и лишние столбцы не мешают. Непонятый лист — проблема с его первыми тремя строками: по ней чтение правится без самих таблиц.
- **«Общая информация»** читается двумя способами: подпись слева, значение справа — или подписи строкой заголовка, значения под ними.
- **Время**: число 9.3 — это «9.30»; дата 10 мая в столбце времени — «10.05», которое Google в русской таблице превратил в дату.
- **Группы**: пустая дата — та же, что выше (объединённая ячейка); строка только с детьми — продолжение тренировки выше. Постоянная группа — день недели + время + метка; состав — дети за 28 дней до последнего дня таблиц.
- **Имена**: ключ — фамилия + имя без регистра и «ё»; похожие (до 2 букв в фамилии) — строка `вариант → правильное = ?` в сопоставлении и проблема, пока не «да» или «нет». Правильным считается имя из таблицы клиента, иначе — встречающееся чаще.
- **Месяцы зарплаты**: сумма каждого столбца по строкам дней (в столбце даты — дата или число 1–31), рядом — «ИТОГО», если отличается; подписи «План», «Аванс», «Бонус»… вне таблицы дней — как есть. Что из этого станет `ArchivedMonth` / `MonthRecord`, решается на шаге 1.18 по отчёту с настоящих таблиц.
- **Пол** — `ClientRules.guessSex` (4.17): только однозначные случаи.

**Решения** (внесены в ТЗ 9.2, 9.4):

- **«Последние 4 недели»** — до последнего дня в таблицах (не позже дня запуска), а не до дня запуска.
- **Строка с проблемой не переносится**, пока её не исправят: числа отчёта — ровно то, что попадёт в копию.
- **Утилита — один jar в релизе** рядом с APK: Дмитрию нужна только Java 21, без Gradle и исходников.
- **Шаг 1.17 сделан раньше 1.16** по просьбе Дмитрия; они не зависят друг от друга.

**Что сделать Дмитрию:**

1. Поставить Java 21 (adoptium.net, Temurin 21) и скачать `personalka-import.jar` из релиза «Последняя сборка».
2. Выгрузить все таблицы клиентов и таблицу зарплаты в xlsx в одну папку.
3. `java -jar personalka-import.jar "<папка>"` — подробно в [`tools/import/README.md`](tools/import/README.md).
4. **Проверка шага:** в `отчёт-импорта.txt` нет «не открыть файл», «не найден заголовок» и «НЕ УЗНАНЫ». Если есть — прислать эти строки (имена клиентов можно заменить), по ним правится чтение.
5. Посмотреть числа в «ИТОГО», серии и составы групп — похожи ли на правду.

**Проверено:** локально `./gradlew check :androidApp:assembleDebug :tools:import:importJar` — зелёная: 279 + 112 + 121 тест, у утилиты 7 (и 1 у сервера); jar запущен на папке из придуманных таблиц — отчёт и сопоставление пишутся. Сборка 98 в ветке `ccr-4baefc14-fae03z` — зелёная с первого раза, таблицы базы не менялись — схема та же. Последний коммит шага (этот итог) пересобирает APK и jar для `main`.

## Шаг 1.15 подробно

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../backup/BackupRules.kt` | Имя файла, 10 последних в папке, `autoDue` (день / неделя), `remind` (7 дней — для 1.16), пароль ≥ 6, диапазон .ics |
| `.../backup/IcsCalendar.kt` | Календарь .ics: UTC, экранирование, перенос строк по 75 байт |
| `.../format/BackupFormat.kt` | Строки раздела «Данные» |
| `shared/data/.../backup/Blake2b.kt`, `Argon2id.kt` | Argon2id версии 1.3 на чистом Kotlin (подойдёт и iPhone); проверка — векторы RFC 7693 и RFC 9106 |
| `.../backup/BackupPlatform.kt` + `src/javaShared/.../BackupPlatform.kt` | `expect`: случайные байты, AES-GCM, SHA-256, zip; `actual` — один файл на Java для Android и JVM (`kotlin.srcDir` в `shared/data/build.gradle.kts`) |
| `.../backup/BackupFile.kt` | Формат файла: `backup.json` + `data.json` / `data.bin`; `BackupKey` — ключ из пароля строкой для настроек телефона |
| `.../backup/BackupRepository.kt` | `BackupRepository`: состояние (папка, частота, шифрование, пароль, последняя копия — в `DevicePrefs`), `create`, `saveNow`, `autoBackup`, `read`, `restore`, `calendar`; интерфейс `BackupFolder` |
| `shared/data/src/androidMain/.../backup/SafBackupFolder.kt` | Папка Storage Access Framework |
| `shared/ui/.../settings/DataSettings.kt` | Экран «Данные», `PlatformFiles` (окна выбора и «Поделиться»), `BackupTools`; окна пароля, пароля копии и предпросмотра |
| `.../settings/SettingsScreens.kt`, `App.kt`, `screens/SectionScreens.kt`, `components/Controls.kt` | Строка «Данные» в настройках, `App(backup = …)`, автокопия при открытии и раз в час; у `Field` — `visualTransformation` для пароля |
| `androidApp/.../AndroidFiles.kt`, `MainActivity.kt`, `PersonalkaApplication.kt`, манифест, `res/xml/shared_files.xml` | Окна выбора папки и файла, «Поделиться» через FileProvider; `app.backup` |
| `shared/domain/.../series/SeriesRules.kt`, `shared/data/.../training/TrainingCards.kt` | Новый ребёнок в идущей группе; дети в карточке группы по алфавиту |
| Тесты | `BackupRulesTest` (domain, 7); `BackupRepositoryTest` (data, 6: векторы, копия на другом телефоне, замена данных, автокопия и 10 копий, .ics); `DataSettingsUiTest` (2); `SeriesRulesTest.newMemberJoinsGroupThatIsGoingNow`, `GroupRepositoryTest.newMemberAppearsInGroupThatIsGoing`, `TrainingCardsTest.childAddedToGoingGroupIsInCardInAlphabeticalOrder` |

**Как устроено:**

- **Все таблицы — без списка сущностей:** копия читает `sqlite_master` и делает `SELECT *` по каждой таблице, кроме служебных SQLite и Room; значения — по типу SQLite (целое, дробное, текст, null; двоичное — base64). Восстановление — `DELETE` всех таблиц и `INSERT` по столбцам, которые есть в текущей схеме, одной транзакцией `useWriterConnection` (Room сам обновляет экраны после неё). Новая таблица попадёт в копию без правок кода.
- **Ключ, а не пароль:** в настройках телефона лежат соль и ключ из пароля (`backup.key`); пароль нигде не хранится. Копия этого телефона открывается его ключом без вопроса; чужая — паролем, и после восстановления её ключ становится ключом телефона.
- **Автокопия без фоновой службы:** `LaunchedEffect` в `App` по дате и часу зовёт `autoBackup()`; копии идут по одной (`Mutex`). WorkManager не нужен: приложение открывают каждый день.
- **Настройки копии — этого телефона** (`DevicePrefs`), а не тренера: в базу и в саму копию они не попадают.

**Решения** (внесены в ТЗ 7.6, 5.16, 5.10, 5.4, план):

- **Argon2id на чистом Kotlin,** а не Bouncy Castle: без лишних мегабайт в APK и работает на будущем iPhone; параметры (19 МиБ, 2 прохода) — в файле копии.
- **Шифрование можно выключить** («включено по умолчанию» в ТЗ) — с подписью «В копии — данные детей…».
- **«Поделиться копией» тоже считается копией** — для «Последней копии» и напоминания.
- **.ics — через «Поделиться»,** а не «Сохранить как»: так файл сразу уходит в календарь или в мессенджер.
- **Excel перенесён в шаг 3.8:** без дневника и зарплаты в нём были бы только два листа из четырёх.
- **Группа, которая идёт:** новый ребёнок в составе с сегодня сразу в ней ожидаемым (просьба Дмитрия). Из идущей правка состава никого не убирает. Дети в карточке группы — по алфавиту.

**Что проверить на телефоне:**

1. Поставить APK из релиза «Последняя сборка» поверх прежнего.
2. **«Ещё → Настройки → Данные»** → «Создать копию сейчас» → пароль дважды → системное окно папки (например, создать папку «Персоналка» в «Документах» или выбрать папку Яндекс Диска) → «Копия сохранена в папку», «Последняя копия — …».
3. **Проверка шага:** «Поделиться копией» → отправить себе в Telegram; на другом телефоне (или после удаления и установки APK заново) пройти первый запуск с любым ФИО → «Данные» → «Восстановить из копии» → файл → пароль → «Копия от … · N клиентов · M тренировок» → «Заменить данные»: клиенты, группы, календарь — как были.
4. Неверный пароль — «Неверный пароль» под полем; любой другой файл — «Это не копия «Персоналки»…».
5. На следующий день при открытии приложения в папке появляется новая копия сама; больше 10 — старые удаляются.
6. **«Выгрузить в календарь (.ics)»** → открыть в календаре телефона: тренировки в своё время.
7. **Группа:** пока группа идёт — «Ещё → Группы» → группа → «+ В состав» с сегодня → в карточке идущей тренировки ребёнок есть, «ещё не отмечен»; дети — по алфавиту.

**Проверено:** локально (Gradle и Android SDK в этой сессии работали — см. `CLAUDE.md`, «Сборка»): `./gradlew check :androidApp:assembleDebug` — зелёная. Сборка 94 в ветке `ccr-dde0368d-dgajah` — зелёная с первого раза: 267 + 112 + 121 тест (и 1 у сервера), lint — прежние 2 предупреждения, таблицы не менялись — схема та же, APK 0.1.94. Последний коммит шага (этот итог) пересобирает APK для `main`.

## Шаг 1.14а подробно

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../training/TrainingCard.kt` | `TrainingCardRules.canAddGuest`, `guestStatus`, `canRemoveGuest` |
| `.../format/TrainingCardFormat.kt` | «Состав · 12 · 1 на раз», «Добавить на раз», «Ребёнок на раз», «Добавили на раз: …», «Убрали: …», «Новый клиент: …» |
| `shared/data/.../training/TrainingCards.kt` | `CardClient.guest`; `guestChoices(id)` потоком; `addGuest`, `addNewGuest`, `removeGuest` с `Undo` |
| `.../db/dao/ClientDao.kt` | `observeMembersOf(groupId)` — запрос, таблицы не менялись |
| `.../series/SeriesWriter.kt`, `clients/ClientRepository.kt` | `Recorder.addParticipant` со статусом; `newClientEntity` — общий для формы клиента и «на раз» |
| `shared/ui/.../training/TrainingCard.kt` | Кнопка над составом, `GuestBody` — выбор вместо карточки, «на раз» и «×» в строке |
| Тесты | `TrainingCardTest.guestOnce` (domain); `TrainingCardsTest.guestOnlyInThisTraining`, `guestDuringTrainingCameAndNewClient` (data); `TrainingCardUiTest.guestOnceInGroup` |

**Решения** (внесены в ТЗ 5.4, 5.10, README макетов тренировки):

- **Гость сразу «пришёл»,** если отмечать уже можно (с начала минус 15 минут и в проведённой): его добавляют, потому что он стоит у бортика, — на одно нажатие меньше. Раньше — «ещё не отмечен».
- **В проведённую группу тоже можно добавить** — забытого ребёнка; в отменённую — нельзя, сначала «Вернуть».
- **«Новый клиент» прямо в выборе** — ребёнок на пробное занятие обычно ещё не заведён. «Отменить» убирает его из тренировки, а сам клиент остаётся — как в «+ В состав».
- **«×» «Убрать» только у гостя,** вместо значка отмены; ребёнка из состава убирает правка состава (5.10).
- **Выбор — без «Сохранить»:** нажатие на строку сразу добавляет (10.7); «Добавить» — только у нового клиента.

**Что проверить на телефоне:** группа, которая идёт: «Добавить на раз» → поиск → ребёнок сразу в «Пришли» с пометкой «на раз», «Состав · N · 1 на раз»; «Отменить» в сообщении; «×» у гостя; «Новый клиент» из поиска; в карточке группы у этой тренировки — «1 на раз», а на следующей неделе гостя нет.

**Проверено:** сборки в ветке `ccr-b8f8d163-ojo6d0`: 87 — упали 2 новых теста данных: часы в тесте стоят, гость и дети записаны в одну миллисекунду, порядок строк случайный (проверки переписаны без порядка); 88 — зелёная: 259 + 104 + 119 тестов (и 1 у сервера), lint — прежние 2 предупреждения, таблицы не менялись — схема та же, APK 0.1.88. В `main` сборка 90 упала на старом тесте 1.14 `cancelFortyMinutesBeforeIsChargedAndReturns`: панель карточки появляется раньше её данных, а тест проверял строку с датой сразу. Тот же коммит в ветке (89) все тесты прошёл, тест теперь ждёт саму строку; 91 — зелёная, APK 0.1.91. Последний коммит шага (этот итог) пересобирает APK для `main`.

## Шаг 1.14 подробно

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../training/TrainingCard.kt` | Новый: `CardAction`, `CardMenu`, `CardButtons`; `TrainingCardRules` — кнопки и «…» по состоянию, отметка детей, значки в строках клиентов, «не пришёл», «из скольких»; `CancelRules` — кого можно отменить, итог `CancelSummary`, `apply` |
| `.../format/TrainingCardFormat.kt` | Новый: строки карточки — шапка, статус словом, предупреждения, разделы группы, кнопки, удаление, сообщения; панель отмены — чипы, итог «предупредили за 40 мин» |
| `.../calendar/CalendarSettings.kt`, `format/CalendarSettingsFormat.kt` | `CANCEL_NOTICES` — 1–24 часа; строки раздела |
| `shared/data/.../training/TrainingCards.kt` | Новый: `TrainingCardRepository` (`calendar.cards`) — `card(id)` потоком, `markDone`, `toggleAttendance`, `cancel`, `restore`, `restoreClient`, `delete` (дата серии — в пропуски), `skipDate`, `undo`, `closeEnded` |
| `.../db/dao/TrainingDao.kt`, `series/SeriesWriter.kt` | `observeTraining`, `observeParticipationsOf`, `plannedBefore` — запросы, таблицы не менялись; `Recorder.saveParticipations` |
| `.../calendar/CalendarSettingsRepository.kt` | `CalendarPrefs.cancelNoticeMinutes`, `saveCancelNotice` |
| `shared/ui/.../training/TrainingCard.kt` | Новый: `TrainingCardHost` — карточка и панель отмены над календарём, `TrainingCardKey` |
| `.../calendar/CalendarScreen.kt`, `screens/SectionScreens.kt`, `App.kt`, `shell/AppShell.kt` | Нажатие на блок — карточка; «Отменить» в меню блока — панель отмены; ключ карточки в `App` («Назад» закрывает её), `closeEnded` каждую минуту, «+» прячется под открытой карточкой |
| `.../settings/CalendarSettings.kt` | Чипы «Отмена без списания — если предупредили за» |
| Тесты | `TrainingCardTest` в domain (5); `TrainingCardsTest` в data (12); `TrainingCardUiTest` (7); `CalendarUiTest`, `TrainingFormUiTest` — нажатие на блок и строку списка открывает карточку; `CalendarSettingsUiTest` — до списков прокручивают |

**Как устроено:**

- **Карточка — над календарём, а не поверх приложения:** `TrainingCardHost` оборачивает календарь. На сложенном — панель снизу на затемнении (нажатие мимо закрывает), на разложенном — колонка 320 dp справа, календарь слева работает: нажатие на другую тренировку меняет карточку. Календарь в обоих случаях стоит на одном месте дерева — сложение его не пересоздаёт. Ключ открытой карточки — в `App` (`TrainingCardKey`), поэтому «Назад» закрывает сначала её, а сложение не теряет; выбранное в панели отмены — `rememberSaveable` над веткой по ширине.
- **Все статусы считает `shared/domain`:** репозиторий собирает `TrainingState`, зовёт `StatusRules` / `CancelRules` и пишет обратно только изменившееся; каждое действие идёт через `Recorder` и даёт `Undo` для «Отменить» в сообщении.
- **Закрытие в конце (4.1)** — `closeEnded` при открытии приложения и каждую минуту: ПТ, сплит, СПТ — «Проведено» с `doneAt` = конец («отмечено само в …»), группа — если отмечен хоть один, дежурство — всегда.
- **Кнопки карточки поднимаются над сообщением** «Отменить», пока оно видно, а «+» прячется, пока карточка открыта: иначе они ложатся на кнопки карточки.

**Решения** (внесены в ТЗ 5.4, 5.6, 5.16, план, README макетов тренировки):

- **«Отменить: Носова Е.»** вместо «Отменить для Носовой Е.» — фамилии не склоняются.
- **У отменённого клиента сплита и группы — «Вернуть»** в строке.
- **«Удалить» у тренировки серии** пропускает её дату — продление её не вернёт.
- **Без «Дневника», «Оплаты», «Числится на / Проводим», «Это время ждут»** — их данных ещё нет (2.1, этап 3, 2.4); перенос плана после отмены — 2.2.
- **«Добавить на раз» — отдельный шаг 1.14а:** нужен поиск клиента в карточке, шаг и так большой. План — 74 шага.
- **Порог отмены** — чипы 1–24 часа в «Настройки → Календарь»; свой список чипов причин — когда понадобится, с новой версией базы.

**Проверено:** сборки в ветке `ccr-67c3d7cf-xxwlz1`: 82 — не собрался тест экрана (лишний импорт), 83 — упали 4 теста экрана: сообщение «Отменить» закрывало кнопки карточки (исправлено в приложении), нажатие на строку «Списка» теперь открывает карточку, в настройках список запретов ушёл ниже края; 84 — зелёная: 258 + 102 + 118 тестов (и 1 у сервера), lint — прежние 2 предупреждения, таблицы не менялись — схема та же, APK 0.1.84. Последний коммит шага (этот итог) пересобирает APK для `main`.

**Проверить на телефоне (Дмитрий):**

1. Поставить APK из релиза «Последняя сборка» поверх прежнего. Прошедшие ПТ без отметки при открытии станут «Проведено».
2. **Нажать на будущую тренировку** → снизу карточка: «Запланировано · через …», «Отменить» и «Изменить», в «⋮» — «Копировать», «Пропустить дату серии» (у серии), «Удалить». Нажатие на имя — карточка клиента.
3. **Проверка шага:** тренировка через 40 минут → «Отменить» → «Не сможет», «Сейчас» → итог «Отмена со списанием · предупредили за 40 мин» → «Отменить тренировку». В карточке — причина, «Предупредили … — за 40 мин», одна кнопка «Вернуть». Тренировка через 61 минуту — «Отменено» без списания. Переключатель «Со списанием» меняет итог; «По инициативе тренера» — всегда без списания.
4. **«Перенести вместо отмены»** — открывается форма с временем этой тренировки.
5. **Тренировка, что идёт** (или за 15 минут до начала): «Идёт · до конца … мин», главная — «Проведено»; «Изменить» — в «⋮».
6. **Группа:** «Идёт · пришли 0 из N», нажатие на ребёнка поднимает его в «Пришли», «Все пришли» — проведено.
7. **Сплит:** у клиента значок отмены → «Отменить: Носова Е.» — тренировка остаётся; у отменённого — «Вернуть».
8. **Разложить Fold с открытой карточкой** — она справа, календарь слева работает.
9. **«Ещё → Настройки → Календарь»** — «Отмена без списания — если предупредили за»: 2 часа → отмена за 61 минуту уже со списанием.
10. Удобно ли: «Изменить» в «⋮» у начатой тренировки (ТЗ 5.4 просит проверить), кнопки внизу карточки, панель отмены.

## Шаг 1.13д подробно

**Почему шаг:** после 1.13б Дмитрий попросил заметку о клиенте для себя («занимался плаванием в другом городе 2 года») и запрет сразу во всех бассейнах (свои дела), а на 1.13б нашлось, что архив не заканчивает серии. Вариант запрета «по запрету на каждое место» Дмитрий одобрил.

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../client/Client.kt`, `format/ClientFormat.kt` | `ClientDraft.privateNote`; `NOTE`, `NOTE_HINT` |
| `.../restriction/RestrictionForm.kt` | `RestrictionDraft.otherPlaces`, `placeIds`; `RestrictionFormRules.togglePlace`, `toggleAll` |
| `.../format/TrainingFormat.kt` | `ALL_PLACES`, `restrictionsCreated` — «Запреты созданы в 3 местах» |
| `shared/data/.../clients/ClientRepository.kt` | Заметка в `draft()` / `applyTo`; `archive` заканчивает серии (`endSeriesOf` через `SeriesRules.archiveClient` и `Recorder.write`); `ArchiveUndo.series`, `undoArchive` возвращает их |
| `.../restrictions/RestrictionRepository.kt` | `save` нового — по запрету на место в одной транзакции; `RestrictionUndo` — снимки нескольких запретов |
| `shared/ui/.../clients/ClientEditor.kt`, `ClientCard.kt`, `icons/PIcons.kt` | Поле заметки, строка `NoteLine` с замком (`PIcons.Lock`) |
| `.../training/ZoneForms.kt` | `ManyPlaceChips` с «Все места» у нового запрета; новый запрет без выбранного места; место в `RestrictionSaver` |
| Тесты | `RestrictionFormTest` (+1); `ClientScheduleTest` (+3), `RestrictionRepositoryTest` (+1); `TrainingFormUiTest` (+1), `ClientScheduleUiTest` — серия клиента в архиве теперь завершена |

**Решения** (внесены в ТЗ 5.9, 5.5, 4.4, план):

- **Заметка — раньше плана** (была в 2.4): поле в базе уже было, перехода базы нет.
- **Новый запрет открывается без выбранного места:** раньше подставлялось первое; с выбором нескольких мест первое пришлось бы снимать. Без места — «Выберите место».
- **Запрет на несколько мест — несколько записей:** дальше каждый меняется и удаляется сам. Если будет неудобно — общий признак у запретов и новая версия базы.
- **Архив — без отдельного окна:** «Отменить» в сообщении возвращает и серии.

**Проверено:** сборки в ветке `ccr-8ff03220-h1at2y`: 78 — упал новый тест экрана «Все места» (удержание на 12:00 приходилось на часть сетки за экраном — перенесено на 18:00), 79 — зелёная: 253 + 90 + 111 тестов (и 1 у сервера), lint — прежние 2 предупреждения, таблицы не менялись — схема та же, APK 0.1.79. Последний коммит шага (этот итог) пересобирает APK для `main`.

**Проверить на телефоне (Дмитрий):**

1. **Клиент → «Изменить»** → внизу «Заметка · видна только вам» → «Занимался плаванием в другом городе 2 года» → «Сохранить» → во «Инфо» последней строкой, с замком.
2. **Удержать палец на пустом месте → «Запрет»** → место не выбрано → «Все места» → причина «Свои дела» → «Сохранить» → «Запреты созданы в 3 местах»; штриховка во всех местах. Можно выбрать и два места чипами.
3. **Клиент с серией → «В архив»** → в календаре его будущих тренировок нет, во вкладке «Расписание» серия до сегодня. «Отменить» — всё вернулось.

## Шаг 1.13г подробно

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../calendar/CalendarSettings.kt` | Новый: `Vacation`; `CalendarSettingsRules` — `DRAG_STEPS`, `HORIZONS`, ошибка часов работы (конец 00:00 = 24:00), отпуск по умолчанию и ошибки его дат, `current` — какие запреты в списке и в каком порядке |
| `.../format/CalendarSettingsFormat.kt` | Новый: строки раздела, `summary` для строки в «Настройках», `weeks`, `period` («Каждый вт и чт с … до …» / «пт 23.10.2026»), `duty`, `vacationSaved` |
| `shared/data/.../calendar/CalendarSettingsRepository.kt` | Новый, `calendar.settings`: `prefs`, `saveWorkHours`, `saveDragStep`, `saveHorizon` (+ `extendSeries`), `vacation` (по серии за раз через `SeriesRules.vacation` и `Recorder.write` — отложенные планы своей серии), `undo`, `zones(now)` — списки `ZoneLists` |
| `.../calendar/CalendarRepository.kt` | Свойство `settings` |
| `shared/ui/.../settings/CalendarSettings.kt` | Новый: `CalendarSettingsScreen` — поля часов, чипы, «Отпуск с … по …» с окном, списки `ZoneList` |
| `.../settings/SettingsScreens.kt`, `screens/SectionScreens.kt` | Маршрут `settings/calendar`, строка «Календарь» с итогом; `SettingsScreen` получает `calendar`, `now` и `onForm` |
| Тесты | `CalendarSettingsTest` в domain (4) и data (5); `CalendarSettingsUiTest` (3) |

**Как устроено:**

- **Без «Сохранить»:** чип пишет в `CoachSettingsEntity` сразу; часы — когда выбрано время в циферблате, и только если конец позже начала (иначе ошибка под полями, в базе прежние). Календарь читает те же поля (`workHours`, `dragStep`), поэтому сетка меняется сразу.
- **Горизонт:** больший — сразу `extendSeries`; меньший уже созданное не трогает.
- **Отпуск** — не запись, а пропуски дат в сериях (`skip_dates`, 4.4): будущие тренировки серий в эти дни удаляются, в том числе дни, до которых серия ещё не создана. Разовые тренировки остаются. «Отменить» — общий `Undo` всех серий.
- **Списки** считаются из базы потоком: после правки в форме строка меняется сама. Дежурство серией открывает свою ближайшую не начавшуюся тренировку — в форме изменения дежурства уже есть вопрос «Только эту / Эту и следующие».

**Решения** (внесены в ТЗ 5.16):

- Варианты горизонта — **4, 8, 12, 26 недель**; варианты шага — из ТЗ 3.2.
- **Отпуск — на все серии,** включая группы и дежурства: тренер в отпуске не ведёт группы и не дежурит. Разовые тренировки в эти дни остаются — их ставили отдельно, тренер решит сам.
- **Нового запрета или дежурства в разделе нет:** создаются из календаря, здесь — просмотр и правка (бюджет экрана 10.7).
- В «Списках» — только действующие записи; прошедшие разовые и закончившиеся не показываются.

**Проверено:** сборка 75 в ветке `ccr-8ff03220-h1at2y` зелёная с первого раза: 252 + 86 + 110 тестов (и 1 у сервера), lint — прежние 2 предупреждения, таблицы не менялись — схема та же, APK 0.1.75. Последний коммит шага (этот итог) пересобирает APK для `main`.

**Проверить на телефоне (Дмитрий):**

1. Поставить APK из релиза «Последняя сборка» поверх прежнего.
2. **«Ещё → Настройки»** — строка «Календарь · 07:00–23:00 · шаг 15 мин · серии на 8 недель».
3. **Часы работы:** «с 07:00» → 06:00 → открыть «Календарь» — сетка с 06:00. Поставить «до» раньше «с» — ошибка под полями.
4. **Шаг 5 мин** → в календаре перетащить тренировку — она встаёт с шагом 5 минут.
5. **«Отпуск с … по …»** → выбрать неделю → «Записать отпуск» → «Отпуск …: удалено N тренировок»; в календаре в эти дни нет тренировок серий, разовые на месте. «Отменить» — всё вернулось.
6. **«Мои запреты»** → нажать на запрет → форма запрета. **«Дежурства»** → нажать → форма ближайшего дежурства.
7. Удобно ли: порядок разделов, что всё пишется сразу без «Сохранить», хватает ли 4/8/12/26 недель.

## Шаг 1.13б подробно

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../series/ClientSchedule.kt` | Новый: `ScheduleSeries` (серия во вкладке, `endedOn`); `ClientScheduleRules`: порядок вкладки, дата «с» по умолчанию, ошибки даты «Изменить с даты…» и последнего дня «Завершить» |
| `.../format/ClientFormat.kt` | Строки вкладки: `seriesDays` («Вт, Чт · 08:00–08:50»), `seriesPeriod` («ПТ · ББ · 02.06–31.08.2026 · завершена»), кнопки, окно «Завершить серию?», сообщения |
| `.../format/TrainingFormat.kt`, `.../training/TrainingForm.kt` | Заголовок «Изменить расписание», поле «с вт 20.10.2026»; `FormField.DATE` |
| `shared/data/.../db/dao/ScheduleDao.kt` | `observeSeriesOfClient` — запрос, таблицы не менялись |
| `.../training/TrainingRepository.kt` | `seriesOf` (серии клиента без групповых), `storedSeries`, `changeFrom` (через `SeriesRules.changeFrom`, окно запрета на всю серию — `RestrictionRules.checkAll`), `endSeries` (через `SeriesRules.end`); запись — `Recorder.write`, ответ — `SaveResult` с `Undo` |
| `shared/ui/.../training/TrainingForm.kt` | `TrainingFormKey.new(start, clientId, weekly)`, `series(id)`; форма «Изменить с даты…» — `TrainingFields` с `StoredSeries`: без плана, «Вставить скопированную» и конца повтора, дни — `WeekdayRow`, новая дата дни не меняет |
| `.../clients/ClientCard.kt` | «+ Тренировка», `CardTab.SCHEDULE`, `ScheduleTab`, окно «Завершить» с выбором дня; `ClientsScreen` и `SectionScreen` передают `calendar.forms` и `onForm` |
| `.../components/Controls.kt` | `OutlineButton` со значком — «+ Серия» |
| Тесты | `ClientScheduleTest` в domain (4) и data (4); `ClientScheduleUiTest` (6) |

**Как устроено:**

- **Кнопки карточки открывают ту же форму поверх приложения** ключом `TrainingFormKey`: клиент и «Каждую неделю» едут в ключе, поэтому переживают сложение Fold. Переключатель «Тренировка / Дежурство / Запрет» у новой записи остаётся.
- **«Изменить с даты…» = «Эту и следующие» с выбранной даты** (4.4): старая серия заканчивается накануне, новая — с даты; прошлое, начатое и отмеченное не трогается, план выпавшего дня — на следующую тренировку новой серии. Серия, что ещё не началась, меняется сама.
- **«Завершить»** удаляет будущие тренировки после последнего дня, их планы — в отложенный план клиента; «Отменить» возвращает всё.

**Решения** (внесены в ТЗ 5.9):

- **Групповых серий во вкладке нет** — их меняет группа (5.10); в шапке они по-прежнему видны строкой расписания.
- **Конец серии меняет только «Завершить»**: в форме «Изменить с даты…» нет поля «до».
- **Дата по умолчанию:** «с» — сегодня (у будущей серии — её первый день), последний день «Завершить» — сегодня: сегодняшняя тренировка остаётся.
- **У клиента в архиве** нет «+ Тренировка», «+ Серия» и кнопок серий — сначала «Вернуть из архива». Найдено: архив пока не заканчивает серии (4.4) — в «Открытых вопросах».
- **Вкладки появляются**, когда есть тренировки или серии; без них карточка по-прежнему сразу на «Инфо», а «+ Тренировка» есть всегда.

**Проверено:** сборки в ветке `ccr-fee4d877-a76gro`: 71 — упали 3 новых теста экрана (выбор чипа смотрели не на том узле; клиент в архиве — серия не заканчивается, см. «Открытые вопросы»), 72 — зелёная: 248 + 81 + 107 тестов (и 1 у сервера), lint — прежние 2 предупреждения, таблицы не менялись — схема та же, APK 0.1.72. Последний коммит шага (этот итог) пересобирает APK для `main`.

**Проверить на телефоне (Дмитрий):**

1. Поставить APK из релиза «Последняя сборка» поверх прежнего.
2. **Новый клиент** → в карточке «+ Тренировка» → клиент уже выбран → «Сохранить». Тренировка в календаре, у клиента появились вкладки.
3. **Клиент с серией** → вкладка «Расписание»: «Вт, Чт · 13:30–14:20», «ПТ · ББ · с …».
4. **«Изменить с даты…»** → дата завтра, добавить день, сдвинуть время → «Сохранить» → «Расписание изменено с …». В календаре прошлые тренировки на месте, с завтра — по-новому; старая серия в списке «завершена».
5. **«Завершить»** → последний день → «Завершить» → «Серия завершена» → «Отменить» возвращает тренировки.
6. **«+ Серия»** → форма с клиентом и «Каждую неделю».
7. Удобно ли: где «+ Тренировка», понятно ли окно «Завершить серию?».

## Шаг 1.13а подробно

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../restriction/RestrictionForm.kt` | Новый: `RestrictionDraft` (что выбрано в форме запрета), `RestrictionField`; `RestrictionFormRules`: `new` (на час, не дальше полуночи), `weekly` (день даты по умолчанию), `toRestriction` / `draftOf`, `problems` — ошибки словами тренера через `RestrictionRules.problem` |
| `.../training/TrainingForm.kt` | Дежурство: `minutesUntil`, `endTime`, `newDuty` (длительность типа, до полуночи), `withDutyStart` (конец остаётся), `withDutyEnd`, `dutyProblems` |
| `.../format/TrainingFormat.kt` | Переключатель, заголовки форм, «с 17:00», «до 18:00» / «до 24:00», «с 01.09.2026», подсказка причины, «Удалить запрет», сообщения «Запрет создан / сохранён / удалён» |
| `shared/data/.../restrictions/RestrictionRepository.kt` | Новый: свои запреты — `stored`, `save` (новый или изменение, пропущенные дни остаются), `delete`, `undo`; после каждой записи — `recalcRestrictionFlags`; запреты клуба не меняются |
| `.../training/TrainingRepository.kt` | `TrainingFormData.duty` — тип дежурства для формы; `StoredTraining.isDuty`; создание дежурства не сверяется с запретами (и серией тоже); ошибки дежурства — `dutyProblems` |
| `.../calendar/CalendarRepository.kt` | `restrictions` — форма запрета; `CalendarZone.editable` — дежурство и свой запрет |
| `shared/ui/.../training/TrainingForm.kt` | `TrainingFormSheet` выбирает форму по ключу и переключателю (`FormMode`, `Segmented`, свой `SaveableStateProvider` на каждую форму); `FormFrame` — общая рамка; `TrainingFields` — прежняя форма тренировки; `TrainingFormKey.restriction`; `WeekdayRow`, `TrainingDraft.onDate` |
| `.../training/ZoneForms.kt` | Новый: `DutyFields`, `RestrictionFields`, чипы мест и строка «с — до» |
| `.../training/FormPanels.kt` | Заголовок циферблата: «Начало», «Конец» |
| `.../calendar/CalendarScreen.kt`, `screens/SectionScreens.kt`, `App.kt` | «Изменить» в окне зоны → `onEditZone`; пример дня и всё, что его держало (перенос в памяти, `inPlace` по короткому имени), убраны; `CalendarSample.kt` удалён, из меню вида — «Пример дня» |
| Тесты | `RestrictionFormTest` (4), `TrainingFormTest` (+2), `TrainingFormatTest` (+1); `RestrictionRepositoryTest` (5), `TrainingRepositoryTest` (+1); `TrainingFormUiTest` (+4); `CalendarUiTest` — три теста примера убраны, «Изменить» у дежурства и его нет у запрета клуба |

**Как устроено:**

- **Дежурство — та же запись, что тренировка:** черновик `TrainingDraft` с типом дежурства без клиентов; `create` и `update` в `TrainingRepository` различают его по виду типа. Поэтому серия, продление, вопрос «Только эту / Эту и следующие» и «Отменить» общие, а окна запрета у дежурства не бывает (4.5).
- **Время дежурства в форме — «с — до»,** а хранится длительность: смена начала держит конец на месте (`withDutyStart`), «до 00:00» — до полуночи.
- **Запрет — свой репозиторий,** потому что это не тренировка: запись `ScheduleBlockEntity` с `scope = COACH`, пересчёт флага в той же транзакции, «Отменить» — снимок запрета до записи (новый удаляется мягко, изменённый и удалённый возвращаются новой версией) и снова пересчёт.
- **Переключатель** — только у новой записи; каждая форма хранит своё состояние в `SaveableStateProvider` по виду, поэтому «Запрет» и обратно не сбрасывает выбранного клиента. Изменение выбирает форму само: ключ запрета → запрет, тренировка-дежурство → дежурство.

**Решения** (внесены в ТЗ 5.5, 5.3, 5.16, план, README макетов тренировки и календаря):

- **«Удалить запрет»** в форме изменения своего запрета — в ТЗ его не было, но без него запрет, поставленный по ошибке, не убрать (только пропускать по дню).
- **Запреты клуба тренер не меняет:** «Изменить» у них нет, «Для всего клуба» не показывается — до администратора (этап 2).
- **Причина запрета необязательна:** окно и подпись без неё — «ДБ 17:00–18:00».
- **Новое дежурство** — на длительность типа (4 часа), место — последнее у дежурств; **новый запрет** — на час, место — первое.
- **Раздел «Календарь» в настройках — шаг 1.13г** (после 1.13б): часы работы, шаг, горизонт серий, «Отпуск», списки запретов и дежурств. Чипы причин и «за сколько предупреждать» — с отменой (1.14). План — 72 шага.

**Проверено:** сборки в ветке `step-1.13a`: 66 (правила и запись) и 67 (экраны) зелёные с первого раза — 244 + 77 + 101 тест (и 1 у сервера), lint — прежние 2 предупреждения (OldTargetApi, DataExtractionRules), таблицы не менялись — схема базы та же, APK 0.1.67. Последний коммит шага добавляет в тест переключателя ожидание, пока форма загрузит данные, — он же пересобирает APK для `main`.

**Проверить на телефоне (Дмитрий):**

1. Поставить APK из релиза «Последняя сборка» поверх прежнего. «Пример дня» в меню вида больше нет.
2. **Удержать палец на пустом месте** около 17:00 → в форме вверху «Тренировка / Дежурство / Запрет».
3. **«Запрет»:** «с 17:00 — до 18:00», выбрать ДБ, причину «Групповая тренировка», «Каждую неделю» и дни вт и чт → «Сохранить» → «Запрет создан», в календаре штриховка «ДБ · групповая тренировка».
4. **Проверка шага:** поставить тренировку в ДБ на 17:15 → окно «Поставить всё равно?» с этим запретом.
5. **Нажать на штриховку** → «Изменить» → та же форма; сдвинуть время → «Сохранить» → треугольник «поверх запрета» у будущих тренировок пересчитался. Там же «Удалить запрет» → «Запрет удалён» с «Отменить».
6. **«Дежурство»:** «с — до» на 4 часа, «Каждую неделю» → «Сохранить» → заливка цвета места по дням недели. Нажать на заливку → «Изменить» → форма дежурства; изменить время → вопрос «Только эту / Эту и следующие».
7. «Запрет» → «Тренировка» в переключателе — выбранный клиент на месте.
8. Удобно ли: где переключатель, поля «с — до», «Период», что «Удалить запрет» — внизу формы.

## Шаг 1.12а подробно

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../domain/calendar/CalendarView.kt` | Виды `Month` и `Agenda` («Список»; не `List`, чтобы не путать со списками Kotlin), свойство `grid` — сетка часов или нет; в `options` обоих состояний Fold — последними |
| `.../domain/calendar/CalendarMonth.kt` | `MonthRules`: страница листания — месяц от января 1970 (`page`, `firstOf`, `PAGE_COUNT`), `lastOf`, `weeks` (4–6 понедельников), `span` (дни страницы), `sameDay` (тот же день после листания), `day` — сводка дня `MonthDay` (число и точки `MonthDot`) из `MonthItem` |
| `.../domain/format/CalendarFormat.kt` | «Месяц», «Список»; `trainings` — «10 тренировок»; `NO_TRAININGS`; `listLine` — «Грудничковое · ДБ · 30 мин», «ПТ · ББ · со списанием»; `dutyLine` — «ББ · до 15:00»; `monthDay` и `badge` — для TalkBack; подписи стрелок мини-календаря |
| `shared/data/.../data/calendar/CalendarRepository.kt` | `CalendarTraining.typeName` — полное название типа (на блоке остаётся `typeShort`) |
| `shared/ui/.../ui/calendar/CalendarMonth.kt` | Новый: `MonthView` (сетка и список дня; на разложенном рядом), `MonthGrid`, `MonthPage`, `MonthCell` с семантикой `MonthSummary`, `DayList`; `MiniCalendar` и `MiniDay`; `monthItem()` у `CalendarTraining` |
| `.../ui/calendar/CalendarAgenda.kt` | Новый: строки «Месяца» и «Списка» — `DayEntry`, `dayEntries`, `dayRows`, `DayTitle`, `TrainingRow`, `DutyRow`, значки строки; `AgendaState` (дни списка, подгрузка) и `AgendaView` |
| `.../ui/calendar/CalendarScreen.kt` | Выбранный день `pickedPage` и его связь с листанием сетки и страницей месяца; загрузка по виду (`DayRange`); `go` — «Сегодня» и мини-календарь в любом виде; `openDay` — заголовок дня открывает «День» |
| `.../ui/calendar/CalendarHeader.kt` | Месяц и год с «▾» (`CALENDAR_MONTH_TAG`) и мини-календарь под ним; параметры `month`, `day`, `today`, `onPick` |
| `.../ui/calendar/CalendarSample.kt` | Полные названия типов примера (`TYPE_NAMES`) — уйдёт с примером в 1.13а |
| Тесты | `CalendarMonthTest` (5), `CalendarViewTest` (переписан), `CalendarFormatTest` (+1); `CalendarRepositoryTest` — полное название типа; `CalendarUiTest` (+5) |

**Как устроено:**

- **Выбранный день — один на все виды.** На сетке это `pager.currentPage`, и `pickedPage` идёт за ним; в «Месяце» и «Списке» наоборот — пока они открыты, листание сетки и страница месяца стоят на выбранном дне через `requestScrollToPage` (сетка в это время не на экране, а `currentPage` меняется сразу). Поэтому «День» после «Месяца» открывается сразу на нужном дне, без кадра со старым; так же при сложении Fold, когда у сложенного и разложенного разные виды. Сетка, страница месяца, прокрутка списка и выбранный день хранятся над веткой `if (wide)`.
- **Загрузка — одно окно на вид:** сетка — три недели вокруг выбранного дня, как раньше; «Месяц» — его страница и по месяцу с каждой стороны (свайп показывает соседний месяц уже с числами); «Список» — его дни. Пока грузится новое окно, видно старое.
- **«Список» без прыжков:** он начинается с выбранного дня, поэтому открывать его на нужном месте не нужно — первая строка и есть выбранный день. Дни раньше подгружаются, когда тянут вниз у самого начала: `LazyColumn` держит на месте строку с тем же ключом, и подгруженное встаёт выше. Подгрузка вперёд — когда до конца пять строк; обе срабатывают один раз на каждое «доехали до края» (`distinctUntilChanged`), поэтому пустые недели не грузятся по кругу.
- **Клетка месяца** — одна запись для TalkBack («вт 20.10, 10 тренировок», `clearAndSetSemantics`), а число и точки тесты читают из `MonthSummary`, как блоки сетки из `CalendarBlocks`.

**Тесты:** `CalendarMonthTest` — страницы с 1970 г. и последний день месяца (февраль високосного года), **строки октября 2026 как в макете (28.09–01.11)**, февраль 2027 — четыре строки, март 2026 — шесть, тот же день после листания (31.10 → 30.11, в месяце сегодня — сегодня), **число без отменённой и точки по частоте и порядку дня**, одинаковые на вид точки сливаются; `CalendarFormatTest` — строки макета «Месяц»; `CalendarUiTest` — **месяц: число без отмены и дежурства, точки цветом места и оттенком, строки по времени («· со списанием», «· 30 мин», «ББ · до 15:00»), нажатие на день и на заголовок → «День»**; **день, выбранный в месяце, — первая колонка «3 дней» и выбранный день «Дня»** (проверка шага), свайп месяца выбирает тот же день, день соседнего месяца листает на него, «Сегодня»; месяц на сложенном и разложенном (список справа, после сложения — тот же день); «Список» с выбранного дня без пустых дней, подгрузка раньше потягиванием, мини-календарь и «Сегодня» в нём, нажатие на строку — форма; мини-календарь в «Дне» и «Месяце».

**Решения** (внесены в ТЗ 5.3, план, README макетов календаря):

- **Точки — пары «цвет места × оттенок типа», а не типы:** с шага 1.13в цвет у места, и точка выглядит как блок — заливка оттенком, кольцо цвета места (как `ShadeDot` на чипах типов). Одинаковые на вид сливаются, поровну — в порядке дня. Так в месяце видно и бассейн, и что за день (светлые — ПТ, тёмные — группы).
- **Дежурство в числе не считается и точек не даёт** — как в макете (на вт 20.10 — «10», хотя дежурство в списке есть): в календаре это зона, а не тренировка. В списке дня оно строкой «Дежурство / ББ · до 15:00»; запреты в списке не показываются.
- **Длительность в строке — только если не 50 минут** («Грудничковое · ДБ · 30 мин», как в макете): строка показывает лишь начало, а 50 минут — обычные.
- **Нажатие на заголовок дня в «Месяце» и «Списке» открывает его в «Дне»** — как день над колонками «Нескольких дней» (1.12). Нажатие на клетку месяца только выбирает день.
- **Свайп месяца выбирает тот же день** (31.10 → 30.11), в месяце сегодняшнего дня — сегодня; день соседнего месяца в первой или последней строке листает на его месяц.
- **«Список» — с выбранного дня**, на восемь недель вперёд с подгрузкой по четыре недели в обе стороны; первый видимый день становится выбранным только после того, как тренер листал сам — иначе пустое воскресенье «уезжало» бы на понедельник.
- **Мини-календарь — выпадающий месяц под «Октябрь 2026 ▾»**, всегда шесть строк, без чисел тренировок: он только переносит к дате, а нагрузку дней показывает «Месяц».
- **На разложенном:** месяц слева на всю высоту, список дня справа 360 dp; «Список» по центру, не шире 640 dp.

**Проверено:** контраст кольца точки (насыщенный цвет места) — скриптом по 16 цветам: на фоне сетки месяца не ниже 3,6 : 1 в светлой теме и 5,6 : 1 в тёмной, на плашке выбранного дня — 3,0 и 4,8 (зелёный в светлой теме — ровно на пороге 3 : 1 для графики). Сборка 61 упала на четырёх тестах месяца из 100: метка теста у клетки стояла в цепочке правее `clearAndSetSemantics`, а он стирает и то, что правее него на том же узле, — метку перенесли левее. Сборка 62 — один тест: нажатая мышью теста клетка соседнего месяца остаётся в фокусе, и пролистанная страница держит её за краем экрана — тест смотрит на клетку на экране (касание на телефоне фокус не ставит). Сборка 63 зелёная: 237 + 71 + 100 тестов (и 1 у сервера), lint — прежние 2 предупреждения (OldTargetApi, DataExtractionRules), схема базы совпадает, APK 0.1.63. Работа шага шла в ветке `step-1.12a`.

**Проверить на телефоне (Дмитрий):**

1. Поставить APK из релиза «Последняя сборка» поверх прежнего, открыть «Календарь».
2. **«День ▾» → «Месяц»:** сетка месяца, в днях — число тренировок и точки: синие — ББ, розовые — ДБ, светлая — ПТ, тёмная — группа. Удобно ли различать точки на ходу и в тёмной теме.
3. Нажать на день — под сеткой его тренировки; у отменённой со списанием — «со списанием» и «₽», у грудничкового — «30 мин», дежурство — «ББ · до 15:00». Нажать на строку — форма тренировки.
4. **Проверка шага:** выбрать день в месяце → «Месяц ▾» → «День» (или «3 дня») — открывается выбранный день. Нажатие на заголовок дня под сеткой — тоже «День».
5. Свайп по месяцу — соседний месяц, выбран тот же день; нажатие на серое число соседнего месяца — его месяц. «Сегодня» — сегодня.
6. **Разложить Fold** в «Месяце» — свой вид разложенного с тем же днём; выбрать там «Месяц» — сетка слева, список дня справа.
7. **«Список»:** тренировки по дням с выбранного, пустые дни пропущены; прокрутка вниз подгружает дальше; потянуть вниз в самом начале — подгружаются прошлые недели.
8. **Нажать на «Октябрь 2026 ▾»** — мини-календарь; стрелки и свайп листают месяцы; нажатие на день — он открывается в текущем виде.
9. Удобно ли: точки вместо цветов типов, строки списка, где мини-календарь.

## Шаг 1.13в подробно

**Почему шаг:** после проверки 1.13 на телефоне Дмитрий попросил четыре вещи, которых в плане не было: красить по месту (по цвету он сразу видит, в каком бассейне работать — так было в его календаре), не подставлять в «Новый клиент» прошлого клиента, при удержании сначала тащить пунктирный блок и только потом открывать форму, листать неделями по строке дней. Цвет по месту Дмитрий выбрал вместе с типом: «все тренировки в ББ синие, а типы — разными оттенками».

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../reference/Reference.kt` | `PlaceDraft.color`, `TypeDraft.shade` (вместо `color`); `SHADES` 1–4, места по умолчанию с цветами, оттенки типов по умолчанию; `newPlace`, `newType(usedShades)`, `sameColor` — у мест; `defaultShade` и `defaultPlaceColors` — для перехода базы и импорта |
| `.../format/TypeFormat.kt` | `shade` («Светлый», «Средний», «Яркий», «Тёмный»), `shadeSamples` — подписи образцов в форме места, `sameShade` — «Такой же оттенок у типа «Группа»» |
| `.../calendar/CalendarDrag.kt` | `weekSwipe` — свайп по строке дней: ±7 дней от 48 dp |
| `.../training/TrainingForm.kt` | `FormType.shade` вместо цвета |
| `shared/data/.../db/Migrations.kt` | `Migration1To2`: `location.color`, `training_type.shade`, удаление `training_type.color`; цвета мест и оттенки — правилами домена |
| `.../db/PersonalkaDatabase.kt`, `entity/ReferenceEntities.kt` | Версия 2, `addMigrations` в `buildPersonalka`; поля `color` и `shade` |
| `.../calendar/CalendarRepository.kt` | `CalendarTraining.color` — цвет места, `shade` — оттенок типа; дежурство — цвета своего места |
| `.../settings/SettingsRepository.kt`, `training/TrainingRepository.kt` | Цвет места пишется и читается; `FormPlace.color`, `FormType.shade` |
| `shared/ui/.../theme/Color.kt` | `PlaceColor` (16 цветов: полоса, текст, четыре оттенка), `PlaceTone.block(shade)`, `Shade` и `PlaceColor.shade(...)`, `dutyFill` по месту; `TypeColor` больше нет |
| `.../setup/PlaceColors.kt` | `ColorPalette` (переехала из конструктора типа), `ShadePicker`, `BlockSample`, `SampleCard`, метки `colorTag` и `shadeTag` |
| `.../setup/PlaceEditor.kt`, `TypeEditor.kt`, `FirstRun.kt`, `settings/SettingsScreens.kt` | Палитра и образцы в форме места; оттенок и образцы по местам в конструкторе типа; подложка цвета места и точки оттенков в списках; чипы мест первого запуска с точкой цвета |
| `.../components/Controls.kt` | `ShadeDot` — точка оттенка с кольцом цвета полосы; `ChoiceChip(dot: Shade?)` |
| `.../calendar/DayGrid.kt` | Блок — цвет места оттенком типа; удержание на пустом месте — `DragState.create`, пунктирный блок `drawNewBlock` в `DragLayer`, отпускание — `onCreate`; `newDuration` — длина блока |
| `.../calendar/CalendarScreen.kt`, `CalendarHeader.kt` | `newDuration` — у первого типа формы; `weekSwipe` на строке недели (с въездом новой недели) и строке дней над колонками, метка `DAYS_ROW_TAG` |
| `.../clients/ClientsScreen.kt` | `ForgetClosed` — экран, ушедший из стопки, забывает введённое |

**Как устроено:**

- **Оттенки посчитаны, а не подобраны на глаз:** в OKLCH по тону полосы палитры 0.2, четыре ступени светлоты с растущей насыщенностью; текст блока — тёмный (светлый в тёмной теме) тон того же цвета. Скрипт и тест темы: текст на любом оттенке не ниже 5,5 : 1, соседние оттенки различимы, полосы не ниже 3 : 1. Таблица — в README дизайн-системы, «Оттенки мест».
- **Переход базы — ручной `Migration(1, 2)`:** `ALTER TABLE … ADD COLUMN` с умолчанием, цвета и оттенки — запросами по правилам `shared/domain`, `DROP COLUMN color` (SQLite в приложении свой, 3.35+). Room сверяет таблицы с сущностями после перехода; умолчания в базе у сущностей не объявлены — Room их тогда не сверяет. Тест `MigrationTest` строит файл версии 1 по `schemas/…/1.json`, открывает его версией 2 и смотрит цвета, оттенки и что столбца `color` у типа нет.
- **Пунктирный блок — тот же перенос, что у тренировки:** `DragState.create` держит «новую тренировку» без клиентов длиной как у первого типа формы; цель, автопрокрутка, смена дня у края и соседняя колонка — общие с переносом. Отпускание вызывает `onCreate(день, время)`; без движения — время под пальцем, как раньше. Число нажатий 10.7 не меняется.
- **Свайп неделей** разбирает `detectHorizontalDragGestures` над строкой: короткое движение нажатию на день не мешает; день меняется листанием на 7 страниц.
- **Форма клиента:** состояние экранов «Клиентов» хранит `SaveableStateHolder` по маршруту (чтобы «Назад» возвращал карточку на той же вкладке), а маршрут «client/new» у всех новых клиентов один — после сохранения форма открывалась с прежними полями. Теперь состояние маршрута удаляется, когда он уходит из стопки.

**Решения** (внесены в ТЗ 3.3, 5.3, 5.16, 10.5, план, README дизайн-системы):

- **Цвет у места, оттенок 1–4 у типа** (Дмитрий, 23.10.2026). Умолчания: ББ синий, ДБ розовый, Зал коричневый; ПТ 1, Сплит 2, Мини-группа 3, Группа 4, СПТ 3, Грудничковое 2, Гидро 3, Кинезио 2. Типы с одним оттенком различаются надписью — конструктор подсказывает «Такой же оттенок у типа …». Своего цвета у типа больше нет.
- **Дежурство** — заливка цвета своего места (было — сланцевый цвет типа «Дежурство»); оттенка у дежурства нет, в конструкторе поля нет.
- **Точки на чипах типов и в списках** — цвет места оттенком типа с кольцом цвета полосы: светлый оттенок без кольца на светлом фоне не виден.
- **Пунктирный блок** — пунктир 2 dp цвета текста на фоне карточек, длина — у типа, который форма подставит первым; описание для TalkBack «Место новой тренировки».
- **Свайп неделями — и в «Нескольких днях»** по строке над колонками: тот же жест в обоих видах.

**Проверено:** оттенки — скриптом шага (контраст текста и полос, различие соседних оттенков во всех 16 цветах обеих тем) и тестом темы; SQL перехода — на SQLite 3.45 до push. Сборка 58 в ветке `step-1.13v` зелёная с первого раза: 231 + 71 + 95 тестов (и 1 у сервера), lint — прежние 2 предупреждения (OldTargetApi, DataExtractionRules), схема версии 2 записана сборкой в `shared/data/schemas`. Новые тесты: `MigrationTest` — файл версии 1 открывается версией 2 с цветами мест (ДБ розовый, ББ синий, своё место — красный) и оттенками типов, столбца `color` у типа нет; `ThemeContrastTest` — 16 цветов × 4 оттенка × 2 темы; `ReferenceRulesTest` — умолчания, оттенки, подписи; `CalendarDragTest` — свайп неделей; `CalendarUiTest` — пунктирный блок тащится и открывает форму на 18:30, свайп по строке недели и строке «3 дней»; `ClientsUiTest` — второй новый клиент пустой; `SettingsUiTest` — цвет места с предупреждением; `FirstRunUiTest` — оттенок и образцы.

**Проверить на телефоне (Дмитрий):**

1. Поставить APK из релиза «Последняя сборка» **поверх прежнего** — данные должны остаться (это первый переход базы на новую версию).
2. **Календарь:** тренировки ББ синие, ДБ розовые, Зал коричневый; ПТ светлее, сплит и мини-группа темнее, группа — самая тёмная. Удобно ли различать на ходу, особенно в тёмной теме.
3. **Настройки → Места и типы:** у мест — подложка своего цвета. Открыть место → палитра и четыре образца с типами; сменить цвет — календарь перекрасится. Открыть тип → «Оттенок» и образцы в каждом месте.
4. **Удержать палец на пустом месте** → появился пунктирный блок с подсказкой; повести вверх-вниз и к краю (в «Дне» — соседний день через 0,6 с) → отпустить → форма с этим днём и временем. Удержать и отпустить без движения — форма сразу, как раньше.
5. **Свайп по строке пн–вс** влево и вправо — неделя вперёд и назад, тот же день недели; нажатие на день — как раньше. В «3 днях» — свайп по строке над колонками.
6. **Клиенты → «+»** → создать клиента → «Назад» → «+» ещё раз — форма пустая.

## Шаг 1.13 подробно

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../domain/training/TrainingForm.kt` | `TrainingDraft` (что выбрано в форме), `Repeat`, `FormType`, `FormField`; `TrainingFormRules`: `typeOrder` (последний первым), `clientLimit` и `toggleClient` (ПТ — один, сплит — два, третий встаёт вторым), `withType`, `nearestFreeHour`, `problems` — ошибки словами тренера |
| `.../domain/format/TrainingFormat.kt` | Заголовки, «Вставить скопированную», «до — бессрочно», `seriesRepeat`; вопрос для серии — `series`, `changes`, `scopeQuestion`, `onlyThis`; сообщения `created`, `createdSeries`, `SAVED`, `SAVED_FOLLOWING`; окно запрета на серию — `batchConflict` |
| `shared/data/.../data/training/TrainingRepository.kt` | `form()` — типы, места, клиенты, группы, недавние, последнее место типа, родственники; `suggestStart`; `stored(id)`; `create` и `update` → `SaveResult` (`Saved` с `Undo`, `AskScope`, `Confirm`, `Invalid`); `undo`; `extendSeries` |
| `.../data/series/SeriesWriter.kt` | `Recorder` — пишет тренировки, участия, серии с клиентами и отложенные планы, запоминая, какими записи были; `write(SeriesChanges)` — изменения серий в базу с флагом «поверх запрета»; `Undo` и `restore` — «Отменить» для любого сохранения |
| `.../data/calendar/CalendarRepository.kt` | `forms` — форма тренировки; `move(id, start, confirmed, scope)` идёт через `forms.update` и отвечает `MoveResult.AskScope` у тренировки серии; `undoMove(Undo)`; `MoveUndo` больше нет |
| `.../data/db/dao/*.kt` | Новые запросы: последние созданные тренировки и их участия, тренировки серий с даты, серии и их клиенты разово, участия и клиенты серии вместе с удалёнными (для «Отменить»), все связи клиентов. Таблицы не менялись — схема та же |
| `shared/ui/.../ui/training/TrainingForm.kt` | `TrainingFormSheet` — нижняя панель почти во весь экран; `TrainingFormKey` — что открыто (новая на время, на ближайший час или изменение); `People` — клиенты по типу, поиск, «Новый клиент «…»»; `RepeatChoice`; окна формы строкой (`Panels`) и черновик через `DraftSaver` — переживают пересоздание окна и сложение |
| `.../ui/training/FormPanels.kt` | `ScopePanel` (макет «Изменение тренировки серии»), `ConflictPanel` (переехал из календаря), `DatePickerPanel` и `TimePickerPanel` — календарь и циферблат Material в своей карточке |
| `.../ui/App.kt`, `.../screens/SectionScreens.kt` | Форма поверх оболочки; «+» → новая тренировка; «Назад» закрывает форму; продление серий при открытии и смене дня; календарь открывает форму по удержанию, меню и нажатию на блок |
| `.../ui/calendar/CalendarScreen.kt`, `CalendarHeader.kt` | Вопрос для серии при переносе (`askKey`), ответ едет в окно запрета; «Пример дня» — флажок в меню вида |
| `.../ui/components/Controls.kt`, `.../icons/PIcons.kt` | У `Field` — `placeholder` и многострочный ввод; у `ChoiceChip` — `fill` (дни недели во всю ширину, без галочки); значок `Schedule` |
| Тесты | `TrainingFormTest` (8), `TrainingFormatTest` (4); `TrainingRepositoryTest` (15), `CalendarRepositoryTest` — перенос серии спрашивает; `TrainingFormUiTest` (8), `CalendarUiTest` и `ShellUiTest` — «+» открывает форму, пример дня — в меню вида |

**Как устроено:**

- **Сохранение — в несколько заходов, как перенос в 1.11:** ответ, которого ещё нет, возвращается без записи (`AskScope`, потом `Confirm`), форма показывает окно и вызывает то же сохранение с ответом. Поэтому «Отмена» в любом окне ничего не пишет.
- **Перенос в календаре — то же изменение, что и форма:** `move` берёт тренировку как черновик формы с новым временем и вызывает `forms.update` без проверки полей (у старых записей бывают тренировки без клиентов). Вопрос для серии, окно запрета и «Отменить» — общие.
- **«Отменить» — снимок до записи:** `Recorder` перед первой правкой каждой записи запоминает её (тренировку, её участия, серию и её клиентов, отложенный план), созданное помечает. `restore` возвращает записи новой версией (для синхронизации это ещё одно изменение) и мягко удаляет созданное. Так «Отменить» работает одинаково для одной тренировки, новой серии и «Эту и следующие».
- **Порядок клиентов** задаётся моментом записи участия (`now + i`): «Петров / Сидоров» в блоке — в порядке выбора в форме. Так же — клиенты серии.
- **Форма на одном месте дерева над оболочкой:** черновик и открытые окна — `rememberSaveable` строками, ширина Fold меняет только ширину панели (на разложенном — до 600 dp по центру).

**Тесты:** `TrainingFormTest` — последний тип первым, выбор клиентов по виду, смена типа, **ближайший свободный час как в макете (20:00–20:50)**, завтра и конец работы 00:00, обязательные поля, длительность, 24:00, повтор, проведённая не уходит в будущее; `TrainingFormatTest` — строки макета «Изменение тренировки серии», сообщения, окно запрета на серию; `TrainingRepositoryTest` — данные формы, создание с планом и «Отменить», порядок клиентов сплита, обязательные поля, **серия на 8 недель (17 тренировок по вт 15.12)** и до даты, окно запрета (одно и «9 из 9 тренировок»), группа с составом на дату, правка разовой, **вопрос и «Только эту»**, **«Эту и следующие»** с «Отменить», прошлое без вопроса, разовая стала серией, продление один раз, ближайший час; `TrainingFormUiTest` — **создание за 3 нажатия** и «Отменить», **смена типа — четвёртое**, ошибка под полем, новый клиент и похожий, **серия и «Эту и следующие» после вопроса**, окно запрета с треугольником, «Вставить скопированную», форма переживает разложение.

**Решения** (внесены в ТЗ 5.5, 5.9, план):

- **Шаг 1.13 разделён:** здесь — форма тренировки, серии, вопрос и запреты; **дежурство и запрет** (переключатель, их формы, «Изменить» в окне зоны) — шаг **1.13а**; **«+ Тренировка» и «Расписание» в карточке клиента** (ТЗ 5.9 относил их к 1.13, поправлено) — шаг **1.13б**. Иначе шаг выходил больше 30 файлов при норме 10–15. До 1.13а переключателя нет: выключенное не показывается (10.7).
- **Нажатие на тренировку до карточки (1.14) открывает её форму** — иначе изменить тренировку и проверить вопрос для серии на телефоне негде.
- **Повтор тренировки серии в форме изменения не меняется** — только строкой «Каждый вт и чт · бессрочно»: время и день всех следующих меняет «Эту и следующие», дни и конец серии — «Изменить с даты…» и «Завершить» в карточке клиента (5.9). Разовая с «Каждую неделю» становится первой тренировкой новой серии.
- **Вопроса нет, когда «Эту и следующие» невозможно** (прошлая тренировка или перенос в прошлое) — меняется только эта, без лишнего нажатия.
- **«Отменить» и после создания, и после изменения** — по 5.20 «действие сохраняется сразу, а «Отменить» выполняет обратное».
- **Ближайший свободный час** — целый час, где тренировка нужной длительности не задевает другие (дежурства не мешают), в часы работы; иначе завтра.
- **Нажатие мимо формы её не закрывает:** недописанное не должно теряться от случайного касания; закрывают «✕» и «Назад».
- **«Проводим / числится на» — с совместным ведением (этап 3)**, до него — из группы. **Микрофон в поле плана** — с голосовым вводом дневника (2.1).
- **Пример дня — флажок в меню вида** до 1.13а: «+» теперь открывает форму, а дежурство и запрет без примера пока не увидеть.

**Проверено:** до push — тесты `shared/domain` локально (компилятор Kotlin 2.4.21 с GitHub, kotlinx-datetime и JUnit с Maven Central — он из сессии открыт, Google Maven — нет), 229 из 229; `shared/data` с тестами — компиляция на заглушках Room (заглушки в папке сессии, в репозиторий не входят). Первая полная сборка (54) упала на четырёх новых тестах экрана из 92: у чипа метка теста стоит на зоне нажатия, а «выбран» — на самом чипе внутри; тесты теперь смотрят на чип (`onChild()`), код формы не менялся. Сборка 55 в Actions зелёная: 229 + 69 + 92 теста (и 1 у сервера), lint — прежние 2 предупреждения (OldTargetApi, DataExtractionRules), схема базы совпадает, APK 0.1.55. Работа шага шла в ветке сессии `claude/epic-galileo-cvbwal`.

**Проверить на телефоне (Дмитрий):**

1. Поставить APK из релиза «Последняя сборка» поверх прежнего, открыть «Календарь».
2. **Удержать палец на пустом месте** около 17:20 — снизу почти во весь экран форма «Новая тренировка» на 17:15–18:05, тип и место подставлены. Если клиентов ещё нет — вписать в поиск «Фамилия Имя» и нажать «Новый клиент «…»». «Сохранить» — блок на 17:15 и «Создано: …» с «Отменить».
3. **Проверка шага:** ещё раз удержать палец на пустом месте → нажать клиента в чипах над поиском → «Сохранить» — три нажатия; со сменой типа — четыре.
4. **«+»** на «Главной» и в «Календаре» — форма на ближайший свободный час.
5. **Серия:** в форме «Каждую неделю» — отмечен день даты, можно добавить дни и «до даты». «Сохранить» — «Создано: каждый …», тренировки на 8 недель вперёд.
6. **Нажать на тренировку серии** — «Изменить тренировку», повтор строкой. Сменить время или место → «Сохранить» → окно «Изменить тренировку серии?»: «Только эту — …», «Эту и следующие», «Вернуться к правке». Проверить оба ответа и «Отменить».
7. **Потянуть тренировку серии** в календаре — то же окно «Перенести тренировку серии?».
8. **Запрет:** включить «Пример дня» в меню вида — его запрет только в памяти; настоящий запрет появится с формой в 1.13а. Пока окно «Поставить всё равно?» проверяется только тестами.
9. Удержать блок → «Копировать» → «+» → «Вставить скопированную» — клиент, тип, место и длительность как у скопированной.
10. Разложить Fold с открытой формой — всё выбранное и недописанное на месте.
11. Удобно ли: высота панели, порядок полей, выбор даты и времени (календарь и циферблат Material), где «Вставить скопированную».

**Отложено по плану:** дежурство и запрет — 1.13а; «+ Тренировка», вкладка «Расписание», «Изменить с даты…» и «Завершить» в карточке клиента (по ТЗ 5.9 — шаг 1.13) — 1.13б; карточка тренировки, «Удалить» и отмена — 1.14; голосовой ввод плана — 2.1; фоновое продление серий раз в сутки — 2.5; «Проводим / числится на» — этап 3.

## Шаг 1.12 подробно

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../domain/calendar/CalendarView.kt` | `CalendarView` (`Day`, `Days(count)`, `columns`, `code` — как хранится); `CalendarViews.options(wide)` — на сложенном «День» и «3 дня», на разложенном ещё 5 и 7; `default(wide, weekViewDays)`; `parse(code, wide)` — чужой для этого состояния вид не берётся |
| `.../domain/format/CalendarFormat.kt` | `view` — «День», «3 дня», «5 дней»; `ALL_PLACES` — «Все места», `ALL` — «Все» |
| `shared/data/.../data/calendar/CalendarRepository.kt` | `CalendarZone.placeId` (для фильтра; `duty(...)` получил `placeId`); `CalendarPlace` и `places` — действующие места в порядке тренера; `weekViewDays` из настроек |
| `.../data/prefs/DevicePrefs.kt`, `DevicePrefsAndroid.kt` | `string` / `boolean` и ключи `CALENDAR_VIEW_FOLDED`, `CALENDAR_VIEW_WIDE`, `CALENDAR_SHOW_CANCELLED` |
| `shared/ui/.../ui/calendar/DayGrid.kt` | Параметр `columns`: `PageSize.Fixed` и бросок до `columns` дней (`PagerSnapDistance.atMost`); `columnStart(page)` и `pageAt(x)` — колонка по положению листания; цель переноса в «Нескольких днях» — колонка под пальцем, листание у края — только при `columns == 1`; `DragLayer` ведёт блок в колонку цели; меню — у колонки своей тренировки; линия между колонками (`divider`) |
| `.../ui/calendar/CalendarHeader.kt` | Новый: `CalendarHeader` (месяц, чипы мест на разложенном, «Сегодня», меню вида с флажком «Показывать отменённые», кнопка мест на сложенном), `HeaderMenu`, `MenuToggle`; `DaysHeader` — строка дней, подписи ставятся при раскладке по положению листания; метки `CALENDAR_VIEW_TAG`, `CALENDAR_PLACE_TAG`, `dayHeaderTag` |
| `.../ui/calendar/CalendarScreen.kt` | Вид по `LocalWide` из `DevicePrefs`, `select`; фильтр мест (`rememberSaveable`) и показ отменённых в `itemsOf` / `zonesOf`; часы сетки по всем видимым дням; «+N» и окно зоны — из любой видимой колонки |
| `.../ui/calendar/CalendarSample.kt` | Дежурство примера с `placeId`; `isSamplePlace` — пример фильтруется по короткому имени места |
| `.../ui/clients/ClientList.kt`, `.../ui/icons/PIcons.kt` | `MenuChoice` — общий (`internal`); значок `ArrowDropDown` |
| Тесты | `CalendarViewTest` (domain), `CalendarFormatTest` (+1); `CalendarRepositoryTest` (+2 и место зон); `CalendarUiTest` — тест разложения переписан, +3 |

**Как устроено:**

- **«Несколько дней» — та же сетка и то же листание, что «День».** Страница `HorizontalPager` — один день; в «Нескольких днях» у страницы фиксированная ширина колонки, и видно 3, 5 или 7 страниц. Поэтому выбранный день — первая колонка, при смене вида и при сложении Fold он не теряется, а все жесты, прокрутка и масштаб общие. Номер страницы по-прежнему день от 1970 г.
- **Колонка под пальцем — по положению листания:** `pageAt(x) = ⌊x / колонка + currentPage + currentPageOffsetFraction⌋`, левый край — `columnStart(page)`. Читаются в обработчике жеста и при раскладке, поэтому верны и тогда, когда палец остановил листание посреди дня.
- **Строка дней не пересобирается при свайпе:** подписи собраны на ширину экрана с запасом в обе стороны, а сдвигаются при раскладке по тому же положению листания, что и колонки.
- **Вид читается из `DevicePrefs` при сборке экрана** (`SharedPreferences` уже в памяти), ключ — по `LocalWide`: сложение просто берёт другой ключ, а сетка, листание и масштаб остаются на месте дерева.

**Тесты:** `CalendarViewTest` (3) — по умолчанию по Fold и `week_view_days` (неверное — 3), варианты переключателя, «7 дней» с разложенного не открываются на сложенном; `CalendarFormatTest` (+1) — «3 дня», «5 дней»; `CalendarRepositoryTest` (+2) — `weekViewDays` из настроек, места фильтра в порядке тренера без архивных, место у дежурства и запрета; `CalendarUiTest` (+3, один переписан) — **вид для каждого состояния Fold** (сложенный «День» → разложенный «3 дня» с того же четверга и той же прокруткой, колонки и блоки по ширине → «5 дней» → сложили — «День», разложили — «5 дней»), **«3 дня» на сложенном**: колонки (412 − 48) / 3, строка дней вместо недели, **перенос в соседнюю колонку на среду 17:15** с подсказкой и записью в базу, нажатие на день над колонкой — «День»; фильтр мест: «Детский бассейн» — тренировка и запрет ДБ, «Большой бассейн» — запрет ДБ скрыт, после разложения тот же фильтр чипом, «Все» возвращает всё; «Показывать отменённые» выключается и включается, выбор в `DevicePrefs`.

**Решения** (внесены в ТЗ 5.3, 5.16, план, README макетов календаря):

- **Шаг 1.12 разделён:** здесь — «Несколько дней», переключатель вида, фильтр мест, показ отменённых; «Месяц», «Список» и мини-календарь (у них общая сетка месяца) — шаг **1.12а**. Иначе шаг выходил около 25 файлов при норме 10–15. До 1.12а в переключателе их нет, месяц в шапке — без «▾» (10.7).
- **5 и 7 дней — только на разложенном:** колонка 50–70 dp на сложенном не вмещает ни имени, ни места.
- **«Дней в разложенном виде» и «Показывать отменённые» — в шапке, а не в настройках** (ТЗ 5.16 поправлен): число дней выбирается прямо в переключателе вида и запоминается вместе с ним, флажок отменённых — в меню вида. Оба — на этом телефоне (`DevicePrefs`), без новой версии базы. Поле `week_view_days` осталось видом разложенного экрана до первого выбора.
- **Фильтр мест не запоминается между запусками** (переживает сложение, но не перезапуск): забытый фильтр не должен «прятать» тренировки. На сложенном — кнопка со списком полных названий, на разложенном — чипы (больше четырёх мест — кнопка). Одно действующее место — фильтра нет.
- **Нажатие на день над колонкой открывает его в «Дне»** — как в Google Календаре; макет этого не показывает.
- **Приглушение прошлого — как в «Дне»:** прошедший день в колонке приглушён целиком, линия «сейчас» — только в колонке сегодняшнего дня (README макетов).

**Проверено:** до push — тесты `shared/domain` локально (компилятор Kotlin 2.4.21 с GitHub, заглушка kotlinx-datetime поверх `java.time` и JUnit 4 из Gradle образа в папке сессии, в репозиторий не входят), 217 из 217. Сборка 51 в Actions зелёная с первого раза: 217 + 54 + 84 теста (и 1 у сервера), lint — прежние 2 предупреждения (OldTargetApi, DataExtractionRules), схема базы совпадает, APK 0.1.51. Работа шага шла в ветке сессии `claude/gracious-ride-p6dcjj`.

**Проверить на телефоне (Дмитрий):**

1. Поставить APK из релиза «Последняя сборка» поверх прежнего, открыть «Календарь» на сложенном — как раньше «День»; в шапке «День ▾» и «Все места ▾».
2. «+» → «Показать пример». **«День ▾» → «3 дня»:** три колонки, над ними «вт 20 / ср 21 / чт 22», сегодня — в оранжевом кружке, между колонками тонкие линии; свайп сдвигает на день, резкий бросок — до трёх дней.
3. **Удержать блок и повести в соседнюю колонку** — подсказка показывает новый день, отпустить — «Перенесено на …», «Отменить» возвращает.
4. **Разложить Fold** — «3 дня» (по умолчанию), места чипами «Все / ББ / ДБ / Зал». Выбрать «5 дней» или «7 дней». **Сложить** — снова тот вид, что был на сложенном; **разложить** — тот, что выбран на разложенном. Закрыть приложение и открыть — виды те же.
5. **Фильтр мест:** «ДБ» — остаются тренировки и запрет детского бассейна, дежурство ББ пропадает; «Все» — всё вернулось.
6. **«Показывать отменённые»** в меню вида — отменённая (серая, зачёркнутая) пропадает и возвращается.
7. Нажать на день над колонкой — открывается этот день в виде «День».
8. Удобно ли: колонки «3 дня» на сложенном (имена обрезаются, как в макете), «7 дней» на разложенном, место флажка «Показывать отменённые» в меню вида.

**Отложено по плану:** «Месяц», «Список», мини-календарь — 1.12а; раздел «Календарь» в настройках (часы работы, шаг перетаскивания) — открытый вопрос.

## Шаг 1.11 подробно

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../domain/calendar/CalendarDrag.kt` | Константы жестов (400 мс, 8 dp, 600 мс, края 32 и 48 dp, 480 dp/с, шаг 15); `createMinute` — вниз до шага; `moveMinute` — к ближайшему шагу, у старого начала — прежнее, в пределах суток; `autoScroll`, `side`; `problem` — `MoveProblem.CANCELLED` / `MARKED_IN_FUTURE` |
| `.../domain/format/CalendarFormat.kt`, `ZoneFormat.kt` | `at` — «вт 22.10, 17:15», `dragHint` — «Вт 22.10 · 17:15–18:15», `moved` — «Перенесено на …»; `conflict` — «Детский бассейн 17:00–18:00: групповая тренировка», `CONFLICT_QUESTION`, `CONFLICT_PLACE`, `CONFLICT_CANCEL` |
| `shared/data/.../data/calendar/CalendarRepository.kt` | `CalendarTraining.marked`; `dragStep`; `move(id, start, confirmed)` → `MoveResult` (`Moved` с `MoveUndo`, `Confirm` со строками окна, `Refused`); `undoMove`; `copy` и `copied` (`TrainingCopy` — для «Вставить скопированную», 1.13) |
| `.../data/series/SeriesEntities.kt` | `SeriesEntity.toSeries(clientIds)` — серия для `SeriesRules` (пригодится форме серии 1.13) |
| `shared/ui/.../ui/calendar/DayGrid.kt` | `holdAndDrag` — жест на всю сетку в проходе `Initial`: первые 400 мс ничей, потом поглощается; `DragState` (кто под пальцем, сдвиг, край), `DragTarget` (день и минута, `derivedStateOf` — меняется раз в шаг); `DragLayer` — поднятый блок с тенью и подсказка, положение читается при раскладке; в `DayColumn` — `ghostId` (призрак) и `selectedId` (обводка); место для меню под блоком |
| `.../ui/calendar/CalendarScreen.kt` | Меню `TrainingMenu` (общий `MenuAction` из карточки клиента), окно `ConflictPanel`, перенос `moveStored` / `moveSample`, сообщения; новые сохраняемые состояния: открытое меню, ждущий ответа перенос, переносы примера |
| `.../ui/calendar/CalendarSample.kt` | `day(date, moves, restrictionSkipped)` — перенесённые тренировки примера, значки «поверх запрета» и «слои» считаются по времени; `conflicts` — окно запрета для примера |
| `.../ui/icons/PIcons.kt` | `ContentCopy` |
| Тесты | `CalendarDragTest` (domain), `CalendarFormatTest`, `ZoneFormatTest` (+1 каждый); `CalendarRepositoryTest` (+6); `CalendarUiTest` (+7) |

**Как устроено:**

- **Жест разбирает вся сетка, а не колонка дня:** при листании дня колонка под пальцем меняется (страница `HorizontalPager`), а перетаскивание должно продолжаться. Обработчик стоит на `Row` сетки в проходе `Initial`, раньше прокрутки, листания и нажатия на блок: пока он не забрал жест (первые 400 мс), они работают как прежде; забрал — поглощает события, и они отменяются сами.
- **Автопрокрутка и листание у края идут и без движения пальца:** пока палец у края, обработчик ждёт события не дольше 16 мс и сам «тикает». Время жеста — свои часы из времени событий и этих тиков, поэтому в тестах всё управляется часами теста.
- **Перетаскивание не пересобирает экран на каждом движении:** новое время (`DragTarget`) — `derivedStateOf`, меняется раз в шаг; положение блока и подсказки читается при раскладке.
- **Перенос в базе — одна транзакция:** проверка проведённой, запреты того же места (`RestrictionRules.check`), флаг, у серии — `SeriesRules.changeOnlyThis`. Окно «Поставить всё равно?» — до записи: «Отмена» ничего не пишет, «Поставить» — тот же вызов с `confirmed`.

**Тесты:** `CalendarDragTest` (6) — **12:17 → 12:15**, шаги 5, 10, 30 и неверный, у старого начала 12:07 остаётся, не за полночь, создание вниз до шага, автопрокрутка и края, отменённая и проведённая в будущее; `CalendarFormatTest` (+1), `ZoneFormatTest` (+1); `CalendarRepositoryTest` (+6) — окно до записи и «Поставить» с флагом, «Отменить», другой день и место без окна, снятие флага, пропущенный день запрета, отменённая и проведённая не переносятся (в прошлое — можно), через полночь и удалённая, серия «Только эту» и её «Отменить», копия сплита и группы, шаг из настроек; `CalendarUiTest` (+7) — создание на 17:15 из 17:23, меню и «Копировать», **перетаскивание с подсказкой «Вт 20.10 · 17:15–18:05»** и «Отменить», **палец у правого края — среда 17:15**, окно запрета: «Отмена» и «Поставить», отменённая — меню без «Отменить» и не тащится, пример дня — перенос в памяти с окном запрета и «Отменить».

**Решения** (внесены в ТЗ 5.3, план, README макетов календаря):

- **Вопрос «Только эту / Эту и следующие» — в шаге 1.13.** Серии в базу пишет форма (1.13): до неё в календаре нет ни одной тренировки серии, и «Эту и следующие» нельзя ни проверить на телефоне, ни сделать без записи серий (`SeriesChanges` целиком, окно запретов на всю серию). Пока тренировка серии переносится «Только эту» — это один из ответов ТЗ 4.4, данные остаются верными. В плане строка 1.13 дополнена.
- **Привязка к шагу — абсолютная, с «мёртвой зоной» в полшага у старого начала:** блок встаёт на 12:00, 12:15…, но отпущенный на месте не меняет время, даже если было 12:07.
- **Проведённую нельзя унести в будущее** (позже «сейчас + 15 минут»), а в прошлое — можно: время задним числом исправляют так же. Отменённая не тащится, но меню у неё есть — без «Отменить».
- **Меню — под блоком (`DropdownMenu`), окно запрета — по центру:** меню привязано к блоку, как в макете; после сложения Fold оно открывается снова у того же блока (id меню сохраняется).
- **Пункты меню до своих шагов — сообщения**, как нажатие на блок в 1.9: «Новая тренировка на вт 20.10, 12:00 — в шаге 1.13», «Отмена тренировки — в шаге 1.14». «Копировать» работает уже сейчас: копия живёт, пока приложение открыто.
- **Шаг перетаскивания — из настроек тренера** (`dragStepMinutes`, по умолчанию 15). Экрана, где его менять (раздел «Календарь» в настройках, 5.16), пока нет — в плане у него нет своего шага; записано в «Открытые вопросы».
- **Пример дня переносится в памяти** и проверяет запрет так же, как настоящие тренировки; значки «поверх запрета» и «поверх дежурства» примера теперь считаются по времени.

**Проверено:** до push — тесты `shared/domain` локально (компилятор Kotlin 2.4.21 с GitHub, заглушка kotlinx-datetime поверх `java.time` в папке сессии, в репозиторий не входит), 213 из 213. Первая полная сборка (48) упала на двух тестах экранов из 81 — обе причины гонки с потоком базы: сообщение «Перенесено на …» проверялось раньше, чем пришло, а форма связи в `ClientsUiTest` (1.7) — раньше, чем база ответила (её соседний тест так же падал в 1.9). Тесты теперь ждут и сообщение, и форму. Итог в Actions: 213 + 52 + 81 тест, lint, схема базы совпадает. Работа шага шла в ветке сессии `claude/inspiring-planck-raq7d4`.

**Проверить на телефоне (Дмитрий):**

1. Поставить APK из релиза «Последняя сборка» поверх прежнего, «Календарь» → «+» → «Показать пример».
2. **Удержать палец на пустом месте** около 17:20 — короткая вибрация и сообщение «Новая тренировка на … 17:15 — в шаге 1.13» (время вниз до 15 минут).
3. **Удержать палец на блоке и отпустить, не двигая** — блок в чёрной рамке, под ним меню из трёх пунктов. «Копировать» — «Тренировка скопирована».
4. **Удержать блок Соколовой (15:00, ДБ) и повести вниз** — на старом месте пунктир, блок приподнят и прыгает по 15 минут, над ним подсказка «Вт … · 17:15–18:05». Отпустить на 17:15 — окно «Поставить всё равно?» с «Детский бассейн 17:00–18:00: групповая тренировка»; «Поставить» — блок на 17:15 с фиолетовым треугольником, внизу «Перенесено на …» с «Отменить» — вернуть.
5. **Проверка шага: перенос на другой день.** Потянуть блок и задержать палец у правого края экрана — через полсекунды откроется завтра; отпустить на нужном времени — тренировка там (сегодня её нет), «Отменить» возвращает.
6. Довести блок до нижнего или верхнего края — сетка прокручивается сама, тем быстрее, чем ближе к краю.
7. Двигать палец сразу, без удержания, — обычная прокрутка и листание дней, как раньше; короткое нажатие — «Карточка тренировки — в шаге 1.14».
8. Удобно ли: 400 мс до подъёма блока, 600 мс у края до смены дня, скорость автопрокрутки — сказать, если что-то слишком быстро или медленно.

**Отложено по плану:** вопрос для серии и «Вставить скопированную» — 1.13; «Отменить» из меню — карточка и отмена 1.14; перенос между колонками нескольких дней — 1.12; экран, где менять шаг перетаскивания, — без шага в плане (открытый вопрос).

## Шаг 1.10 подробно

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../domain/calendar/CalendarBadges.kt` | `CalendarBadge` (порядок важности), `BadgeFacts`, `CalendarBadges.of` (у отменённой — только «₽»), `visible` (один или два по высоте блока) |
| `.../domain/calendar/DayZones.kt` | `ZoneKind`, `ZoneSpan`, `ZonePlace`; `DayZoneRules.lanes` — порядок рисования и дорожки полосок, `at` — какая зона под пальцем |
| `.../domain/training/DiaryRules.kt` | `missing` — нет дневника: проведена, дневник включён, у типа ведётся факт, факт пуст (точка, «Нужно сделать», сводка) |
| `.../domain/format/ZoneFormat.kt` | «ДБ 17:00–18:00 — групповая тренировка», «ДБ · групповая тренировка», «ББ 11:00–15:00 — дежурство», «Дежурство · ББ», «Каждый вт и чт» / «Каждую ср» / «Только в этот день», «Запрет снят на вт 20.10», `inPhrase` |
| `shared/data/.../data/calendar/CalendarRepository.kt` | Теперь с `clock`. `CalendarTraining.badges`; `CalendarZone` (+ `restriction(hit, место)`, `duty(...)`); `zones(from, to)` — дежурства без отменённых и запреты дней; `skipRestrictionDay` / `unskipRestrictionDay` |
| `.../data/restrictions/RestrictionFlags.kt` | `toRestriction()`, `placement()` / `placed()` у тренировки, `recalcRestrictionFlags(now)` — пересчёт `over_restriction` будущих после любого изменения запретов (форма запрета 1.13 — через него же) |
| DAO | `ScheduleDao.observeBlocks`, `blocks`; `TrainingDao.trainingsAfter` (схема та же) |
| `shared/ui/.../ui/calendar/DayGrid.kt` | Слои `DayColumn`: фон → `drawZones` (заливка, штриховка `hatch`, полоски) → подписи зон → `drawLines` → блоки с `drawBadges` → «+N» → «сейчас». `ZoneInfo` и `BlockInfo.badges` в семантике `CalendarBlocks`; нажатие: блок → «+N» → зона |
| `.../ui/calendar/CalendarScreen.kt` | Загрузка зон трёх недель, дежурства расширяют сетку, `ZonePanel` с «Пропустить этот день» и «Отменить»; новые параметры `messages`, `scope` |
| `.../ui/calendar/CalendarSample.kt` | Пример дня: значки как в макете, дежурство ББ 11:00–15:00 и запрет ДБ 17:00–18:00; пропуск запрета примера — в памяти |
| `.../ui/icons/PIcons.kt` | `EventBusy` и значки блока `BadgeRuble`, `BadgeWarning`, `BadgeLayers`, `BadgeCheck` (толщина 600) |
| Тесты | `CalendarBadgesTest`, `DayZonesTest`, `ZoneFormatTest` (domain), `CalendarRepositoryTest` (data), `CalendarUiTest` (ui) |

**Как устроено:**

- **Зоны рисуются на том же Canvas, что и блоки,** между фоном и линиями сетки — прокрутка их тоже не перерисовывает. Штриховка — линии x + y = const от края колонки, поэтому соседние зоны продолжают друг друга. Подписи зон измеряются один раз, как строки блоков.
- **Значки считает слой данных** по базе и правилам: «₽» — участие `CANCELLED_CHARGED`, треугольник — `over_restriction`, точка — `DiaryRules.missing`, «слои» — `RestrictionRules.dutyOverlaps` с дежурствами тех же дней, галочка — `DONE`. Экран только берёт первые один или два.
- **«Пропустить этот день»** пишет дату в `skip_dates` запрета и в той же транзакции пересчитывает флаг будущих тренировок (4.5); «Отменить» убирает дату и снова пересчитывает. Повторное нажатие ничего не пишет.

**Тесты:** `CalendarBadgesTest` (5) — все значки по порядку, один и два по высоте, день из макета (у Орловой точка закрывает «слои»), отменённая — только «₽», правило «нет дневника»; `DayZonesTest` (3) — дежурство под запретом, пересекающиеся зоны на двух дорожках, нажатие на полоску и на видимую часть; `ZoneFormatTest` (3) — строки окна и подписи, причина со строчной, «Каждый / Каждую / Каждое» по первому дню; `CalendarRepositoryTest` (+4) — значки из статусов, флага, дневника и дежурства (в другом месте тоже), дневник выключен и отменённое дежурство; зоны дня и недели с пропущенным четвергом; **пропуск дня** снимает флаг сегодняшней, не трогает следующую неделю и прошлую, «Отменить» возвращает; пересчёт ставит флаг в своём месте и снимает в чужом и у дежурства; `CalendarUiTest` (+5) — **запрет под тренировкой** (та же высота, полоска цвета рамок, штриховка справа от блока, блок её закрывает — по картинке экрана), окно запрета, «Пропустить этот день» и «Отменить», дежурство — заливка, расширяет сетку, нажатие правее блока, значки по высоте, пример дня с зонами и значками.

**Решения** (внесены в ТЗ 5.3, 5.7, README макетов календаря):

- **Окно зоны — по центру,** как список «+N», а не нижняя панель макета: переживает сложение Fold и видно тестам.
- **«Изменить» не показывается** до формы запрета и дежурства (1.13): выключенное не показывается (10.7). У дежурства в окне пока нет кнопок — его действия появятся с карточкой тренировки (1.14).
- **«Пропустить этот день» — только сегодня и дальше:** прошлый день запрета уже ни на что не влияет.
- **Две дорожки полосок:** дежурство и запрет в одно время стоят рядом (0–4 и 4–8 dp), третья зона ложится на вторую дорожку.
- **Нажатие:** блок и «+N» важнее зоны; на полоске — её зона, правее — верхний слой (запрет над дежурством).
- **Дежурство расширяет сетку, запрет — нет:** запрет «весь день» не открывает ночь. Зоны видны во всех местах до фильтра мест (1.12).
- **У отменённой тренировки — только «₽»;** «₽» — если хоть у одного клиента отмена со списанием.
- **Дневник заполнен, если есть факт** (5.7): план пишут до занятия, поведение — по желанию. Это же правило — для «Нужно сделать» (1.16) и вечерней сводки.

**Проверено:** до push — тесты `shared/domain` локально (компилятор Kotlin 2.4.21 с GitHub, заглушка kotlinx-datetime поверх `java.time` в папке сессии, в репозиторий не входит), 205 из 205. Сборка в Actions с первого раза: 205 + 46 + 74 теста, lint — прежние 2 предупреждения, схема базы совпадает. Работа шага шла в ветке сессии `claude/wizardly-lovelace-s57hd2`.

**Проверить на телефоне (Дмитрий):**

1. Поставить APK из релиза «Последняя сборка» поверх прежнего, открыть «Календарь», «+» → «Показать пример».
2. **ББ 11:00–15:00 — серая заливка дежурства** с подписью «Дежурство · ББ» справа и сплошной полоской у левого края; тренировки 12:00 и 13:30 лежат поверх неё.
3. **ДБ 17:00–18:00 — штриховка запрета под тренировкой Орлова** (это проверка шага): штриховка видна справа от блока и на полоске у края, у Орлова — фиолетовый треугольник.
4. Значки: у Морозова — галочка, у Ковалёвых и Орловой — оранжевая точка, у Зайцевой (серой, зачёркнутой) — «₽», у Никитина — серые «слои». Щипком увеличить час — на блоке Морозова в 60+ dp помещается два значка, если их два.
5. Нажать на полоску запрета у левого края (или на штриховку справа от блока) — окно «Запрет · ДБ 17:00–18:00 — групповая тренировка · Каждый вт и чт». «Пропустить этот день» — штриховка исчезает, внизу «Запрет снят на …» с «Отменить» — вернуть.
6. Нажать на заливку дежурства правее блока — окно «Дежурство · ББ 11:00–15:00 — дежурство».
7. Тёмная тема — заливка и штриховка тёмные, подписи читаются. Разложить Fold с открытым окном — окно на месте.

**Отложено по плану:** «Изменить» у запрета и дежурства, создание запретов и дежурств — 1.13; действия дежурства — карточка 1.14; фильтр мест (скрывает и запреты других мест) — 1.12; зоны в «Несколько дней» — 1.12.

## Шаг 1.9 подробно

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../domain/calendar/DayLayout.kt` | `DaySpan`, `BlockPlace`, `MorePlace`, `DayLayout`; `DayLayoutRules.layout` — раскладка наложений ТЗ 5.3 (кластеры, колонки, растяжение, «+N»), `maxColumns(ширина)` — не уже 36 dp |
| `.../domain/calendar/CalendarGrid.kt` | `GridHours` — часы сетки; `GridView` — верхняя минута и высота часа: `clamped`, `scrolled`, `zoomed` (минута под пальцами на месте); `CalendarGrid.hours` (часы работы, расширенные тренировками), `rows` (строки по высоте), `heightDp`, `open` / `openTop` («сейчас − 1 час») |
| `.../domain/format/CalendarFormat.kt` | Имя блока (`title`, `client`), «08:00 · ББ», «Белова Е., 10:00», «ПТ · ББ», «+2», «Ещё 2 тренировки», «10:00–10:50 · ББ» |
| `shared/data/.../data/calendar/CalendarRepository.kt` | `CalendarTraining` — всё для блока; `trainings(from, to)` — тренировки дней с именами, типом, местом, цветом, без дежурств; `workHours` — часы сетки из настроек |
| `.../data/prefs/DevicePrefs.kt`, `androidMain/.../DevicePrefsAndroid.kt` | Настройки телефона (масштаб календаря, позже — вид по состоянию Fold, 1.12): `MemoryPrefs` для тестов, `devicePrefs(context)` — `SharedPreferences` |
| DAO | `TrainingDao.observeParticipationsBetween`, `CoachDao.observeSettings` (схема та же) |
| `shared/ui/.../ui/calendar/CalendarScreen.kt` | Экран раздела: шапка, `WeekStrip`, окно «+N»; загрузка трёх недель вокруг выбранного дня |
| `.../ui/calendar/DayGrid.kt` | `DayGridState` (верхняя минута и высота часа, сохраняется), `DayGrid` — колонка времени и листание дней (`HorizontalPager`, страница = день от 1970 г.), щипок, прокрутка; `DayColumn` — рисование дня; `dayBlocks` — блоки в dp; семантика `CalendarBlocks`, `CalendarHour`, `CalendarHours` для тестов и TalkBack |
| `.../ui/calendar/CalendarSample.kt` | Пример дня по макету — **временный, убрать в 1.13** вместе с `SAMPLE_ON` / `SAMPLE_OFF` в `App.kt` |
| `App`, `SectionScreen` | Новые параметры `calendar`, `prefs`; «+» в календаре — сообщение с кнопкой примера (`MessageState.show(text, label, action)`) |
| Тесты | `DayLayoutTest`, `CalendarGridTest`, `CalendarFormatTest` (domain), `CalendarRepositoryTest` (data), `CalendarUiTest` (ui); `TestData.calendarOf`, `TestData.dbOf` |

**Как устроено:**

- **Сетка — Canvas на всю высоту дня,** а прокрутка — только сдвиг слоя (`graphicsLayer`): при прокрутке ничего не перерисовывается и не пересобирается. Перерисовка — при щипке и смене данных; строки текста измеряются один раз на блок и высоту строк.
- **Положение — в минутах** (`GridView`), а не в пикселях: щипок не сдвигает время, сложение Fold его не теряет, края сетки проверяются при каждом показе.
- **Листание дней — `HorizontalPager`,** номер страницы — день от 01.01.1970: сохранять отдельно не нужно. Тренировки грузятся на три недели вокруг выбранного дня — соседние дни при свайпе уже готовы. Часы сетки — по дню, на котором листание остановилось.
- **Нажатие на блок** — пока сообщение «Карточка тренировки — в шаге 1.14»; на «+N» — список скрытых с тем же действием.

**Тесты:** `DayLayoutTest` (11) — **три на одно время делят ширину**, три из макета (длинная левее), две пересекаются и третья отдельно во всю ширину, касание — не наложение, цепочка в один кластер, растяжение на свободные колонки, четыре видны, пять — три и «+2», скрытые в разное время — своя метка, узкий день — две колонки; `CalendarGridTest` (5) — часы сетки (06:30 → с 06:00, конец в полночь), строки при часе 64 dp (60 мин — три, 45–50 — две, 30 — одна), открытие в 15:40 — 11:00–23:00 на Fold, прокрутка в пределах, щипок держит минуту под пальцами; `CalendarFormatTest` (2); `CalendarRepositoryTest` (6) — имена «Морозов Д.», «Сидоров / Петров» в порядке записи, группа с ожидаемыми детьми, отменённая есть, дежурства и удалённой нет, дни полуоткрыты, имя меняется вслед за карточкой, часы работы из настроек; `CalendarUiTest` (12) — открытие на «сейчас − 1 час», три тренировки по 116 dp, строки по высоте и отменённая, пять → «+2» и список, нажатие на блок, свайп, строка недели, «Сегодня», переход на следующую неделю, прокрутка в пределах сетки, щипок до 160 dp и запись в настройки телефона, запомненный масштаб при открытии, сетка с 06:00, разложение сохраняет день и прокрутку, пример дня.

**Решения** (внесены в ТЗ 5.3):

- **Масштаб запоминается на телефоне** (`DevicePrefs`), а не в настройках тренера: у Fold и iPhone разные экраны. Без новой версии базы.
- **Имя блока:** один клиент — «Иванов И.», двое и больше — фамилии в порядке записи, группа — название и число детей, которых ждут; без клиентов — название типа.
- **Дежурства — не блоки:** в календаре это заливка под тренировками (1.10), поэтому `trainings` их не отдаёт.
- **«+N»:** в последней колонке кластера; у скрытых в разное время — свои метки; в узком дне колонок меньше (не уже 36 dp).
- **Вид «День» — на обоих состояниях Fold** до шага 1.12, где на разложенном по умолчанию станет «Несколько дней». Переключателя вида, фильтра мест и мини-календаря в шапке пока нет: выключенное не показывается (10.7).
- **Точка линии «сейчас»** — целиком в колонке дня (центр в 4 dp от края), а не на её границе, как в макете: колонка дня обрезает рисунок по краю.
- **Проверка блоков руками до 1.13** — «Показать пример» в сообщении «+» календаря: день из макета на сегодня, только в памяти, в базу не пишется. Убрать в шаге 1.13.
- **Тест «связь из долгого нажатия»** (1.7) ждёт форму связи из базы — без ожидания он один раз упал на сборке.

**Проверено:** до push — тесты `shared/domain` локально (компилятор Kotlin и заглушка kotlinx-datetime), 18 новых; сборка в Actions: 194 + 42 + 69 тестов, lint — прежние 2 предупреждения. Окно тестов экранов на компьютере — 1024 × 768, поэтому в `CalendarUiTest` сетка 576 dp, и ожидания считаются от её высоты; вид Fold 768 dp — в `CalendarGridTest`.

**Проверить на телефоне (Дмитрий):**

1. Поставить APK из релиза «Последняя сборка» поверх прежнего, открыть «Календарь»: «Октябрь 2026», строка недели, сегодняшнее число в оранжевом кружке, оранжевая линия «сейчас» с точкой, прошлое чуть темнее; сетка открыта на «сейчас − 1 час» (вечером — до 23:00 внизу).
2. «+» → «Новая тренировка — в шаге 1.13» → «Показать пример». На сегодня появится день из макета: сетка с 06:00, в 10:00 отмена серая и зачёркнутая слева от грудничкового, **в 18:00 три тренировки делят ширину**, в 20:00 — три и «+2»; нажать «+2» — список «Ещё 2 тренировки».
3. Прокрутить вверх и вниз — **без рывков**, сетка останавливается на 06:00 и 23:00.
4. Щипок двумя пальцами — час крупнее и мельче, время под пальцами на месте. Закрыть приложение и открыть — масштаб тот же.
5. Свайп влево и вправо — следующий и предыдущий день; нажатие на день в строке недели; «Сегодня» возвращает.
6. Разложить и сложить Fold — день и прокрутка на месте. Тёмная тема — блоки тёмные со светлым текстом.
7. Нажать на блок — «Карточка тренировки — в шаге 1.14». Пример убирается тем же «+» → «Убрать пример».

**Отложено по плану:** запреты, дежурства, полоски и значки — 1.10; долгое нажатие, перенос, меню — 1.11; «Несколько дней», месяц, список, фильтр мест, мини-календарь, переключатель вида и показ отменённых — 1.12; карточка тренировки — 1.14; шаг перетаскивания из настроек — 1.11.

## Шаг 1.8 подробно

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../domain/group/GroupRules.kt` | `GroupDraft`, `GroupRules` — проверка формы, `lastDay` / `notFrom` («не ходит с» ↔ последний день), `memberProblems`, `guests` (дети «на раз» на дату), `averageTenths`, `leave` (уход из всех групп при архиве); `MemberChange` |
| `.../domain/format/GroupFormat.kt` | «2 группы», «12 детей», строка списка «Сб 09:00 · ББ · 12 детей», `membership` («с 01.09.2026», «01.09–15.10.2026»), «пришли 5 из 12», «1 на раз»; `ClientFormat.daysTime` — «Вт, Чт 10:00» |
| `shared/data/.../data/groups/GroupRepository.kt` | `rows(today)` — группы с типом, местом, составом и расписанием, `trainings(groupId)`; `create`, `update`, `canDelete`, `delete`; `addMember`, `updateMember`, `removeMember`, `restoreMember`; `addGuest`, `removeGuest` |
| `.../data/groups/GroupTrainings.kt` | Общее для групп и клиентов: `syncGroupTrainings` — после правки состава применяет `SeriesRules.updateGroupMembers` к тренировкам группы; `writeParticipants`, `addParticipant` (оживляет удалённую запись пары); `toSeriesTraining` — тренировка с участниками для правил серий (пригодится в 1.13) |
| `ClientRepository` | `archive` → `ArchiveUndo`, `undoArchive`, `unarchive` вместо `setArchived` |
| `SyncFields.restored` | Запись снова действует — общий для связей, участия и состава |
| DAO | Группы наблюдением, весь состав, записи группы и по id, тренировки и участие группы, число серий группы (схема та же) |
| `shared/ui/.../ui/groups/GroupsScreen.kt` | `GroupRoute` (экраны в стопке «Ещё»), `GroupsScreen`, список, форма группы |
| `.../ui/groups/GroupCard.kt` | Карточка группы, `AddMemberForm` («+ В состав»), `MemberForm` (даты места в составе) |
| Тесты | `GroupRulesTest` (domain), `GroupRepositoryTest` (data), `GroupsUiTest` (ui); `TestData.groupsOf(settings)` |

**Как этим пользоваться в следующих шагах:**

- **Тренировка группы** (1.13): ожидаемые — `membersOn(date)` состава (`GroupRow.membersOn` или `GroupMember.membersOn`); серия группы создаётся с `groupId`, состав подставляют правила 1.3. Запись изменений серий — по образцу `syncGroupTrainings` и `writeParticipants`, тренировка для правил — `toSeriesTraining`.
- **Карточка тренировки группы** (1.14): «Добавить ребёнка на раз» — `GroupRepository.addGuest`, убрать — `removeGuest`; «Добавить в состав» из отметки — `addMember(groupId, clientId, дата тренировки)`; кто «на раз» — `GroupRules.guests`.
- **Архив клиента** теперь всегда через `archive` / `undoArchive`: из групп он уходит сам.

**Тесты:** `GroupRulesTest` (7) — ошибки формы и повтор названия, «не ходит с» и последний день через Новый год, даты состава, дети «на раз» на дату (ушедший и ещё не пришедший — гости), средняя посещаемость, уход из всех групп (текущая — до вчера, будущая — убрать, закончившаяся — не трогать), строки; `GroupRepositoryTest` (6) — строка группы с местом, составом и серией и ребёнок с расписанием группы в списке клиентов; **состав прошлых занятий не меняется**: пришедший с 20.10 — только в будущих неотмеченных, не в проведённой и не в отменённой, ушедшая с 26.10 — ещё в сб 24.10, уже не в 31.10, отметка «пришла» на месте, «по ошибке» и «Отменить» — та же запись участия; гость «на раз» остаётся при правке состава, «на раз» — только в группу; ушёл и вернулся — две записи; **архив** уводит из групп (вчера — последний день, будущая — убрана, будущая тренировка без него, проведённая с ним) и «Отменить» возвращает ту же запись участия; удаляется только группа без истории; `ClientRepositoryTest` — архив через `archive` / `unarchive`; `GroupsUiTest` (7) — новая группа с выбранными сами типом и местом и первый ребёнок в составе с сегодня, «Не ходит с сегодня» → «Ушли · 1» с датами, понятные ошибки дат, новый клиент сразу в группу (пол по фамилии), «Добавлен по ошибке» с «Отменить», удаление пустой группы, форма переживает разложение.

**Решения** (внесены в ТЗ 5.10, 4.4):

- **«Числится на» и «Кто обычно ведёт» не показываются,** пока выключено совместное ведение (3.2, 10.7): коллег ещё нет (этап 3). Группа пишется с `SELF`.
- **«Исключить с даты» — поле «Не ходит с»:** последний день в группе — накануне. Так тренеру привычнее («с понедельника не ходит»), а в базе — `to_date` как в ТЗ 3.5.
- **Правка состава меняет только будущие неотмеченные тренировки группы** (правило 1.3, `updateGroupMembers`); прошедшие, отмеченные, отменённые и дети «на раз» не трогаются. Вернувшийся в тренировку ребёнок оживляет свою прежнюю запись участия: пара «тренировка — клиент» уникальна и с удалёнными.
- **Клиент в архиве уходит из своих групп сразу:** последний день — вчера (сегодняшняя ещё не начавшаяся тренировка его уже не ждёт), в группу, куда он должен был прийти позже, — не приходит. Иначе «Все пришли» отметило бы ушедшего ребёнка и завысило зарплату. «Отменить» возвращает места в группах; «Вернуть из архива» из меню — только статус, в группу возвращают через состав.
- **Ребёнок «на раз» — участие без места в составе**, без нового поля в базе: «на раз» — тот, кого нет в составе на дату тренировки.
- **Удалить можно только группу без тренировок и серий** — заведённую по ошибке. Группа с историей остаётся; когда из неё все ушли и серии нет — она в «Закончились».
- **Групп нет в календаре и в форме тренировки** до 1.9–1.13; расписание группы — её серия (1.13).

**Проверено:** до push — тесты `shared/domain` локально (компилятор Kotlin с GitHub и заглушка kotlinx-datetime), 176 из 176; сборка в Actions с первого раза: 176 + 36 + 57 тестов, lint — прежние 2 предупреждения.

**Проверить на телефоне (Дмитрий):**

1. Поставить APK из релиза «Последняя сборка» поверх прежнего. «Ещё → Группы» — «Групп пока нет».
2. «Добавить группу»: название «Сб 9:00 ББ», тип «Группа», место — «Сохранить». Откроется карточка группы.
3. «+ В состав»: выбрать ребёнка (или «Новый клиент: …»), «С какого дня» — сегодня → в карточке «Состав · 1», «с 22.10.2026».
4. Нажать на ребёнка → «Не ходит с сегодня» → «Сохранить»: он в «Ушли · 1» с датами.
5. Ещё раз в состав другого ребёнка, затем «Добавлен по ошибке — убрать» → «Отменить».
6. В «Клиентах» убрать ребёнка из группы в архив — в карточке группы он среди ушедших; «Отменить» возвращает.
7. Разложить Fold на форме группы — набранное не пропадает.

**Отложено по плану:** серия группы и тренировки в календаре — 1.9–1.13 (до тех пор в карточке группы нет тренировок и посещаемости); «Добавить ребёнка на раз» и «Добавить в состав» из отметки — карточка тренировки 1.14; «Числится на» и «Проводим» — с коллегами и совместным ведением (этап 3); группы в списке лист ожидания не входят (4.16).

## Шаг 1.7 подробно

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../domain/client/Client.kt` | `ClientName`, `ClientDraft` (поля формы), `ClientRules` — ключ поиска (ё = е), `matches`, `sortKey`, `similar` и `distance` (Левенштейн), `guessSex`, `age`, `ageMonths`, `isAdult`, `problems`, `normalizePhone`; `ScheduleLine`; `ClientStats` — счётчики карточки |
| `.../domain/client/Relations.kt` | `RelationRole` (вид и сторона, `reverse`), `StoredRelation` (как в базе), `RelativeLink` (со стороны клиента), `RelationChoice`; `Relations.word` — таблица 4.17, `linkFor`, `orient`, `older`, `choices`, `mergeDrops` |
| `.../domain/format/ClientFormat.kt` | `age` («9 лет», «8 мес»), `birth`, `ageHint`, `adult`, `sex`, `schedule` («Вт, Чт 10:00 · ПТ ББ»), `subtitle`, `next` («сегодня 16:00»), `clients`, `tenths`, `phone`; `RuName` — имя в родительном и дательном падеже |
| `.../domain/format/DateFormat.kt` | `parseFull` — набранная дата «12.05.2017» / «12052017» |
| `shared/data/.../data/clients/ClientRepository.kt` | `rows(now)` — клиенты с расписанием и ближайшей тренировкой, `schedules`, `relatives`, `trainings`, `upcomingInCard`; `create`, `update`, `setArchived`, `merge`, `erase`; `addRelation`, `createRelative`, `updateRelation`, `removeRelation`, `restoreRelation`; `draft()`, `adultOn()` у клиента |
| DAO `ClientDao`, `ScheduleDao`, `TrainingDao` | Новые запросы (схема та же): все клиенты, связи наблюдением и пары с удалёнными, состав групп и серии от даты, тренировки и участие клиента, ближайшая тренировка (`NextTraining`), стирание данных клиента |
| `shared/ui/.../ui/clients/ClientsScreen.kt` | `ClientRoute` (экраны стопки «Клиентов»), `ClientScreen`, `ClientListState` (поиск, фильтр, сортировка, редкий фильтр; `visible`), `ClientsScreen` — список и открытое рядом, `ClientNav` |
| `.../ui/clients/ClientList.kt` | Список (макет ClList, ClEmpty), меню «Сортировка и фильтры», чип с крестиком; общие `SearchField`, `PersonRow`, `MenuAction` |
| `.../ui/clients/ClientCard.kt` | Карточка: шапка, счётчики, вкладки «Тренировки» и «Инфо», родственники, меню «…», удаление в два окна |
| `.../ui/clients/ClientEditor.kt`, `RelativeEditor.kt`, `MergeScreen.kt` | Новый клиент и «Изменить» с окном «Похожий клиент уже есть»; «+ Родственник» и «Изменить связь»; «Объединить с…» |
| `.../ui/components/Panel.kt` | `Panel`, `PanelActions` — окно поверх экрана (дизайн-система, Dialog) внутри экрана |
| `.../ui/icons/PIcons.kt` | +15 значков: поиск, фильтры, новый клиент, «…», звонок, изменить, объединить, архив, удалить, связь, ссылка |
| Тесты | `ClientRulesTest`, `RelationsTest`, `ClientFormatTest` (domain), `ClientRepositoryTest` (data), `ClientsUiTest` (ui); `TestData.clientsOf(settings)` — клиенты той же базы |

**Как этим пользоваться в следующих шагах:**

- **Клиент в форме тренировки** (1.13): кандидаты — `ClientRepository.rows(now)`, поиск — `ClientRules.matches`, строка — `PersonRow` с `ClientRow.subtitle(today)`; «Новый клиент: …» — `ClientRoute.new(prefill)` или `create`. Во втором клиенте сплита первыми — родственники первого (4.17): `relatives(clientId, today)`.
- **Карточка клиента** открывается из любого раздела маршрутом `ClientRoute.card(id)` в стопке «Клиентов»; форма поверх — маршрут из `ClientRoute`, `immersive` для них уже включён в `App`.
- **Окно поверх экрана** — `Panel(title, onDismiss) { …; PanelActions(…) }`: одна главная кнопка, второе действие текстом; живёт в дереве экрана, поэтому переживает сложение и видно тестам.
- **Меню «…» и меню строки** — `DropdownMenu` с `MenuAction`; для TalkBack у строки — те же действия через `customActions`.
- **Слова по полу и падежи имён** — `RuText.bySex`, `Relations.word`, `RuName.genitive` / `dative`; «был / была» в «Без записи» (2.4) — так же.
- **Новая вкладка карточки** (1.13 «Расписание», 2.3 «Результаты») — значение в `CardTab` и ветка в `ClientCard`; пока тренировок нет, вкладок не видно — это условие тоже поправить, когда вкладок станет больше двух.

**Тесты:** `ClientRulesTest` (13) — поиск по началу слов с «ё» и регистром, порядок «Ё» с «Е», **«Дельфенурова» и «Дельфинурова» похожи**, до 2 букв и ближайшие первыми, Левенштейн, пол по отчеству (-ич, -вна, -ична) и по фамилии, Ли и Шевченко без пола, возраст в годах и месяцах, взрослый по дате или вручную, ошибки формы, телефон к +7, счётчики и «в месяц» (46 за полгода — 7,7; первый месяц — целый); `RelationsTest` (10) — **«отец» в одной карточке — «сын» во второй** и та же запись со стороны отца, макеты (мать, сестра), вся таблица 4.17 с неизвестным полом, обратная сторона, «Другое» с двумя подписями, чужая связь не читается, чипы как в ClRelAdd и с неизвестным полом, кто старше, что схлопывается при объединении; `ClientFormatTest` (7) — возраст и «8 мес», расписание и строка списка, «сегодня 16:00», «42 клиента», «7,4», телефон, падежи имён (Артёма, Натальи, Марии, Ольги, Ильи, Павла, Льва, Петра; Ирэн и Нико — как есть), разбор даты; `ClientRepositoryTest` (10) — запись формы, строки списка с серией ПТ, групповой серией по составу и ближайшей тренировкой, архив и обратно, отец и сын, пол из связи и «Изменить связь» в обеих карточках, «Убрать» и «Отменить», повторная связь — та же запись, новый родственник из формы, архивный остаётся в связях, **объединение** (тренировки, общая тренировка, результаты, серия, мать одна, брат перешёл, связь дублей исчезла), **удаление полностью** (карточка стёрта, прошедшая без плана и факта, будущая удалена, сплит со вторым, серия закончилась вчера); `ClientsUiTest` (13) — первый клиент с пустого списка (пол сам, «10 лет · ребёнок», телефон), **похожий пойман до сохранения** и «Нет, создать нового», поиск с «ё» и «Новый клиент: Смирнова», «Взрослые» чипом с крестиком, архив с «Отменить» и фильтр «Архив», **мать в одной карточке — сын во второй** за 4 нажатия и «Назад», новый родственник с вопросом «Артём для Алисы», «Изменить связь» долгим нажатием и «Убрать связь» с «Отменить», объединение с выбором оставшейся карточки, удаление только после фамилии, **разложенный Fold — список и карточка рядом**, форма переживает сложение.

**Решения** (внесены в ТЗ 5.8, 5.9, 4.17):

- **Карточка без тренировок — сразу «Инфо»,** без счётчиков и вкладок (10.7: пустое не показывается). Вкладки сейчас две — «Тренировки» и «Инфо»; «Расписание» — с формой серии (1.13), «Результаты» — 2.3. Кнопок «+ Тренировка», «+ Результат», «Кабинет» и пункта «В лист ожидания…» пока нет — появятся в своих шагах.
- **«Без записи»,** метки «Нет записи» и «Ждёт», заметка «видна только вам» — шаг 2.4; фильтр «С кабинетом» — этап 2; «Архив» — только когда в архиве кто-то есть.
- **Поиск — по началу слов** фамилии, имени и отчества, а не по любой части: «ков ар» — Ковалёв Артём, «алёв» — никто. Порядок — по ключу с «ё» = «е».
- **Похожие ищутся и среди архивных,** показывается ближайший; «Да, выбрать» открывает его карточку (архивного — с меткой «В архиве» и «Вернуть из архива» в меню).
- **Объединение:** остаётся та карточка, которую тренер выбрал в окне (по умолчанию — откуда пришёл); пустые поля заполняются из второй, заметки складываются, статус — «активный», если активна хоть одна. Вторая карточка удаляется мягко (как всё, кроме «Удалить полностью»).
- **«Удалить полностью» стирает сразу** клиента, результаты, связи, лист ожидания, стартовые, место в группах и сериях. Будущие тренировки — без него; пустая не групповая — удаляется. **Прошедшие остаются** для зарплаты текущего месяца: участие (с id, но без клиента) хранит статус, стёрты поведение и причины отмены, у тренировки только с ним — план и факт. Серия, где он был один, заканчивается вчера. При синхронизации (2.9–2.10) удаление клиента нужно передать отдельным событием: стёртые записи сервер сам не узнает.
- **Родственники:** чипы — в роде родственника и по возрасту (старшему — старшие слова), поэтому вопрос «Наталья указана как мужчина. Исправить пол?» не нужен. «Другое…» — две подписи. Новый клиент из «+ Родственник» — взрослый, если он родитель, бабушка, дедушка, дядя, тётя или супруг. Форма — во весь экран, а не панель снизу, как на макете: переживает сложение. Связь с тем же человеком — одна запись: уникальный индекс пары помнит и удалённые записи, поэтому связь, убранная и добавленная снова, пишет ту же.
- **Имена склоняются** во фразах 4.17 («для Артёма», «Кем приходится Артёму», «У Натальи появится») по окончанию; Павел, Лев, Пётр — с беглой гласной; имя, которое так не склоняется, остаётся как есть.
- **Окна подтверждения — внутри экрана** (`Panel`), а не системные: переживают сложение и видны тестам. Меню — `DropdownMenu`.
- **Телефон записывается как +79123842017**, если это российский мобильный, показывается «+7 912 384-20-17»; «Позвонить» открывает набор номера.
- **Архив пока только меняет статус.** Закрыть серии архивного клиента (4.4: серии до сегодня, будущие тренировки удаляются после подтверждения, сплит продолжается со вторым) и решить с его разовыми будущими тренировками — на шаге 1.13 вместе с записью серий в базу: сейчас серий и тренировок в приложении создать нельзя. Конец места в группе при архиве — 1.8 (через состав группы, 4.4).

**Проверено:** до push — тесты `shared/domain` локально (компилятор Kotlin 2.4.21 с GitHub, заглушка kotlinx-datetime поверх `java.time`, в репозиторий не входит), 169 из 169. Нарочные поломки — порог похожих 0 букв и перепутанная сторона связи — тесты поймали (2 и 3 падения). Сборка в Actions с первого раза: 169 + 30 + 50 тестов, lint — прежние 2 предупреждения. Работа шага шла в ветке сессии `claude/epic-planck-tzeyvg` (вместо `step-1.7`). Первая сборка `main` упала на прежнем тесте 1.6 `SettingsUiTest.editTypeAndSeeNewLine`: ФИО тренера в «Настройках» приходит из своего потока базы, а тест проверял его сразу — теперь ждёт (`awaitNode`). Правило для тестов экранов: всё, что приходит из базы отдельным потоком, ждать, а не проверять сразу.

**Проверить на телефоне (Дмитрий):**

1. Поставить APK из релиза «Последняя сборка» поверх прежнего. «Клиенты» — «Пока нет клиентов».
2. «Добавить клиента»: фамилия и имя → пол выбирается сам («Предложен по фамилии»), дата рождения — под полем «9 лет · ребёнок». Клавиатура не закрывает «Сохранить». Открывается карточка.
3. Завести «Дельфенурова Аделина», потом «Дельфинурова Аделина» — **окно «Похожий клиент уже есть. Это она?»** (это проверка шага).
4. Поиск: «ковалев» находит «Ковалёв» и «Ковалёва». Значок фильтров: «Взрослые» — чип с крестиком.
5. В карточке ребёнка «+ Родственник» → взрослая клиентка → «Мать» → внизу «У … появится: Сын · …» → «Сохранить». Нажать на мать — в её карточке **«Сын»** (вторая проверка шага); «Назад» — снова карточка ребёнка. Долгое нажатие на строку — «Изменить связь», «Убрать связь».
6. «…» → «В архив» → «Отменить»; «…» → «Объединить с…» → выбрать дубль → «Объединить»; «…» → «Удалить полностью» → фамилия.
7. Разложить Fold: список слева, карточка справа, открытый клиент выделен. Сложить — карточка во весь экран с «Назад».

**Отложено по плану:** «Без записи», лист ожидания, метки «Нет записи» / «Ждёт», заметка — 2.4; «+ Тренировка», вкладка «Расписание», закрытие серий при архиве — 1.13; «+ Результат» и «Результаты» — 2.3; «Кабинет» и «С кабинетом» — 2.13 и этап 2; СПТ в «Инфо» — 3.4; «Имя в 1С» заполняется сверкой — 4.2; родственники первыми во втором клиенте сплита и телефон родителя для ребёнка (4.17) — форма тренировки 1.13 и форма клиента после неё; передача удаления клиента на сервер — 2.9–2.10.

## Шаг 1.6 подробно

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../domain/reference/Reference.kt` | `CoachName`, `PlaceDraft`, `TypeDraft` (всё, что задаётся у типа, `withKind`), `TypePresets` — заготовки по видам, `ReferenceRules` — места и типы по умолчанию, 16 ключей цветов, проверки форм словами тренера (`placeProblems`, `typeProblems`), `sameColor`, `splitFallback` |
| `.../domain/format/TypeFormat.kt` | Вид и пояснение («Стартовая» — «Пробная, бонус за покупку блока»), подсказка заготовки, `summary` — «Персональная · 50 мин · как ПТ», `setupLine` — «50 мин · 1 клиент», `placesAndTypes` — «3 места · 9 типов»; `DurationFormat.minutes` — длительность типа только минутами |
| `shared/data/.../data/settings/SettingsRepository.kt` | Тренер, места и типы: `coach`, `places`, `types` (Flow), `completeFirstRun` одной транзакцией, `saveName`, `addPlace`, `updatePlace`, `reorderPlaces`, `addType`, `updateType`; `draft()` у сущностей |
| `shared/ui/.../ui/components/Controls.kt` | Элементы форм дизайн-системы: `PrimaryButton`, `SecondaryButton`, `BottomAction`, `Field` (подпись над полем, ошибка под ним), `ChoiceChip`, `CheckBox`, `CheckRow`, `SwitchRow`, `Segmented`, `Note`, `ListCard`, `NavRow` |
| `.../ui/setup/FirstRun.kt` | `FirstRunState` (страница, ФИО, отмеченные места и типы, `Saver`) и экраны приветствия, ФИО, мест и типов |
| `.../ui/setup/TypeEditor.kt`, `PlaceEditor.kt` | Конструктор типа и форма места — одни и те же в первом запуске и в настройках |
| `.../ui/settings/SettingsScreens.kt` | `SettingsRoute` (маршруты в стопке «Ещё»), «Настройки», «Профиль», «Места и типы» с перетаскиванием мест |
| `.../ui/App.kt` | Пока тренера нет — первый запуск, потом оболочка; `scope` приложения для записей |
| `androidApp/.../PersonalkaApplication.kt` | Одна база и `SettingsRepository` на процесс |
| Тесты | `ReferenceRulesTest` (domain), `SettingsRepositoryTest` (data), `FirstRunUiTest` и `SettingsUiTest` (ui, JVM); `TestData` — база в памяти для тестов экранов |

**Как этим пользоваться в следующих шагах:**

- **Экран с базой:** репозиторий в `shared/data/.../data/<раздел>/`, наружу — `Flow` и `suspend`-функции; на экране `remember(repo) { repo.x }.collectAsState(initial = null)` и пустой экран, пока `null`. Запись — `scope.launch { … }` в `scope` из `App` (экран закрывается сразу, а запись и «Отменить» доживают). Репозиторий создаётся в `PersonalkaApplication` и передаётся в `App`; Koin пока не нужен — заведём, когда зависимостей станет много.
- **Форма во весь экран** (✕, «Сохранить» внизу): маршрут в стопке раздела и условие в `immersive` у `AppShell` в `App` — на сложенном нижняя панель прячется, на разложенном форма стоит справа от списка. Клавиатура: `windowInsetsPadding(WindowInsets.ime.exclude(WindowInsets.systemBars))` у формы — «Сохранить» над клавиатурой.
- **«Ещё» с вложенными экранами:** справа — верхний экран стопки, «Назад» — к предыдущему; пункт слева на разложенном — `shell.reset(route)`. Открытый экран стоит на одном месте дерева при любой ширине, поэтому недописанная форма переживает сложение (тест `typeFormSurvivesUnfolding`).
- **Ошибки форм** — словами под полем после первого «Сохранить», а не выключенной кнопкой: тренер видит, чего не хватает. Выключенная кнопка — только когда причина очевидна и написана рядом («Отметьте хотя бы одно место и один тип.»).
- **Типы и места для форм тренировки** (1.13): действующие — `!archived`, порядок мест — `sort`, типов — порядок создания; цвет — `TypeColor.of(key)`.
- **Тесты экранов с базой:** `TestData.ready()` / `fresh()`, ждать ответа базы — `awaitNode(...)` или `waitUntil`: Compose не знает о потоке базы.

**Тесты:** `ReferenceRulesTest` (9) — три места и девять типов по ТЗ 3.3 (клиенты 1 / 2 / пусто / 0, «как ПТ», грудничковое 30 мин и группа 60, у группы нет поведения, дежурство за час и без дневника), смена вида заполняет заготовку и сохраняет название и цвет, первый свободный цвет, проверки форм типа и места, сплит → «ПТ», ФИО, строки как в макетах TypesList и FrSetup; `SettingsRepositoryTest` (7) — до первого запуска тренера нет, первый запуск пишет тренера, настройки 3.2, места по порядку и типы без потерь, сплит связан с «ПТ», снятое не создаётся, место добавляется последним, перестановка переписывает только сдвинутые, правка и архив, новый тип и правка, новый сплит → «ПТ», а переделанный в группу теряет связь, пустое отчество — `null`; `FirstRunUiTest` (3) — **весь первый запуск с новым типом «Аквааэробика» — группа, голубой — и «Календарь» после «Готово»**, «Готово» без места недоступно, пустой конструктор говорит, чего не хватает, повтор названия и цвета, набранное переживает разложение; `SettingsUiTest` (6) — список как в макете, правка длительности ПТ и форма без нижней панели, новый тип из настроек, архив и «Отменить», перестановка мест («Выше») и новое место с проверкой короткого имени, форма переживает разложение. В `ShellUiTest` «Настройки» — теперь настоящий экран.

**Решения** (внесены в ТЗ 5.18, 5.16, 3.3):

- **База открывается на телефоне с этой сборки.** Схема версии 1 больше не меняется — только новая версия с миграцией. Новые запросы DAO схему не трогают.
- **До «Готово» в базу ничего не пишется,** затем тренер, настройки, места и типы — одной транзакцией: прерванный первый запуск начинается заново без следов, снятые места и типы не создаются. Введённое до «Готово» переживает сложение, смену темы и выгрузку из памяти.
- **На приветствии — только «Начать на телефоне».** «Войти» — с сервером (этап 2), «Восстановить из копии» — с копией (1.15), «Загрузить шаблон клуба» — с шаблонами на сервере: выключенное не показывается (10.7). Макет FrWelcome остаётся образцом на потом.
- **Конструктор — один экран сверху вниз** (макеты «Новый тип»), а не шаги, как было в тексте ТЗ 5.16. Ставок в нём нет — они в «Ставках» (3.6), об этом подсказка внизу. У дежурства поля клиентов, дневника, «как ПТ» и ступеней не показываются.
- **Ошибки форм — после «Сохранить», словами под полем;** повтор названия типа и короткого имени места запрещён, повтор цвета — только предупреждение (дизайн-система, TypeColors).
- **Короткое имя типа — до 8 знаков** (ТЗ 3.3 не ограничивал): «Кинезио» в списке клиентов и в блоке календаря. Имена по умолчанию: ПТ, Сплит, Мини, Группа, СПТ, Деж, Груд, Гидро, Кинезио.
- **Длительность дежурства по умолчанию — 240 минут** (смена 15:00–19:00 в макетах); длительности типов в строках — только минутами («60 мин», а не «1 ч»).
- **Новый тип получает первый свободный цвет палитры;** «Так будет в календаре» — образец блока с первым местом.
- **Порядок типов — порядок создания** (у типа нет поля `sort`): типы первого запуска создаются с разницей в миллисекунду и идут в порядке ТЗ 3.3, новые — в конце. Места переставляются за ручку; для TalkBack у строки действия «Выше» и «Ниже».
- **Архив — из формы места или типа,** с сообщением «…в архиве» и «Отменить»; архивные остаются в конце списков с пометкой.
- **Ступени (`TierSchemeVersion`) при первом запуске не создаются:** они — часть настройки «Зарплаты» (5.18, шаг 3.x); первая версия берёт список «как ПТ» из отметок `countsTowardPt` типов.
- **«Профиль» пока только ФИО;** категория, схема выплат и аванс — с «Зарплатой». В «Настройках» видно два раздела из семи — остальные появятся в своих шагах.
- **Koin не подключён:** одна зависимость передаётся параметром `App`. Когда репозиториев станет 4–5, перейти на Koin (ТЗ 2.1) — это одна правка в `PersonalkaApplication` и `App`.

**Проверить на телефоне (Дмитрий):**

1. Поставить APK из релиза «Последняя сборка» поверх прежнего. Откроется приветствие (данных ещё не было).
2. «Начать на телефоне» → ФИО: «Далее» включается после фамилии и имени; клавиатура не закрывает «Далее».
3. «Места и типы»: снять что-нибудь лишнее, «+ Новый тип» — собрать свой тип **без подсказок** (это проверка шага): название, короткое имя, «Как работает», цвет, длительность. «Готово» → открывается «Календарь».
4. «Ещё → Настройки»: в «Профиле» — ФИО; в «Местах и типах» — снятых нет, свой тип в конце. Перетащить место за ручку справа; открыть тип, поменять длительность — строка под типом обновилась.
5. Открыть тип и разложить Fold: «Ещё» слева, тип справа, набранное не пропало. Сложить — снова форма во весь экран без нижней панели.
6. «Убрать в архив» у типа → сообщение с «Отменить».
7. Закрыть приложение и открыть снова — первый запуск больше не показывается.

**Отложено по плану:** «Войти», «Восстановить из копии», «Шаблон клуба» на приветствии и в первом запуске — этап 2 и шаг 1.15; подсказка «Удерживайте пустое место…» — календарь (1.9); ставки, категория, схема выплат и ступени — 3.6 и этап 3; остальные разделы настроек — в своих шагах.

## Шаг 1.5 подробно

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../domain/format/RuText.kt` | Склонение (`plural`, `count`), разряды (`digits`), слова по полу (`bySex`); знаки `NBSP`, `THIN` (U+202F), `MINUS`, `DASH` |
| `.../format/MoneyFormat.kt` | `rub` — «126 645 ₽», «8 170,50 ₽»; `signedRub` — «+883,58 ₽»; `amount` — без «₽»; `approxRub` — «≈ 203 490 ₽» до 10 ₽ |
| `.../format/DateFormat.kt` | `short` — «вт 22.10», `full` — «22.10.2026», `header` — «Вторник, 20 октября», `monthYear` — «Октябрь 2026», `time`, `minuteOfDay` (1440 — «24:00»), `timeRange` для минут, запретов и тренировок, `weekStart`, `WEEK` с понедельника |
| `.../format/DurationFormat.kt` | `short` — «40 мин», «1 ч 20 мин», «1 день 3 ч»; `long` — «1 час 30 минут» для кабинета |
| `shared/ui/.../ui/shell/ShellState.kt` | `Section` (пять разделов, значки, есть ли «+»), `ShellState`: раздел и стопка экранов у каждого раздела, `select`, `open`, `replaceTop`, `back`, `Saver` |
| `.../shell/AppShell.kt` | Оболочка: `LocalWide`, отступы под системные панели, «+», `TopBar` |
| `.../shell/NavBars.kt` | `BottomNav` (72 dp), `NavRail` (80 dp), счётчик дел на «Главной», `WideFrom` = 600 dp |
| `.../shell/ClubClock.kt` | `rememberClubNow(clock)` — «сейчас» по клубу, обновляется каждую минуту; `systemMillis` |
| `.../components/Message.kt` | `MessageState` (`show`, `showUndo`, `act`, `expire`) и `MessageHost` |
| `.../components/EmptyState.kt` | Пустой экран дизайн-системы: круг со значком, заголовок, пояснение, кнопка |
| `.../icons/PIcons.kt` | 16 значков Material Symbols векторами из SVG Google, без библиотеки значков |
| `.../screens/SectionScreens.kt` | Заготовки разделов и «Ещё»: список, на разложенном — список слева и пункт справа |
| `shared/ui/src/jvmTest/...` | `ShellStateTest`, `MessageStateTest`, экранные `ShellUiTest` и `MessageUiTest` |

**Как этим пользоваться в следующих шагах:**

- **Новый экран раздела** заменяет свою ветку в `SectionScreen`. Экран поверх (карточка клиента, пункт «Ещё») — строка в стопке раздела: `shell.open("client/<id>")`, «Назад» — `shell.back()`; на разложенном подробности справа — `shell.replaceTop(...)`. Стопка сохраняется сама.
- **Широкий экран** — `LocalWide.current`. Правило: состояние, которое должно пережить сложение (прокрутка, выбранное), объявляется **над** веткой `if (wide)`, а не внутри: ветки — разные места дерева, и Compose создал бы экран заново. Сама оболочка держит содержимое раздела на одном месте дерева, поэтому экран без веток ширины переживает сложение целиком.
- **Сообщение после действия** (5.20): действие сохраняется сразу, затем `messages.showUndo("Тренировка отменена") { обратное действие }`. Текст называет результат и собирается форматами: «Перенесено на ${DateFormat.short(d)}, ${DateFormat.time(t)}».
- **Строки из прошлых шагов:** «предупредили за ${DurationFormat.short(минуты)}» (1.2) и «ДБ ${DateFormat.timeRange(начало, конец)}: групповая тренировка» (1.4).
- **«Сейчас»** — из `rememberClubNow(clock)` в `App`; передавать вниз, а не читать часы в экранах, — так тесты задают время.
- **Экранные тесты** — в `shared/ui/src/jvmTest` через `runComposeUiTest`: размер окна задаётся `Box(Modifier.size(...))`, ширину можно менять на ходу, время 5 секунд — `mainClock`. Метки для тестов: `navTag(section)`, `FAB_TAG`, `MESSAGE_TAG`, `moreRowTag(item)`.

**Тесты:** `FormatTest` (18) — склонение 0–1001, разряды, деньги с копейками и без, знак, прогнозы с макетов 0.6 (203 492,50 → 203 490, 5 815 → 5 820, 6 507,50 → 6 510), даты всей недели, заголовки, неделя через Новый год, 24:00 у запрета и тренировки, длительности коротко и полными словами; `ShellStateTest` (6) — старт на «Главной», у разделов свои стопки, «Назад» по шагам, повторное нажатие, `replaceTop`, сохранение и восстановление; `MessageStateTest` (4) — «Отменить» срабатывает один раз, новое заменяет старое, опоздавшее нажатие ничего не трогает; `ShellUiTest` (7) — заголовок с датой, внизу ряд / слева столбик, **сложение и разложение не теряет открытый экран**, **прокрутка списка переживает сложение**, разделы помнят свои экраны, «Назад» системы, «+» только на «Главной» и в «Календаре»; `MessageUiTest` (3) — на 4,8 с сообщение есть, на 5,2 с нет, «Отменить» работает, «+» поднимается над сообщением.

**Решения** (внесены в ТЗ 5.1, 5.20, 10.6):

- **Окно не пересоздаётся при сложении** (`configChanges` в манифесте): Compose перекладывает экран под новую ширину. Смена темы пересоздаёт окно (так обновляются цвета системных панелей), состояние при этом сохранено через `rememberSaveable`.
- **У каждого раздела свои открытые экраны**, повторное нажатие на раздел — к его началу. **«Назад» системы:** закрыть открытый экран → «Главная» → свернуть приложение.
- **«Ещё» на разложенном** — список слева, пункт справа; пункт сменяет прежний, а не копится: после сложения «Назад» ведёт к списку. Пункта «Клуб» нет: администратор бывает только с сервером (этап 2), а выключенное не показывается.
- **Сообщение:** одно за раз, новое заменяет старое; действие уже сохранено, «Отменить» делает обратное — ничего не теряется, если приложение закрыли в эти 5 секунд. С TalkBack держится столько, сколько советует система. Появляется плавно, только прозрачностью и высотой — так же и при «Уменьшить движение».
- **«+» в 16 dp над панелью**, при сообщении — в 16 dp над ним (макет «После отмены»). До шага 1.13 «+» отвечает сообщением «Новая тренировка — в шаге 1.13».
- **Знаки как в макетах:** разряды — U+202F, между числом и единицей — неразрывный пробел, минус «−», тире «–», конец дня «24:00». Длительности коротко в приложении и полными словами в кабинете (там только часы и минуты: «24 часа», а не «1 день»).
- **Форматы — в `shared/domain`**, а не в экранах: те же строки нужны кабинету на сервере, и проверяются они обычными тестами.
- **Значки — свои векторы из SVG Material Symbols:** библиотека значков Compose застыла на старых Material Icons и тянет мегабайты ради десятка значков.
- **JVM-цель у `shared/ui`** — только для тестов экранов: на компьютере Compose рисуется без телефона и эмулятора. Логические тесты оболочки тоже там: на Android-цели без Robolectric состояние Compose не создаётся.
- **В «Ещё» внизу — «Версия 0.1.N»:** видно, какая сборка стоит на телефоне.
- **Индикатора синхронизации нет:** он только для режима «С сервером» (этап 2).

**Проверено нарочной поломкой:** в ветке `step-1.5-proverka` содержимое раздела вызывалось из разных мест кода на широком и узком экране, а время сообщения стало 4 с — тесты это поймали (итог ниже). Ветка остаётся на GitHub, в `main` не идёт.

**Проверить на телефоне (Дмитрий):**

1. Поставить APK из релиза «Последняя сборка» поверх прежнего; в «Ещё» внизу — номер версии.
2. На сложенном — пять разделов внизу, на «Главной» заголовок с сегодняшней датой, в «Календаре» — месяц и год.
3. «Ещё» → «Настройки», разложить: панель разделов уходит влево, список «Ещё» слева, «Настройки» справа. Сложить: снова «Настройки» со стрелкой «Назад».
4. «Назад» телефона: закрывает «Настройки», потом ведёт на «Главную», потом сворачивает приложение.
5. «+» на «Главной» — внизу сообщение на 5 секунд, «+» приподнимается над ним.
6. Тёмная тема телефона — приложение тёмное, открытый раздел не сбрасывается.

**Отложено по плану:** счётчик дел на «Главной» — с «Нужно сделать» (1.16); индикатор синхронизации — 2.10; уведомления, открывающие экран напрямую, — со сводками (1.16 и 2.x); подсказки 5.20 — на своих экранах (календарь 1.9–1.11, карточка 1.14, дневник 2.1); «Клуб» в «Ещё» — с администратором (этап 2).

## Шаг 1.4 подробно

**Где что** (`shared/domain/src/commonMain/kotlin/com/akenory/personalka/domain/restriction/`):

| Файл | Что |
| --- | --- |
| `Restriction.kt` | `Restriction` — запрет для правил; `Placement` — где и когда тренировка (и дежурство ли); `PlacedTraining` — сохранённая тренировка с флагом; `RestrictionHit` — запрет в конкретный день; `RestrictionCheck` (`Save` / `Confirm`); `BatchConflicts` и `ConflictGroup` — окно на серию; `FlagChange`; `placement()` у `SeriesTraining` и `NewTraining` |
| `RestrictionRules.kt` | `occursOn`, `on` (запреты дня — для календаря 1.10 и поиска слотов 4.13), `problem` (проверка формы запрета), `hits`, `flag`, `moved`, `check`, `checkAll`, `recalc`, `dutyOverlaps` |

**Как этим пользоваться:** слой данных собирает `Restriction` из `ScheduleBlockEntity` — свои и клуба, без удалённых; `isDuty` у `Placement` — по `TrainingKind.DUTY` типа.

- **Одна тренировка** (форма 1.13, перетаскивание 1.11): `check(before, after, restrictions)`; `before` — как было, у новой `null`. `Save(flag)` — сохранить с этим `over_restriction`; `Confirm(hits)` — окно, строка на каждый запрет, «Поставить» — сохранить с `true`, «Отмена» — не сохранять.
- **Серия и «Эту и следующие»** (1.13): в `checkAll` — только новые и перенесённые тренировки (`moved(old, new)`). `null` — окна нет; иначе одно окно по `groups`: запрет, сколько и какие даты. После «Поставить» каждой тренировке — `flag(...)`. Продление (`extendAll`) окон не открывает: `flag(...)` каждой новой.
- **Запреты изменились** (форма запрета, «Пропустить этот день», синхронизация): `recalc(будущие тренировки, запреты, now)` — список только изменённых флагов; записать одной транзакцией.
- **Карточка и календарь:** `dutyOverlaps(тренировка, тренировки дня)` — дежурства под ней для значка и строки «Накладка с дежурством 15:00–19:00»; `on(запреты, дата, место?)` — штриховка и полоски дня.

**Тесты** (`RestrictionRulesTest`, вт 20.10.2026 15:40, запрет «ДБ 17:00–18:00 — групповая тренировка» по вт и чт с 01.09): **«ДБ — предупреждение, ББ — нет»**; края интервала (16:10–17:00 и 18:00 — нет, 16:11 и 17:59 — да, внутри и накрывая — да); свой запрет и запрет клуба вместе, по порядку; дни недели и период, последний день включительно; пропущенный день; разовый только в свою дату; весь день 00:00–00:00 и конец в полночь; запрет с ошибкой не действует; проверки формы запрета; запреты дня по месту; окно только при постановке под запрет (правка плана — без окна, перенос, смена места и длительности — с окном, перенос из-под запрета снимает флаг); дежурство не сверяется; серия вт и чт 17:30 — 17 из 17 под группой и 29.10 ещё под соревнованиями, в 18:00 — только 29.10, в ББ — окна нет; пересчёт не трогает начатые (и начавшиеся ровно сейчас), пересчитывает отменённые, снимает флаг в пропущенный день и у дежурства; удалённый запрет снимает флаг только у будущих, повторный пересчёт пуст; накладка с дежурством в другом месте, касание краёв, отменённое дежурство, два дежурства по порядку.

**Решения** (внесены в ТЗ 4.5, 3.4, 3.5):

- **Окно — когда тренировку ставят на это время:** новая, перенос, смена места или длительности. Длительность добавлена к ТЗ: 16:00 на 90 минут заходит на запрет так же, как перенос. Правка плана, клиентов или типа окна не открывает — флаг пересчитывается молча.
- **Дежурство с запретами не сверяется**, `over_restriction` у него всегда `false`: дежурство не занимает дорожку, а дежурства клуба по расписанию иначе отмечались бы постоянно. Если окажется, что дежурству под запретом нужен значок, — поменять одну строку в `hits`.
- **Серия — одно окно на все тренировки**, а не по окну на каждую: «9 из 17, первая вт 20.10». «Поставить» отмечает только те, что под запретом.
- **Пересчёт — у тех, что ещё не начались** (начало позже «сейчас»), в том числе у отменённых: флаг верен, если их вернут. Прошедшие сохраняют флаг, с которым прошли, — для истории и будущей статистики (5.15).
- **Накладка с дежурством — в любом месте**, без флага в базе: значок считается по тренировкам дня. Отменённое дежурство не считается.
- **Конец запрета 00:00 — это 24:00,** поэтому 00:00–00:00 — весь день: «Бассейн на чистке» ставится одним запретом. Время запрета — до минуты, секунды не считаются.
- **Запрет с ошибкой** (конец не позже начала, разовый без даты) не действует нигде, а не роняет приложение: такой может прийти с сервера. Форма такой не сохраняет (`problem`).
- **У разового запрета** период не используется — действует его `date`; «Пропустить этот день» работает и у разового.

**Проверено локально до сборки:** компилятор Kotlin 2.4.21 с GitHub и своя заглушка kotlinx-datetime поверх `java.time` (классы-обёртки; только для проверки, в репозиторий не входит), заглушка `org.junit.Test` и свой запуск тестов. Все 112 тестов модуля прошли до push. Три нарочные поломки — края интервала включительно, дежурство сверяется, пересчёт трогает начавшиеся — тесты поймали.

**Отложено по плану:** окно «Поставить всё равно?» и его тексты — форма 1.13 и перетаскивание 1.11; штриховка, полоски и значки — 1.10; нажатие на зону с «Изменить» и «Пропустить этот день» — 1.10; форма запрета — 1.13 (переключатель «Запрет»), «Для всего клуба» — у администратора (этап 2); дежурство целиком в зарплате при тренировках поверх — расчёт зарплаты (этап 3); запреты в поиске свободного времени — 4.13 (этап 4).

## Шаг 1.3 подробно

**Где что** (`shared/domain/src/commonMain/kotlin/com/akenory/personalka/domain/`):

| Файл | Что |
| --- | --- |
| `series/Series.kt` | `SeriesPattern` (что, где, когда, кто), `Series`, `SeriesTraining` — тренировка серии для правил, `NewTraining`, `TrainingEdit` — значения из формы, `SeriesChanges` — что записать |
| `series/SeriesRules.kt` | `create`, `extend`, `extendAll`, `asksScope`, `changeOnlyThis`, `changeFollowing`, `changeFrom`, `skip`, `vacation`, `end`, `archiveClient`, `updateGroupMembers`; даты — `generationEnd`, `occursOn`, `occurrences` |
| `group/GroupMember.kt` | Ребёнок в составе группы с датами, `membersOn(date)` |

**Как этим пользоваться:** слой данных собирает `Series` из `SeriesEntity` и `SeriesClientEntity`, тренировки серии — в `SeriesTraining` (`diaryWritten` — есть факт или поведение), вызывает правило и записывает `SeriesChanges` одной транзакцией: `series` — серии целиком (с составом клиентов), `created` — новые тренировки (id — `Ids.newId`, участники — EXPECTED; у группы ещё «числится на» и «проводим» из группы), `updated` — изменённые целиком, `deleted` — удалить, `pendingPlans` — в `pending_plan` клиента или группы. Id новой серии передаётся снаружи (`newSeriesId`). `extendAll` вызывается при открытии приложения и раз в сутки; ничего нового — `SeriesChanges.NONE`, серия не перезаписывается. Правила ничего не знают о Room и не проверяют запреты: окно «Поставить всё равно?» — в форме (1.13).

**Тесты** (`SeriesRulesTest`, вт 20.10.2026 15:40, серия вт и чт 13:30): создание на 8 недель вперёд (17 тренировок по вт 15.12), задним числом, до конца серии, за горизонтом, проверки дней и времени; группа — состав на каждую дату; дежурство без клиентов; продление — идемпотентно, в среду ничего не пишет, не дублирует пришедшую с другого телефона, пропуски и конец серии, не создаёт прошлого, `extendAll` с составом групп; «Только эту» — время и перенос на другой день, дата занимается один раз; вопрос только при правке расписания; «Эту и следующие» — время, день недели (чт → пт), отдельные остаются, план выпавшего дня переходит дальше (и два плана — с новой строки), отмена заранее едет с серией, начатая не трогается, только с сегодня, ещё не начавшаяся серия меняется сама, слияние дней (чт → вт), группа с гостем; пропуск даты (и что продление и правка её не возвращают), пропуск перенесённой, только будущие; отпуск в построенных днях и за горизонтом, прошлое и списание остаются; «Завершить»; архив ПТ и сплита; состав группы.

**Решения** (внесены в ТЗ 4.4 и 3.4):

- **Ключ — серия + дата обычной тренировки.** Тренировка «Только эту» становится отдельной, а её исходная дата уходит в `skip_dates`: так ни продление, ни правка серии не создадут на этой дате вторую. Отдельные тренировки дату не занимают — перенесённая на другой день серии не мешает тамошней обычной.
- **«Эту и следующие» берёт из тренировки только изменённое.** Новое время, тип, место, длительность и клиенты — для всех дней серии, новый день — вместо дня этой тренировки. Иначе правка места у отдельной тренировки (у неё своё время) молча переставила бы время всей серии.
- **Совпавшие дни меняются на месте, а не удаляются и создаются заново** — та же запись, тот же id: план, отмена заранее и состав сохраняются, синхронизации меньше. ТЗ про «удаляются и создаются заново» и «план переносится на новую той же даты» — это и есть.
- **Выпавшие дни удаляются вместе с планом, план — на следующую тренировку новой серии.** По ТЗ тренировка с планом «оставалась»; но в конце она закрылась бы сама как «Проведено» — в зарплату и в кабинет как занятие, которого не было. Так же для пропуска, отпуска и конца серии. Нет следующей — `pendingPlans` (`pending_plan`).
- **Прошлое — всё, что началось, проведено, с фактом или поведением или со списанием** (`changeableAt`). Такую тренировку серия не двигает и не удаляет, а при изменениях и продлении не создаёт тренировок раньше «сейчас». Создание — исключение: дата из формы может быть прошедшей.
- **Серия, у которой ещё не было ни одной тренировки, меняется сама**, без новой серии и с тем же id.
- **Отпуск записывает дни в `skip_dates` и за горизонтом:** иначе продление создало бы их потом.
- **«Завершить» — не раньше вчерашнего.** Архив — серия до сегодня, будущие удаляются, и сегодняшние, если ещё не начались. Сплит при архиве одного клиента продолжается со вторым новой серией; тип «Сплит» тренер меняет сам, если нужно.
- **`generated_until` сдвигается, только если в отрезке есть дни серии:** в дни без её тренировок продление ничего не пишет — серия не меняется каждый день впустую.
- **Вопрос «Только эту / Эту и следующие»** — и при смене клиентов, не только времени, дня, типа, места и длительности: замена ребёнка в сплите тоже бывает разовой или постоянной.

**Проверено локально до сборки:** компилятор Kotlin 2.4.21 с GitHub, kotlinx-datetime заменена на `java.time` (только для проверки, в репозиторий не входит), заглушка `org.junit.Test` и свой запуск тестов. Все 96 тестов модуля прошли до push; две нарочные поломки правил (горизонт на день короче, пропуск без даты) тесты поймали.

**Проверить на телефоне при приёмке этапа 1:** в серии вт и чт смена времени у четверга «Эту и следующие» сдвигает и вторник — как в Google Календаре. Если удобнее менять только этот день недели — серию придётся делить по дням; решить по опыту.

**Отложено по плану:** запись изменений в базу и вопрос в форме — 1.13; окно «Поставить всё равно?» при изменении серии — 1.4 и 1.13; сообщение «План перенесён на …» и откат — 2.2 (4.3); кто ждёт освободившееся время после конца серии, «Эту и следующие» и пропуска даты — 2.4 (4.16); разовые тренировки архивного клиента — 1.7; конец состава группы при архиве — 1.7–1.8.

## Шаг 1.2 подробно

**Где что** (`shared/domain/src/commonMain/kotlin/com/akenory/personalka/domain/`):

| Файл | Что |
| --- | --- |
| `ClubTime.kt` | `now(nowMillis)` — время клуба без секунд, `today`, `toMillis`, `minutesBetween`, `plusMinutes`, `minuteOfDay` |
| `training/TrainingState.kt` | `TrainingState` и `ParticipantState` — то, что меняют правила; `StatusSettings` — `cancel_notice_minutes`, `auto_done_personal` |
| `training/ChargeRule.kt` | `ChargeRule.decide` (4.2) с причиной итога и запасом в минутах; `CancelReasons` — пять чипов 5.6 |
| `training/StatusRules.kt` | Переходы: `markDone` («Проведено» / «Все пришли»), `toggleAttendance`, `closeAtEnd`, `needsMarking`, `cancelClients`, `cancelTraining`, `setCharge`, `returnTraining`, `returnClient` |
| `training/Outcome.kt` | `ClientOutcome` — итоговый статус клиента словами 4.1; `TrainingPhase` — до начала / за 15 минут / идёт / закончилась |
| `training/TrainingTime.kt` | Конец тренировки, `problem`: короче 5, длиннее 600 минут, через полночь |

**Как этим пользоваться:** слой данных собирает `TrainingState` из `TrainingEntity` и участий, вызывает правило и записывает изменённые поля обратно (статусы, причины, `notifiedAt`, `chargeOverridden`, `doneAt` — через `ClubTime.toMillis`). Правила ничего не сохраняют и не знают о Room. Недопустимый переход — `IllegalArgumentException`; экран показывает кнопку, только если `canMarkDone` / `canReturn` / фаза разрешают. `closeAtEnd` вызывается для каждой прошедшей `PLANNED` при открытии приложения и по таймеру — повторный вызов ничего не меняет.

**Тесты:** `ChargeRuleTest` — пример 19 (09:20 / 09:00 / 08:59 / 10:05), ровно в начале, секунды, порог из настроек, причины тренера и клуба, СПТ, предупреждение накануне, нет чипа «Болезнь»; `StatusRulesTest` — 36 случаев: «Проведено» с −15 минут, самозакрытие ПТ, СПТ, сплита с одним отменённым и дежурства, ожидание при выключенном `auto_done_personal`, отмена ПТ со списанием и без, ручное списание, отмена сплита по одному и целиком, отмена после окончания, отметка группы, «Все пришли», «не пришёл» в конце, отмена ребёнка и всей группы, «Вернуть» до и после конца, «Вернуть» одного клиента, таблица итоговых статусов, фазы, полночь; `ClubTimeTest` — «сейчас» без секунд, день по клубу, разница минут через полночь и Новый год.

**Решения** (внесены в ТЗ 4.1, 4.2, 4.14):

- **Время — до минуты.** «Сейчас» — время клуба без секунд, `notified_at` хранится без секунд: тренер видит «Сейчас, 09:00 · за 1 ч» — и списания нет, даже если нажал в 09:00:45. Предупредили ровно в начале — со списанием.
- **Разница времени — по часам клуба** (дни × 1440 + минуты), без перевода в UTC: в России нет перехода на летнее время, а «за сколько предупредили» люди считают по настенным часам.
- **Сплит с одним отменённым закрывается сам**, второй клиент — «Проведено». Иначе ПТ-лимит «0 нажатий» (10.7) ломался бы на каждом сплите с отменой. Так же — типы `OTHER`.
- **Дежурство закрывается само всегда**, независимо от `auto_done_personal`: отмечать в нём нечего, а зарплата считается по проведённым.
- **«Отмечено само» — время конца**, даже если приложение открыли вечером.
- **«Все пришли» закрывает группу сразу** — как «Проведено» у ПТ.
- **Отменены все клиенты — отменена тренировка**, и у группы тоже (ТЗ говорил это только про сплит). Списания детей сохраняются.
- **Вся группа отменена** — у детей нет `notified_at`: списания здесь нет, и ручной переключатель потом сравнивает с правильным «без списания».
- **`charge_overridden`** — только пока итог расходится с правилом; переключили обратно — `false`.
- **«Вернуть» группу после конца** — `PLANNED` с неотмеченными детьми, а не `DONE`: кто пришёл, неизвестно, а «пришли все» молча завысило бы зарплату. Группа попадает в «Нужно сделать».
- **«Вернуть» одного клиента** — отдельное действие; если тренировка была отменена целиком, она возвращается вместе с ним.
- **Причины тренера и клуба** узнаются по тексту, без учёта регистра. Если список чипов станет настраиваемым (5.6), эти два чипа нельзя переименовать и удалить.
- **Тренировка до 24:00 включительно** — 23:10 + 50 минут можно, 23:30 + 50 — нет.

**Проверено локально до сборки:** в облачной сессии Gradle не работает, но компилятор Kotlin 2.4.21 скачивается с GitHub. `shared/domain` собирался им с заменой kotlinx-datetime на `java.time` (только для проверки, в репозиторий не входит) — 60 тестов прошли до push. Настоящая проверка — сборка в Actions.

**Отложено по плану:** перенос плана при отмене и его откат при «Вернуть» — шаг 2.2 (4.3); предупреждение «Изменится зарплата за закрытый месяц» — когда появится `MonthRecord` (шаг 3.1); слова «предупредили за 1 ч 20 мин» — форматы 10.6 (шаг 1.5); кнопки карточки по фазам — шаг 1.14.

## Шаг 1.1 подробно

**Версии:** Room 3.0.3 (пакет `androidx.room3`), `sqlite-bundled` 2.7.1, KSP 2.3.11 (у KSP 2.3.x своя нумерация, не привязана к Kotlin; 2.3.10+ понимает Kotlin 2.4 и AGP 9), kotlinx-coroutines 1.11.0. Room 3, а не 2.8: Room 2.x переведён в режим поддержки (только исправления), Room 3 — линия для Kotlin Multiplatform; переходить потом пришлось бы с переписыванием кода базы.

**Где что:**

| Файл | Что |
| --- | --- |
| `shared/domain/.../domain/Ids.kt` | UUID v7: `Ids.newId(nowMillis)`, момент создания из id |
| `shared/domain/.../domain/model/Enums.kt`, `TimeRange.kt` | 21 перечисление модели (имена значений = формат базы), промежуток «07:00-12:00» |
| `shared/data/.../data/db/entity/*.kt` | Таблицы по подразделам ТЗ: `CoachEntities` (3.2), `ReferenceEntities` (3.3), `ScheduleEntities` (3.4), `ClientEntities` и `TrainingEntities` (3.5) |
| `shared/data/.../data/db/dao/*.kt` | `CoachDao`, `ReferenceDao`, `ScheduleDao`, `ClientDao`, `TrainingDao` |
| `shared/data/.../data/db/PersonalkaDatabase.kt` | База, `SyncFields` — служебные поля 3.1, `Converters` — как типы лежат в SQLite |
| `androidMain/.../DatabaseAndroid.kt`, `jvmMain/.../DatabaseJvm.kt` | `personalkaDatabase(context)` на телефоне, `personalkaDatabase(path)` и база в памяти на компьютере |
| `shared/data/src/jvmTest/...` | `PersonalkaDatabaseTest` и придуманные данные `Samples` |

**Таблицы (21):** `coach`, `coach_settings`, `category_version`, `pay_scheme_version` (3.2); `location`, `training_type`, `rate_version`, `club_rate_grid`, `tier_scheme_version` (3.3); `schedule_block`, `series`, `series_client` (3.4); `client`, `client_group`, `group_member`, `training`, `participation`, `result`, `spt_case`, `wait_entry`, `client_relation` (3.5). Таблицы 3.6–3.8 (деньги, кабинеты и 1С, очередь синхронизации) добавятся в своих шагах новыми версиями базы.

**Тесты:** каждая таблица пишется и читается без потерь; настройки по умолчанию — как в ТЗ 3.2; мягкое удаление прячет запись из списков, но она читается по id; изменение поднимает `version` и не трогает `createdAt`; тренировки за день отбираются и сортируются по времени клуба, в том числе через границу месяца; состав группы на дату; вторая запись на пару «тренировка — клиент» не появляется; база в файле открывается заново, а сам файл, открытый напрямую, хранит строки и целые числа (`PLANNED`, `2026-10-20T17:00`, `2,4`, `92000`, `user_version = 1`). В `shared/domain` — 6 тестов id и промежутка.

**Решения:**

- **Служебные поля** 3.1 — встроенный класс `SyncFields`: колонки `coachId`, `createdAt`, `updatedAt`, `version`, `deletedAt`; моменты — `Long`, миллисекунды UTC. Изменить запись — `sync.touched(now)`, удалить — `sync.deleted(now)` и `upsert`. Списки отбирают `deletedAt IS NULL`, чтение по id отдаёт и удалённые — они нужны синхронизации.
- **Id** — UUID v7 строкой. Время передаётся снаружи: в домене нет часов, тесты не зависят от «сейчас».
- **Даты и время — текстом ISO** («2026-10-20», «17:00», «2026-10-20T17:00»): строки сравниваются и сортируются как даты, их видно в копии и утилите импорта, они не зависят от пояса телефона. **Перечисления** — строками имён.
- **Списки внутри записи** (дни недели «2,4», исключённые даты, типы «как ПТ», промежутки «07:00-12:00,18:00-21:00») — текстом через запятую; пустой список вместо пустого значения: «разовый запрет», «любой день», «любое время».
- **Доли** (доля официальной части, НДФЛ) — целые десятитысячные: 5000 и 1300. Внесено в ТЗ 3.1 и 3.2.
- **Без внешних ключей SQLite:** при синхронизации записи приходят в любом порядке, а «Удалить клиента полностью» стирает сразу. Целостность держит код, который пишет записи. Уникальны пары «тренировка — клиент», «серия — клиент» и родственная связь.
- **Имена:** таблицы — snake_case (`client_group`: слово GROUP занято в SQL), колонки — как свойства Kotlin (`coachId`, `startTime`).
- **Запросы не отбирают по `coachId`:** в телефоне данные одного тренера и данные клуба. Порядок по алфавиту — в коде, не в SQL: SQLite ставит «Ё» после «Я».
- **SQLite встроен в приложение** (`BundledSQLiteDriver`): одна версия на любом телефоне и на компьютере. APK вырос с 31 до 37 МБ — библиотека SQLite для четырёх архитектур процессора. Для RuStore (5.6) можно собирать по архитектурам.
- **Схему версии 1 можно править, пока приложение не открывает базу на телефоне** (первым её откроет шаг 1.5 или 1.6). После этого любое изменение таблиц — новая версия и миграция; схемы версий лежат в `shared/data/schemas`.
- **Схему пишет сборка:** Gradle в облачной сессии не работает, поэтому новую схему в ветку шага коммитит сама сборка («1.1: схема базы из сборки N»). После зелёной сборки — `git pull`. В `main` схема обязана совпадать со сборкой, иначе ошибка и APK не выпускается.
- **Сборка идёт с `--continue`** — в отметках видны все ошибки сразу; предупреждения KSP тоже выводятся отметкой.

**Room 3 — что легко забыть:** конвертеры — `@ColumnTypeConverter` и `@ColumnTypeConverters` (не `@TypeConverter(s)`, иначе KSP пишет только «MissingType: … references a type that is not present»); KSP по целям — `kspAndroid`, `kspJvm`; плагин `androidx.room3` с блоком `room3 { }`; функции DAO — только `suspend` или `Flow`; транзакции — `useWriterConnection { it.immediateTransaction { } }` или `withWriteTransaction`.

**Изменено в ТЗ:** 3.1 — доли целыми десятитысячными; 3.2 — тип `official_share` и `ndfl_rate`; 3.5 — уточнено, что значат `match_slot` и `match_date`.

**Отложено по плану:** физическая очистка удалённых через 90 дней — вместе с синхронизацией (2.9–2.10), когда будет понятно, что удаление уже ушло на сервер.

## Шаг 0.10 подробно

**Версии** (все в [`gradle/libs.versions.toml`](gradle/libs.versions.toml)): Gradle 9.7.1, Kotlin 2.4.21, Android Gradle Plugin 9.3.3, Compose Multiplatform 1.12.2 (Material 3 — 1.12.0-alpha03, другой к этой версии не выпущен), kotlinx-datetime 0.8.0, activity-compose 1.13.0; compileSdk 37, targetSdk 36, minSdk 29 (Android 10); Java 21. Kotlin 2.4.21 проверен с AGP до 9.3 и Gradle до 9.7 — AGP 9.4 и Gradle 9.8 брать вместе с новым Kotlin.

**Модули:**

| Модуль | Цели | Что внутри |
| --- | --- | --- |
| `shared/domain` | Android, JVM | `ClubTime` — пояс клуба по умолчанию `Asia/Yekaterinburg`; kotlinx-datetime |
| `shared/data` | Android, JVM | Пусто, база — шаг 1.1; JVM-цель — для утилиты импорта (файл копии, 1.18) |
| `shared/ui` | Android | Тема 0.2 (`Color.kt`, `Theme.kt` без изменений), пустой экран `App` |
| `androidApp` | — | `MainActivity`, иконка 0.1, тема окна и заставки (кремовая / графитовая) |
| `server` | JVM 21 | Каркас с `main`; Ktor и база — шаг 2.7 |
| `tools/import` | JVM 21 | Утилита импорта: проверка таблиц (шаг 1.17), файл копии — шаг 1.18 |
| `iosApp` | — | Только `README.md`; проект Xcode и iOS-цели модулей — шаг 5.1 |

**Тесты:** `ClubTimeTest` — пояс клуба +5 без летнего времени, день считается по клубу; `ThemeContrastTest` — пары текста не ниже 4,5 : 1 и графики не ниже 3 : 1 в обеих темах, все 16 цветов типов (текст на блоке, полоса на сетке, текст на дежурстве), хранение цвета ключом; `SharedDomainTest` на сервере — JVM-сборка `shared/domain` подключается.

**Решения:**

- **Android-модули по схеме AGP 9:** общие модули — плагин `com.android.kotlin.multiplatform.library` (блок `kotlin { android { } }`), приложение — отдельный модуль `androidApp`; Kotlin в приложении — встроенный в AGP.
- **APK — отладочная сборка**, подписана постоянным ключом из `androidApp/debug.keystore`: каждая новая сборка ставится поверх прежней, данные сохраняются. Номер версии — номер сборки Actions (`0.1.N`). Для RuStore (шаг 5.6) нужен свой ключ в секретах GitHub; при переходе на него приложение придётся один раз переустановить, данные — через свою копию (1.15). Если отладочная сборка окажется медленной в работе — перейти на release-сборку с тем же ключом, она ставится поверх.
- **APK — в релизе «Последняя сборка»**, а не в артефактах Actions: хранилище артефактов на аккаунте AkenoryGit общее для всех закрытых репозиториев (500 МБ) и заполнено. Релизы в эту квоту не входят.
- **Итоги сборки — отметками** (`.github/scripts/annotate.py`): из облачной сессии Claude полный лог Actions не скачивается, а отметки читаются через API. Как смотреть — в `CLAUDE.md`, раздел «Сборка».
- **Системная копия Android выключена** (`allowBackup="false"`, для Android 12+ — `dataExtractionRules` без облака): иначе данные клиентов копировались бы на серверы Google. Прямой перенос с телефона на телефон не запрещён; надёжный путь на новый телефон — своя копия (7.6). Внесено в ТЗ 10.3.
- **Иконка** лежит в `res/mipmap-anydpi/`, а не `-v26`: при minSdk 29 версия в имени папки лишняя (замечание lint). В `docs/mockups/icon/res/` — прежний путь, содержимое то же.
- **targetSdk 36**, хотя доступен 37: lint напоминает (OldTargetApi). Поднимать отдельно, сверив изменения поведения Android 17.
- **iOS-целей пока нет:** на Linux они не собираются, а Kotlin/Native удлиняет каждую сборку. Общий код в `commonMain` пишется без `java.*` и Android, чтобы на шаге 5.1 собрался для iOS.

**Изменено в ТЗ:** 10.3 — строка про системную копию Android.

## Решения, которые действуют дальше

- **Главные копии ТЗ и плана — в репозитории** (`docs/tz`, `docs/plan.md`) с 22.10.2026. Документы в Claude — копии на эту дату, не правятся.
- **Ставки, типы и бонусы** каждый тренер вносит сам в приложении (конструктор типа, шаг 3.6); типы «считать как ПТ» — в настройках ступеней, версиями с даты. Зал — по ставкам ББ; грудничковое 30 мин — целая ПТ.
- **Лист ожидания** (ТЗ 4.16) — шаг 2.4: постоянное время освобождается с концом серии, разовое — при отмене больше чем за 1 час; группы в лист не входят.
- **Макеты этапа 0 согласованы целиком;** настоящая проверка удобства — на телефоне при приёмке этапов. Что проверить в руках — в README папок макетов («Проверить…»).
- **Простота:** бюджет экрана ТЗ 10.7, не больше пяти подсказок (ТЗ 5.20), обучающих экранов нет.
- **Коллег к проверке** Дмитрий подключает сам, когда решит; в план не вносится.
- **Сборка и проверка кода — только в GitHub Actions** (см. `CLAUDE.md`, «Сборка»); работа шага идёт в ветке, в `main` — после зелёной сборки.
- **Экраны** (с шага 1.5): строки дат, времени и денег — только через `shared/domain/format`; широкий экран — `LocalWide`, состояние, которое должно пережить сложение, — над веткой `if (wide)`; экранные тесты — `shared/ui/src/jvmTest` через `runComposeUiTest`.
- **База на телефоне** (с шага 1.6): схема версии 1 закреплена, любое изменение таблиц — новая версия и миграция. Экраны работают с базой через репозитории `shared/data`, записи — в `scope` приложения; формы — из `ui/components/Controls.kt`.
- **Календарь** (с шага 1.9): раскладка, часы сетки, строки блока и прокрутка в минутах — `shared/domain/calendar`; блоки рисуются на Canvas, тесты видят их через семантику `CalendarBlocks`; настройки телефона (масштаб, вид) — `DevicePrefs`, а не база.
- **Виды календаря** (с шага 1.12): `CalendarView` / `CalendarViews` в `shared/domain/calendar`; вид, показ отменённых и масштаб — `DevicePrefs` этого телефона, вид — отдельно для сложенного и разложенного; «День» и «Несколько дней» — одна сетка `DayGrid` с параметром `columns` и одним листанием по дню; фильтр мест — в `itemsOf` / `zonesOf` экрана. С шага 1.12а — «Месяц» (`MonthView`, правила `MonthRules`) и «Список» (`AgendaView`); выбранный день один на все виды (`pickedPage` в `CalendarScreen`): на сетке он идёт за листанием, в «Месяце» и «Списке» листание сетки и страница месяца ждут на нём; строки дня в «Месяце» и «Списке» — общие (`dayRows`).
- **Жесты календаря** (с шага 1.11): правила — `CalendarDrag` в `shared/domain/calendar`; жест разбирает вся сетка (`holdAndDrag` в `DayGrid`), а не колонка дня; перенос пишет `CalendarRepository.move` — окно запрета до записи, флаг вместе со временем, «Отменить» — `undoMove`.
- **Цвета календаря** (с шага 1.13в): блок — цвет места (`Location.color`) оттенком типа (`TrainingType.shade`, 1–4); тона — `PlaceColor` в `shared/ui/.../theme/Color.kt`, оттенок берётся `PlaceTone.block(shade)`. Своего цвета у типа нет.
- **Переходы базы** (с шага 1.13в): база — версии 5 (с шага 3.1); переходы — `shared/data/.../db/Migrations.kt` (`PersonalkaMigrations` подключены в `buildPersonalka`), каждый — с тестом, который строит старую базу по её JSON-схеме из `shared/data/schemas` (`MigrationTest`). Данные для перехода считают правила `shared/domain`.
- **Настройки календаря** (с шага 1.13г): `calendar.settings` (`CalendarSettingsRepository`) — часы, шаг, горизонт, отпуск, списки зон; правила — `CalendarSettingsRules`, строки — `CalendarSettingsFormat`. Экран — `ui/settings/CalendarSettings.kt`, маршрут `SettingsRoute.CALENDAR`.
- **Дневник** (с шага 2.1): правила — `DiaryRules` и `PlanRules` в `shared/domain/training`, строки — `DiaryFormat`; запись — `calendar.diaries` (`DiaryRepository`), правка поля — сразу в тренировку; экран — `DiaryScreen` поверх приложения, ключ `diary` в `App`; голосовой ввод — `VoiceInput` (Android — `AndroidVoice`). «Следующая тренировка» 4.3 — только `PlanRules.next`: перенос плана (2.2) берёт её же.
- **Перенос плана** (с шага 2.2): правила — `PlanCarryRules`, «следующая» — только `nextTraining` (`PlanRules.next`); перенос и откат — внутри `TrainingCardRepository.cancel` / `restore`, вопрос — в `CardResult.carry` / `.uncarry`, ответ — `carry` / `uncarry`; отложенный план забирает `TrainingRepository.create`.
- **«Главная»** (с шага 1.16): правила — `HomeRules` в `shared/domain/home`, строки — `HomeFormat`; тренировки — `calendar.homeTrainings(today)`; пункты «Нужно сделать» — `homeTodos` в `ui/home/HomeScreen.kt`, считаются в `App` (счётчик дел на значке), порядок — `TodoKind`. Новый пункт добавляется туда своим шагом: «Без дневника» — с 2.1 (`DiaryRepository.missing`), «Освободилось» и «Не записаны» — 2.4, деньги — этап 3, «Деньги» — 3.9.
- **Импорт отменён** (23.10.2026, ТЗ 9): данные вносятся вручную; функций импорта в приложении нет и не планируется. Остался код шага 1.17: правила разбора — `ImportRules` в `shared/domain/importing`, чтение xlsx и сборка — `tools/import` (`Check.run` → `CheckResult`); шаг 1.18 и второй запуск (9.5) строятся поверх `CheckResult` и того же файла сопоставления.
- **Резервная копия** (с шага 1.15): `BackupRepository` (`app.backup`) копирует все таблицы базы сам — новая таблица войдёт в копию без правок; правила — `BackupRules`, строки — `BackupFormat`; экран — `ui/settings/DataSettings.kt`, маршрут `SettingsRoute.DATA`; системные окна — `PlatformFiles` (Android — `AndroidFiles`). Код на Java для Android и JVM — в `shared/data/src/javaShared`. При новой версии базы копия старой версии восстанавливается по общим столбцам: если переход базы считает данные (как 1→2), его нужно повторить и для восстановленной копии.
- **Карточка тренировки** (с шага 1.14): правила — `TrainingCardRules` и `CancelRules` в `shared/domain/training`, строки — `TrainingCardFormat`; запись — `calendar.cards` (`TrainingCardRepository`), каждое действие отвечает `CardResult` с `Undo`; экран — `TrainingCardHost` над календарём, ключ — `TrainingCardKey` в `App`. Прошедшие закрываются `closeEnded` каждую минуту.
- **Запреты на несколько мест** (с шага 1.13д): новый запрет — `RestrictionDraft.placeIds`, пишется по запрету на место; в базе запрет по-прежнему одного места.
- **Расписание клиента** (с шага 1.13б): серии клиента — `TrainingRepository.seriesOf`, «Изменить с даты…» — `changeFrom` (форма — `TrainingFormKey.series`), «Завершить» — `endSeries`; правила вкладки — `ClientScheduleRules`. Новая запись с клиентом — `TrainingFormKey.new(clientId = …, weekly = …)`.
- **Дежурство и запрет** (с шага 1.13а): дежурство — тренировка типа DUTY через `TrainingRepository` (ошибки — `TrainingFormRules.dutyProblems`); свой запрет — `RestrictionRepository` (`calendar.restrictions`, правила формы — `RestrictionFormRules`), после любой записи — `recalcRestrictionFlags`; запреты клуба тренер не меняет. Форма — `TrainingFormSheet` с переключателем у новой записи, общая рамка `FormFrame`.
- **Форма тренировки и серии** (с шага 1.13): правила формы — `TrainingFormRules` в `shared/domain/training`; запись — `TrainingRepository` (`calendar.forms`), сохранение отвечает `SaveResult` и ждёт ответов без записи; любое изменение тренировок и серий пишется через `Recorder` и получает `Undo` для «Отменить»; перенос в календаре — через `forms.update`. Форма — одна, поверх оболочки (`TrainingFormSheet`), открывается ключом `TrainingFormKey`.
- **Результаты** (с шага 2.3): правила — `ResultTime` и `ResultRules` в `shared/domain/result`, строки — `ResultFormat`; запись — `ResultRepository` (`clients.results`, в карточке тренировки — `calendar.results`) с `ResultUndo`; форма — `ResultFormPanel`, вкладка — `ResultsTab` в `ui/results`. Кабинет (6.3, шаг 2.12) берёт рекорды и график из тех же `ResultRules.records` / `chart`.
- **Сервер** (с шага 2.7): приложение — `Application.trener(database, auth = …)` в `server/.../Main.kt`, новые маршруты подключаются в его `routing`; настройки — только через `ServerConfig.fromEnv` (новая переменная — с префиксом `TRENER_` и строкой в `deploy/setup.sh`); маршруты API — под `/api/v1`, ошибки — `Errors` (`Api.kt`), тренер из токена — `accounts.session(c, call.bearer())`, запросы — `database.tx { c -> … }` (`Sql.kt`); возможности аккаунта — только `AccountRules` в `shared/domain` (с шага 2.8); таблицы — новыми миграциями `V<N>__<что>.sql`; тесты — `testApplication { application { trener(Database.connect(TestDb.fresh())) } }`. Выкладка и установка — [`deploy/README.md`](deploy/README.md).
- **Кабинет родителя** (с шага 2.11): правила и строки — только `CabinetRules` / `CabinetFormat` в `shared/domain`; сервер читает записи одного клиента в `Cabinets.input` → `CabinetInput` (новый раздел страницы — новое поле там же, чужого во входе быть не должно), HTML — `CabinetHtml` (kotlinx.html, без встроенных стилей и скриптов — CSP), стили — `resources/cabinet/cabinet.css`; адреса — `CabinetRoutes.kt`, ответы страниц — через `cabinetHtml` (заголовки 6.2). Ссылки приложения — `/api/v1/cabinets`.
- **Вход = копия** (с шага 5.1а): копию включает только вход (`SyncRepository.attach` через `turnOnCopy`), выход — через `beforeSignOut`, стирание телефона — только `wipePhone` при пустой очереди; окна — `SyncPanels`, состояние окна — `SyncTools.panel`.
- **Синхронизация** (с шага 2.9): правила — только `SyncRules` в `shared/domain/sync` (одни для сервера и телефона); сервер — `Sync` и `SyncRoutes.kt`, строки телефона хранятся JSON в `sync_row`. Новая таблица телефона — в `SyncRules.ENTITIES`, новая версия базы — `SyncRules.SCHEMA_VERSION` (тест `SyncTablesTest`).
- **Аккаунт в телефоне** (с шага 2.8а): `AccountRepository` (`app.account`) — вход и токен; токен — только через `TokenStore` (Android — `KeystoreTokens`), не в базе и не в копии; запросы к серверу — через `AccountApi` (Ktor, JSON деревом, ошибки — `AccountException` с текстом сервера); синхронизация (2.10) берёт токен оттуда же. Тесты с сервером — `FakeServer` из `shared/data/src/fakeServer` (новые адреса добавлять туда же, по ответам `server`).
- **Деньги** (с шага 3.1): таблицы ТЗ 3.6 — `MoneyDao`; версии по датам и выбор ставки — только `Versions` в `shared/domain/money`; месяц — `YearMonth`. Расчёты этапа 3 (3.2–3.5) — в `shared/domain`, на входе — записи этих таблиц и версий 3.2–3.3. СПТ — `SptRules` (3.4): окно, статусы, доплата в месяц покупки; дела `spt_case` пишет только сверка `reconcileSpt` по проведённым СПТ (3.7а), отметку покупки — `SptRepository`. Выплаты месяца — `Payouts`, итоги E, A, S, R — `Payouts.totals`, план и «не хватает K ПТ» — `SalaryPlan` (3.5); экраны 3.7–3.9 только показывают их.
- **Клиенты** (с шага 1.7): строки и поиск — `ClientRules` и `ClientFormat` в `shared/domain`; окно подтверждения — `Panel` внутри экрана; «Удалить полностью» стирает данные клиента сразу, всё остальное удаляется мягко.
- **Соревнования** (с шага 5.38, ТЗ 5.21): правила и строки — `CompetitionRules` и `CompetitionFormat` в `shared/domain`, данные — `clients.competitions` (`CompetitionRepository`), экраны — `ui/competitions`. Результат старта — обычная запись `result` («соревнования»); заявочное время — только `ResultRules.best` (бассейн соревнования, до его дня). Новая таблица, которую должен получить и телефон прежней версии после обновления, приходит сама: при новой `SCHEMA_VERSION` получение идёт с начала (`sync.schema`).

## Открытые вопросы

- ~~**Платная ли копия на сервере (5.2а)**~~ — *решено 27.10.2026:* копия бесплатна и открыта новому тренеру сразу, выключается в админке (шаг 5.2в). Было: шаг 5.1а это не решал, ждёт Дмитрия: оставить копию у всех с открытой возможностью (как сейчас) или сделать её платной. Сейчас копия включается при входе, если возможность «Копия на сервере» открыта у аккаунта.

- ~~**Сетка ставок клуба**~~ — закрыт 25.10.2026: Дмитрий прислал «Мотивацию тренеров», она встроена на шаге 3.6б.
- ~~**СПТ в приложении (шаг 3.4)**~~ — закрыт 25.10.2026: Дмитрий согласился, сделано на шаге 3.7а.


### Assistant enrollment request and multi-device proof (isolated)
Request-only shared settings and server route; no execution grant or fence. Device-independent future lease and multi-device test matrix in docs/assistant-multidevice-acceptance.md. CI pending. No production changes.


### Device installation / execution lease V18 isolated proof
Persistent synthetic two-installation credential hash and monotonic owner lease, concurrent claim and replay/revoke tests. No route, actual grant/fence, command integration or live state. CI pending.


### Server clock / multi-device protected plan proof
Synthetic-only server canonical timestamp normalization; exact sequence/version authoritative, two actual Room phones; colleague unchanged, tests pending. Remote move/diary normalization, safe lease integration/restore and real device onboarding still required. No activation.

Verified exact source 9fda391de457b83f4712da85a7761397d5cda675: targeted #51817475970/job160196437892 1 server-clock multi-device actual Room and 1 lease test passed; full #51817475844/job160196544946 1631 tests zero failures/skips, APK. No production or real data.


### Consolidated isolated proof
Integrates verified shared enrollment UI and real Chromium test fixture with cumulative clock/lease/diary/move proofs. CI on exact consolidation pending. No production changes.


### V19 remote canonical clock proof (consolidated)
Exact submitted replay stamps and server canonical receipt for actual move and three-row diary; authenticated poll trusted clock with monotonic elapsed and actual domain repository, local matching snapshot normalization only. Tests and Chromium/full CI pending. No production.


### V20 optional diary proof (consolidated)
Mandatory fact; omitted behavior/plan preserved, 1–3 actual mutation rows, exact guarded dependencies, client pendingPlan fallback, protected auxiliary pull. Corrected Chromium health guard from schema16 to schema20. CI pending. No production.


### V21 owner request recognition
Exact owner web admin review using existing password/fake OTP, CSRF, origin and current request ID. Request is recognized only; still no execution credential, fence, activation or write scope. CI pending. No production changes.


### Typed command lease binding (synthetic)
Actual move/diary reserve/commit/ack bound to persistent own installation credential and owner-global lease; missing/revoked credential fails closed and uncertain lease retained. CI pending. No production.


### FINAL VERIFIED CHECKPOINT — isolated only, no production
Source c90b9780445bd0a35f25de3676f25bb1f69ccf19: full #51821233725/job160208541008 SUCCESS 1640 tests, 0 failures/skips, APK. Targeted #51821233751 19 tests (6 move +9 diary +2 browser +1 multi-device clock +1 owner review) success. Actual Chromium #51821233720 11 PASS. Optional V20 and owner review V21 exact full/Chromium evidence in docs/assistant-consolidated-proof.md. Android bounded partial launch/actual names/step2; next select ББ+ПТ before enabled Готово; no full onboarding/restart or actual online Android E2E proven. All code stages remain isolated/default absent; actual production read-only remains 647/schema10, main unchanged. No writes or real grant/fence/credential issuance. Remaining safe pilot gates in consolidated doc. This checkpoint supersedes earlier pending notes.


### Secure installation vault (isolated stage)
Shared compare-and-swap lifecycle, Android Keystore/noBackup, iOS passcode-set device-only Keychain + backup-excluded marker; actual native Android instrumentation and corrected onboarding ББ/ПТ + unsigned iOS compile workflows, full CI pending. No credential issuance/worker or production changes.


### 2026-12-26 — server-only 0.1.763 / schema 26: legacy participation projection
- Owner enrollment was bound, cohort PREPARING; production read-only diagnostics #51952965641 found only missing historical participation fields `confirmedStart` and `coach`. Raw row rewrite was explicitly avoided. Passive exact known-subset projection gives Room's established defaults (null and SELF), preserves explicit values/null and fails closed on other shapes; applied only to the owner's eligible protected/cohort pull and corresponding protected CAS/typed validation. Ordinary foreign/club/no-cohort semantics stay unchanged.
- Exact source 98b77319b45225c05db8cc2c0f6bd87a3e7fa51f; full #51954852484, actual two Android historical baseline/typed move+diary/previous deployed 727 guard rollback #51954852386, targeted #51953776360 and install preservation #51953447324 successful. Previous guard keeps unresolved evidence and losing edit without false ACK; no automatic recovery on mismatch.
- Fresh isolated age-sealed backup/pg_restore-list #51956402417 (no mail, no retention/deletion), root-only exact owner raw digest and prior 727 guard checksum captured. Non-force main FF, actual main #51956527089 passed full tests/APK/schema; public latest-build skipped, separate server-build published. Deploy #51957035915 setup/real deployment/HTTPS all successful. Independent #51957307750 verified live 0.1.763/schema26, exact server-build jar checksum; PostgreSQL and Personalka healthy internally/externally, Planovo200; prior exact 727 guard retained and manual rollback selects 727; root-only env rollback and sealed backup intact; existing durable read grant and enrollment-only configuration unchanged, one active/bound installation, PREPARING 0/1, no scope/key/commands/leases/registry. Exact private raw owner row/seq/revision digest before equals after; historical fields remain missing in stored JSON intentionally. Public mobile fingerprint unchanged build647, no mobile rollout.
- Owner uses the same private APK744 in place: Ещё → Аккаунт → Подготовить базу этого устройства, then personally confirm protected work in web admin when readiness reaches 1/1. No re-enrollment or update needed for this correction. No new grant or cohort transition was made by release; no real write exercised. Scoped key/profile and owner-selected permissions remain separate gates. Rollback only exact 727 guard, never 647 with enrollment/protection evidence; preserve pending data/receipts, no DB restore/downmigration.


### 2026-12-26 — owner pilot scoped runtime 0.1.763 / schema26, new rights off
- Private diagnostic Android 773 (exact source fa5be3eb733bc75e92960cabe9786675e81116f1, full #51980350195 1658 tests zero errors/skips, actual UI #51980350197 success, signed compatible private artifact #51981731762) distinguished local readiness and server baseline, preserved redacted diagnosis across reopening. No public mobile rollout. After owner personally confirmed in web admin, exact live #51984969727 verified ACTIVE cohort, one active/bound/prepared installation, one fence, fresh exact selected report at current cursor, report HTTP200. All write scopes, commands, receipts, leases and registry empty.
- Fresh isolated root-only encrypted DB backup #51985084851 (reviewed pg_dump, pg_restore-list, age pipeline; no email/IMAP/retention deletion, no data change). Protected versioned diary key provision #51985166092: service user read-only0400 raw key on VPS, root-only local age-sealed backup; authenticated outer transport only was placed temporarily in CI, outer decrypted privately while inner remained encrypted, exact inner checksum verified. Owner explicitly approved storing the encrypted recovery file offsite on personal Drive; verified exact one owner permission, shared=false, matching encrypted SHA and size. Ephemeral transport key removed; no raw key or access link in repo. Do not lose independent age recipient recovery credential.
- Scoped runtime activation #51988234912 changed only profile enrollment→scoped and key path, root-only exact prior env backup, same 763 binary/restart only trener; no scope grants or data changes. Independent #51988330774 verified 763/schema26 exact jar, PG and Personalka internal/external health, Planovo200; current owner read preserved, exact active cohort/one baseline/fence, keyring/owner-only offsite copy and fresh sealed DB backup intact, anonymous typed/worker routes denied, all new grants/commands/leases/registry zero, public latest-build fingerprint unchanged build647. Rollback profile by exact saved enrollment-only env on SAME 763 and restart trener; if binary rollback ever needed preserve guard 727, not 647, no DB restore/downmigration or clearing pending evidence. Scoped/profile/key config must be preserved through future deployments, not silently reset.
- Owner alone chooses two separate optional rights: «Перенос одной запланированной тренировки» and «Найти своего клиента и конкретное проведённое занятие, записать дневник», via own web admin «Доступ ассистента → Отдельные права изменений → Сохранить права изменений». Existing read rights remain separate; permission change revokes old browser binding, next authorized access requires one email OTP. Actual typed operations require exact command preview/confirmation and selected phone app open; no production test transaction made and no write access claimed until owner grants and first real requested command is confirmed/read back. Foreground-only pilot, no arbitrary edits/deletes/split fan-out or unattended execution claim.


### 2026-12-26 — owner selected initial write rights; requested next domains
Independent live read-only owner grant check #51988717317: exact own active grant enabled, schedule_read, schedule_move_write, diary_read and diary_create all true; foreign write grants zero; active selected prepared installation and fence verified; commands/receipts/leases/registry zero at check time. Existing 763/schema26 healthy, Planovo200; backup/rollback/key intact. Rights were changed by the owner in his web admin, not by assistant. Existing browser authorization must be renewed once by email OTP. Actual first user-requested diary or move is still required to establish live command success; never create test production records.

Backlog requested by owner, not enabled by current flags:
1. Training results: separately scoped read/create/update of a measured result linked to exact own client, actual completed training, discipline/stroke/distance/unit, time or other metric. Confirm ambiguity, preserve existing result history, no invented measurements. Review actual result/diary domain relationships; distinguish result entries from parent-visible diary text.
2. Competition results: separate permission and command against exact own athlete, actual meet, event/distance/discipline, age/category only as applicable, official vs training result provenance, units/timing format, attempt/duplicate handling and correction history. No overwriting official protocol or other coaches; use actual repository domain and authorization semantics.
3. Broader schedule management: creation, changes beyond one planned move (type/location/duration/attendance/recurring series), cancellation/undo and possible soft deletion as distinct scopes. Check downstream participation, series, billing/payroll and attendance invariants, preview effects, exact row revisions, idempotency, multi-row transactions and recovery; no arbitrary JSON/SQL or blanket grant.
4. Competition athlete lists: separate own roster permission and typed add/remove/edit enrollment; exact competition/event and eligible athlete, duplicate and category validation, preserve team/relay/heat ordering and confirmed official entries; no cross-coach disclosure or publication/external submission without separate authorization.
5. Split diary (future): current one-client exact-lesson flow must fail closed on split; return separate copyable text for two pupils with shared work/next plan and separate behavior, no implicit fan-out or omitted behavior written. Synthetic regression: only A behavior dictated, B later corrected without erasing or leaking A.
Every future domain requires own default-off permissions, existing domain repository + app/sync entrypoint, explicit preview/confirmation, server-authoritative revision/receipt and offline conflict preservation, synthetic two-device/foreign-owner/old-client and rollback validation before any production scope. Priority: prove first real owner-requested diary and planned-training move before expanding domain scopes; no fabricated live tests.
