package com.akenory.personalka.data.assistant

import kotlin.test.*

class AssistantInstallationStoreTest {
    private val request="0193a1b2-0000-7000-8000-00000000000a"
    private val installation="0193a1b2-1111-7000-8000-00000000001a"
    private val origin="https://assistant.example.test"
    private class Vault:InstallationVault {
        var record:String?=null
        var unreadable=false
        var artifact=false
        var failWrite=false
        var failClear=false
        var generate=0
        var writes=0
        override fun hasRecord()=artifact||record!=null
        override fun read()=if(unreadable)null else record
        override fun write(value:String,expected:String?):Boolean{
            writes++;if(failWrite||record!=expected||(expected==null&&hasRecord()))return false
            record=value;return true
        }
        override fun clear():Boolean{
            if(failClear)return false
            record=null;artifact=false;unreadable=false;return true
        }
        override fun newId():String {generate++;return "0193a1b2-1111-7000-8000-00000000001a"}
        override fun newSecret()="S".repeat(43)
        override fun fingerprint(secret:String)="a".repeat(64)
    }
    @Test fun exactPersistedBindingSurvivesReopenAndLostResponseWithoutRotation(){
        val vault=Vault();val store=AssistantInstallationStore(vault)
        val first=assertNotNull(store.prepare(origin,1,request))
        assertEquals(installation,first.installation);assertFalse(first.bound)
        assertFalse(first.toString().contains(first.secret));assertFalse(first.credential().toString().contains(first.secret))
        assertEquals("a".repeat(64),store.fingerprint(first))
        val retry=assertNotNull(AssistantInstallationStore(vault).prepare(origin+"/",1,request))
        assertEquals(first.installation,retry.installation);assertEquals(first.secret,retry.secret)
        assertEquals(1,vault.generate);assertEquals(1,vault.writes)
        val bound=assertNotNull(store.markBound(retry));assertTrue(bound.bound)
        assertTrue(assertNotNull(AssistantInstallationStore(vault).current(origin,1,request)).bound)
        assertEquals(2,vault.writes);assertTrue(store.clear());assertNull(store.current(origin,1,request))
    }
    @Test fun missingKeyOrMalformedRecordNeverSilentlyReplacesCredential(){
        val vault=Vault();val store=AssistantInstallationStore(vault)
        vault.artifact=true;vault.unreadable=true
        assertNull(store.prepare(origin,1,request));assertEquals(0,vault.generate)
        assertTrue(store.clear());vault.record="invalid"
        assertNull(store.prepare(origin,1,request));assertEquals(0,vault.generate)
        assertTrue(store.clear());assertNotNull(store.prepare(origin,1,request))
        assertNull(store.prepare("https://different.example.test",1,request))
        assertNull(store.prepare(origin,2,request));assertNull(store.prepare(origin,1,installation))
        assertEquals(1,vault.generate);vault.failClear=true;assertFalse(store.clear())
        assertNotNull(store.current(origin,1,request))
    }
    @Test fun failedPersistenceAndInsecureOriginDoNotIssue(){
        val vault=Vault();val store=AssistantInstallationStore(vault)
        assertNull(store.prepare("http://assistant.example.test",1,request))
        assertNull(store.prepare("https://assistant.example.test/path",1,request))
        assertNull(store.prepare("https://user@assistant.example.test",1,request))
        assertNull(store.prepare(origin,0,request));assertEquals(0,vault.generate)
        vault.failWrite=true;assertNull(store.prepare(origin,1,request))
        assertNull(store.current(origin,1,request));assertEquals(1,vault.generate)
        vault.failWrite=false;val record=assertNotNull(store.prepare(origin,1,request))
        vault.failWrite=true;assertNull(store.markBound(record));assertFalse(assertNotNull(store.current(origin,1,request)).bound)
    }
}
