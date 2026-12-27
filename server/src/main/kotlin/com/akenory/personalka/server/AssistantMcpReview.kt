package com.akenory.personalka.server

import com.akenory.personalka.domain.ClubTime
import io.ktor.http.*
import io.ktor.server.response.header
import io.ktor.server.response.respondText
import io.ktor.server.html.respondHtml
import io.ktor.server.request.receiveParameters
import io.ktor.server.response.respond
import io.ktor.server.routing.*
import kotlinx.html.*
import kotlinx.serialization.json.*

private val reasons = mapOf(
    "MATCHED" to "Записать", "MISSING" to "Нет такого старта", "AMBIGUOUS" to "Неоднозначно",
    "ALREADY_PRESENT" to "Уже записано", "CONFLICT" to "Расхождение", "DUPLICATE" to "Повтор",
    "IN_PROGRESS" to "Уже в обработке", "RELAY" to "Эстафета", "EXCLUDED" to "Исключено",
    "WAITING" to "Ожидает синхронизации телефона", "QUEUED" to "В очереди", "RESERVED" to "В работе на устройстве", "COMMITTED" to "Ожидает подтверждения телефона",
    "ACKNOWLEDGED" to "Сохранено и подтверждено телефоном", "REVOKED" to "Отозвано",
    "EXPIRED" to "Срок истёк", "CANCELLED" to "Отменено",
    "DNS" to "Не стартовал", "DQ" to "Дисквалификация",
)

