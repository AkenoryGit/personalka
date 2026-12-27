package com.akenory.personalka.server

import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.model.SwimStyle
import com.akenory.personalka.domain.result.ResultRules
import com.akenory.personalka.domain.result.ResultTime
import com.akenory.personalka.domain.result.SwimEvent
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.server.application.ApplicationCall
import io.ktor.server.html.respondHtml
import io.ktor.server.request.receiveParameters
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import kotlinx.datetime.LocalDate
import kotlinx.html.*
import java.sql.Connection

/** View contains only exact selected client and immutable draft. No record ID is accepted from a form. */
internal class AssistantCompetitionResultBrowserView(
    val commandId:String,val clientName:String,val date:LocalDate,val event:SwimEvent,val timeCs:Int,val eventName:String,val secret:String,
    val kind:AssistantCompetitionResultBrowserKind=AssistantCompetitionResultBrowserKind.STANDALONE,
) { override fun toString()="CompetitionResultBrowserView(redacted)" }

internal enum class AssistantCompetitionResultBrowserKind { STANDALONE, LINKED_START }
internal enum class AssistantCompetitionResultBrowserRefusal {
    STALE_READINESS, CLIENT_NOT_FOUND, CLIENT_AMBIGUOUS, RESULT_DUPLICATE, START_AMBIGUOUS, START_INCONSISTENT,
    LINKED_UNAVAILABLE, LINKED_PERMISSION_REQUIRED, STANDALONE_PERMISSION_REQUIRED, TITLE_CONFLICT, DATA_CONFLICT,
}
internal sealed interface AssistantCompetitionResultBrowserOutcome {
    data object Denied:AssistantCompetitionResultBrowserOutcome
    data class Refused(val reason:AssistantCompetitionResultBrowserRefusal,val canonicalTitle:String?=null):AssistantCompetitionResultBrowserOutcome
    data class Prepared(val view:AssistantCompetitionResultBrowserView):AssistantCompetitionResultBrowserOutcome
}

/** Explicitly provided store. It authenticates every call, verifies exact own client, revisions, absence,
 * cohort and result-capable readiness. Preview caches a bounded opaque immutable draft without data writes.
 * Confirmation queues only; browserStatus never creates an intent. */
internal interface AssistantCompetitionResultBrowserStore {
    fun browserCsrf(c:Connection,key:String?):String?
    fun previewBrowser(c:Connection,key:String,csrf:String?,exactName:String,date:LocalDate,event:SwimEvent,timeCs:Int,title:String):AssistantCompetitionResultBrowserView?
    /** Legacy standalone implementations retain their fail-closed behavior; composite store overrides to classify.
     * Implementations must authenticate and verify CSRF before returning any diagnostic, even a refusal. */
    fun previewOutcome(c:Connection,key:String,csrf:String?,exactName:String,date:LocalDate,event:SwimEvent,timeCs:Int,title:String):AssistantCompetitionResultBrowserOutcome =
        previewBrowser(c,key,csrf,exactName,date,event,timeCs,title)?.let{AssistantCompetitionResultBrowserOutcome.Prepared(it)}
            ?:AssistantCompetitionResultBrowserOutcome.Refused(AssistantCompetitionResultBrowserRefusal.DATA_CONFLICT)
    fun confirmBrowser(c:Connection,key:String,csrf:String?,id:String,secret:String):String?
    fun browserStatus(c:Connection,key:String,csrf:String?,id:String,secret:String):String?
}

