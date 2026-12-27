package com.akenory.personalka.server

import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationStopped
import io.ktor.server.application.install
import io.ktor.server.application.log
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.routing.routing
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.slf4j.LoggerFactory
import kotlin.system.exitProcess
import kotlin.time.Duration.Companion.hours

/** Версия сборки (0.1.N) — из манифеста файла сервера; при запуске из Gradle — «разработка». */
val serverVersion: String = Database::class.java.`package`?.implementationVersion ?: "разработка"

/** Всё приложение сервера: подключается и в службе, и в тестах (`testApplication`). */
fun Application.trener(
    database: Database,
    version: String = serverVersion,
    auth: Auth = Auth(NoMailer, emptySet()),
    sync: Sync = Sync(),
    cabinets: Cabinets = Cabinets(sync.now),
    limit: RateLimit = RateLimit(now = sync.now),
    server: ServerState = ServerState(version, null),
    assistant: AssistantAccess? = null,
    assistantValidation: AssistantMoveValidationStage? = null,
    syncFenceProof: OwnerSyncFenceProof? = null,
    protectedCasProof:OwnerProtectedCasProof?=null,
    assistantTypedMove: AssistantTypedMoveStage? = null,
    assistantDiaryWire: AssistantDiaryWireStage? = null,
    assistantEnrollmentProof: AssistantEnrollmentRequestProof? = null,
    assistantWriteRuntime:AssistantWriteRuntime?=null,
    assistantCompetitionResultStage:AssistantCompetitionResultCreateStage?=null,
    mcpClient:McpClientConfig?=null,
) {
    require(assistantWriteRuntime==null||(assistantWriteRuntime.owner==assistant?.coachId&&assistantEnrollmentProof==null&&assistantTypedMove==null&&assistantDiaryWire==null&&assistantCompetitionResultStage==null))
    val enrollment=assistantWriteRuntime?.enrollment?:assistantEnrollmentProof
    val move=assistantWriteRuntime?.move?:assistantTypedMove
    val diary=assistantWriteRuntime?.diary?:assistantDiaryWire
    val result=assistantWriteRuntime?.result?:assistantCompetitionResultStage
    install(CallLogging) {
        // Токен кабинета в журнал не попадает (6.2): ссылка — как пароль.
        format { call -> "${call.response.status()}: ${call.request.local.method.value} ${maskCabinet(call.request.local.uri)}" }
    }
    apiErrors()
    monitor.subscribe(ApplicationStopped) { database.close() }
    routing {
        health(version, database)
        auth(database, auth)
        enrollment?.let { assistantEnrollmentRequest(database, auth, sync.now, it) }
        sync(database, auth, sync, syncFenceProof,protectedCasProof?:ProtectedRegistryGuard(sync.now))
        cabinets(database, auth, cabinets, limit)
        admin(database, auth)
        adminSite(database, auth, limit, server, cabinets, assistant, enrollment,assistantWriteRuntime,
            mcpClient!=null && result?.linked!=null && assistant?.mode==AssistantMode.DURABLE_OTP)
        assistant?.let {
            assistantSite(database, auth, it, sync.now,assistantWriteRuntime)
            if (assistantValidation != null && it.mode == AssistantMode.DURABLE_OTP)
                assistantMoveValidation(database, auth, it, sync.now, assistantValidation)
            if(move!=null && it.mode==AssistantMode.DURABLE_OTP)
                assistantTypedMoveProof(database,auth,it,sync.now,move)
            if(diary!=null&&it.mode==AssistantMode.DURABLE_OTP)
                assistantDiaryWireProof(database,auth,it,sync.now,diary)
            if(result!=null&&it.mode==AssistantMode.DURABLE_OTP) {
                val mcp=if(mcpClient!=null && result.linked!=null)
                    assistantMcp(database,auth,it,sync.now,mcpClient,result.linked,move) else null
                assistantCompetitionResultCreateProof(database,auth,it,sync.now,result,mcp)
            }
        }
    }
}

/** Удалённые больше 90 дней назад записи синхронизации стираются при запуске и потом раз в сутки (7.2, п. 6). */
fun Application.purgeDaily(database: Database, sync: Sync) {
    launch {
        while (true) {
            try {
                val purged = database.tx { sync.purge(it) }
                // Retire expired reviews even if nobody reconnects or the optional MCP routes are off.
                database.tx { c ->
                    val now=sync.now()
                    c.update("""UPDATE assistant_mcp_batch SET state='EXPIRED',cipher=NULL,nonce=NULL,decided_ms=?
                        WHERE state IN ('PREVIEW','WAITING') AND deadline_ms<=?""",now,now)
                    c.update("DELETE FROM assistant_mcp_spent_refresh WHERE expires_ms<=?",now)
                }
                if (purged > 0) log.info("Стёрто удалённых записей синхронизации: $purged")
            } catch (e: Exception) {
                log.error("Не удалось стереть старые удалённые записи: ${e.message}", e)
            }
            delay(24.hours)
        }
    }
}

/**
 * Запуск службы `trener.service` (ТЗ 7.4): настройки из окружения, миграции, затем порт.
 * Ошибка настроек или базы — выход с кодом 1: systemd перезапустит через 5 секунд, а выкладка увидит,
 * что /health не отвечает, и откатит версию.
 */
fun main() {
    val log = LoggerFactory.getLogger("trener")
    val config = try {
        ServerConfig.fromEnv()
    } catch (e: IllegalArgumentException) {
        log.error(e.message)
        exitProcess(1)
    }
    log.info("Сервер «Персоналки» $serverVersion: $config")
    val database = try {
        Database.connect(config)
    } catch (e: Exception) {
        log.error("База не открылась: ${e.message}", e)
        exitProcess(1)
    }
    log.info("Схема базы — версия ${database.schemaVersion}")
    val auth = Auth(config.mailer(), config.adminEmails)
    val sync = Sync()
    val access=AssistantAccess.fromEnv(config.domain)
    val writeRuntime=try{runBlocking{AssistantWriteRuntime.prepare(database,auth,access,config,sync.now,System.getenv())}}
        catch(_:Exception){log.warn("Assistant write profile unavailable; ordinary guard and existing read-only access remain active");null}
    embeddedServer(Netty, port = config.port, host = config.host) {
        trener(database, auth = auth, sync = sync, server = ServerState(serverVersion, java.io.File(config.backupStatus)),
            assistant = access,assistantWriteRuntime=writeRuntime,mcpClient=if(System.getenv("TRENER_ASSISTANT_MCP")==null && writeRuntime?.linkedResultScopeAvailable==true)
                McpClientConfig.managed() else McpClientConfig.fromEnv(System.getenv()))
        purgeDaily(database, sync)
    }.start(wait = true)
}
