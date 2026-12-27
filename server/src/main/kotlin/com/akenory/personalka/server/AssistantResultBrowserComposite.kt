package com.akenory.personalka.server

import com.akenory.personalka.domain.Ids
import com.akenory.personalka.domain.result.SwimEvent
import kotlinx.datetime.LocalDate
import java.sql.Connection

/** Authenticated exact branch choice. A standalone grant cannot authorize a linked mutation. */
internal class AssistantResultBrowserComposite(
    private val access:AssistantAccess,private val auth:Auth,private val now:()->Long,
    private val standalone:AssistantCompetitionResultCreateStore,private val standaloneReady:(Connection)->Boolean,
    private val linked:AssistantLinkedCompetitionResultCreateStore?,
):AssistantCompetitionResultBrowserStore{
    private val grants=AssistantGrants(access,now)
    private val planner=AssistantCompetitionResultCreatePlanning(access.coachId,now)
    override fun browserCsrf(c:Connection,key:String?):String?{
        val status=grants.status(c,auth.accounts)
        return if(status.competitionResult||status.linkedResult)grants.csrf(c,auth.accounts,key)else null
    }
    private fun refusal(reason:AssistantCompetitionResultBrowserRefusal)=AssistantCompetitionResultBrowserOutcome.Refused(reason)
    override fun previewBrowser(c:Connection,key:String,csrf:String?,exactName:String,date:LocalDate,event:SwimEvent,timeCs:Int,title:String):AssistantCompetitionResultBrowserView?=
        (previewOutcome(c,key,csrf,exactName,date,event,timeCs,title)as? AssistantCompetitionResultBrowserOutcome.Prepared)?.view
    override fun previewOutcome(c:Connection,key:String,csrf:String?,exactName:String,date:LocalDate,event:SwimEvent,timeCs:Int,title:String):AssistantCompetitionResultBrowserOutcome{
        if(browserCsrf(c,key)==null||!sameText(browserCsrf(c,key),csrf))return AssistantCompetitionResultBrowserOutcome.Denied
        val status=grants.status(c,auth.accounts)
        val candidates=planner.candidates(c,exactName)
        if(candidates.size>1)return refusal(AssistantCompetitionResultBrowserRefusal.CLIENT_AMBIGUOUS)
        val own=candidates.singleOrNull()?:return refusal(AssistantCompetitionResultBrowserRefusal.CLIENT_NOT_FOUND)
        val problem=planner.check(c,own,AssistantCompetitionResultCreatePlanning.Draft(date,event,timeCs,title),Ids.newId(now()))
        return when(problem){
            null->{
                if(!status.competitionResult)return refusal(AssistantCompetitionResultBrowserRefusal.STANDALONE_PERMISSION_REQUIRED)
                if(!standaloneReady(c))return refusal(AssistantCompetitionResultBrowserRefusal.STALE_READINESS)
                standalone.previewBrowser(c,key,csrf,exactName,date,event,timeCs,title)?.let{AssistantCompetitionResultBrowserOutcome.Prepared(it)}
                    ?:refusal(AssistantCompetitionResultBrowserRefusal.DATA_CONFLICT)
            }
            AssistantCompetitionResultCreatePlanning.Refusal.EXISTING_RESULT->refusal(AssistantCompetitionResultBrowserRefusal.RESULT_DUPLICATE)
            AssistantCompetitionResultCreatePlanning.Refusal.ROSTER_INCONSISTENT->refusal(AssistantCompetitionResultBrowserRefusal.START_INCONSISTENT)
            AssistantCompetitionResultCreatePlanning.Refusal.LINKED_START->when{
                linked==null->refusal(AssistantCompetitionResultBrowserRefusal.LINKED_UNAVAILABLE)
                !status.linkedResult->refusal(AssistantCompetitionResultBrowserRefusal.LINKED_PERMISSION_REQUIRED)
                else->linked.previewOutcome(c,key,csrf,exactName,date,event,timeCs,title)
            }
            else->refusal(AssistantCompetitionResultBrowserRefusal.DATA_CONFLICT)
        }
    }
    override fun confirmBrowser(c:Connection,key:String,csrf:String?,id:String,secret:String):String?=
        standalone.confirmBrowser(c,key,csrf,id,secret)?:linked?.confirmBrowser(c,key,csrf,id,secret)
    override fun browserStatus(c:Connection,key:String,csrf:String?,id:String,secret:String):String?=
        standalone.browserStatus(c,key,csrf,id,secret)?:linked?.browserStatus(c,key,csrf,id,secret)
}