internal const val RESULT_BROWSER_ROOT="/assistant/competition-result-proof"
internal const val RESULT_SCOPE_SUFFIX="/assistant-competition-result-scope-proof"
internal const val LINKED_RESULT_SCOPE_SUFFIX="/assistant-linked-result-scope-proof"
private val RESULT_COMMAND=Regex("[A-Za-z0-9_-]{1,64}")
private val RESULT_CS=Regex("[1-9][0-9]{0,5}")
private val RESULT_STATES=setOf("QUEUED","RESERVED","COMMITTED","ACKNOWLEDGED","CONFLICT","REVOKED","EXPIRED")
private fun exactFields(f:Parameters,keys:Set<String>)=f.names()==keys&&f.names().all{f.getAll(it)?.size==1}
private fun ApplicationCall.resultHeaders(){
    response.header(HttpHeaders.CacheControl,"private, no-store")
    response.header("Content-Security-Policy","default-src 'none'; form-action 'self'; frame-ancestors 'none'; base-uri 'none'")
    // Same-origin Chromium form navigations retain Origin; no cross-origin referrer.
    response.header("Referrer-Policy","same-origin")
    response.header("X-Content-Type-Options","nosniff")
    response.header("X-Frame-Options","DENY")
    response.header("X-Robots-Tag","noindex, nofollow")
}
private fun HTML.resultShell(titleText:String,content:BODY.()->Unit){
    lang="ru";head{title{+titleText};meta(charset="utf-8")}
    body{h1{+titleText};content()}
}
private fun SwimStyle.resultStyle()=when(this){
    SwimStyle.FREESTYLE->"Вольный стиль"
    SwimStyle.BACKSTROKE->"На спине"
    SwimStyle.BREASTSTROKE->"Брасс"
    SwimStyle.BUTTERFLY->"Баттерфляй"
    SwimStyle.MEDLEY->"Комплекс"
}
private fun resultStatus(state:String)=when(state){
    "QUEUED"->"Запрос ожидает выбранный телефон"
    "RESERVED"->"Телефон проверяет и сохраняет"
    "COMMITTED"->"Сервер сохранил, ожидает подтверждение телефона"
    "ACKNOWLEDGED"->"Результат сохранён и подтверждён телефоном"
    "REVOKED"->"Доступ отозван. Сохранение не подтверждено"
    "EXPIRED"->"Срок истёк. Сохранение не подтверждено"
    else->"Конфликт. Сохранение не подтверждено"
}
private fun resultRefusal(reason:AssistantCompetitionResultBrowserRefusal)=when(reason){
    AssistantCompetitionResultBrowserRefusal.STALE_READINESS->"Готовность устройств устарела. Синхронизируйте Персоналку на всех подключённых устройствах и повторите подготовку."
    AssistantCompetitionResultBrowserRefusal.CLIENT_NOT_FOUND->"Активный клиент с таким точным именем не найден в вашем аккаунте."
    AssistantCompetitionResultBrowserRefusal.CLIENT_AMBIGUOUS->"Несколько ваших активных клиентов совпадают по имени. Уточните полное имя, не выбирая наугад."
    AssistantCompetitionResultBrowserRefusal.RESULT_DUPLICATE->"Результат этого клиента на указанную дату и дистанцию уже существует. Новая запись не добавляется."
    AssistantCompetitionResultBrowserRefusal.START_AMBIGUOUS->"Найдено несколько подходящих стартов. Однозначно связать результат нельзя."
    AssistantCompetitionResultBrowserRefusal.START_INCONSISTENT->"Данные связанного соревнования или старта не согласованы. Запись заблокирована."
    AssistantCompetitionResultBrowserRefusal.LINKED_UNAVAILABLE->"Подходящий связанный старт есть, но запись времени старта пока недоступна на подключённых устройствах. Отдельная дублирующая запись не создаётся."
    AssistantCompetitionResultBrowserRefusal.LINKED_PERMISSION_REQUIRED->"Подходящий связанный старт есть. Для записи его времени владелец должен разрешить отдельное право в админке. Дублирующая запись не создаётся."
    AssistantCompetitionResultBrowserRefusal.STANDALONE_PERMISSION_REQUIRED->"Подходящего связанного старта нет. Для создания отдельного результата требуется соответствующее право в админке."
    AssistantCompetitionResultBrowserRefusal.TITLE_CONFLICT->"Название не совпадает с зарегистрированным соревнованием. Укажите его точное название."
    AssistantCompetitionResultBrowserRefusal.DATA_CONFLICT->"Не удалось безопасно подготовить результат. Проверьте данные и существующие результаты или старты."
}
private class ResultForm(val name:String,val date:LocalDate,val event:SwimEvent,val timeCs:Int,val title:String)
private fun parseResultForm(f:Parameters,now:Long):ResultForm?{
    if(!exactFields(f,setOf("csrf","client_name","day","style","distance_m","pool_m","time_cs","event_name")))return null
    fun clean(value:String?,max:Int)=value?.takeIf{it.length<=max&&!it.any { ch->ch.isISOControl() }}?.trim()?.takeIf{it.isNotBlank()}
    val name=clean(f["client_name"],120)?:return null
    val title=clean(f["event_name"],256)?:return null
    val rawDay=f["day"]?:return null
    val date=runCatching{LocalDate.parse(rawDay)}.getOrNull()?.takeIf{it.toString()==rawDay&&it.year in 1900..2100&&it<=ClubTime.today(now)}?:return null
    val style=SwimStyle.entries.singleOrNull{it.name==f["style"]}?:return null
    val distance=f["distance_m"]?.toIntOrNull()?.takeIf{it.toString()==f["distance_m"]&&it in ResultRules.distances(style)}?:return null
    val pool=f["pool_m"]?.toIntOrNull()?.takeIf{it.toString()==f["pool_m"]&&it in ResultRules.POOLS}?:return null
    val cs=f["time_cs"]?.takeIf{RESULT_CS.matches(it)}?.toIntOrNull()?.takeIf{it in 1..599999}?:return null
    return ResultForm(name,date,SwimEvent(style,distance,pool),cs,title)
}

