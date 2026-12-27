package com.akenory.personalka.server

import com.akenory.personalka.domain.account.AccountRules
import com.akenory.personalka.domain.account.Feature
import com.akenory.personalka.domain.account.FeatureGrant
import com.akenory.personalka.domain.cabinet.CabinetUse
import com.akenory.personalka.domain.cabinet.CabinetVisitRules
import com.akenory.personalka.domain.format.AccountFormat
import com.akenory.personalka.domain.format.AdminFormat
import com.akenory.personalka.domain.format.CabinetLinkFormat
import com.akenory.personalka.domain.format.ClubFormat
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.html.ButtonType
import kotlinx.html.FlowContent
import kotlinx.html.FormMethod
import kotlinx.html.HTML
import kotlinx.html.InputType
import kotlinx.html.a
import kotlinx.html.body
import kotlinx.html.button
import kotlinx.html.div
import kotlinx.html.form
import kotlinx.html.h1
import kotlinx.html.h2
import kotlinx.html.h3
import kotlinx.html.head
import kotlinx.html.header
import kotlinx.html.id
import kotlinx.html.details
import kotlinx.html.summary
import kotlinx.html.input
import kotlinx.html.label
import kotlinx.html.lang
import kotlinx.html.li
import kotlinx.html.link
import kotlinx.html.main
import kotlinx.html.meta
import kotlinx.html.p
import kotlinx.html.section
import kotlinx.html.span
import kotlinx.html.title
import kotlinx.html.ul

/**
 * HTML админки (шаг 5.2б; макет `admin/adminka-maket.png` в файлах проекта): стили кабинета `/cabinet.css` и свои
 * дополнения `/admin.css`, без JavaScript. Слова — из [AdminFormat] и [ClubFormat]; текст экранирует kotlinx.html.
 */
object AdminHtml {
    const val CSS_PATH = "/admin.css"

    /** Якорь раздела «Кабинеты клиентов» на странице тренера. */
    const val CABINETS_ID = "cab"

    /** Вход: почта и пароль; [error] — что не так. */
    fun login(html: HTML, error: String?) = html.shell(narrow = true) {
        h1 { +AdminFormat.SIGN_IN }
        p("mut") { +AdminFormat.SIGN_IN_NOTE }
        form(action = "/admin/login", method = FormMethod.post, classes = "frm cf") {
            field("email", AccountFormat.EMAIL, InputType.email, "username", error != null)
            field("password", AccountFormat.PASSWORD, InputType.password, "current-password", error != null)
            error?.let { message(it) }
            button(type = ButtonType.submit, classes = "btn") { +AdminFormat.NEXT }
        }
    }

    /** Код из письма; [note] — куда ушёл код, [error] — неверный код. */
    fun code(html: HTML, email: String, note: String?, error: String?) = html.shell(narrow = true) {
        h1 { +AdminFormat.CODE_TITLE }
        note?.let { p("mut") { +it } }
        form(action = "/admin/code", method = FormMethod.post, classes = "frm cf") {
            input(InputType.hidden, name = "email") { value = email }
            label("vh") {
                htmlFor = "code"
                +AdminFormat.CODE_TITLE
            }
            input(InputType.text, name = "code", classes = if (error != null) "inp err" else "inp") {
                id = "code"
                attributes["inputmode"] = "numeric"
                maxLength = "6"
                autoComplete = "one-time-code"
                autoFocus = true
                placeholder = "······"
            }
            error?.let { message(it) }
            button(type = ButtonType.submit, classes = "btn") { +AdminFormat.ENTER }
        }
        div("ft") { linkTo("/admin", AdminFormat.AGAIN) }
    }

