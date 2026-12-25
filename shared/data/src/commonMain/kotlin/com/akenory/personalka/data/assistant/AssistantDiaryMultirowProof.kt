package com.akenory.personalka.data.assistant

import androidx.room3.withWriteTransaction
import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.data.db.SyncFields
import com.akenory.personalka.data.db.entity.ClientEntity
import com.akenory.personalka.data.db.entity.ParticipationEntity
import com.akenory.personalka.data.db.entity.TrainingEntity
import com.akenory.personalka.data.training.nextTraining
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.assistant.*
import com.akenory.personalka.domain.model.*
import com.akenory.personalka.domain.training.DiaryRules
import com.akenory.personalka.domain.training.TrainingTime

/** Local synthetic domain proof; no remote scope or production caller. */
internal sealed interface AssistantDiaryLocalResult{
    data class Ready(val rows:Set<DiaryRowRef>):AssistantDiaryLocalResult
    data class Applied(val revisions:Map<DiaryRowRef,DiaryRevision>):AssistantDiaryLocalResult
    data class Refused(val reason:AssistantDiaryRefusal):AssistantDiaryLocalResult
}
internal fun SyncFields.diaryRevision()=DiaryRevision(version,updatedAt)

/**
 * Actual DiaryRepository saves under one outer Room transaction.
 * Exactly one completed own personal lesson and one attended participant, create-only.
 * Existing text, wrong target or any additional row effect refuses atomically, never overwrites.
 */