/** NOT registered in production main. Mount only for tests or verified result-capable runtime stage. */
internal fun Route.assistantCompetitionResultBrowserProof(database:Database,access:AssistantAccess,now:()->Long,store:AssistantCompetitionResultBrowserStore){
    val limits=RateLimit(30,now)
    fun key(c:ApplicationCall)=c.request.cookies[AssistantGrants.COOKIE]
    fun origin(c:ApplicationCall)=c.request.headers["Origin"]==access.origin
    suspend fun ApplicationCall.denied(){resultHeaders();respond(HttpStatusCode.Forbidden)}
    get(RESULT_BROWSER_ROOT){
        call.resultHeaders()
        if(!limits.allow("result-page"))return@get call.respond(HttpStatusCode.TooManyRequests)
        val csrf=database.assistantRead{store.browserCsrf(it,key(call))}?:return@get call.denied()
        call.respondHtml{resultShell("Новый результат соревнования в карточке клиента"){
            p{+"Укажите все поля явно. С учётом выданных прав будет подготовлена отдельная запись либо запись времени единственного подходящего связанного старта. Списки участников, места и другие результаты не изменяются."}
            form(action=RESULT_BROWSER_ROOT+"/preview",method=FormMethod.post){
                input(InputType.hidden,name="csrf"){value=csrf}
                label{htmlFor="client_name";+"Имя и фамилия клиента точно"}
                input(InputType.text,name="client_name"){id="client_name";required=true;maxLength="120";attributes["autocomplete"]="off"}
                label{htmlFor="day";+"Дата соревнования"}
                input(InputType.date,name="day"){id="day";required=true}
                label{htmlFor="style";+"Стиль"}
                select{name="style";id="style";required=true
                    option{value="";disabled=true;selected=true;+"Выберите стиль"}
                    for(style in SwimStyle.entries)option{value=style.name;+style.resultStyle()}
                }
                label{htmlFor="distance_m";+"Дистанция, м"}
                select{name="distance_m";id="distance_m";required=true
                    option{value="";disabled=true;selected=true;+"Выберите дистанцию"}
                    for(distance in ResultRules.DISTANCES)option{value=distance.toString();+distance.toString()}
                }
                label{htmlFor="pool_m";+"Длина бассейна, м"}
                select{name="pool_m";id="pool_m";required=true
                    option{value="";disabled=true;selected=true;+"Выберите длину бассейна"}
                    for(pool in ResultRules.POOLS)option{value=pool.toString();+pool.toString()}
                }
                label{htmlFor="time_cs";+"Время в сотых секунды, например 2534 для 25,34 с"}
                input(InputType.text,name="time_cs"){id="time_cs";required=true;maxLength="6";attributes["inputmode"]="numeric";attributes["pattern"]="[1-9][0-9]{0,5}"}
                label{htmlFor="event_name";+"Точное название соревнования"}
                input(InputType.text,name="event_name"){id="event_name";required=true;maxLength="256";attributes["autocomplete"]="off"}
                button(type=ButtonType.submit){+"Показать результат"}
            }
        }}
    }
    post(RESULT_BROWSER_ROOT+"/preview"){
        call.resultHeaders()
        if(!origin(call))return@post call.denied()
        if(!limits.allow("result-preview"))return@post call.respond(HttpStatusCode.TooManyRequests)
        val key=key(call)?:return@post call.denied()
        val f=call.receiveParameters()
        val draft=parseResultForm(f,now())?:return@post call.respond(HttpStatusCode.BadRequest)
        val outcome=database.assistantRead{c->
            val actualCsrf=store.browserCsrf(c,key)
            if(actualCsrf==null||!sameText(actualCsrf,f["csrf"]))AssistantCompetitionResultBrowserOutcome.Denied
            else store.previewOutcome(c,key,f["csrf"],draft.name,draft.date,draft.event,draft.timeCs,draft.title)
        }
        val view=when(outcome){
            AssistantCompetitionResultBrowserOutcome.Denied->return@post call.denied()
            is AssistantCompetitionResultBrowserOutcome.Refused->return@post call.respondHtml(HttpStatusCode.Conflict){resultShell("Результат не подготовлен"){
                p{+resultRefusal(outcome.reason)}
                if(outcome.reason==AssistantCompetitionResultBrowserRefusal.TITLE_CONFLICT)outcome.canonicalTitle?.let{canonical->p{+("Название найденного собственного соревнования: "+canonical)}}
                p{+"Ничего не сохранено."}
                a(href=RESULT_BROWSER_ROOT){+"Назад"}
            }}
            is AssistantCompetitionResultBrowserOutcome.Prepared->outcome.view
        }
        // Linked meet identity must be canonical and exactly match explicit title, date, style, distance, pool and time.
        // Never silently substitute data or trust a hidden record identifier supplied by a browser.
        if(view.date!=draft.date||view.event!=draft.event||view.timeCs!=draft.timeCs||view.eventName!=draft.title||
            !RESULT_COMMAND.matches(view.commandId)||!AssistantAccess.KEY.matches(view.secret))return@post call.respond(HttpStatusCode.Conflict)
        val linked=view.kind==AssistantCompetitionResultBrowserKind.LINKED_START
        call.respondHtml{resultShell(if(linked)"Подтвердите результат связанного старта" else "Подтвердите новый результат"){
            p{+view.clientName}
            dl{
                dt{+"Дата"};dd{+view.date.toString()}
                dt{+"Название соревнования"};dd{+view.eventName}
                dt{+"Стиль"};dd{+view.event.style.resultStyle()}
                dt{+"Дистанция"};dd{+(view.event.distanceM.toString()+" м")}
                dt{+"Бассейн"};dd{+(view.event.poolM.toString()+" м")}
                dt{+"Результат"};dd{+ResultTime.format(view.timeCs)}
            }
            if(linked)p{+"Будет записано время одного существующего старта в указанном соревновании и создан связанный результат в карточке клиента. Состав участников, места и другие результаты не изменяются. Сохранение подтверждается только после телефона и сервера."}
            else p{+"Будет добавлена ровно одна новая запись в карточке клиента. Существующие результаты не перезаписываются. Список участников и старт не изменяются. Сохранение подтверждается только после телефона и сервера."}
            form(action=RESULT_BROWSER_ROOT+"/confirm",method=FormMethod.post){
                input(InputType.hidden,name="csrf"){value=f["csrf"].orEmpty()}
                input(InputType.hidden,name="command"){value=view.commandId}
                input(InputType.hidden,name="preview"){value=view.secret}
                button(type=ButtonType.submit){+(if(linked)"Подтвердить время связанного старта" else "Подтвердить добавление результата")}
            }
        }}
    }
    for(action in listOf("confirm","status"))post(RESULT_BROWSER_ROOT+"/"+action){
        call.resultHeaders()
        if(!origin(call))return@post call.denied()
        if(!limits.allow("result-"+action))return@post call.respond(HttpStatusCode.TooManyRequests)
        val f=call.receiveParameters()
        if(!exactFields(f,setOf("csrf","command","preview")))return@post call.respond(HttpStatusCode.BadRequest)
        val key=key(call)?:return@post call.denied()
        val id=f["command"]?.takeIf{RESULT_COMMAND.matches(it)}?:return@post call.respond(HttpStatusCode.BadRequest)
        val secret=f["preview"]?.takeIf{AssistantAccess.KEY.matches(it)}?:return@post call.respond(HttpStatusCode.BadRequest)
        val state=(if(action=="confirm")
            database.tx{c->store.confirmBrowser(c,key,f["csrf"],id,secret)}
            else database.assistantRead{c->store.browserStatus(c,key,f["csrf"],id,secret)})
            ?.takeIf{it in RESULT_STATES}?:return@post call.respond(HttpStatusCode.Conflict)
        call.respondHtml{resultShell("Состояние результата"){
            p{+resultStatus(state)}
            if(state in setOf("QUEUED","RESERVED","COMMITTED"))form(action=RESULT_BROWSER_ROOT+"/status",method=FormMethod.post){
                input(InputType.hidden,name="csrf"){value=f["csrf"].orEmpty()}
                input(InputType.hidden,name="command"){value=id}
                input(InputType.hidden,name="preview"){value=secret}
                button(type=ButtonType.submit){+"Проверить состояние"}
            }
            a(href=RESULT_BROWSER_ROOT){+"Назад"}
        }}
    }
}

