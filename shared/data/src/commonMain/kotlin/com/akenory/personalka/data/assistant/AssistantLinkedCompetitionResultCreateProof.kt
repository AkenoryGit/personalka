package com.akenory.personalka.data.assistant

import androidx.room3.withWriteTransaction
import com.akenory.personalka.data.competitions.CompetitionRepository
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.data.db.SyncFields
import com.akenory.personalka.data.db.entity.ResultEntity
import com.akenory.personalka.domain.assistant.*
import com.akenory.personalka.domain.competition.CompetitionRules
import com.akenory.personalka.domain.model.ClientStatus
import com.akenory.personalka.domain.model.ResultKind

internal sealed interface AssistantLinkedCompetitionResultCreateLocalResult {
    data object Ready : AssistantLinkedCompetitionResultCreateLocalResult
    data class Applied(val startRevision:DiaryRevision,val resultRevision:DiaryRevision): AssistantLinkedCompetitionResultCreateLocalResult
    data class Refused(val reason:AssistantLinkedCompetitionResultCreateRefusal): AssistantLinkedCompetitionResultCreateLocalResult
}

/**
 * Local typed proof only: real competition-start result path, never a standalone insert.
 * Local versions rechecked inside transaction; caller must also reserve all canonical dependencies and new ID.
 * No update of existing result, roster, place, event, date, pool, or manual entry time.
 */