internal class AssistantDiaryMultirowProof(
    private val db:PersonalkaDatabase,private val calendar:CalendarRepository,private val canonicalClockProof:Boolean,private val clock:()->Long,
){
    constructor(db:PersonalkaDatabase,calendar:CalendarRepository,clock:()->Long):this(db,calendar,false,clock)
    private val training=db.trainingDao()
    private val clients=db.clientDao()
    private sealed interface Check{
        data class Ready(val t:TrainingEntity,val p:ParticipationEntity,val c:ClientEntity,val next:TrainingEntity?):Check
        data class Refused(val reason:AssistantDiaryRefusal):Check
    }
    private class Simulated(val result:AssistantDiaryLocalResult.Ready):RuntimeException()
    private class Rollback:RuntimeException()
    private fun refuse(reason:AssistantDiaryRefusal)=Check.Refused(reason)
    private fun own(t:TrainingEntity)=t.owner==Owner.SELF&&t.conductedBy==ConductedBy.SELF&&t.ownerColleagueId==null&&
        t.colleagueId==null&&t.groupId==null&&t.seriesId==null&&!t.seriesDetached&&!t.splitHalf&&t.coverFor==null
    private fun touched(before:SyncFields,after:SyncFields)=(if(canonicalClockProof)after.updatedAt>0 else after.updatedAt>before.updatedAt)&&after==before.touched(after.updatedAt)

    suspend fun preview(r:AssistantDiaryRequest)=execute(r,true)
    suspend fun applyConfirmed(r:AssistantDiaryRequest)=execute(r,false)
    private suspend fun execute(r:AssistantDiaryRequest,simulate:Boolean):AssistantDiaryLocalResult=try{
        db.withWriteTransaction{
            val checked=check(r,clock())
            if(checked is Check.Refused)return@withWriteTransaction AssistantDiaryLocalResult.Refused(checked.reason)
            checked as Check.Ready
            // Use existing diary repository's actual domain paths, including next-plan routing/carry metadata.
            calendar.diaries.saveFact(r.trainingId,r.fact)
            r.behavior?.let{calendar.diaries.saveBehavior(r.trainingId,r.clientId,it)}
            r.nextPlan?.let{calendar.diaries.saveNextPlan(r.trainingId,it)}
            val revisions=linkedMapOf<DiaryRowRef,DiaryRevision>()
            val afterT=training.training(r.trainingId)?:throw Rollback()
            if(afterT.fact!=r.fact||!touched(checked.t.sync,afterT.sync)||
                afterT.copy(fact=checked.t.fact,sync=checked.t.sync)!=checked.t)throw Rollback()
            revisions[DiaryRowRef("training",r.trainingId)]=afterT.sync.diaryRevision()
            val afterP=training.participationsOf(r.trainingId).singleOrNull()?:throw Rollback()
            if(r.behavior!=null){
                if(afterP.behavior!=r.behavior||!touched(checked.p.sync,afterP.sync)||
                    afterP.copy(behavior=checked.p.behavior,sync=checked.p.sync)!=checked.p)throw Rollback()
                revisions[DiaryRowRef("participation",checked.p.id)]=afterP.sync.diaryRevision()
            }else if(afterP!=checked.p)throw Rollback()
            val afterC=clients.client(r.clientId)?:throw Rollback()
            if(r.nextPlan!=null&&checked.next==null){
                if(afterC.pendingPlan!=r.nextPlan||!touched(checked.c.sync,afterC.sync)||
                    afterC.copy(pendingPlan=checked.c.pendingPlan,sync=checked.c.sync)!=checked.c)throw Rollback()
                revisions[DiaryRowRef("client",checked.c.id)]=afterC.sync.diaryRevision()
            }else if(afterC!=checked.c)throw Rollback()
            checked.next?.let{before->
                val after=training.training(before.id)?:throw Rollback()
                if(r.nextPlan==null||after.plan!=r.nextPlan||after.planCarriedFromId!=r.trainingId||after.planCarriedText!=r.nextPlan||
                    !touched(before.sync,after.sync)||after.copy(plan=before.plan,planCarriedFromId=before.planCarriedFromId,
                    planCarriedText=before.planCarriedText,sync=before.sync)!=before)throw Rollback()
                revisions[DiaryRowRef("training",before.id)]=after.sync.diaryRevision()
            }
            val pending=db.syncDao().next(5)
            if(pending.size!=revisions.size||pending.any{revisions[DiaryRowRef(it.entity,it.rowId)]?.updatedAt!=it.updatedAt})
                throw Rollback()
            if(simulate)throw Simulated(AssistantDiaryLocalResult.Ready(revisions.keys.toSet()))
            AssistantDiaryLocalResult.Applied(revisions)
        }
    }catch(s:Simulated){s.result}catch(_:Rollback){AssistantDiaryLocalResult.Refused(AssistantDiaryRefusal.UNEXPECTED_DOMAIN_EFFECT)}

    private suspend fun check(r:AssistantDiaryRequest,now:Long):Check{
        AssistantDiaryRules.problem(r,now)?.let{return refuse(it)}
        val coach=db.coachDao().currentCoach()?:return refuse(AssistantDiaryRefusal.DIFFERENT_LOCAL_COACH)
        if(coach.id!=r.localCoachId)return refuse(AssistantDiaryRefusal.DIFFERENT_LOCAL_COACH)
        val t=training.training(r.trainingId)?.takeIf{it.sync.deletedAt==null}?:return refuse(AssistantDiaryRefusal.MISSING)
        if(t.sync.coachId!=coach.id)return refuse(AssistantDiaryRefusal.DIFFERENT_LOCAL_COACH)
        if(t.sync.diaryRevision()!=r.trainingRevision||t.start!=r.start)return refuse(AssistantDiaryRefusal.STALE_REVISION)
        val clubNow=ClubTime.now(now)
        if(t.status!=TrainingStatus.DONE||t.doneAt==null||t.doneAt>now||TrainingTime.end(t.start,t.durationMin)>clubNow)
            return refuse(AssistantDiaryRefusal.NOT_COMPLETED)
        if(!own(t))return refuse(AssistantDiaryRefusal.UNSUPPORTED)
        val type=db.referenceDao().trainingType(t.typeId)?.takeIf{it.sync.deletedAt==null&&!it.archived&&it.kind==TrainingKind.PERSONAL}
            ?:return refuse(AssistantDiaryRefusal.UNSUPPORTED)
        val p=training.participationsOf(t.id).singleOrNull()?:return refuse(AssistantDiaryRefusal.UNSUPPORTED)
        if(p.id!=r.participationId||p.clientId!=r.clientId||p.trainingId!=t.id||p.sync.coachId!=coach.id||p.sync.deletedAt!=null||
            p.coach!=Owner.SELF||p.status!=ParticipationStatus.ATTENDED)return refuse(AssistantDiaryRefusal.UNSUPPORTED)
        if(p.sync.diaryRevision()!=r.participationRevision)return refuse(AssistantDiaryRefusal.STALE_REVISION)
        val c=clients.client(r.clientId)?.takeIf{it.sync.deletedAt==null&&it.sync.coachId==coach.id&&it.status==ClientStatus.ACTIVE}
            ?:return refuse(AssistantDiaryRefusal.MISSING)
        if(db.syncDao().pending()!=0)return refuse(AssistantDiaryRefusal.LOCAL_PENDING)
        if(db.coachDao().settings(coach.id)?.diaryEnabled!=true)return refuse(AssistantDiaryRefusal.DIARY_DISABLED)
        val fields=DiaryRules.fields(type.kind,type.diaryPlan,type.diaryFact,type.diaryBehavior)
        if(!fields.fact||(r.behavior!=null&&!fields.behavior)||(r.nextPlan!=null&&!fields.plan))return refuse(AssistantDiaryRefusal.FIELD_UNAVAILABLE)
        if(!t.fact.isNullOrBlank()||(r.behavior!=null&&!p.behavior.isNullOrBlank()))return refuse(AssistantDiaryRefusal.EXISTING_TEXT)
        if(r.nextPlan==null)return Check.Ready(t,p,c,null)
        val next=db.nextTraining(t,type.kind,setOf(c.id))
        when(val target=r.target){
            is DiaryNextTarget.Client->{
                if(next!=null||target.id!=c.id)return refuse(AssistantDiaryRefusal.CHANGED_NEXT_TARGET)
                if(c.sync.diaryRevision()!=target.revision)return refuse(AssistantDiaryRefusal.STALE_REVISION)
                if(!c.pendingPlan.isNullOrBlank())return refuse(AssistantDiaryRefusal.EXISTING_TEXT)
            }
            is DiaryNextTarget.Training->{
                if(next==null||next.id!=target.id||next.start!=target.start)return refuse(AssistantDiaryRefusal.CHANGED_NEXT_TARGET)
                if(next.sync.diaryRevision()!=target.revision)return refuse(AssistantDiaryRefusal.STALE_REVISION)
                val nextType=db.referenceDao().trainingType(next.typeId)?:return refuse(AssistantDiaryRefusal.UNSUPPORTED)
                val nextP=training.participationsOf(next.id).singleOrNull()?:return refuse(AssistantDiaryRefusal.UNSUPPORTED)
                if(!own(next)||next.sync.coachId!=coach.id||next.sync.deletedAt!=null||next.start<=clubNow||
                    next.status!=TrainingStatus.PLANNED||nextType.kind!=TrainingKind.PERSONAL||nextType.archived||
                    nextType.sync.deletedAt!=null||nextP.clientId!=c.id||nextP.status!=ParticipationStatus.EXPECTED||
                    nextP.coach!=Owner.SELF||nextP.sync.coachId!=coach.id)return refuse(AssistantDiaryRefusal.UNSUPPORTED)
                if(!next.plan.isNullOrBlank()||next.planCarriedFromId!=null||next.planCarriedText!=null)
                    return refuse(AssistantDiaryRefusal.EXISTING_TEXT)
            }
            null->return refuse(AssistantDiaryRefusal.CHANGED_NEXT_TARGET)
        }
        return Check.Ready(t,p,c,next)
    }
}