    /** Тренеры сервера с «Приостановить» / «Возобновить» и журнал. */
    fun coaches(html: HTML, page: AdminPage, now: LocalDateTime) = html.shell(narrow = false) {
        val today = now.date
        header("hd adm-top") {
            h1 { +AdminFormat.coaches(page.coaches.size) }
            form(action = "/admin/logout", method = FormMethod.post) {
                csrf(page.session.csrf)
                button(type = ButtonType.submit, classes = "btn sec adm-small") { +AdminFormat.SIGN_OUT }
            }
        }
        if(page.mcpAvailable) p { a(href=MCP_ADMIN,classes="btn"){+"AI-помощники"} }
        p(if (AdminFormat.serverAlarm(page.server, now)) "adm-srv msg" else "adm-srv mut num") { +AdminFormat.server(page.server, now) }
        section("sec") {
            p("mut") { +ClubFormat.PRIVATE }
            ul("card lst") {
                for (s in page.coaches) {
                    li("it adm-row") {
                        div("adm-who") {
                            a(href = "/admin/coaches/${s.coach.id}", classes = "b lnk-row") { +ClubFormat.name(s.coach.displayName, s.coach.id == page.session.coach.id) }
                            span("mut") { +s.coach.email }
                            span(if (s.coach.suspended) "" else "mut") {
                                +ClubFormat.status(s.coach.confirmed, s.coach.suspended, s.syncedAt?.club()?.date, s.cabinets, today)
                            }
                            span("mut") { +openLine(page.grants[s.coach.id].orEmpty(), today) }
                            page.usage[s.coach.id]?.let(AdminFormat::usage)?.let { line ->
                                a(href = "/admin/coaches/${s.coach.id}#$CABINETS_ID", classes = "mut adm-use") { +line }
                            }
                        }
                        if (!s.coach.admin) {
                            val suspend = !s.coach.suspended
                            form(action = "/admin/coaches/${s.coach.id}/${if (suspend) "suspend" else "resume"}", method = FormMethod.post) {
                                csrf(page.session.csrf)
                                button(type = ButtonType.submit, classes = "btn sec adm-small") {
                                    attributes["title"] = if (suspend) ClubFormat.SUSPEND_NOTE else ClubFormat.RESUME_NOTE
                                    +(if (suspend) ClubFormat.SUSPEND else ClubFormat.RESUME)
                                }
                            }
                        }
                    }
                }
            }
        }
        section("sec") {
            h2 { +AdminFormat.DEFAULTS }
            form(action = "/admin/defaults", method = FormMethod.post, classes = "card adm-form") {
                csrf(page.session.csrf)
                for (f in Feature.entries) {
                    label("chk") {
                        input(InputType.checkBox, name = "f") {
                            value = f.code
                            checked = f in page.defaults
                        }
                        span { +f.title }
                    }
                }
                p("mut") { +AdminFormat.DEFAULTS_NOTE }
                button(type = ButtonType.submit, classes = "btn sec adm-small") { +AdminFormat.SAVE }
            }
        }
        section("sec") {
            h2 { +AdminFormat.LOG }
            if (page.log.isEmpty()) {
                p("mut") { +AdminFormat.LOG_EMPTY }
            } else {
                ul("card lst") {
                    for (row in page.log) {
                        li("it mut num") { +AdminFormat.log(row.at.club(), today.year, logParts(row)) }
                    }
                }
            }
        }
    }

    /** Возможности тренера: переключатель и дата «до» у каждой; «Сохранить» заменяет все разом. */
    fun coach(html: HTML, page: AdminCoachPage) = html.shell(narrow = true, sameOriginForms = page.assistantGrant != null) {
        div("ft") { a(href = "/admin") { +("← " + AdminFormat.ALL_COACHES) } }
        header("hd") {
            h1 { +ClubFormat.name(page.coach.coach.displayName, page.coach.coach.id == page.session.coach.id) }
            p("mut") { +page.coach.coach.email }
        }
        val grants = page.grants.associate { it.feature to it.until }
        form(action = "/admin/coaches/${page.coach.coach.id}/features", method = FormMethod.post, classes = "frm cf") {
            csrf(page.session.csrf)
            h2 { +AdminFormat.FEATURES }
            ul("card lst") {
                for (f in Feature.entries) {
                    li("it adm-feat") {
                        label("chk") {
                            input(InputType.checkBox, name = "f") {
                                value = f.code
                                checked = f in grants
                            }
                            span("adm-who") {
                                span("b") { +f.title }
                                span("mut") { +AdminFormat.note(f) }
                            }
                        }
                        label("adm-until") {
                            span("mut") { +AdminFormat.UNTIL }
                            input(InputType.date, name = "until_${f.code}", classes = "inp") {
                                grants[f]?.let { value = it.toString() }
                            }
                        }
                    }
                }
            }
            p("mut") { +AdminFormat.UNTIL_HINT }
            page.error?.let { message(it) }
            button(type = ButtonType.submit, classes = "btn") { +AdminFormat.SAVE }
            p("mut") { +AdminFormat.APPLIES }
        }
        fun FlowContent.permissions() {
            page.assistantGrant?.let { assistantGrant(page, it) }
            page.assistantEnrollmentRequests?.let{ assistantEnrollment(page,it) }
            page.assistantCohort?.let{assistantCohort(page,it)}
        }
        if(page.mcpAvailable) {
            section("sec") {
                a(href=MCP_ADMIN,classes="btn"){+"AI-помощники"}
                details {
                    id="assistant-options"
                    summary { +"Дополнительно · права, устройства и прежний вход" }
                    permissions()
                }
            }
        } else permissions()
        cabinets(page.cabinets)
    }