/** Separate opt-in admin route; NOT registered by trener() on this branch.
 * ready must validate the exact active owner cohort and result-capable installations, never a UI hint. */
internal fun Route.assistantCompetitionResultGrantProof(
    database:Database,auth:Auth,access:AssistantAccess,now:()->Long,ready:(Connection)->Boolean,
){
    val grants=AssistantGrants(access,now)
    val sessions=AdminSessions(auth.accounts)
    val limit=RateLimit(20,now)
    val path="/admin/coaches/{id}"+RESULT_SCOPE_SUFFIX
    fun ownerSession(c:Connection,call:ApplicationCall):AdminSession?=
        sessions.find(c,call.request.cookies[AdminSessions.COOKIE])?.takeIf{
            it.coach.id==access.coachId&&call.parameters["id"]==it.coach.id&&it.coach.admin&&it.coach.confirmed&&!it.coach.suspended
        }
    get(path){
        call.resultHeaders()
        if(!limit.allow("result-grant-get"))return@get call.respond(HttpStatusCode.TooManyRequests)
        val view=database.assistantRead{c->
            val session=ownerSession(c,call)?:return@assistantRead null
            Triple(session,grants.status(c,auth.accounts),ready(c))
        }?:return@get call.respond(HttpStatusCode.Forbidden)
        val(session,status,canEnable)=view
        val allow=status.eligible&&status.enabled&&status.scheduleRead&&canEnable
        call.respondHtml{resultShell("Отдельное право: результат соревнования"){
            p{+"Только добавление нового отдельного результата в карточку своего клиента. Не изменяет списки участников или старты."}
            if(!allow&&!status.competitionResult)p{+"Подключение пока недоступно: требуется активный доступ и готовность всех устройств."}
            else form(action="/admin/coaches/"+access.coachId+RESULT_SCOPE_SUFFIX,method=FormMethod.post){
                input(InputType.hidden,name="csrf"){value=session.csrf}
                input(InputType.hidden,name="revision"){value=status.revision.toString()}
                label{
                    input(InputType.checkBox,name="result_competition_create"){checked=status.competitionResult}
                    +"Разрешить добавление отдельного результата соревнования"
                }
                p{+"Изменение прав отзывает прежний браузер; следующий вход требует подтверждения почтой."}
                button(type=ButtonType.submit){+"Сохранить отдельное право"}
            }
        }}
    }
    post(path){
        call.resultHeaders()
        if(call.request.headers["Origin"]!=access.origin)return@post call.respond(HttpStatusCode.Forbidden)
        if(!limit.allow("result-grant-post"))return@post call.respond(HttpStatusCode.TooManyRequests)
        val f=call.receiveParameters()
        val required=setOf("csrf","revision")
        if(!f.names().containsAll(required)||f.names().any{it !in required+"result_competition_create"}||
            f.names().any{f.getAll(it)?.size!=1}||f.getAll("result_competition_create")?.let{it!=listOf("on")}==true)
            return@post call.respond(HttpStatusCode.BadRequest)
        val revision=f["revision"]?.toLongOrNull()?.takeIf{it>=0}?:return@post call.respond(HttpStatusCode.BadRequest)
        val ok=database.tx{c->
            val session=ownerSession(c,call)?:return@tx false
            if(!sameText(session.csrf,f["csrf"]))return@tx false
            grants.saveCompetitionResultScope(c,auth.accounts,revision,"result_competition_create" in f.names()){ready(c)}
        }
        if(!ok)return@post call.respond(HttpStatusCode.Forbidden)
        call.response.header(HttpHeaders.Location,"/admin/coaches/"+access.coachId+RESULT_SCOPE_SUFFIX)
        call.respond(HttpStatusCode.SeeOther)
    }
}
/** Distinct opt-in permission, never mounted unless the linked protocol is technically available.
 * Caller provides exact owner-only grant persistence/effective readiness. The standalone toggle is independent. */
