package com.akenory.personalka.server

import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.assistant.DiaryRevision
import com.akenory.personalka.domain.model.SwimStyle
import com.akenory.personalka.domain.result.ResultRules
import com.akenory.personalka.domain.result.SwimEvent
import kotlinx.datetime.LocalDate
import java.sql.Connection

/** Isolated read-only planning primitive, not registered in production or an authorization grant.
 * Card results are NOT competition_start edits. A matching roster start is a separate command.
 * Call under the same sync lock for eventual confirmation/reservation/commit, never trust preview alone. */
internal class AssistantCompetitionResultCreatePlanning(private val owner:String,private val now:()->Long){
    internal class Client(val id:String,val localCoachId:String,val sequence:Long,val revision:DiaryRevision,val displayName:String){
        override fun toString()="CompetitionResultClient(redacted)"
    }
    internal class Draft(val date:LocalDate,val event:SwimEvent,val timeCs:Int,val eventName:String?){
        override fun toString()="CompetitionResultDraft(redacted)"
    }
    internal enum class Refusal { INVALID, CLIENT_MISSING_OR_AMBIGUOUS, CLIENT_CHANGED, RESULT_ID_COLLISION, EXISTING_RESULT, LINKED_START, ROSTER_INCONSISTENT }
    private val idPattern=Regex("[A-Za-z0-9_-]{1,64}")

    /** Exact own active client name only. An ambiguous same name is a refusal, never arbitrary choice. */
    fun select(c:Connection,exactName:String):Client?=candidates(c,exactName).singleOrNull()
    internal fun candidates(c:Connection,exactName:String):List<Client?>{

        val name=exactName.trim().replace(Regex("\\s+")," ")
        if(name.isBlank()||name.length>120||name.any{it.isISOControl()})return emptyList()
        return c.query("""SELECT id,data->>'coachId',seq,version,updated_at,
            concat_ws(' ',data->>'lastName',data->>'firstName',nullif(data->>'middleName',''))
            FROM sync_row WHERE owner=? AND entity='client' AND deleted_at IS NULL AND data->>'status'='ACTIVE'
            AND (data->>'scope') IS DISTINCT FROM 'CLUB' AND data->>'id'=id AND data->>'version'=version::text AND data->>'updatedAt'=updated_at::text AND data->'deletedAt'='null'::jsonb
            AND (lower(trim(concat_ws(' ',data->>'lastName',data->>'firstName')))=lower(?) OR
                 lower(trim(concat_ws(' ',data->>'firstName',data->>'lastName')))=lower(?) OR
                 lower(trim(concat_ws(' ',data->>'lastName',data->>'firstName',nullif(data->>'middleName',''))))=lower(?))
            ORDER BY id LIMIT 2""",owner,name,name,name){rs->
            val local=rs.getString(2).orEmpty();val version=rs.getLong(4)
            Client(rs.getString(1),local,rs.getLong(3),DiaryRevision(version.toInt(),rs.getLong(5)),rs.getString(6).orEmpty())
                .takeIf{version in 1..Int.MAX_VALUE.toLong()&&idPattern.matches(it.id)&&idPattern.matches(local)&&it.sequence>0&&it.revision.updatedAt>0&&it.displayName.isNotBlank()}
        }
    }

    /** Explicit fields; no venue/title, pool, style or date inferred by this planner. */
    fun valid(draft:Draft):Boolean =
        draft.date.year>=1900&&draft.date<=ClubTime.today(now())&&draft.event.poolM in ResultRules.POOLS&&
        draft.event.distanceM in ResultRules.distances(draft.event.style)&&draft.timeCs in 1..599999&&
        (draft.eventName!=null&&draft.eventName.isNotBlank()&&draft.eventName==draft.eventName.trim()&&draft.eventName.length<=256&&!draft.eventName.any{it.isISOControl()})

    /** No duplicate attempt decision in this first command. Any same-day same-event competition result or a
     * matching start blocks creation even if the value/title differs. Exact id absence includes tombstones. */
    fun check(c:Connection,client:Client,draft:Draft,resultId:String):Refusal?{
        if(!valid(draft)||!idPattern.matches(resultId)||resultId==client.id)return Refusal.INVALID
        val current=c.queryOne("""SELECT data->>'coachId',seq,version,updated_at,
          concat_ws(' ',data->>'lastName',data->>'firstName',nullif(data->>'middleName',''))
          FROM sync_row WHERE owner=? AND entity='client' AND id=? AND deleted_at IS NULL AND data->>'status'='ACTIVE'
          AND (data->>'scope') IS DISTINCT FROM 'CLUB' AND data->>'id'=id AND data->>'version'=version::text AND data->>'updatedAt'=updated_at::text AND data->'deletedAt'='null'::jsonb""",owner,client.id){rs->
            rs.getString(1)==client.localCoachId&&rs.getLong(2)==client.sequence&&rs.getLong(3)==client.revision.version.toLong()&&
              rs.getLong(4)==client.revision.updatedAt&&rs.getString(5)==client.displayName
        }
        if(current!=true)return Refusal.CLIENT_CHANGED
        if(c.queryOne("SELECT 1 FROM sync_row WHERE owner=? AND entity='result' AND id=?",owner,resultId){true}==true)
          return Refusal.RESULT_ID_COLLISION
        val style=draft.event.style.name;val date=draft.date.toString()
        val distance=draft.event.distanceM.toString();val pool=draft.event.poolM.toString()
        if(c.queryOne("""SELECT 1 FROM sync_row WHERE owner=? AND entity='result' AND deleted_at IS NULL
          AND data->>'kind'='COMPETITION' AND data->>'clientId'=? AND data->>'date'=?
          AND data->>'style'=? AND data->>'distanceM'=? AND data->>'poolM'=? LIMIT 1""",owner,client.id,date,style,distance,pool){true}==true)
          return Refusal.EXISTING_RESULT
        // Linked start uses the competition's official date/pool; a missing parent or inconsistent entry
        // must never be treated as permission to create a detached duplicate.
        val starts=c.query("""SELECT co.id,e.id,co.data->>'date',co.data->>'poolM',
            e.data->>'clientId',e.data->>'competitionId',s.data->>'competitionId'
          FROM sync_row s
          LEFT JOIN sync_row co ON co.owner=s.owner AND co.entity='competition' AND co.id=s.data->>'competitionId' AND co.deleted_at IS NULL
          LEFT JOIN sync_row e ON e.owner=s.owner AND e.entity='competition_entry' AND e.id=s.data->>'entryId' AND e.deleted_at IS NULL
          WHERE s.owner=? AND s.entity='competition_start' AND s.deleted_at IS NULL
            AND s.data->>'clientId'=? AND s.data->>'style'=? AND s.data->>'distanceM'=? LIMIT 100""",
          owner,client.id,style,distance){rs->
            if(rs.getString(1)==null||rs.getString(2)==null||rs.getString(3)==null||rs.getString(4)==null||
                rs.getString(5)!=client.id||rs.getString(6)!=rs.getString(7))Refusal.ROSTER_INCONSISTENT
            else if(rs.getString(3)==date&&rs.getString(4)==pool)Refusal.LINKED_START else null
        }
        if(starts.size>=100||starts.any{it==Refusal.ROSTER_INCONSISTENT})return Refusal.ROSTER_INCONSISTENT
        if(starts.any{it==Refusal.LINKED_START})return Refusal.LINKED_START
        return null
    }
}
