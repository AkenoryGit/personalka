package com.akenory.personalka.server

import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.model.SwimStyle
import com.akenory.personalka.domain.result.SwimEvent
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.*
import kotlin.test.*

/** Disposable PostgreSQL, exact owner read-only planning; no real records, no route/grant registration. */
class AssistantCompetitionResultCreatePlanningTest{
    private val a="0193a1b2-0000-7000-8000-00000000000a"
    private val b="0193a1b2-0000-7000-8000-00000000000b"
    private val date=LocalDate(2025,9,10)
    private val now=ClubTime.toMillis(LocalDateTime(2025,9,11,15,0))
    private fun client(name:String)=buildJsonObject{put("lastName",name);put("firstName","Fixture");put("middleName",JsonNull);put("status","ACTIVE");put("coachId","fixture-local")}
    private fun result()=buildJsonObject{put("kind","COMPETITION");put("clientId","person-a");put("date",date.toString());put("style","BACKSTROKE");put("distanceM",50);put("poolM",25);put("timeCs",3641);put("eventName","Different synthetic event")}
    private fun competition()=buildJsonObject{put("date",date.toString());put("poolM",25)}
    private fun entry()=buildJsonObject{put("competitionId","meet");put("clientId","person-a")}
    private fun start()=buildJsonObject{put("competitionId","meet");put("entryId","entry");put("clientId","person-a");put("style","BACKSTROKE");put("distanceM",50)}
    private fun java.sql.Connection.seed(owner:String,entity:String,id:String,seq:Long,data:JsonObject,deleted:Long?=null){
        update("INSERT INTO sync_row(owner,entity,id,version,updated_at,device_id,data,seq,coach_id,deleted_at) VALUES(?,?,?,1,1000,'fixture',?::jsonb,?,?,?)",
            owner,entity,id,buildJsonObject{data.forEach{(k,v)->put(k,v)};put("id",id);put("version",1);put("updatedAt",1000);put("deletedAt",deleted?.let{JsonPrimitive(it)}?:JsonNull)}.toString(),seq,owner,deleted)
    }
    @Test fun exactOwnSelectionAndReadOnlyRefusals()=runBlocking{
        val db=Database.connect(TestDb.fresh())
        val planner=AssistantCompetitionResultCreatePlanning(a){now}
        val draft=AssistantCompetitionResultCreatePlanning.Draft(date,SwimEvent(SwimStyle.BACKSTROKE,50,25),3721,"Fixture meet")
        assertTrue(planner.valid(draft))
        assertFalse(planner.valid(AssistantCompetitionResultCreatePlanning.Draft(date,SwimEvent(SwimStyle.MEDLEY,25,25),3721,null)))
        assertFalse(planner.valid(AssistantCompetitionResultCreatePlanning.Draft(LocalDate(2025,9,12),draft.event,3721,null)))
        assertFalse(planner.valid(AssistantCompetitionResultCreatePlanning.Draft(date,draft.event,0,null)))
        assertFalse(planner.valid(AssistantCompetitionResultCreatePlanning.Draft(date,draft.event,3721," untrimmed ")))
        assertFalse(planner.valid(AssistantCompetitionResultCreatePlanning.Draft(date,draft.event,3721,null)))
        db.tx{c->
            c.seed(a,"client","person-a",1,client("Synthetic"))
            c.seed(b,"client","person-b",2,client("Synthetic"))
            c.seed(b,"result","foreign",3,result())
        }
        val pick=db.tx{c->assertNotNull(planner.select(c,"Synthetic Fixture"))}
        assertEquals("person-a",pick.id)
        assertEquals("CompetitionResultClient(redacted)",pick.toString())
        assertNull(db.tx{c->planner.check(c,pick,draft,"new-result")})
        db.tx{c->c.seed(a,"client","ambiguous",4,client("Synthetic"))}
        assertNull(db.tx{c->planner.select(c,"Synthetic Fixture")})
        db.tx{c->c.update("DELETE FROM sync_row WHERE owner=? AND entity='client' AND id='ambiguous'",a)}
        db.tx{c->c.seed(a,"result","prior",5,result())}
        assertEquals(AssistantCompetitionResultCreatePlanning.Refusal.EXISTING_RESULT,db.tx{c->planner.check(c,pick,draft,"new-result")})
        db.tx{c->c.update("DELETE FROM sync_row WHERE owner=? AND entity='result' AND id='prior'",a);c.seed(a,"result","new-result",6,result(),deleted=1001)}
        assertEquals(AssistantCompetitionResultCreatePlanning.Refusal.RESULT_ID_COLLISION,db.tx{c->planner.check(c,pick,draft,"new-result")})
        db.tx{c->c.update("DELETE FROM sync_row WHERE owner=? AND entity='result' AND id='new-result'",a);c.seed(a,"competition_start","start",7,start())}
        assertEquals(AssistantCompetitionResultCreatePlanning.Refusal.ROSTER_INCONSISTENT,db.tx{c->planner.check(c,pick,draft,"new-result")})
        db.tx{c->c.seed(a,"competition","meet",8,competition());c.seed(a,"competition_entry","entry",9,entry())}
        val before=db.tx{c->c.queryOne("SELECT md5(string_agg(data::text||seq::text,',' ORDER BY owner,entity,id)) FROM sync_row"){it.getString(1)}}
        assertEquals(AssistantCompetitionResultCreatePlanning.Refusal.LINKED_START,db.tx{c->planner.check(c,pick,draft,"new-result")})
        assertEquals(before,db.tx{c->c.queryOne("SELECT md5(string_agg(data::text||seq::text,',' ORDER BY owner,entity,id)) FROM sync_row"){it.getString(1)}})
        db.tx{c->c.update("UPDATE sync_row SET seq=10,version=2 WHERE owner=? AND entity='client' AND id='person-a'",a)}
        assertEquals(AssistantCompetitionResultCreatePlanning.Refusal.CLIENT_CHANGED,db.tx{c->planner.check(c,pick,draft,"new-result")})
    }
}
