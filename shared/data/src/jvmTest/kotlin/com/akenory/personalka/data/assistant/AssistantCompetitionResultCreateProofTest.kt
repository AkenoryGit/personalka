package com.akenory.personalka.data.assistant

import com.akenory.personalka.data.clients.ClientRepository
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.data.db.inMemoryPersonalkaDatabase
import com.akenory.personalka.data.results.ResultDraft
import com.akenory.personalka.data.settings.SettingsRepository
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.Ids
import com.akenory.personalka.domain.assistant.*
import com.akenory.personalka.domain.client.ClientDraft
import com.akenory.personalka.domain.competition.CompetitionDraft
import com.akenory.personalka.domain.model.ResultKind
import com.akenory.personalka.domain.model.SwimStyle
import com.akenory.personalka.domain.reference.CoachName
import com.akenory.personalka.domain.reference.ReferenceRules
import com.akenory.personalka.domain.result.SwimEvent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.*

/** Uses disposable Room with synthetic card and competition data only. */
class AssistantCompetitionResultCreateProofTest {
    private lateinit var db: PersonalkaDatabase
    private lateinit var clients: ClientRepository
    private lateinit var proof: AssistantCompetitionResultCreateProof
    private lateinit var client: String
    private var now = ClubTime.toMillis(LocalDateTime(2024, 2, 20, 12, 0))
    private val date = LocalDate(2024, 2, 1)
    private val event = SwimEvent(SwimStyle.BACKSTROKE, 100, 50)
    private val title = "Synthetic event A"

    private suspend fun clean() {
        // Test fixture only: model previously acknowledged initial sync.
        while (true) {
            val rows = db.syncDao().next(500)
            if (rows.isEmpty()) return
            rows.forEach { db.syncDao().sent(it.entity, it.rowId, it.updatedAt) }
        }
    }

    private suspend fun setup() {
        db = inMemoryPersonalkaDatabase()
        SettingsRepository(db) { now }.completeFirstRun(CoachName("Тестов", "Тест"), ReferenceRules.defaultPlaces, ReferenceRules.defaultTypes)
        clients = ClientRepository(db) { now++ }
        client = clients.create(ClientDraft("Тестовый", "Клиент"))
        proof = AssistantCompetitionResultCreateProof(db) { now }
        clean()
        now += 1000
    }

    private suspend fun request(): AssistantCompetitionResultCreateRequest {
        val c = assertNotNull(db.clientDao().client(client))
        return AssistantCompetitionResultCreateRequest(
            "fixture_result_command", "fixture_epoch", c.sync.coachId, client, 7, c.sync.diaryRevision(),
            Ids.newId(now), date, event, 8765, title, now, now + 300_000,
        )
    }

    private suspend fun refusal(r: AssistantCompetitionResultCreateRequest) =
        assertIs<AssistantCompetitionResultCreateLocalResult.Refused>(proof.applyConfirmed(r)).reason

    @Test fun trueCardPreviewRollbackApplyAndRetry(): Unit = runBlocking {
        setup()
        try {
            val req = request()
            val old = db.clientDao().client(client)
            assertIs<AssistantCompetitionResultCreateLocalResult.Ready>(proof.preview(req))
            assertNull(db.trainingDao().result(req.resultId))
            assertEquals(0, db.syncDao().pending())
            now += 100
            assertIs<AssistantCompetitionResultCreateLocalResult.Applied>(proof.applyConfirmed(req))
            val saved = clients.results.results(client).first().single()
            assertEquals(req.resultId, saved.id)
            assertEquals(event, saved.event)
            assertEquals(req.timeCs, saved.timeCs)
            assertEquals(title, saved.eventName)
            assertEquals(ResultKind.COMPETITION, saved.kind)
            assertEquals(old, db.clientDao().client(client))
            assertEquals(listOf("result" to req.resultId), db.syncDao().next(5).map { it.entity to it.rowId })
            assertIs<AssistantCompetitionResultCreateLocalResult.AlreadyPresent>(proof.applyConfirmed(req))
            assertEquals(AssistantCompetitionResultCreateRefusal.ID_COLLISION, refusal(req.copy(timeCs = 8766)))
            assertEquals(1, clients.results.results(client).first().size)
            // Real app deletion must never be undone by stale retry.
            clients.results.delete(req.resultId); clean()
            assertEquals(AssistantCompetitionResultCreateRefusal.ID_COLLISION, refusal(req))
            assertTrue(clients.results.results(client).first().isEmpty())
        } finally { db.close() }
    }

    @Test fun preexistingResultIncludingTombstoneWithOtherTimeOrNameRefuses(): Unit = runBlocking {
        setup()
        try {
            clients.results.save(ResultDraft(client, date, event, 9988, ResultKind.COMPETITION, "Synthetic event B"))
            val prior = clients.results.results(client).first().single()
            clean(); now += 1000
            assertEquals(AssistantCompetitionResultCreateRefusal.AMBIGUOUS_RESULT, refusal(request()))
            clients.results.delete(prior.id); clean(); now += 1000
            assertEquals(AssistantCompetitionResultCreateRefusal.AMBIGUOUS_RESULT, refusal(request()))
            assertTrue(clients.results.results(client).first().isEmpty())
            assertEquals(0, db.syncDao().pending())
        } finally { db.close() }
    }

    @Test fun matchingCompetitionStartEvenWithoutResultRequiresSeparateCommand(): Unit = runBlocking {
        setup()
        try {
            val competition = clients.competitions.create(CompetitionDraft(title, date, event.poolM))
            clients.competitions.add(competition,listOf(client))
            val entry = assertNotNull(clients.competitions.row(competition).first()).participants.single().id
            clients.competitions.saveStart(entry,null,event.style,event.distanceM,null,null,null)
            clean(); now += 1000
            val before = assertNotNull(clients.competitions.row(competition).first())
            assertEquals(AssistantCompetitionResultCreateRefusal.LINKED_START, refusal(request()))
            assertEquals(before, clients.competitions.row(competition).first())
            assertTrue(clients.results.results(client).first().isEmpty())
            assertEquals(0, db.syncDao().pending())
        } finally { db.close() }
    }

    @Test fun staleForeignArchivedPendingAndExpiredRefuseWithoutEffect(): Unit = runBlocking {
        setup()
        try {
            val r = request()
            assertEquals(AssistantCompetitionResultCreateRefusal.DIFFERENT_LOCAL_COACH, refusal(r.copy(localCoachId="different_coach")))
            assertEquals(AssistantCompetitionResultCreateRefusal.MISSING, refusal(r.copy(clientId="different_client")))
            assertEquals(AssistantCompetitionResultCreateRefusal.STALE_REVISION, refusal(r.copy(clientRevision = r.clientRevision.copy(version = r.clientRevision.version + 1))))
            clients.create(ClientDraft("Другой","Тест"))
            val pending = db.syncDao().next(500)
            assertEquals(AssistantCompetitionResultCreateRefusal.LOCAL_PENDING, refusal(r))
            assertEquals(pending, db.syncDao().next(500))
            clean()
            clients.archive(client); clean()
            assertEquals(AssistantCompetitionResultCreateRefusal.MISSING, refusal(request()))
            now = r.expiresAt
            assertEquals(AssistantCompetitionResultCreateRefusal.EXPIRED, refusal(r))
            assertTrue(clients.results.results(client).first().isEmpty())
        } finally { db.close() }
    }
}