    private fun FlowContent.assistantEnrollment(page:AdminCoachPage,requests:List<AssistantEnrollmentReview>)=section("sec"){
        id="assistant-enrollment-review"
        h2{+"Запросы устройств помощника"}
        p("mut"){+"Опознание запроса не даёт прав записи и не ограничивает обычную синхронизацию. Перед подключением нужна сверка всех устройств и несинхронизированных изменений."}
        val roster=page.assistantBindingRoster
        if(roster!=null)p("mut"){+"Готовность подтверждена: ${roster.ready} из ${roster.active} действующих входов. Если устройство неизвестно или есть несинхронизированные данные, подключение отложено."}
        if(requests.isEmpty())p("mut"){+"Нет ожидающих запросов."}
        for(r in requests){
            p{+r.deviceName;+" · ";+r.requestedAt.club().toString();+" · код ";+r.requestId.take(8)}
            if(r.reviewedAt!=null)p("mut"){+when(r.bindingState){
                "reported"->"Устройство сообщило о готовности; запись выключена."
                "approved"->"Привязка одобрена; завершите на устройстве. Запись выключена."
                "bound"->"Устройство привязано. Права записи не выданы."
                "revoked"->"Привязка отозвана. Запись выключена."
                "recovery_required"->"Требуется восстановление; новую привязку нельзя создать."
                else->"Запрос опознан. Изменения через помощника выключены."
            }}
            else form(action="/admin/coaches/${page.coach.coach.id}/assistant-device-review-proof",method=FormMethod.post,classes="frm"){
                csrf(page.session.csrf)
                input(InputType.hidden,name="request_id"){value=r.requestId}
                button(type=ButtonType.submit,classes="btn"){+"Это мой запрос"}
            }
            if(r.bindingState=="reported"&&roster?.snapshot!=null){
                form(action="/admin/coaches/${page.coach.coach.id}/assistant-device-binding-proof",method=FormMethod.post,classes="frm"){
                    csrf(page.session.csrf);input(InputType.hidden,name="request_id"){value=r.requestId}
                    input(InputType.hidden,name="action"){value="approve"};input(InputType.hidden,name="snapshot"){value=requireNotNull(roster.snapshot)}
                    p("mut"){+"Подтвердите, что проверили все действующие устройства и несинхронизированные изменения. Это только разрешение привязать устройство, не право записи."}
                    button(type=ButtonType.submit,classes="btn"){+"Подтвердить готовность и привязку"}
                }
            }
            if(r.bindingState=="bound")form(action="/admin/coaches/${page.coach.coach.id}/assistant-device-binding-proof",method=FormMethod.post,classes="frm"){
                csrf(page.session.csrf);input(InputType.hidden,name="request_id"){value=r.requestId};input(InputType.hidden,name="action"){value="revoke"}
                button(type=ButtonType.submit,classes="btn"){+"Отозвать привязку устройства"}
            }
        }
    }