/** Approval is deliberately not an MCP capability. No bearer, supplied coach ID or model confirmation is sufficient. */
internal fun Route.mcpReview(db:Database,a:McpAccess,batches:McpBatches,stage:AssistantLinkedCompetitionResultCreateStage) {
    get("$MCP_ADMIN/style.css") {
        call.respondText(MCP_STYLE,ContentType.Text.CSS)
    }
    get(MCP_ADMIN) {
        call.mcpHeaders()
        if(call.request.cookies[AdminSessions.COOKIE]==null) return@get call.respondHtml {
            mcpPage("AI-помощники") {
                p { +"Войдите в админку владельца, затем выберите «AI-помощники»." }
                a(href="/admin"){+"Открыть админку"}
            }
        }
        val info=db.tx { c ->
            val session=a.admin(c,call) ?: return@tx null
            val rev=a.policy(c)?.revision
            batches.expire(c)
            val connections=c.query("""SELECT scope,redirect_uri FROM assistant_mcp_connection
              WHERE coach_id=? AND revoked_ms IS NULL AND code_hash IS NULL AND grant_revision=? AND created_ms>?""",
                a.owner,rev,a.now()-30L*86_400_000){it.getString(1) to it.getString(2)}
            val recent=c.query("""SELECT b.id,b.created_ms,x.redirect_uri FROM assistant_mcp_batch b
                JOIN assistant_mcp_connection x ON x.id=b.connection_id AND x.coach_id=b.coach_id
                WHERE b.coach_id=? ORDER BY b.created_ms DESC,b.id LIMIT 30""",a.owner){
                    Triple(it.getString(1),it.getLong(2),McpProvider.forRedirect(it.getString(3))?.name.orEmpty())
                }
            Dashboard(session.csrf,connections,recent,a.providers(c),rev!=null)
        } ?: return@get call.respond(HttpStatusCode.Forbidden)
        call.respondHtml {
            mcpPage("AI-помощники") {
                a(href="/admin"){+"‹ Админка"}
                if(a.config.hosted) {
                    if(!info.ready) p { +"Для подключения разрешите чтение расписания в дополнительных настройках." }
                    p { +"Можно подключить оба сервиса. Каждую запись вы подтверждаете отдельно." }
                    for(provider in McpProvider.entries) {
                        val active=provider in info.enabled
                        val sessions=info.connections.filter{it.second in provider.callbacks}
                        section {
                            h2 { +provider.name }
                            p { +when {
                                sessions.any{it.first=="work"} -> "Подключён · чтение и предложения"
                                sessions.isNotEmpty() -> "Подключён · только чтение"
                                active -> "Ожидает подключения"
                                else -> "Отключён"
                            } }
                            if(active && info.ready) {
                                if(sessions.isEmpty()) steps(provider,a.resource)
                                else details { summary { +"Как подключить ещё раз" }; steps(provider,a.resource) }
                            }
                            if(active || info.ready) form(action=MCP_ADMIN,method=FormMethod.post) {
                                hiddenValue("csrf",info.csrf);hiddenValue("provider",provider.name)
                                button(name="action",classes=if(active)"secondary" else "primary") {
                                    value=if(active)"disable" else "enable"
                                    +((if(active)"Отключить " else "Подключить ")+provider.name)
                                }
                            }
                        }
                    }
                    p { a(href="/admin/coaches/"+a.owner+"#assistant-options"){+"Дополнительно · права и устройства"} }
                } else p { +(a.config.client+" · подключений "+info.connections.size) }
                if(info.recent.isNotEmpty()) details {
                    summary { +"Журнал запросов" }
                    ul {
                        info.recent.forEach { (id,time,label) ->
                            li { a(href="$MCP_ADMIN/status?batch=$id") { +("$label · ${ClubTime.now(time)} · "+id.take(8)) } }
                        }
                    }
                }
                if(!a.config.hosted || info.enabled.isNotEmpty()) {
                    p { +"Отключение снимет ожидающие задания. Начатые записи требуют сверки. Сохранённые данные останутся." }
                    form(action=MCP_ADMIN,method=FormMethod.post) {
                        hiddenValue("csrf",info.csrf);hiddenValue("action","stop")
                        button(classes="secondary") { +"Отключить все подключения MCP" }
                    }
                }
            }
        }
    }
    get("$MCP_ADMIN/status") {
        call.mcpHeaders()
        val id=call.request.queryParameters["batch"] ?: return@get call.respond(HttpStatusCode.BadRequest)
        val (csrf,status)=db.tx { c ->
            val session=a.admin(c,call) ?: return@tx null
            session.csrf to (batches.ownerStatus(c,id) ?: return@tx null)
        } ?: return@get call.respond(HttpStatusCode.Forbidden)
        val rows=status.getValue("rows").jsonArray.map{it.jsonObject}
        call.respondHtml {
            mcpPage("Состояние запроса") {
                p { +id }
                if(status.text("state")=="WAITING") p {
                    +("Срок ожидания до "+ClubTime.now(status.getValue("expires_ms").jsonPrimitive.long).toString())
                }
                ol { rows.forEach { row ->
                    li {
                        +reasons.getValue(row.text("outcome"))
                        val receipt=row["receipt"]?.jsonObject
                        if(receipt!=null) small { +(" · "+receipt.entries.joinToString { (k,v)->k+"="+v.jsonPrimitive.content }) }
                    }
                } }
                if(status.text("state")=="PREVIEW") a(href="$MCP_ADMIN/review?batch=$id"){+"Проверить предложение"}
                if(rows.any{it.text("outcome") in setOf("QUEUED","WAITING")}) {
                    p { +"Отмена затронет только строки, которые телефон ещё не взял в работу." }
                    form(action=MCP_ADMIN,method=FormMethod.post) {
                        hiddenValue("csrf",csrf);hiddenValue("batch",id);hiddenValue("action","withdraw")
                        button { +"Снять оставшиеся строки с очереди" }
                    }
                }
                p { a(href=MCP_ADMIN){+"Все подключения"} }
            }
        }
    }
    get("$MCP_ADMIN/review") {
        call.mcpHeaders()
        val id=call.request.queryParameters["batch"] ?: return@get call.respond(HttpStatusCode.BadRequest)
        if(call.request.cookies[AdminSessions.COOKIE]==null) {
            return@get call.respondHtml {
                mcpPage("Вход в Персоналку") {
                    p { +"Войдите как владелец, затем обновите эту страницу." }
                    a(href="/admin",target="_blank"){+"Войти в админку"}
                }
            }
        }
        val (csrf,review,ready)=db.tx { c ->
            val session=a.admin(c,call) ?: return@tx null
            val r=batches.review(c,id) ?: return@tx null
            Triple(session.csrf,r,stage.ready(c))
        } ?: return@get call.respond(HttpStatusCode.Forbidden)
        val q=review.data.getValue("query").jsonObject
        val count=review.outcomes.count{it=="MATCHED"}
        call.respondHtml {
            val moving="training_id" in q
            mcpPage(if(moving) "Проверка переноса" else "Проверка протокола") {
                if(moving) {
                    p { +("Разовая персональная тренировка • "+q.text("training_id")) }
                    p { +review.label }
                    p { +review.data.text("lesson") }
                    p { +("Было "+q.text("old_start")+" → станет "+q.text("new_start")) }
                    p { +"Длительность и участники сохраняются. Окончательная проверка пересечений на телефоне." }
                } else {
                    h2 { +q.text("event_name") }
                    p { +"${q.text("date")} · бассейн ${q.number("pool_m")} м · ${review.label}" }
                    p { +"Будут отправлены только отмеченные «Записать». Заявочные времена и места не изменятся. Автоматического удаления после записи нет." }
                    ol {
                        q.getValue("rows").jsonArray.forEachIndexed { index,item ->
                            val row=item.jsonObject
                            li {
                                strong { +reasons.getValue(review.outcomes[index]) }
                                val cs=row["time_cs"]?.jsonPrimitive?.int
                                val year=row["birth_year"]?.jsonPrimitive?.int?.toString() ?: "год не указан"
                                val time=cs?.let { "${it/6000}:${(it/100%60).toString().padStart(2,'0')}.${(it%100).toString().padStart(2,'0')} ($it сотых)" } ?: "—"
                                +" · ${row.text("name")} · $year · ${row.number("distance_m")} м · ${row.text("style")} · $time"
                                small { +" · старт ${row.text("start_id")}" }
                            }
                        }
                    }
                }
                if(!ready) p { +"Для немедленной записи откройте приложение на подключённых телефонах и дождитесь синхронизации." }
                if(!moving && count>0) p { +"Можно подтвердить импорт на ближайшие 24 часа. При следующем открытии приложения на привязанном телефоне сервер повторит сверку. Изменённые строки будут пропущены. До начала обработки задание можно снять в журнале." }
                form(action=MCP_ADMIN,method=FormMethod.post) {
                    hiddenValue("csrf",csrf);hiddenValue("batch",id)
                    if(ready && count>0) button(name="action"){value="submit";+"Подтвердить запись · $count"}
                    if(!moving && count>0) button(name="action"){value="defer";+"Подтвердить при следующей синхронизации · $count"}
                    button(name="action"){value="cancel";+"Отменить пакет"}
                }
            }
        }
    }
    post(MCP_ADMIN) {
        call.mcpHeaders()
        if(call.request.headers["Origin"]!=a.access.origin) return@post call.respond(HttpStatusCode.Forbidden)
        val f=call.receiveParameters()
        val result=db.tx { c ->
            val s=a.admin(c,call) ?: return@tx null
            if(!f.singleFields() || !sameText(s.csrf,f["csrf"])) return@tx null
            if(a.config.hosted && f["action"] in listOf("enable","disable")) {
                val provider=McpProvider.entries.singleOrNull { it.name==f["provider"] } ?: return@tx null
                val policy=a.policy(c)
                if(f["action"]=="enable") {
                    if(policy==null) return@tx null
                    c.update("INSERT INTO assistant_mcp_provider(coach_id,provider) VALUES(?,?) ON CONFLICT DO NOTHING",a.owner,provider.name)
                } else {
                    a.discardConsents(provider.name)
                    val ids=c.query("SELECT id,redirect_uri FROM assistant_mcp_connection WHERE coach_id=? AND revoked_ms IS NULL",a.owner) {
                        it.getString(1) to it.getString(2)
                    }
                    ids.filter { it.second in provider.callbacks }.forEach { batches.revoke(c,it.first) }
                    c.update("DELETE FROM assistant_mcp_provider WHERE coach_id=? AND provider=?",a.owner,provider.name)
                }
                return@tx "dashboard"
            }
            if(f["action"]=="stop") {
                a.policy(c)
                batches.revoke(c)
                if(a.config.hosted) c.update("DELETE FROM assistant_mcp_provider WHERE coach_id=?",a.owner)
                return@tx "Доступ MCP отозван."
            }
            val id=f["batch"] ?: return@tx null
            if(f["action"]=="withdraw") {
                batches.ownerStatus(c,id,withdraw=true) ?: return@tx null
                return@tx "Очередь остановлена. Проверьте уже начатые операции в журнале."
            }
            val review=batches.review(c,id) ?: return@tx null
            when(f["action"]) {
                "cancel" -> {
                    batches.cancel(c,McpPrincipal(review.connection,review.revision,true),id)
                    "Пакет отменён."
                }
                "defer" -> {
                    if(!batches.defer(c,id,review)) return@tx "Нельзя отложить этот запрос. Проверьте привязку устройств и предыдущий отложенный импорт в журнале."
                    "Ожидает открытия приложения в течение суток. Импорт пока не выполнен."
                }
                "submit" -> {
                    if("MATCHED" !in review.outcomes || !batches.submit(c,id,review)) return@tx null
                    "Проверка завершена. Изменённые строки пропущены. Оставьте телефон открытым и запросите итог по строкам у помощника."
                }
                else -> null
            }
        } ?: return@post call.respond(HttpStatusCode.Forbidden)
        if(result=="dashboard") {
            call.response.header(HttpHeaders.Location,MCP_ADMIN)
            return@post call.respond(HttpStatusCode.SeeOther)
        }
        call.respondHtml {
            mcpPage("Помощник") {
                p { +result }
                if(f["action"]!="stop") a(href="$MCP_ADMIN/status?batch="+f["batch"]){+"Проверить итог по строкам"}
                p { a(href=MCP_ADMIN){+"Подключения и журнал"} }
            }
        }
    }
}