internal fun Route.assistantLinkedCompetitionResultGrantProof(
    database:Database,auth:Auth,access:AssistantAccess,now:()->Long,
    ready:(Connection)->Boolean,enabled:(Connection)->Boolean,save:(Connection,Long,Boolean)->Boolean,
){
    val grants=AssistantGrants(access,now)
    val sessions=AdminSessions(auth.accounts)
    val limit=RateLimit(20,now)
    val path="/admin/coaches/{id}"+LINKED_RESULT_SCOPE_SUFFIX
    fun ownerSession(c:Connection,call:ApplicationCall):AdminSession?=
        sessions.find(c,call.request.cookies[AdminSessions.COOKIE])?.takeIf{
            it.coach.id==access.coachId&&call.parameters["id"]==it.coach.id&&it.coach.admin&&it.coach.confirmed&&!it.coach.suspended
        }
    get(path){
        call.resultHeaders()
        if(!limit.allow("linked-result-grant-get"))return@get call.respond(HttpStatusCode.TooManyRequests)
        val view=database.assistantRead{c->
            val session=ownerSession(c,call)?:return@assistantRead null
            val status=grants.status(c,auth.accounts)
            LinkedGrantView(session,status,enabled(c),ready(c))
        }?:return@get call.respond(HttpStatusCode.Forbidden)
        val allow=view.status.eligible&&view.status.enabled&&view.status.scheduleRead&&view.ready
        call.respondHtml{resultShell("Отдельное право: результат существующего старта"){
            p{+"Запись времени одного точно выбранного существующего старта и связанного результата в карточку своего клиента. Нельзя менять состав участников, места, соревнование или другие результаты."}
            p{+"Обновите и синхронизируйте все используемые устройства. После начала первой защищённой записи старое или неподтверждённое устройство сможет читать данные, но не отправлять изменения до обновления и сверки. Несинхронизированные записи сохраняются; не удаляйте приложение и не очищайте данные."}
            if(!allow&&!view.enabled)p{+"Подключение пока недоступно: требуется активный доступ и готовность всех устройств к записи связанных стартов."}
            else form(action="/admin/coaches/"+access.coachId+LINKED_RESULT_SCOPE_SUFFIX,method=FormMethod.post){
                input(InputType.hidden,name="csrf"){value=view.session.csrf}
                input(InputType.hidden,name="revision"){value=view.status.revision.toString()}
                label{
                    input(InputType.checkBox,name="result_linked_create"){checked=view.enabled}
                    +"Разрешить запись результата существующего старта (без прав на список/соревнование)"
                }
                p{+"Изменение прав отзывает прежний браузер; следующий вход требует подтверждения почтой."}
                button(type=ButtonType.submit){+"Сохранить отдельное право"}
            }
        }}
    }
    post(path){
        call.resultHeaders()
        if(call.request.headers["Origin"]!=access.origin)return@post call.respond(HttpStatusCode.Forbidden)
        if(!limit.allow("linked-result-grant-post"))return@post call.respond(HttpStatusCode.TooManyRequests)
        val f=call.receiveParameters()
        val required=setOf("csrf","revision")
        if(!f.names().containsAll(required)||f.names().any{it !in required+"result_linked_create"}||
            f.names().any{f.getAll(it)?.size!=1}||f.getAll("result_linked_create")?.let{it!=listOf("on")}==true)
            return@post call.respond(HttpStatusCode.BadRequest)
        val revision=f["revision"]?.toLongOrNull()?.takeIf{it>=0}?:return@post call.respond(HttpStatusCode.BadRequest)
        val turnOn="result_linked_create" in f.names()
        val ok=database.tx{c->
            val session=ownerSession(c,call)?:return@tx false
            if(!sameText(session.csrf,f["csrf"]))return@tx false
            val status=grants.status(c,auth.accounts)
            if(status.revision!=revision||turnOn&&(!status.eligible||!status.enabled||!status.scheduleRead||!ready(c)))return@tx false
            save(c,revision,turnOn)
        }
        if(!ok)return@post call.respond(HttpStatusCode.Forbidden)
        call.response.header(HttpHeaders.Location,"/admin/coaches/"+access.coachId+LINKED_RESULT_SCOPE_SUFFIX)
        call.respond(HttpStatusCode.SeeOther)
    }
}
private class LinkedGrantView(val session:AdminSession,val status:AssistantGrantStatus,val enabled:Boolean,val ready:Boolean)