    private fun FlowContent.assistantCohort(page:AdminCoachPage,status:OwnerProtectedCohortProof.Status)=section("sec"){
        id="assistant-protected-cohort"
        h2{+"Совместная защищённая работа устройств (изолированный тест)"}
        p("mut"){+"Действующих входов: ${status.active}. Привязано: ${status.bound}. Подготовлено: ${status.ready}. Обычная синхронизация других записей не отключается."}
        val endpoint="/admin/coaches/${page.coach.coach.id}/assistant-cohort-proof"
        when(status.state){
            "OFF"->if(page.assistantBindingRoster?.snapshot!=null&&status.bound==status.active){
                for(r in page.assistantEnrollmentRequests.orEmpty().filter{it.bindingState=="bound"})
                    form(action=endpoint,method=FormMethod.post,classes="frm"){
                        csrf(page.session.csrf);input(InputType.hidden,name="action"){value="prepare"};input(InputType.hidden,name="request_id"){value=r.requestId}
                        input(InputType.hidden,name="snapshot"){value=requireNotNull(page.assistantBindingRoster?.snapshot)}
                        p("mut"){+"Выбор исполнителя проверенных команд: ${r.deviceName}, код ${r.requestId.take(8)}. Сначала подготовка всех устройств, без прав записи."}
                        button(type=ButtonType.submit,classes="btn"){+"Подготовить совместную работу"}
                    }
            }
            "PREPARING"->{
                p("mut"){+"На каждом устройстве нужно полностью сверить локальную базу. Новые команды ещё запрещены."}
                status.snapshot?.let{snapshot->form(action=endpoint,method=FormMethod.post,classes="frm"){
                    csrf(page.session.csrf);input(InputType.hidden,name="action"){value="activate"};input(InputType.hidden,name="snapshot"){value=snapshot}
                    p("mut"){+"Подтвердите проверку всех действующих устройств. Новые или неизвестные входы будут останавливать только новые команды помощника."}
                    button(type=ButtonType.submit,classes="btn"){+"Подтвердить защищённую работу"}
                }}
            }
            "ACTIVE"->p("mut"){+"Защищённая работа подготовлена. Отдельные права записи и проверка исполнителя остаются обязательными."}
            else->p("mut"){+"Новые команды остановлены. Незавершённые изменения и блокировки сохранены для точной сверки."}
        }
        if(status.state in setOf("PREPARING","ACTIVE"))form(action=endpoint,method=FormMethod.post,classes="frm"){
            csrf(page.session.csrf);input(InputType.hidden,name="action"){value="pause"}
            button(type=ButtonType.submit,classes="btn"){+"Остановить новые команды"}
        }
    }