internal class AssistantLinkedCompetitionResultCreateProof(
    private val db:PersonalkaDatabase,
    private val clock:()->Long,
){
    private val competitions=db.competitionDao()
    private val trainings=db.trainingDao()
    private class Simulated:RuntimeException()
    private class Rollback:RuntimeException()
    private fun refuse(reason:AssistantLinkedCompetitionResultCreateRefusal)=AssistantLinkedCompetitionResultCreateLocalResult.Refused(reason)
    suspend fun preview(r:AssistantLinkedCompetitionResultCreateRequest)=execute(r,true)
    suspend fun applyConfirmed(r:AssistantLinkedCompetitionResultCreateRequest)=execute(r,false)

    private suspend fun execute(r:AssistantLinkedCompetitionResultCreateRequest,simulate:Boolean):AssistantLinkedCompetitionResultCreateLocalResult=try{
        db.withWriteTransaction{
            val now=clock()
            AssistantLinkedCompetitionResultCreateRules.problem(r,now)?.let{return@withWriteTransaction refuse(it)}
            val coach=db.coachDao().currentCoach()
            if(coach==null||coach.id!=r.localCoachId)return@withWriteTransaction refuse(AssistantLinkedCompetitionResultCreateRefusal.DIFFERENT_LOCAL_COACH)
            val client=db.clientDao().client(r.clientId)?.takeIf{it.sync.deletedAt==null&&it.status==ClientStatus.ACTIVE}
                ?:return@withWriteTransaction refuse(AssistantLinkedCompetitionResultCreateRefusal.MISSING)
            val competition=competitions.competition(r.competitionId)?.takeIf{it.sync.deletedAt==null}
                ?:return@withWriteTransaction refuse(AssistantLinkedCompetitionResultCreateRefusal.MISSING)
            val entry=competitions.entry(r.entryId)?.takeIf{it.sync.deletedAt==null}
                ?:return@withWriteTransaction refuse(AssistantLinkedCompetitionResultCreateRefusal.MISSING)
            val start=competitions.start(r.startId)?.takeIf{it.sync.deletedAt==null}
                ?:return@withWriteTransaction refuse(AssistantLinkedCompetitionResultCreateRefusal.MISSING)
            if(listOf(client.sync,competition.sync,entry.sync,start.sync).any{it.coachId!=coach.id})
                return@withWriteTransaction refuse(AssistantLinkedCompetitionResultCreateRefusal.DIFFERENT_LOCAL_COACH)
            if(client.sync.diaryRevision()!=r.clientRevision||competition.sync.diaryRevision()!=r.competitionRevision||
                entry.sync.diaryRevision()!=r.entryRevision||start.sync.diaryRevision()!=r.startRevision)
                return@withWriteTransaction refuse(AssistantLinkedCompetitionResultCreateRefusal.STALE_REVISION)
            if(entry.competitionId!=competition.id||entry.clientId!=client.id||start.competitionId!=competition.id||
                start.entryId!=entry.id||start.clientId!=client.id||start.style!=r.event.style||start.distanceM!=r.event.distanceM||
                competition.date!=r.date||competition.poolM!=r.event.poolM||competition.name!=r.eventName||
                start.entryCs?.let{it !in 1..AssistantCompetitionResultCreateRules.MAX_TIME_CS}==true||
                start.place?.let{it !in 1..CompetitionRules.MAX_PLACE}==true)
                return@withWriteTransaction refuse(AssistantLinkedCompetitionResultCreateRefusal.INVALID_LINK)
            // Legacy start may have resultCs without resultId; deleted linked result can leave a stale ID. Never overwrite either.
            if(start.resultCs!=null||start.resultId!=null)return@withWriteTransaction refuse(AssistantLinkedCompetitionResultCreateRefusal.EXISTING_RESULT)
            if(trainings.result(r.resultId)!=null)return@withWriteTransaction refuse(AssistantLinkedCompetitionResultCreateRefusal.ID_COLLISION)
            if(db.syncDao().pending()!=0)return@withWriteTransaction refuse(AssistantLinkedCompetitionResultCreateRefusal.LOCAL_PENDING)

            val allResults=trainings.resultRowsOf(r.clientId)
            if(allResults.any{it.sync.coachId!=coach.id||(it.kind==ResultKind.COMPETITION&&it.date==r.date&&
                it.style==r.event.style&&it.distanceM==r.event.distanceM&&it.poolM==r.event.poolM)})
                return@withWriteTransaction refuse(AssistantLinkedCompetitionResultCreateRefusal.AMBIGUOUS_RESULT)
            val entries=competitions.entriesOfClient(r.clientId)
            if(entries.count{it.competitionId==competition.id}!=1||entries.none{it==entry})
                return@withWriteTransaction refuse(AssistantLinkedCompetitionResultCreateRefusal.AMBIGUOUS_RESULT)
            // Same client, date and event with multiple live starts is ambiguous even if one is selected.
            // No mutation or guessing a source when legacy relationship rows are malformed.
            val matching=mutableListOf<String>()
            for(otherEntry in entries){
                if(otherEntry.sync.coachId!=coach.id)return@withWriteTransaction refuse(AssistantLinkedCompetitionResultCreateRefusal.DIFFERENT_LOCAL_COACH)
                val otherCompetition=competitions.competition(otherEntry.competitionId)
                    ?:return@withWriteTransaction refuse(AssistantLinkedCompetitionResultCreateRefusal.INVALID_LINK)
                if(otherCompetition.sync.coachId!=coach.id)return@withWriteTransaction refuse(AssistantLinkedCompetitionResultCreateRefusal.DIFFERENT_LOCAL_COACH)
                if(otherCompetition.sync.deletedAt!=null||otherCompetition.date!=r.date||otherCompetition.poolM!=r.event.poolM)continue
                for(otherStart in competitions.startRowsOf(otherEntry.id).filter{it.sync.deletedAt==null}){
                    if(otherStart.sync.coachId!=coach.id)return@withWriteTransaction refuse(AssistantLinkedCompetitionResultCreateRefusal.DIFFERENT_LOCAL_COACH)
                    if(otherStart.clientId!=client.id||otherStart.entryId!=otherEntry.id||otherStart.competitionId!=otherCompetition.id)
                        return@withWriteTransaction refuse(AssistantLinkedCompetitionResultCreateRefusal.INVALID_LINK)
                    if(otherStart.style==r.event.style&&otherStart.distanceM==r.event.distanceM)matching+=otherStart.id
                }
            }
            if(matching!=listOf(start.id))return@withWriteTransaction refuse(AssistantLinkedCompetitionResultCreateRefusal.AMBIGUOUS_RESULT)
            val oldStarts=competitions.startRowsOfCompetition(competition.id).toSet()
            val oldEntries=competitions.entryRowsOf(competition.id).toSet()
            if(CompetitionRepository(db){now}.completeStartWithReservedResult(entry.id,start.id,r.resultId,r.timeCs)==null)
                throw Rollback()
            val afterStart=competitions.start(start.id)?:throw Rollback()
            val afterResult=trainings.result(r.resultId)?:throw Rollback()
            val expectedStart=start.copy(sync=start.sync.touched(now),resultCs=r.timeCs,resultId=r.resultId)
            val expectedResult=ResultEntity(r.resultId,SyncFields.new(coach.id,now),client.id,r.date,r.event.style,r.event.distanceM,
                r.event.poolM,r.timeCs,ResultKind.COMPETITION,competition.name,null)
            if(afterStart!=expectedStart||afterResult!=expectedResult||db.clientDao().client(client.id)!=client||
                competitions.competition(competition.id)!=competition||competitions.entryRowsOf(competition.id).toSet()!=oldEntries||
                competitions.startRowsOfCompetition(competition.id).toSet()!=(oldStarts-start+expectedStart)||
                trainings.resultRowsOf(client.id).filter{it.id!=r.resultId}.toSet()!=allResults.toSet())
                throw Rollback()
            val pending=db.syncDao().next(3)
            if(pending.size!=2||pending.map{it.entity to it.rowId}.toSet()!=setOf("competition_start" to start.id,"result" to r.resultId)||
                pending.any{it.updatedAt!=now})throw Rollback()
            if(simulate)throw Simulated()
            AssistantLinkedCompetitionResultCreateLocalResult.Applied(afterStart.sync.diaryRevision(),afterResult.sync.diaryRevision())
        }
    }catch(_:Simulated){AssistantLinkedCompetitionResultCreateLocalResult.Ready}
    catch(_:Rollback){refuse(AssistantLinkedCompetitionResultCreateRefusal.UNEXPECTED_DOMAIN_EFFECT)}
}
