package com.akenory.personalka.data.account

import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.Flow
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.money.SalarySetupRules
import com.akenory.personalka.data.prefs.DevicePrefs
import com.akenory.personalka.data.assistant.AssistantInstallationStore
import com.akenory.personalka.data.assistant.StoredAssistantInstallation
import com.akenory.personalka.data.sync.AssistantSyncSnapshot
import com.akenory.personalka.data.sync.AssistantBaselineSnapshot
import com.akenory.personalka.data.assistant.AssistantMobileCredential
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.akenory.personalka.domain.account.AccountRules
import com.akenory.personalka.domain.account.Feature
import com.akenory.personalka.domain.account.FeatureGrant
import com.akenory.personalka.domain.format.AccountFormat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.longOrNull
import kotlin.time.Instant

/**
 * Где лежит токен сессии (ТЗ 7.3): на Android — зашифрованным ключом из Android Keystore, на iOS — в Keychain.
 * Не в базе и не в копии: копия, отданная другому, не впускает его в аккаунт.
 */
interface TokenStore {
    fun read(): String?

    /** `null` — стереть. */
    fun write(token: String?)
}

/** Токен в памяти — для тестов. */
class MemoryTokens(private var token: String? = null) : TokenStore {
    override fun read(): String? = token

    override fun write(token: String?) {
        this.token = token
    }
}

/** Устройство в списке «Устройства»: [current] — это самое. */
data class DeviceSession(val id: Long, val name: String, val lastUsed: Instant, val current: Boolean)

/**
 * Аккаунт, в который вошёл этот телефон (ответ `GET /me`): возможности — сроки с учётом зависимостей, открыто ли
 * сегодня — [AccountRules.open]. Список устройств пустой, пока сервер не ответил после входа.
 */
data class Account(
    val email: String,
    val name: String,
    val admin: Boolean,
    val features: List<FeatureGrant>,
    val sessions: List<DeviceSession>,
    /** Администратор приостановил доступ (1.5): синхронизация и кабинеты стоят, данные в телефоне целы. */
    val suspended: Boolean = false,
)

/** Ответ на действие экрана входа. */
sealed interface AccountResult {
    /** Вошли или сделано. */
    data object Done : AccountResult

    /** Код ушёл письмом на [email] и действует [minutes] минут — показать поле для него. */
    data class CodeSent(val email: String, val minutes: Int) : AccountResult

    /** Не вышло: [message] — для показа как есть; [code] — код ошибки сервера (7.1) или свой. */
    data class Failed(val code: String, val message: String) : AccountResult
}

/**
 * Аккаунт на этом телефоне (шаг 2.8а, ТЗ 7.3, 1.5): регистрация с кодом из письма, вход, сброс пароля кодом,
 * устройства и выход. Токен — в [tokens], профиль для показа без связи — в [prefs] (в нём нет секретов).
 * Форма проверяется теми же [AccountRules], что на сервере, — до запроса.
 *
 * @param coachId id тренера в телефоне: регистрация отдаёт его серверу, синхронизация (2.9–2.10) найдёт данные по нему.
 * @param device имя телефона для списка устройств: «Samsung SM-F976B».
 */
class AssistantWorkerAdmission internal constructor(val token:String,val binding:StoredAssistantInstallation,val device:String,val epoch:String,val kinds:Set<String>,val multi:Boolean=false){
    override fun toString()="AssistantWorkerAdmission(redacted)"
}
data class AssistantCohortStatus(val state:String,val epoch:String?,val active:Int,val bound:Int,val ready:Int,val cursor:Long,val rows:Int)
data class AssistantEnrollmentStatus(val pending: Boolean, val activeSessions: Int,val reviewed:Boolean=false,val state:String=if(reviewed)"reviewed" else if(pending)"pending" else "not_requested",val requestId:String?=null,val readySessions:Int?=null,val installationId:String?=null)

