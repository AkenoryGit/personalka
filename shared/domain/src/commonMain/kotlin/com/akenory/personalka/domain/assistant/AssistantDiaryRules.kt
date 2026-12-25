package com.akenory.personalka.domain.assistant

import kotlinx.datetime.LocalDateTime

data class DiaryRevision(val version:Int,val updatedAt:Long)
sealed interface DiaryNextTarget{
    val id:String
    val revision:DiaryRevision
    data class Training(override val id:String,override val revision:DiaryRevision,val start:LocalDateTime):DiaryNextTarget
    data class Client(override val id:String,override val revision:DiaryRevision):DiaryNextTarget
}

/** First create-only typed command. Optional omitted text means do not change; no delete or arbitrary key/value patch. */
data class AssistantDiaryRequest(
    val commandId:String,val localCoachId:String,val trainingId:String,val clientId:String,val participationId:String,
    val trainingRevision:DiaryRevision,val participationRevision:DiaryRevision,val start:LocalDateTime,
    val fact:String,val behavior:String?,val nextPlan:String?,val target:DiaryNextTarget?,
    val issuedAt:Long,val expiresAt:Long,
)

enum class AssistantDiaryRefusal{
    INVALID,EXPIRED,DIFFERENT_LOCAL_COACH,MISSING,STALE_REVISION,LOCAL_PENDING,NOT_COMPLETED,UNSUPPORTED,
    DIARY_DISABLED,FIELD_UNAVAILABLE,EXISTING_TEXT,CHANGED_NEXT_TARGET,UNEXPECTED_DOMAIN_EFFECT,
}

data class DiaryRowRef(val entity:String,val id:String)
fun AssistantDiaryRequest.targetRef():DiaryRowRef?=when(val t=target){
    is DiaryNextTarget.Training->DiaryRowRef("training",t.id)
    is DiaryNextTarget.Client->DiaryRowRef("client",t.id)
    null->null
}
fun AssistantDiaryRequest.dependencyRefs():List<DiaryRowRef> =
    listOfNotNull(DiaryRowRef("training",trainingId),DiaryRowRef("participation",participationId),targetRef())
fun AssistantDiaryRequest.writeRefs():List<DiaryRowRef> =
    listOfNotNull(DiaryRowRef("training",trainingId),behavior?.let{DiaryRowRef("participation",participationId)},targetRef())
fun AssistantDiaryRequest.revisionOf(ref:DiaryRowRef):DiaryRevision=when(ref){
    DiaryRowRef("training",trainingId)->trainingRevision
    DiaryRowRef("participation",participationId)->participationRevision
    targetRef()->requireNotNull(target).revision
    else->error("unexpected diary ref")
}
object AssistantDiaryRules{
    const val MAX_TTL_MS=300_000L
    const val MAX_TEXT=4096
    private val id=Regex("[A-Za-z0-9_-]{1,64}")
    private fun text(v:String)=v.isNotBlank()&&v.length<=MAX_TEXT&&v.none{it<' '&&it!='\n'&&it!='\t'&&it!='\r'}
    fun problem(r:AssistantDiaryRequest,now:Long):AssistantDiaryRefusal?{
        if(r.issuedAt<=0||r.expiresAt<=r.issuedAt||r.expiresAt-r.issuedAt>MAX_TTL_MS||now<r.issuedAt)
            return AssistantDiaryRefusal.INVALID
        if(now>=r.expiresAt)return AssistantDiaryRefusal.EXPIRED
        if(!listOf(r.commandId,r.localCoachId,r.trainingId,r.clientId,r.participationId).all(id::matches)||
            !text(r.fact)||r.behavior?.let{!text(it)}==true||r.nextPlan?.let{!text(it)}==true||
            ((r.nextPlan==null)!=(r.target==null)))return AssistantDiaryRefusal.INVALID
        val revisions=listOfNotNull(r.trainingRevision,r.participationRevision,r.target?.revision)
        if(revisions.any{it.version<=0||it.updatedAt<=0||it.updatedAt>r.issuedAt})return AssistantDiaryRefusal.INVALID
        val target=r.target
        if(target!=null&&(!id.matches(target.id)||(target is DiaryNextTarget.Training&&target.id==r.trainingId)||
                (target is DiaryNextTarget.Client&&target.id!=r.clientId)))return AssistantDiaryRefusal.INVALID
        return null
    }
}