private class Dashboard(val csrf:String, val connections:List<Pair<String,String>>,
    val recent:List<Triple<String,Long,String>>,val enabled:List<McpProvider>, val ready:Boolean)

private fun FlowContent.steps(provider:McpProvider,resource:String) {
    p { +"Скопируйте адрес сервера" }
    code { +resource }
    p { +when(provider) {
        McpProvider.ChatGPT -> "В веб-версии откройте настройки приложений. Включите режим разработчика, если он доступен. Создайте приложение «Персоналка», вставьте адрес и выберите OAuth."
        McpProvider.Claude -> "В разделе Connectors выберите Add custom connector. Назовите его «Персоналка» и вставьте адрес."
    } }
    a(href=provider.settings,target="_blank") { attributes["rel"]="noopener noreferrer"; +("Открыть настройки "+provider.name+" ↗") }
    p { +"Завершите вход в этом браузере и подтвердите доступ. Если пункта нет, проверьте тариф и разрешения администратора." }
}

private const val MCP_STYLE="""
:root{color-scheme:light dark;--paper:#fff;--bg:#f4f6fb;--fg:#192541;--muted:#516078;--line:#dce1ec;--link:#354cc5}
@media(prefers-color-scheme:dark){:root{--paper:#192337;--bg:#101726;--fg:#f1f4ff;--muted:#c0cbe0;--line:#36415c;--link:#a7bcff}}
body{margin:0 auto;padding:24px 18px 64px;max-width:620px;background:var(--bg);color:var(--fg);font:16px/1.5 system-ui,sans-serif;overflow-wrap:anywhere}
h1{font-size:28px;letter-spacing:-.7px;margin:6px 0}h2{font-size:21px;margin:0}p,small{color:var(--muted)}
section,li{background:var(--paper);border:1px solid var(--line);border-radius:18px;margin:14px 0;padding:18px}
li{margin:8px 0;padding:12px}strong,small{display:block}a,summary{color:var(--link);font-weight:600;cursor:pointer}
code{user-select:all;display:block;padding:12px;border-radius:10px;background:var(--bg);font-size:15px}
details{margin:14px 0}button{display:block;width:100%;margin-top:10px;min-height:46px;padding:12px;border:none;border-radius:12px;background:#424dd7;color:white;font:600 16px system-ui;cursor:pointer}
button.secondary,button[value=cancel],button[value=deny]{background:transparent;color:var(--link);border:1px solid var(--line)}
"""