    private fun FlowContent.assistantGrant(page: AdminCoachPage, grant: AssistantGrantStatus) = section("sec") {
        id = "assistant-grant"
        h2 { +"Доступ ассистента" }
        p("mut") { +(if(page.assistantWriteScopesAvailable) "Отдельный доступ только к этому аккаунту. Чтение расписания и узкие подтверждаемые операции управляются отдельно. Нет входа в приложение, админку или чужие записи." else "Отдельный доступ только к расписанию этого аккаунта. Не даёт входа в приложение, админку, чужие записи или права записи.") }
        if (!grant.eligible) p("mut") { +"Аккаунт или серверная копия сейчас недоступны; чтение запрещено." }
        p("mut") { +(if (grant.expiresAt != null) "Браузер подтверждён до: " + grant.expiresAt.club() else "Нет действующего подтверждённого браузера.") }
        val endpoint = "/admin/coaches/${page.coach.coach.id}/assistant"
        form(action = endpoint, method = FormMethod.post, classes = "frm cf") {
            csrf(page.session.csrf)
            input(InputType.hidden, name = "revision") { value = grant.revision.toString() }
            input(InputType.hidden, name = "action") { value = "save" }
            label("chk") {
                input(InputType.checkBox, name = "enabled") { checked = grant.enabled }
                +"Разрешить доступ ассистента"
            }
            label("chk") {
                input(InputType.checkBox, name = "schedule_read") { checked = grant.scheduleRead }
                +"Чтение расписания"
            }
            p("mut") { +"Для чтения нужны оба переключателя. Изменение прав потребует заново подключить браузер и AI-помощников. Подтверждение почтой действует до 30 дней." }
            button(type = ButtonType.submit, classes = "btn") { +"Сохранить доступ" }
        }
        form(action = endpoint, method = FormMethod.post, classes = "frm cf") {
            csrf(page.session.csrf)
            input(InputType.hidden, name = "revision") { value = grant.revision.toString() }
            input(InputType.hidden, name = "action") { value = "revoke" }
            button(type = ButtonType.submit, classes = "btn") { +"Отозвать браузер" }
            p("mut") { +"Если разрешение оставлено включённым, для следующего входа снова потребуется почтовый код." }
        }

        if(page.assistantWriteScopesAvailable){
            h3{+"Отдельные права изменений"}
            p("mut"){+(if(page.assistantWriteReady) "Все действующие устройства проверены. Выберите только нужные права." else "Новые права можно включить после проверки всех действующих устройств. Существующие права можно отозвать здесь.")}
            form(action="/admin/coaches/${page.coach.coach.id}/assistant-write-scopes",method=FormMethod.post,classes="frm cf"){
                csrf(page.session.csrf)
                input(InputType.hidden,name="revision"){value=grant.revision.toString()}
                label("chk"){input(InputType.checkBox,name="schedule_move"){checked=grant.move};+"Перенос одной запланированной тренировки"}
                label("chk"){input(InputType.checkBox,name="diary_create"){checked=grant.diary};+"Найти своего клиента и конкретное проведённое занятие, записать дневник"}
                p("mut"){+"Для выполнения нужен выбранный подключённый телефон или планшет с открытым приложением. Удаление, произвольные правки и данные коллег недоступны. Каждая команда требует отдельного подтверждения. Отзыв останавливает новые операции; незавершённые данные не стираются."}
                button(type=ButtonType.submit,classes="btn"){+"Сохранить права изменений"}
            }
        }
        if(page.assistantResultScopeAvailable){
            h3{+"Результаты соревнований"}
            p("mut"){+(if(grant.competitionResult)"Отдельное право включено." else "Отдельное право пока выключено. Нужна проверка всех устройств." )}
            p{a(href="/admin/coaches/${page.coach.coach.id}/assistant-competition-result-scope-proof"){+"Настроить право записи результата в карточку"}}
        }
        if(page.assistantLinkedResultScopeAvailable){
            h3{+"Результат существующего старта"}
            p("mut"){+(if(grant.linkedResult)"Право записи результата существующего старта включено." else "Отдельное право пока выключено. Нужна проверка всех устройств.")}
            p{a(href="/admin/coaches/"+page.coach.coach.id+LINKED_RESULT_SCOPE_SUFFIX){+"Настроить право записи результата существующего старта"}}
        }
        if (grant.events.isNotEmpty()) {
            h3 { +"Последние действия" }
            ul("card lst") {
                for (event in grant.events) li("it mut num") {
                    +(event.at.club().toString() + " · " + when (event.action) {
                        "grant_enabled" -> "Чтение разрешено"
                        "grant_disabled" -> "Чтение выключено"
                        "device_paired" -> "Браузер подтверждён"
                        "device_revoked" -> "Браузер отозван"
                        "device_logout" -> "Выход браузера"
                        "write_scopes_changed" -> "Изменены отдельные права записи"
                        else -> "Изменение доступа"
                    })
                }
            }
        }
    }

