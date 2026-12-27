package com.akenory.personalka.server

import com.akenory.personalka.domain.Ids
import com.akenory.personalka.domain.assistant.*
import com.akenory.personalka.domain.result.SwimEvent
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.*
import java.sql.Connection
import java.util.UUID

/** Read-only exact own existing linked start planner. Never fabricates competition, entry or start. */
internal class AssistantLinkedCompetitionResultPlanning(private val owner:String,private val now:()->Long){
    private val cards=AssistantCompetitionResultCreatePlanning(owner,now)
    internal data class Base(val id:String,val seq:Long,val revision:DiaryRevision,val data:JsonObject){
        override fun toString()="LinkedBase(redacted)"
    }
    internal class Plan(val request:AssistantLinkedCompetitionResultCreateRequest,val clientName:String,val bases:Map<String,Base>){
        override fun toString()="LinkedPlan(redacted)"
    }
    internal sealed interface Outcome {
        data class Ready(val plan:Plan):Outcome
        data class Refused(val reason:AssistantCompetitionResultBrowserRefusal,val canonicalTitle:String?=null):Outcome
    }
    private fun JsonObject.str(k:String)=(this[k]as? JsonPrimitive)?.takeIf{it.isString}?.contentOrNull
    private fun JsonObject.num(k:String)=(this[k]as? JsonPrimitive)?.takeUnless{it.isString}?.longOrNull
    private fun refuse(reason:AssistantCompetitionResultBrowserRefusal)=Outcome.Refused(reason)
    private fun base(c:Connection,entity:String,id:String):Base?=c.queryOne("""SELECT seq,version,updated_at,data::text FROM sync_row
        WHERE owner=? AND entity=? AND id=? AND deleted_at IS NULL
          AND data->>'id'=id AND data->>'version'=version::text AND data->>'updatedAt'=updated_at::text AND data->'deletedAt'='null'::jsonb""",owner,entity,id){rs->
        val seq=rs.getLong(1);val version=rs.getLong(2);val updated=rs.getLong(3)
        val data=Json.parseToJsonElement(rs.getString(4)).jsonObject
        Base(id,seq,DiaryRevision(version.toInt(),updated),data).takeIf{seq>0&&version in 1..Int.MAX_VALUE.toLong()&&updated>0}
    }
    fun plan(c:Connection,name:String,date:LocalDate,event:SwimEvent,timeCs:Int,title:String,epoch:String,issued:Long=now(),
        command:String=UUID.randomUUID().toString(),resultId:String=Ids.newId(issued)):Outcome{
        val candidates=cards.candidates(c,name)
        if(candidates.size>1)return refuse(AssistantCompetitionResultBrowserRefusal.CLIENT_AMBIGUOUS)
        val client=candidates.singleOrNull()?:return refuse(AssistantCompetitionResultBrowserRefusal.CLIENT_NOT_FOUND)
        val draft=AssistantCompetitionResultCreatePlanning.Draft(date,event,timeCs,title)
        when(cards.check(c,client,draft,resultId)){
            AssistantCompetitionResultCreatePlanning.Refusal.EXISTING_RESULT->return refuse(AssistantCompetitionResultBrowserRefusal.RESULT_DUPLICATE)
            AssistantCompetitionResultCreatePlanning.Refusal.ROSTER_INCONSISTENT->return refuse(AssistantCompetitionResultBrowserRefusal.START_INCONSISTENT)
            AssistantCompetitionResultCreatePlanning.Refusal.LINKED_START->Unit
            else->return refuse(AssistantCompetitionResultBrowserRefusal.DATA_CONFLICT)
        }
        // Every matching start on this date/pool counts, including historical completed or duplicate entry.
        val starts=c.query("""SELECT s.id,s.data->>'competitionId',s.data->>'entryId' FROM sync_row s
            JOIN sync_row co ON co.owner=s.owner AND co.entity='competition' AND co.id=s.data->>'competitionId' AND co.deleted_at IS NULL
            JOIN sync_row e ON e.owner=s.owner AND e.entity='competition_entry' AND e.id=s.data->>'entryId' AND e.deleted_at IS NULL
            WHERE s.owner=? AND s.entity='competition_start' AND s.deleted_at IS NULL
            AND s.data->>'clientId'=? AND s.data->>'style'=? AND s.data->>'distanceM'=?
            AND co.data->>'date'=? AND co.data->>'poolM'=?
            AND e.data->>'clientId'=? AND e.data->>'competitionId'=co.id ORDER BY s.id LIMIT 2""",
            owner,client.id,event.style.name,event.distanceM.toString(),date.toString(),event.poolM.toString(),client.id){
            Triple(it.getString(1),it.getString(2),it.getString(3))
        }
        if(starts.size>1)return refuse(AssistantCompetitionResultBrowserRefusal.START_AMBIGUOUS)
        val (startId,compId,entryId)=starts.singleOrNull()?:return refuse(AssistantCompetitionResultBrowserRefusal.START_INCONSISTENT)
        val own=base(c,"client",client.id)?:return refuse(AssistantCompetitionResultBrowserRefusal.DATA_CONFLICT)
        val comp=base(c,"competition",compId)?:return refuse(AssistantCompetitionResultBrowserRefusal.START_INCONSISTENT)
        val entry=base(c,"competition_entry",entryId)?:return refuse(AssistantCompetitionResultBrowserRefusal.START_INCONSISTENT)
        val start=base(c,"competition_start",startId)?:return refuse(AssistantCompetitionResultBrowserRefusal.START_INCONSISTENT)
        if(listOf(own,comp,entry,start).any{it.data.str("coachId")!=client.localCoachId})return refuse(AssistantCompetitionResultBrowserRefusal.START_INCONSISTENT)
        if(own.seq!=client.sequence||own.revision!=client.revision||
            comp.data.str("date")!=date.toString()||comp.data.num("poolM")!=event.poolM.toLong()||
            entry.data.str("competitionId")!=comp.id||entry.data.str("clientId")!=client.id||
            start.data.str("competitionId")!=comp.id||start.data.str("entryId")!=entry.id||start.data.str("clientId")!=client.id||
            start.data.str("style")!=event.style.name||start.data.num("distanceM")!=event.distanceM.toLong())
            return refuse(AssistantCompetitionResultBrowserRefusal.START_INCONSISTENT)
        if(start.data["resultCs"]==null||start.data["resultId"]==null)return refuse(AssistantCompetitionResultBrowserRefusal.START_INCONSISTENT)
        if(start.data["resultCs"]!=JsonNull||start.data["resultId"]!=JsonNull)return refuse(AssistantCompetitionResultBrowserRefusal.RESULT_DUPLICATE)
        val officialTitle=comp.data.str("name")?.takeIf{it.isNotBlank()}?:return refuse(AssistantCompetitionResultBrowserRefusal.START_INCONSISTENT)
        // Do not silently attach to one of duplicate competition entries.
        val entryCount=c.queryOne("""SELECT count(*) FROM sync_row WHERE owner=? AND entity='competition_entry' AND deleted_at IS NULL
            AND data->>'competitionId'=? AND data->>'clientId'=?""",owner,comp.id,client.id){it.getInt(1)}
        if(entryCount!=1)return refuse(AssistantCompetitionResultBrowserRefusal.START_AMBIGUOUS)
        if(officialTitle!=title)return Outcome.Refused(AssistantCompetitionResultBrowserRefusal.TITLE_CONFLICT,officialTitle.takeIf{it.length<=256&&!it.any{ch->ch.isISOControl()}})
        val r=AssistantLinkedCompetitionResultCreateRequest(command,epoch,client.localCoachId,client.id,own.seq,own.revision,
            comp.id,comp.seq,comp.revision,entry.id,entry.seq,entry.revision,start.id,start.seq,start.revision,
            resultId,date,event,timeCs,officialTitle,issued,issued+AssistantCompetitionResultCreateRules.MAX_TTL_MS)
        if(AssistantLinkedCompetitionResultCreateRules.problem(r,now())!=null)return refuse(AssistantCompetitionResultBrowserRefusal.DATA_CONFLICT)
        return Outcome.Ready(Plan(r,client.displayName,mapOf("client" to own,"competition" to comp,"entry" to entry,"start" to start)))
    }
    fun recheck(c:Connection,r:AssistantLinkedCompetitionResultCreateRequest,name:String):Plan?=
        (plan(c,name,r.date,r.event,r.timeCs,r.eventName,r.epoch,r.issuedAt,r.commandId,r.resultId)as? Outcome.Ready)?.plan?.takeIf{it.request==r}
}
