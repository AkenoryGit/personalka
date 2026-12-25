package com.akenory.personalka.server

import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlin.test.*

class AssistantInstallationLeaseProofTest {
    @Test fun twoInstallationsLeaseHandoffReplayAndUncertainRevocation()=runBlocking {
        val database=Database.connect(TestDb.fresh())
        try {
            val owner="0193a1b2-0000-7000-8000-00000000000a"
            val other="0193a1b2-0000-7000-8000-00000000000b"
            val accounts=Accounts(setOf("a@example.test","b@example.test"))
            val proof=AssistantInstallationLeaseProof(owner)
            val (a1,a2,b)=database.tx{c->
                for((id,email) in listOf(owner to "a@example.test",other to "b@example.test")) {
                    c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,?,?,'unused',now())",id,email,"Fixture")
                }
                val sessions=listOf(owner,owner,other).map { id ->
                    val token=accounts.openSession(c,id,"Synthetic installation")
                    assertNotNull(accounts.session(c,token))
                }
                for((coach,session) in sessions)
                    c.update("INSERT INTO assistant_enrollment_request(coach_id,session_id) VALUES (?,?)",coach.id,session)
                sessions
            }
            val (one,two)=database.tx{c->
                assertNull(proof.enroll(c,a1.first,a1.second,false))
                assertNull(proof.enroll(c,b.first,b.second,true))
                val one=assertNotNull(proof.enroll(c,a1.first,a1.second,true))
                val two=assertNotNull(proof.enroll(c,a2.first,a2.second,true))
                assertNotEquals(one.installation,two.installation)
                assertFalse(one.toString().contains(one.secret))
                assertNull(proof.enroll(c,a1.first,a1.second,true))
                assertEquals(32,c.queryOne("SELECT octet_length(secret_hash) FROM assistant_installation_proof WHERE coach_id=? AND installation_id=?",owner,one.installation){it.getInt(1)})
                one to two
            }
            val cap="protected_v1"
            database.tx{c->
                assertNull(proof.claim(c,a2.first,a2.second,one,cap,"cross-session"))
                assertNull(proof.claim(c,b.first,b.second,one,cap,"foreign-owner"))
                assertNull(proof.claim(c,a1.first,a1.second,one,"old-client","old"))
                assertNull(proof.claim(c,a1.first,a1.second,one.copy(secret="x".repeat(43)),cap,"wrong-secret"))
            }
            // Concurrent races use DB owner lock, not device clock or request order.
            val left=async { database.tx { proof.claim(it,a1.first,a1.second,one,cap,"first") } }
            val right=async { database.tx { proof.claim(it,a2.first,a2.second,two,cap,"second") } }
            val l=left.await();val r=right.await()
            assertTrue((l!=null) xor (r!=null))
            val first=l?:assertNotNull(r)
            val (session,credential)=if(l!=null) a1 to one else a2 to two
            val (nextSession,nextCredential)=if(l!=null) a2 to two else a1 to one
            val secondCommand=if(l!=null)"second" else "first"
            database.tx{c->
                assertEquals(first,proof.claim(c,session.first,session.second,credential,cap,first.command))
                assertNull(proof.claim(c,nextSession.first,nextSession.second,nextCredential,cap,first.command))
                assertNull(proof.claim(c,nextSession.first,nextSession.second,nextCredential,cap,secondCommand))
                assertFalse(proof.acknowledge(c,session.first,session.second,credential,cap,first,false))
                assertFalse(proof.acknowledge(c,session.first,session.second,credential,cap,first.copy(epoch=0),true))
                assertTrue(proof.acknowledge(c,session.first,session.second,credential,cap,first,true))
                assertTrue(proof.acknowledge(c,session.first,session.second,credential,cap,first,true))
                assertEquals(true,proof.claim(c,session.first,session.second,credential,cap,first.command)?.acknowledged)
                val second=assertNotNull(proof.claim(c,nextSession.first,nextSession.second,nextCredential,cap,secondCommand))
                assertEquals(first.epoch+1,second.epoch)
                assertTrue(proof.revoke(c,nextSession.first,nextSession.second,nextCredential))
                assertFalse(proof.acknowledge(c,nextSession.first,nextSession.second,nextCredential,cap,second,true))
                assertNull(proof.claim(c,session.first,session.second,credential,cap,"third"))
                c.update("DELETE FROM coach_session WHERE id=?",nextSession.second)
                assertEquals(1,c.queryOne("SELECT count(*) FROM assistant_execution_lease_proof WHERE coach_id=? AND NOT acknowledged",owner){it.getInt(1)})
                assertNull(proof.claim(c,session.first,session.second,credential,cap,"third"))
                assertEquals(0,c.queryOne("SELECT count(*) FROM owner_sync_fence"){it.getInt(1)})
            }
        }finally{database.close()}
    }
}
