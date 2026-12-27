package com.akenory.personalka.server

import java.nio.file.Path
import java.sql.Connection

/** Explicit server-side write profile. Default absent/off; no grant mutation or implicit enrollment on startup.
 * Guard-only ordinary sync remains independent of this profile. */
class AssistantWriteRuntime internal constructor(
    internal val owner:String,internal val enrollment:AssistantEnrollmentRequestProof,
    internal val move:AssistantTypedMoveStage?,internal val diary:AssistantDiaryWireStage?,internal val result:AssistantCompetitionResultCreateStage?,
    private val keys:DiaryPayloadKeys?,private val access:AssistantAccess,private val now:()->Long,
    private val ownerEmail:String,
){
    internal val scopesAvailable get()=move!=null&&diary!=null&&keys?.persistent==true
    internal val resultScopeAvailable get()=result!=null
    internal val linkedResultScopeAvailable get()=result?.linked!=null
    internal fun resultReady(c:Connection,accounts:Accounts)=ownerEligible(c,accounts)&&result?.ready(c)==true
    internal fun ownerEligible(c:Connection,accounts:Accounts)=AssistantGrants(access,now).eligible(c,accounts)?.email==ownerEmail
    internal fun ready(c:Connection,accounts:Accounts):Boolean=
        scopesAvailable&&ownerEligible(c,accounts)&&enrollment.cohort?.selection(c)!=null&&keysReady(c)
    private fun keysReady(c:Connection)=keys?.let{ring->
        c.query("SELECT DISTINCT payload_key_id FROM assistant_diary_wire_proof_intent WHERE coach_id=? AND payload_cipher IS NOT NULL",owner){it.getString(1)}.all(ring::canRead)
    }==true
    internal fun kinds(c:Connection,accounts:Accounts):Set<String>{
        if(!ready(c,accounts))return emptySet()
        return c.queryOne("SELECT schedule_move_write,diary_read AND diary_create,result_competition_create,result_linked_create FROM assistant_grant WHERE coach_id=? AND enabled AND schedule_read",owner){
            buildSet{if(it.getBoolean(1))add("move");if(it.getBoolean(2))add("diary");if((it.getBoolean(3)&&resultScopeAvailable)||(it.getBoolean(4)&&linkedResultScopeAvailable))add("result")}
        }.orEmpty()
    }
    companion object{
        const val PROFILE="TRENER_ASSISTANT_WRITE_PROFILE"
        const val KEY_FILE="TRENER_ASSISTANT_DIARY_KEY_FILE"
        const val RESULT_PROFILE="TRENER_ASSISTANT_RESULT_PROFILE"
        const val LINKED_RESULT_PROFILE="TRENER_ASSISTANT_LINKED_RESULT_PROFILE"
        /** Invalid/unsafe profile throws a generic error; caller keeps read-only and guard service running. */
        internal suspend fun prepare(database:Database,auth:Auth,access:AssistantAccess?,config:ServerConfig,now:()->Long,env:Map<String,String>):AssistantWriteRuntime?{
            val mode=env[PROFILE]?.trim().orEmpty()
            if(mode.isEmpty()||mode=="off")return null
            require(mode in setOf("enrollment","scoped")){"write profile unavailable"}
            val a=requireNotNull(access?.takeIf{it.mode==AssistantMode.DURABLE_OTP}){"write profile unavailable"}
            val email=requireNotNull(config.adminEmails.singleOrNull()){"write profile unavailable"}
            require(database.tx{c->AssistantGrants(a,now).eligible(c,auth.accounts)?.email==email}){"write profile unavailable"}
            val ring=if(mode=="scoped")DiaryPayloadKeys.fromProtectedFile(Path.of(requireNotNull(env[KEY_FILE]?.takeIf{it.isNotBlank()})))else null
            if(ring!=null)require(database.tx{c->
                c.query("SELECT DISTINCT payload_key_id FROM assistant_diary_wire_proof_intent WHERE coach_id=? AND payload_cipher IS NOT NULL",a.coachId){it.getString(1)}.all(ring::canRead)
            }){"write profile unavailable"}
            val enrollment=AssistantEnrollmentRequestProof(a.coachId,bindingEnabled=true,workerEnabled=ring!=null,cohortEnabled=true)
            val lease=AssistantInstallationLeaseProof(a.coachId)
            val registry=OwnerProtectedCasProof(a.coachId,lease,now)
            val cohort=requireNotNull(enrollment.cohort)
            val move=ring?.let{AssistantTypedMoveStage(0,"","",canonicalClockProof=true,lease=lease,runtimePriming=true,cohort=cohort,registry=registry)}
            val diary=ring?.let{AssistantDiaryWireStage(0,"","",canonicalClockProof=true,lease=lease,runtimePriming=true,cohort=cohort,registry=registry,keyRing=it)}
            // Distinct exact flag, absent by default; invalid/additional result profile never disables existing scoped runtime.
            val result=ring?.takeIf{env[RESULT_PROFILE]=="enabled"}?.let{
                val linked=if(env[LINKED_RESULT_PROFILE]=="enabled")AssistantLinkedCompetitionResultCreateStage(a.coachId,cohort,lease,registry,it)else null
                AssistantCompetitionResultCreateStage(a.coachId,cohort,lease,registry,it,linked)
            }
            return AssistantWriteRuntime(a.coachId,enrollment,move,diary,result,ring,a,now,email)
        }
    }
}