    /**
     * «Кабинеты клиентов» на странице тренера (шаг 5.35): итог, у своих клиентов — списки «Заходят», «Давно не
     * заходили», «Ни разу не открывали» с именами и переходами на «Фото и видео» (5.36) и отдельно «Закрытые»
     * (5.45); у коллег — только итог, имён нет (5.17).
     */
    private fun FlowContent.cabinets(cab: AdminCabinets) = section("sec") {
        id = CABINETS_ID
        h2 { +AdminFormat.CABINETS }
        val usage = AdminFormat.usage(CabinetVisitRules.usage(cab.list, cab.today))
        if (usage == null) {
            p("mut") { +AdminFormat.CABINETS_NONE }
            return@section
        }
        p("num") { +usage }
        if (!cab.own) {
            p("mut") { +AdminFormat.CABINETS_COLLEAGUE }
            return@section
        }
        for ((use, lines) in CabinetVisitRules.lines(cab.list, cab.today)) {
            h3 { +AdminFormat.useTitle(use, lines.size) }
            ul("card lst") {
                for (line in lines) {
                    val v = line.visits
                    li("it") {
                        span("b") { +(v.name ?: AdminFormat.NO_NAME) }
                        span("mut num") { +CabinetLinkFormat.lastOpened(v.lastOpened, cab.today) }
                        AdminFormat.visits(line)?.let { span("mut num") { +it } }
                        AdminFormat.media(line, cab.today)?.let { span("mut num") { +it } }
                        if (use == CabinetUse.NEVER) span("mut num") { +AdminFormat.issued(v.issued, cab.today) }
                    }
                }
            }
        }
        // Закрытые — отдельно, в итог и списки выше не входят (шаг 5.45): когда заходили, видно и здесь.
        val closed = CabinetVisitRules.closedLines(cab.list, cab.today)
        if (closed.isNotEmpty()) {
            h3 { +AdminFormat.closedTitle(closed.size) }
            p("mut") { +AdminFormat.CLOSED_NOTE }
            ul("card lst") {
                for (line in closed) {
                    val v = line.visits
                    li("it") {
                        span("b") { +(v.name ?: AdminFormat.NO_NAME) }
                        span("mut num") { +CabinetLinkFormat.lastOpened(v.lastOpened, cab.today) }
                        AdminFormat.visits(line)?.let { span("mut num") { +it } }
                        if (v.lastMedia != null) AdminFormat.media(line, cab.today)?.let { span("mut num") { +it } }
                        if (v.lastOpened == null) span("mut num") { +AdminFormat.issued(v.issued, cab.today) }
                    }
                }
            }
        }
        p("mut") { +AdminFormat.visitsNote(cab.since) }
        if (cab.list.any { it.lastMedia != null || it.mediaShown }) p("mut") { +AdminFormat.MEDIA_NOTE }
    }

    /** «Открыто: Копия на сервере — до 31.12.2026» (как в «Аккаунте» тренера) или «Ничего не открыто». */
    private fun openLine(grants: List<FeatureGrant>, today: LocalDate): String {
        val open = AccountRules.open(grants, today)
        val effective = AccountRules.effective(grants).filterKeys { it in open }
        return AccountFormat.open(effective, AccountRules.endingSoon(grants, today).keys) ?: AdminFormat.NOTHING_OPEN
    }

    private fun logParts(row: AdminLogRow): List<String> = when (row.action) {
        AdminSessions.SIGN_IN -> listOfNotNull(AdminFormat.SIGNED_IN, row.actor, row.ip)
        AdminSessions.SIGN_OUT -> listOfNotNull(AdminFormat.SIGNED_OUT, row.actor)
        AdminSessions.SUSPEND -> listOfNotNull(row.target, AdminFormat.SUSPENDED)
        AdminSessions.RESUME -> listOfNotNull(row.target, AdminFormat.RESUMED)
        AdminSessions.FEATURES, AdminSessions.DEFAULTS -> listOfNotNull(row.target)
        else -> listOfNotNull(row.action, row.target)
    }

    private fun FlowContent.field(name: String, title: String, type: InputType, auto: String, error: Boolean) {
        label("lbl") {
            htmlFor = name
            +title
        }
        input(type, name = name, classes = if (error) "inp err" else "inp") {
            id = name
            autoComplete = auto
            required = true
        }
    }

    private fun FlowContent.message(text: String) {
        p("msg") { span { +text } }
    }

    private fun FlowContent.csrf(value: String) {
        input(InputType.hidden, name = "csrf") { this.value = value }
    }

    private fun FlowContent.linkTo(href: String, text: String) {
        a(href = href) { +text }
    }

    private fun HTML.shell(narrow: Boolean, sameOriginForms: Boolean = false, content: FlowContent.() -> Unit) {
        lang = "ru"
        head {
            meta(charset = "utf-8")
            meta(name = "viewport", content = "width=device-width, initial-scale=1")
            meta(name = "robots", content = "noindex, nofollow")
            meta(name = "referrer", content = if (sameOriginForms) "same-origin" else "no-referrer")
            meta(name = "color-scheme", content = "light dark")
            title { +AdminFormat.TITLE }
            link(rel = "stylesheet", href = CabinetHtml.CSS_PATH)
            link(rel = "stylesheet", href = CSS_PATH)
        }
        body {
            main(if (narrow) "pg nar" else "pg") {
                div("bar") { span { +AdminFormat.TITLE } }
                content()
            }
        }
    }
}
