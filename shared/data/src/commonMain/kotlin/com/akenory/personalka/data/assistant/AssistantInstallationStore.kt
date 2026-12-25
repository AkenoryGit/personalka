package com.akenory.personalka.data.assistant

import kotlinx.serialization.json.*

/** Only platform secure local storage. A failed/ambiguous read is never treated as proven absence. */
interface InstallationVault {
    fun hasRecord(): Boolean
    fun read(): String?
    fun write(value: String, expected:String?): Boolean
    fun clear(): Boolean
    fun newSecret(): String
    fun newId(): String
    fun fingerprint(secret: String): String
}

/** Conservative HTTPS-only origin; never send an installation secret to a changed/custom path, HTTP or userinfo URL. */
fun assistantOrigin(raw: String): String? {
    val parsed=Regex("^https://([A-Za-z0-9.-]+)(?::([0-9]{1,5}))?/?$").matchEntire(raw.trim())?:return null
    val host=parsed.groupValues[1].lowercase()
    if(host.length>253||host.split('.').any{it.isBlank()||it.length>63||it.startsWith('-')||it.endsWith('-')})return null
    val portText=parsed.groupValues[2]
    val port=if(portText.isBlank())443 else portText.toIntOrNull()?.takeIf{it in 1..65535}?:return null
    return "https://"+host+(if(port==443)"" else ":$port")
}

/** The server must still authorize every operation; this record is not a scope or lease. */
class StoredAssistantInstallation internal constructor(
    val origin:String,val sessionId:Long,val requestId:String,val installation:String,val secret:String,val bound:Boolean,
) {
    override fun toString()="StoredAssistantInstallation(redacted)"
    internal fun encode()=buildJsonObject {
        put("version",1);put("origin",origin);put("session_id",sessionId);put("request_id",requestId)
        put("installation",installation);put("secret",secret);put("bound",bound)
    }.toString()
    fun credential()=AssistantMobileCredential(installation,secret)
}

/**
 * Exact existing record only, no silent rotation or cross-account/server reuse. New key is durably written/read back
 * before a report can be sent. A lost request/bind response can reuse the same record; only confirmed server response
 * may mark bound. Missing/unreadable binding requires explicit recovery, not automatic re-enrollment.
 */
class AssistantInstallationStore(private val vault:InstallationVault) {
    private val id=Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
    private val secretPattern=Regex("[A-Za-z0-9_-]{43}")
    private val digest=Regex("[0-9a-f]{64}")
    private fun valid(r:StoredAssistantInstallation)=assistantOrigin(r.origin)==r.origin&&r.sessionId>0&&id.matches(r.requestId)&&
        id.matches(r.installation)&&secretPattern.matches(r.secret)
    private fun decode(raw:String):StoredAssistantInstallation?=runCatching {
        if(raw.length !in 1..4096)return@runCatching null
        val obj=Json.parseToJsonElement(raw).jsonObject
        if(obj.keys!=setOf("version","origin","session_id","request_id","installation","secret","bound")||
            obj["version"]!=JsonPrimitive(1))return@runCatching null
        fun string(k:String)=(obj[k] as? JsonPrimitive)?.takeIf{it.isString}?.content?:error("invalid binding")
        val session=(obj["session_id"] as? JsonPrimitive)?.takeUnless{it.isString}?.longOrNull?:return@runCatching null
        val bound=(obj["bound"] as? JsonPrimitive)?.takeUnless{it.isString}?.booleanOrNull?:return@runCatching null
        StoredAssistantInstallation(string("origin"),session,string("request_id"),string("installation"),string("secret"),bound).takeIf(::valid)
    }.getOrNull()
    fun hasRecord():Boolean=runCatching{vault.hasRecord()}.getOrDefault(true)
    fun baselineDigest(stamp:String):String?=runCatching{vault.fingerprint(stamp)}.getOrNull()?.takeIf{digest.matches(it)}
    private fun read():StoredAssistantInstallation?=runCatching{vault.read()?.let(::decode)}.getOrNull()
    fun current(origin:String,session:Long,requestId:String):StoredAssistantInstallation? =
        read()?.takeIf{it.origin==assistantOrigin(origin)&&it.sessionId==session&&it.requestId==requestId}
    fun prepare(origin:String,session:Long,requestId:String):StoredAssistantInstallation? {
        val normalized=assistantOrigin(origin)?:return null
        if(session<=0||!id.matches(requestId))return null
        read()?.let{return it.takeIf{it.origin==normalized&&it.sessionId==session&&it.requestId==requestId}}
        if(runCatching{vault.hasRecord()}.getOrDefault(true))return null
        val value=runCatching{StoredAssistantInstallation(normalized,session,requestId,vault.newId(),vault.newSecret(),false)}.getOrNull()?.takeIf(::valid)?:return null
        return persist(value,null)
    }
    private fun persist(value:StoredAssistantInstallation,expected:String?):StoredAssistantInstallation? {
        val encoded=value.encode()
        if(!runCatching{vault.write(encoded,expected)}.getOrDefault(false))return null
        return read()?.takeIf{it.encode()==encoded}
    }
    fun fingerprint(record:StoredAssistantInstallation):String? {
        val current=current(record.origin,record.sessionId,record.requestId)?:return null
        if(current.installation!=record.installation||current.secret!=record.secret)return null
        return runCatching{vault.fingerprint(current.secret)}.getOrNull()?.takeIf{digest.matches(it)}
    }
    /** Caller must first verify server-confirmed exact installation/session; flag alone has no authority. */
    fun markBound(record:StoredAssistantInstallation):StoredAssistantInstallation? {
        val current=current(record.origin,record.sessionId,record.requestId)?:return null
        if(current.installation!=record.installation||current.secret!=record.secret)return null
        if(current.bound)return current
        return persist(StoredAssistantInstallation(current.origin,current.sessionId,current.requestId,current.installation,current.secret,true),current.encode())
    }
    fun currentForSession(origin:String,session:Long):StoredAssistantInstallation?=read()?.takeIf{it.origin==assistantOrigin(origin)&&it.sessionId==session}
    /** Explicit cancellation/logout/recovery only; never called automatically on failed reads. */
    fun clear():Boolean=runCatching{vault.clear()&&!vault.hasRecord()}.getOrDefault(false)
}