class AccountRepository(
    private val api: AccountApi,
    private val tokens: TokenStore,
    private val prefs: DevicePrefs,
    private val device: String,
    private val installationStore:AssistantInstallationStore?,
    private val coachId: suspend () -> String?,
) {
    constructor(api:AccountApi,tokens:TokenStore,prefs:DevicePrefs,device:String,coachId:suspend ()->String?):this(api,tokens,prefs,device,null,coachId)
    private val installationBusy=Mutex()
    private val _account = MutableStateFlow(if (tokens.read() != null) cached() else null)

    /** Вошедший аккаунт или `null`. */
    val account: StateFlow<Account?> = _account.asStateFlow()

    /** Separate request-only pilot; absence, connection trouble or server refusal does not change ordinary sign-in. */
    private fun enrollmentStatus(result:JsonObject):AssistantEnrollmentStatus? {
        val state=result.string("state")?:return null
        val count=(result["active_sessions"] as? JsonPrimitive)?.longOrNull?:return null
        val ready=(result["ready_sessions"] as? JsonPrimitive)?.longOrNull
        if(state !in setOf("pending","reviewed","reported","approved","bound","revoked","recovery_required","not_requested")||count !in 0..Int.MAX_VALUE.toLong()||
            (ready!=null&&ready !in 0..count)||(result["execution_enabled"]as? JsonPrimitive)?.booleanOrNull!=false)return null
        return AssistantEnrollmentStatus(state!="not_requested",count.toInt(),state !in setOf("pending","not_requested"),state,result.string("request_id"),ready?.toInt(),result.string("installation_id"))
    }
    suspend fun assistantEnrollment(action: String? = null): AssistantEnrollmentStatus? = installationBusy.withLock { enrollmentLocked(action) }
    private suspend fun enrollmentLocked(action:String?):AssistantEnrollmentStatus? {
        val token = tokens.read() ?: return null
        if (_account.value?.admin != true) return null
        return try {
            val current=if(action=="cancel")currentInstallationForSession() else null
            val result = api.assistantEnrollment(token, action)
            if (tokens.read() != token || _account.value?.admin != true) return null
            val status=enrollmentStatus(result)?:return null
            if(action=="cancel"&&status.state=="not_requested"&&current!=null&&installationStore?.clear()!=true)return null
            status
        } catch (e: AccountException) {
            null
        }
    }

    private suspend fun currentInstallationForSession():StoredAssistantInstallation?{
        val origin=api.bindingOrigin()?:return null
        val session=_account.value?.sessions?.singleOrNull{it.current}?.id?:return null
        return installationStore?.currentForSession(origin,session)
    }
    private suspend fun exactSession(token:String):Long?{
        val profile=api.me(token)
        if(tokens.read()!=token)return null
        val fresh=parse(profile)?:return null
        if(!fresh.admin||fresh.suspended)return null
        save(profile)
        return fresh.sessions.singleOrNull{it.current}?.id
    }
    /** Explicit UI readiness report; no credential leaves vault before durable readback; report sends hash only. */
    suspend fun reportAssistantInstallation(snapshot:AssistantSyncSnapshot):AssistantEnrollmentStatus?=installationBusy.withLock{
        val token=tokens.read()?:return@withLock null
        val store=installationStore?:return@withLock null
        try{
            val session=exactSession(token)?:return@withLock null
            val origin=api.bindingOrigin()?:return@withLock null
            val current=enrollmentLocked(null)?:return@withLock null
            if(current.state !in setOf("reviewed","reported","bound"))return@withLock null
            val request=current.requestId?:return@withLock null
            val record=store.prepare(origin,session,request)?:return@withLock null
            val hash=store.fingerprint(record)?:return@withLock null
            if(tokens.read()!=token)return@withLock null
            val answer=api.reportInstallation(token,record,hash,snapshot.deviceId,snapshot.cursor)
            if(tokens.read()!=token)return@withLock null
            enrollmentStatus(answer)?.takeIf{it.requestId==request&&it.installationId==record.installation}
        }catch(e:AccountException){null}
    }
    /** Only after explicit exact roster approval. Bound flag means stored server receipt; not a write scope. */
    suspend fun bindAssistantInstallation(snapshot:AssistantSyncSnapshot):AssistantEnrollmentStatus?=installationBusy.withLock{
        val token=tokens.read()?:return@withLock null
        val store=installationStore?:return@withLock null
        try{
            val session=exactSession(token)?:return@withLock null
            val origin=api.bindingOrigin()?:return@withLock null
            val status=enrollmentLocked(null)?:return@withLock null
            if(status.state !in setOf("approved","bound"))return@withLock null
            val request=status.requestId?:return@withLock null
            val record=store.current(origin,session,request)?:return@withLock null
            // Binding itself cannot fence or edit; server checks current roster cursor. Require current local sync snapshot too.
            if(snapshot.cursor<0||tokens.read()!=token||status.installationId!=record.installation)return@withLock null
            val response=enrollmentStatus(api.bindInstallation(token,record))?:return@withLock null
            if(tokens.read()!=token||response.state!="bound"||response.requestId!=record.requestId||response.installationId!=record.installation)return@withLock null
            if(store.markBound(record)==null)return@withLock null
            response
        }catch(e:AccountException){null}
    }

    /** No persisted bearer beyond existing token store. Fresh admission before each command cycle. */
    suspend fun assistantWorkerPermit(device:String):AssistantWorkerAdmission?=installationBusy.withLock{
        val token=tokens.read()?:return@withLock null
        val store=installationStore?:return@withLock null
        if(!store.hasRecord())return@withLock null
        try{
            val session=exactSession(token)?:return@withLock null
            val origin=api.bindingOrigin()?:return@withLock null
            val record=store.currentForSession(origin,session)?.takeIf{it.bound}?:return@withLock null
            val reply=api.workerPermit(token,record,device)
            val epoch=reply.string("epoch")?.takeIf{it.matches(Regex("[A-Za-z0-9_-]{1,128}"))}?:return@withLock null
            if(tokens.read()!=token||reply.keys!=(setOf("epoch","installation_id","device_id","kinds")+(if(reply.string("mode")=="multi")setOf("mode")else emptySet()))||
                reply.string("installation_id")!=record.installation||reply.string("device_id")!=device)return@withLock null
            val raw=reply["kinds"]as? JsonArray?:return@withLock null
            val kinds=raw.mapNotNull{(it as? JsonPrimitive)?.takeIf{it.isString}?.content}.toSet()
            if(kinds.isEmpty()||kinds.size!=raw.size||!setOf("move","diary").containsAll(kinds))return@withLock null
            AssistantWorkerAdmission(token,record,device,epoch,kinds,reply.string("mode")=="multi")
        }catch(e:AccountException){null}
    }

    /** Exact active cohort and result-aware server route; no unfamiliar kind reaches old app permit. */
    suspend fun assistantResultWorkerPermit(device:String):AssistantWorkerAdmission?=installationBusy.withLock{
        val token=tokens.read()?:return@withLock null
        val store=installationStore?:return@withLock null
        if(!store.hasRecord())return@withLock null
        try{
            val session=exactSession(token)?:return@withLock null
            val origin=api.bindingOrigin()?:return@withLock null
            val record=store.currentForSession(origin,session)?.takeIf{it.bound}?:return@withLock null
            val active=cohortStatus(api.cohort(token,record,device))?:return@withLock null
            val epoch=active.epoch?.takeIf{active.state=="ACTIVE"}?:return@withLock null
            val reply=api.resultPermit(token,record,device,epoch)
            if(tokens.read()!=token||reply.keys!=setOf("epoch","installation_id","device_id","result_enabled")||
                reply.string("epoch")!=epoch||reply.string("installation_id")!=record.installation||reply.string("device_id")!=device)return@withLock null
            val enabled=(reply["result_enabled"]as? JsonPrimitive)?.takeUnless{it.isString}?.booleanOrNull?:return@withLock null
            AssistantWorkerAdmission(token,record,device,epoch,if(enabled)setOf("result")else emptySet(),true)
        }catch(e:AccountException){null}
    }
    /** Separate linked start-result readiness/recovery admission, exactly the current bound active cohort. */
    suspend fun assistantLinkedResultWorkerPermit(device:String):AssistantWorkerAdmission?=installationBusy.withLock{
        val token=tokens.read()?:return@withLock null
        val store=installationStore?:return@withLock null
        if(!store.hasRecord())return@withLock null
        try{
            val session=exactSession(token)?:return@withLock null
            val origin=api.bindingOrigin()?:return@withLock null
            val record=store.currentForSession(origin,session)?.takeIf{it.bound}?:return@withLock null
            val active=cohortStatus(api.cohort(token,record,device))?:return@withLock null
            val epoch=active.epoch?.takeIf{active.state=="ACTIVE"}?:return@withLock null
            val reply=api.linkedResultPermit(token,record,device,epoch)
            if(tokens.read()!=token||reply.keys!=setOf("epoch","installation_id","device_id","linked_result_enabled")||
                reply.string("epoch")!=epoch||reply.string("installation_id")!=record.installation||reply.string("device_id")!=device)return@withLock null
            val enabled=(reply["linked_result_enabled"]as?JsonPrimitive)?.takeUnless{it.isString}?.booleanOrNull?:return@withLock null
            AssistantWorkerAdmission(token,record,device,epoch,if(enabled)setOf("linked_result")else emptySet(),true)
        }catch(e:AccountException){null}
    }
    /** Platform vault supplies SHA256 only; no key, token or record value exposed to a log. */
    fun assistantResultDigest(text:String):String=installationStore?.baselineDigest(text)?:error("result digest unavailable")

    private fun cohortStatus(reply:JsonObject):AssistantCohortStatus?{
        if(reply.keys!=setOf("state","epoch","active","bound","ready","cursor","rows"))return null
        val state=reply.string("state")?.takeIf{it in setOf("OFF","PREPARING","ACTIVE","PAUSED")}?:return null
        fun n(k:String)=(reply[k]as? JsonPrimitive)?.takeUnless{it.isString}?.longOrNull?.takeIf{it>=0}
        val active=n("active")?.takeIf{it<=Int.MAX_VALUE}?:return null
        val bound=n("bound")?.takeIf{it<=active}?:return null
        val ready=n("ready")?.takeIf{it<=bound}?:return null
        val rows=n("rows")?.takeIf{it<=Int.MAX_VALUE}?:return null
        val epoch=reply.string("epoch")
        if(state!="OFF"&&(epoch==null||!epoch.startsWith("multi_")))return null
        return AssistantCohortStatus(state,epoch,active.toInt(),bound.toInt(),ready.toInt(),n("cursor")?:return null,rows.toInt())
    }
    suspend fun assistantCohort(device:String,snapshot:AssistantBaselineSnapshot?=null):AssistantCohortStatus?=installationBusy.withLock{
        val token=tokens.read()?:return@withLock null
        val store=installationStore?:return@withLock null
        try{
            val session=exactSession(token)?:return@withLock null
            val origin=api.bindingOrigin()?:return@withLock null
            val record=store.currentForSession(origin,session)?.takeIf{it.bound}?:return@withLock null
            val report=if(snapshot==null)null else{
                if(snapshot.deviceId!=device)return@withLock null
                val digest=store.baselineDigest(snapshot.stamp)?:return@withLock null
                mapOf("epoch" to JsonPrimitive(snapshot.epoch),"cursor" to JsonPrimitive(snapshot.cursor),"digest" to JsonPrimitive(digest),
                    "pending" to JsonPrimitive(0),"capability" to JsonPrimitive("protected_multi_v1"))
            }
            val result=cohortStatus(api.cohort(token,record,device,report))?:return@withLock null
            if(tokens.read()!=token||snapshot!=null&&result.epoch!=snapshot.epoch)return@withLock null
            result
        }catch(e:AccountException){null}
    }
    /** Current exact bound installation, only for ordinary protected mobile CAS. No assistant browser grant. */
    suspend fun assistantOrdinaryCredential(token:String,origin:String):AssistantMobileCredential?=installationBusy.withLock{
        if(tokens.read()!=token||api.bindingOrigin()!=origin)return@withLock null
        val session=_account.value?.sessions?.singleOrNull{it.current}?.id?:return@withLock null
        val r=installationStore?.currentForSession(origin,session)?.takeIf{it.bound}?:return@withLock null
        AssistantMobileCredential(r.installation,r.secret)
    }

    fun hasAssistantInstallation():Boolean=installationStore?.hasRecord()==true

    fun assistantWorkerAdmissionCurrent(admission:AssistantWorkerAdmission):Boolean{
        if(tokens.read()!=admission.token)return false
        val current=installationStore?.current(admission.binding.origin,admission.binding.sessionId,admission.binding.requestId)?:return false
        return current.bound&&current.installation==admission.binding.installation&&current.secret==admission.binding.secret
    }

    suspend fun register(name: String, email: String, password: String): AccountResult {
        val cleanName = AccountRules.name(name) ?: return failed(AccountFormat.NAME_EMPTY)
        val cleanEmail = AccountRules.email(email) ?: return failed(AccountFormat.EMAIL_WRONG)
        AccountRules.passwordProblem(password)?.let { return failed(it) }
        return answer {
            codeSent(api.register(cleanEmail, password, cleanName, coachId()))
        }
    }

    /** Код из письма после регистрации или входа с неподтверждённой почтой: пароль — тот же, что вводили. */
    suspend fun confirm(email: String, password: String, code: String): AccountResult {
        val cleanEmail = AccountRules.email(email) ?: return failed(AccountFormat.EMAIL_WRONG)
        return answer { signedIn(api.confirm(cleanEmail, password, code.trim(), device)) }
    }

    /** Вход. Почта не подтверждена — сервер выслал код, ответ [AccountResult.CodeSent]. */
    suspend fun login(email: String, password: String): AccountResult {
        val cleanEmail = AccountRules.email(email) ?: return failed(AccountFormat.EMAIL_WRONG)
        if (password.isEmpty()) return failed(AccountFormat.PASSWORD_EMPTY)
        val result = answer { signedIn(api.login(cleanEmail, password, device)) }
        return if (result is AccountResult.Failed && result.code == AccountException.NOT_CONFIRMED) {
            AccountResult.CodeSent(cleanEmail, CODE_MINUTES)
        } else {
            result
        }
    }

    suspend fun requestReset(email: String): AccountResult {
        val cleanEmail = AccountRules.email(email) ?: return failed(AccountFormat.EMAIL_WRONG)
        return answer { codeSent(api.requestReset(cleanEmail)) }
    }

    /** Новый пароль по коду: остальные устройства выходят, этот входит. */
    suspend fun reset(email: String, code: String, password: String): AccountResult {
        val cleanEmail = AccountRules.email(email) ?: return failed(AccountFormat.EMAIL_WRONG)
        AccountRules.passwordProblem(password)?.let { return failed(it) }
        return answer { signedIn(api.reset(cleanEmail, code.trim(), password, device)) }
    }

    /** Свежий профиль, возможности и устройства. Вход устарел — телефон выходит из аккаунта. */
    suspend fun refresh(): AccountResult {
        val token = tokens.read() ?: return failed(AccountFormat.EXPIRED, AccountException.UNAUTHORIZED)
        return answer { save(api.me(token)) }
    }

    /** «Выйти на этом устройстве» у строки устройства; своя строка — обычный выход. */
    suspend fun closeSession(session: DeviceSession): AccountResult {
        if (session.current) return logout()
        val token = tokens.read() ?: return failed(AccountFormat.EXPIRED, AccountException.UNAUTHORIZED)
        return answer {
            api.closeSession(token, session.id)
            _account.value = _account.value?.let { a -> a.copy(sessions = a.sessions.filter { it.id != session.id }) }
            runCatching { save(api.me(token)) }
        }
    }

    /**
     * «Выйти»: телефон забывает токен сразу, даже без связи; сервер закрывает сессию, если ответит. Данные
     * в телефоне не трогаются.
     */
    suspend fun logout(): AccountResult = installationBusy.withLock {
        val token = tokens.read()
        signOut()
        if (token != null) {
            try {
                api.logout(token)
            } catch (e: AccountException) {
                // Без связи сессия на сервере доживёт до срока или её закроют с другого устройства.
            }
        }
        AccountResult.Done
    }

    private fun failed(message: String, code: String = "form") = AccountResult.Failed(code, message)

    private suspend fun answer(block: suspend () -> Any?): AccountResult = try {
        when (val r = block()) {
            is AccountResult -> r
            else -> AccountResult.Done
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: AccountException) {
        when (e.code) {
            AccountException.UNAUTHORIZED -> {
                if (tokens.read() != null) signOut()
                AccountResult.Failed(e.code, e.message)
            }
            else -> AccountResult.Failed(e.code, e.message)
        }
    }

    private fun codeSent(json: JsonObject): AccountResult.CodeSent = AccountResult.CodeSent(
        json.string("email").orEmpty(),
        (json["minutes"] as? JsonPrimitive)?.longOrNull?.toInt() ?: CODE_MINUTES,
    )

    /** Ответ входа: токен — в хранилище, тренер — в профиль; устройства — следом, если сервер ответит. */
    private suspend fun signedIn(json: JsonObject) {
        val token = json.string("token") ?: throw AccountException(AccountException.SERVER, AccountFormat.SERVER_ERROR)
        val coach = json["coach"] as? JsonObject ?: throw AccountException(AccountException.SERVER, AccountFormat.SERVER_ERROR)
        tokens.write(token)
        save(coach)
        try {
            save(api.me(token))
        } catch (e: AccountException) {
            // Вход уже есть; устройства подтянутся при следующем открытии экрана.
        }
    }

    private fun save(me: JsonObject) {
        val account = parse(me) ?: throw AccountException(AccountException.SERVER, AccountFormat.SERVER_ERROR)
        prefs.putString(PROFILE, me.toString())
        _account.value = account
    }

    private fun signOut() {
        // Ordinary session invalidation remains the authority. A failed vault clear cannot enable new binding;
        // exact session mismatch/unreadable record requires explicit recovery, pending Room ledger stays intact.
        tokens.write(null)
        if(installationStore?.hasRecord()==true)installationStore.clear()
        prefs.putString(PROFILE, "")
        _account.value = null
    }

    private fun cached(): Account? = prefs.string(PROFILE)?.takeIf { it.isNotEmpty() }?.let { text ->
        runCatching { parse(Json.parseToJsonElement(text) as JsonObject) }.getOrNull()
    }

    companion object {
        /** Профиль аккаунта в настройках телефона: почта, имя, возможности, устройства. */
        const val PROFILE = "account.profile"

        /** Сколько живёт код, если сервер не сказал (7.3). */
        const val CODE_MINUTES = 15

        /** Тренер из ответа `/me` или входа; без почты — не ответ сервера. */
        internal fun parse(json: JsonObject): Account? {
            val email = json.string("email") ?: return null
            val features = (json["features"] as? JsonArray).orEmpty().mapNotNull { item ->
                val obj = item as? JsonObject ?: return@mapNotNull null
                val feature = Feature.of(obj.string("code").orEmpty()) ?: return@mapNotNull null
                val until = obj.string("until")?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                FeatureGrant(feature, until)
            }
            val sessions = (json["sessions"] as? JsonArray).orEmpty().mapNotNull { item ->
                val obj = item as? JsonObject ?: return@mapNotNull null
                val id = (obj["id"] as? JsonPrimitive)?.longOrNull ?: return@mapNotNull null
                val used = obj.string("last_used_at")?.let { runCatching { Instant.parse(it) }.getOrNull() } ?: return@mapNotNull null
                DeviceSession(id, obj.string("device_name").orEmpty(), used, (obj["current"] as? JsonPrimitive)?.booleanOrNull == true)
            }
            return Account(
                email = email,
                name = json.string("display_name").orEmpty(),
                admin = json.string("role") == "ADMIN",
                features = features,
                sessions = sessions,
                suspended = json.string("status") == "SUSPENDED",
            )
        }
    }
}

/**
 * Открыты ли виды оплаты (решение Дмитрия 27.10.2026): только у вошедшего аккаунта с открытой «С налогом 6,5 %».
 * Без входа или с закрытой — зарплата везде «100 % 10-го» (SalarySetupRules.payTypes).
 */
fun AccountRepository.payTypes(clock: () -> Long): Flow<Boolean> =
    account.map { a -> a != null && SalarySetupRules.payTypes(AccountRules.open(a.features, ClubTime.today(clock()))) }.distinctUntilChanged()
