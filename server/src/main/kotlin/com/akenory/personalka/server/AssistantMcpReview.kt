package com.akenory.personalka.server

import com.akenory.personalka.domain.ClubTime
import io.ktor.http.HttpStatusCode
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
    get(MCP_ADMIN) {
        call.mcpHeaders()
        val info=db.tx { c ->
            val session=a.admin(c,call) ?: return@tx null
            val rev=a.policy(c)?.revision
            batches.expire(c)
            val connections=c.query("""SELECT scope,client_id FROM assistant_mcp_connection
              WHERE coach_id=? AND revoked_ms IS NULL AND code_hash IS NULL AND grant_revision=? AND created_ms>?""",
                a.owner,rev,a.now()-30L*86_400_000){it.getString(2)+" · "+if(it.getString(1)=="read")"Чтение" else "Рабочий доступ"}
            val recent=c.query("""SELECT id,created_ms FROM assistant_mcp_batch WHERE coach_id=?
                ORDER BY created_ms DESC,id LIMIT 30""",a.owner){it.getString(1) to it.getLong(2)}
            Triple(session.csrf,connections,recent)
        } ?: return@get call.respond(HttpStatusCode.Forbidden)
        call.respondHtml {
            mcpPage("Подключения MCP") {
                if(info.second.isEmpty()) p { +"Нет активных подключений" }
                info.second.forEach { p { +it } }
                p { +"Отключение остановит новые запросы и снимет задания из очереди. Начатые записи требуют сверки с телефоном. Сохранённые результаты останутся." }
                form(action=MCP_ADMIN,method=FormMethod.post) {
                    hiddenValue("csrf",info.first);hiddenValue("action","stop")
                    button { +"Отключить все подключения MCP" }
                }
                h2 { +"Последние запросы" }
                ul {
                    info.third.forEach { (id,time) ->
                        li { a(href="$MCP_ADMIN/status?batch=$id") { +("${ClubTime.now(time)} · "+id.take(8)) } }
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
                    p { +review.data.text("lesson") }
                    p { +("Было "+q.text("old_start")+" → станет "+q.text("new_start")) }
                    p { +"Длительность и участники сохраняются. Окончательная проверка пересечений на телефоне." }
                } else {
                    h2 { +q.text("event_name") }
                    p { +"${q.text("date")} · бассейн ${q.number("pool_m")} м · ${a.config.client}" }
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
            if(f["action"]=="stop") {
                a.policy(c)
                batches.revoke(c)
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
        call.respondHtml {
            mcpPage("Помощник") {
                p { +result }
                if(f["action"]!="stop") a(href="$MCP_ADMIN/status?batch="+f["batch"]){+"Проверить итог по строкам"}
                p { a(href=MCP_ADMIN){+"Подключения и журнал"} }
            }
        }
    }
}
