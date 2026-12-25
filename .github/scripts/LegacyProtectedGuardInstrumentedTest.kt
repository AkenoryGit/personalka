package com.akenory.personalka.android

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.akenory.personalka.domain.client.ClientDraft
import com.akenory.personalka.domain.reference.CoachName
import com.akenory.personalka.domain.reference.ReferenceRules
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.*

/** Copied only into disposable pinned 647-source worktree for actual old-APK instrumentation. */
@RunWith(AndroidJUnit4::class)
class LegacyProtectedGuardInstrumentedTest{
    private val instrumentation=InstrumentationRegistry.getInstrumentation()
    private val app get()=instrumentation.targetContext.applicationContext as PersonalkaApplication
    private fun fixture(){
        require(InstrumentationRegistry.getArguments().getString("isolated_fixture")=="yes")
        require(android.os.Build.FINGERPRINT.contains("generic")||android.os.Build.MODEL.contains("sdk",true))
    }
    private suspend fun configure(email:String,takeFromServer:Boolean){
        fixture();assertNull(app.settings.coach.first())
        app.settings.completeFirstRun(CoachName("Fixture","Legacy"),ReferenceRules.defaultPlaces,ReferenceRules.defaultTypes)
        val local=assertNotNull(app.database.coachDao().currentCoach())
        app.database.coachDao().upsertCoach(local.copy(serverUrl="https://10.0.2.2"))
        app.account.login(email,"Fixture-only-password-123")
        assertTrue(app.sync.connect(takeFromServer=takeFromServer));assertEquals(0,app.database.syncDao().pending())
    }
    @Test fun ordinaryOtherCoach():Unit=runBlocking{
        configure("b@example.test",false)
        assertFalse(assertNotNull(app.account.account.value).admin)
        assertFalse(app.database.trainingDao().allTrainings().any{it.plan=="Ordinary protected edit after guard"})
        val id=app.clients.create(ClientDraft("Legacy","Other coach"))
        assertTrue(app.sync.sync());assertNotNull(app.database.clientDao().client(id));assertEquals(0,app.database.syncDao().pending())
    }
    @Test fun ordinaryOwnerWithoutConflict():Unit=runBlocking{
        configure("a@example.test",true)
        assertTrue(assertNotNull(app.account.account.value).admin)
        assertTrue(app.database.trainingDao().allTrainings().any{it.plan=="Ordinary protected edit after guard"})
        val id=app.clients.create(ClientDraft("Legacy","Owner ordinary"))
        assertTrue(app.sync.sync());assertNotNull(app.database.clientDao().client(id));assertEquals(0,app.database.syncDao().pending())
    }
    @Test fun editOfflineBeforeCanonicalAdvance():Unit=runBlocking{
        fixture()
        val row=app.database.trainingDao().allTrainings().single{it.plan=="Ordinary protected edit after guard"}
        app.calendar.diaries.savePlan(row.id,"Stale plan from old APK")
        app.clients.create(ClientDraft("Legacy","Stale unrelated"))
        assertEquals(2,app.database.syncDao().pending())
    }
    @Test fun syncStaleRejectedButUnrelatedAccepted():Unit=runBlocking{
        fixture()
        assertFalse(app.sync.sync(),"old app must not treat protected_conflict as success")
        assertTrue(app.database.trainingDao().allTrainings().any{it.plan=="Stale plan from old APK"})
        assertEquals(1,app.database.syncDao().pending(),"only rejected protected row retained")
    }
    @Test fun verifyRestartRetainsPending():Unit=runBlocking{
        fixture()
        assertTrue(app.database.trainingDao().allTrainings().any{it.plan=="Stale plan from old APK"})
        assertEquals(1,app.database.syncDao().pending())
        assertFalse(app.sync.sync())
        assertEquals(1,app.database.syncDao().pending())
        assertTrue(app.database.trainingDao().allTrainings().any{it.plan=="Stale plan from old APK"})
    }
}
