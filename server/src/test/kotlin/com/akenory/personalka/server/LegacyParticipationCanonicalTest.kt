package com.akenory.personalka.server

import kotlinx.serialization.json.*
import kotlin.test.*

class LegacyParticipationCanonicalTest{
    private val full=buildJsonObject{
        for(k in listOf("id","trainingId","clientId","status","coachId"))put(k,"synthetic")
        for(k in listOf("behavior","cancelReason","notifiedAt","confirmedStart","deletedAt"))put(k,JsonNull)
        put("chargeOverridden",0);put("coach","SELF");put("createdAt",1L);put("updatedAt",2L);put("version",1)
    }
    @Test fun exactHistoricalDefaultsOnly(){
        for(missing in listOf(setOf("coach"),setOf("confirmedStart"),setOf("coach","confirmedStart"))){
            val old=JsonObject(full.filterKeys{it !in missing})
            assertEquals(full,LegacyParticipationCanonical.project("participation",old))
            assertEquals(old,LegacyParticipationCanonical.project("client",old))
        }
        val explicitNull=JsonObject(full+("coach" to JsonNull)-"confirmedStart")
        assertEquals(JsonNull,LegacyParticipationCanonical.project("participation",explicitNull)["coach"])
        val explicitConfirmed=JsonObject(full+("confirmedStart" to JsonPrimitive("2026-01-01T10:00"))-"coach")
        assertEquals(explicitConfirmed["confirmedStart"],LegacyParticipationCanonical.project("participation",explicitConfirmed)["confirmedStart"])
        val explicitOther=JsonObject(full+("coach" to JsonPrimitive("COLLEAGUE"))-"confirmedStart")
        assertEquals(explicitOther["coach"],LegacyParticipationCanonical.project("participation",explicitOther)["coach"])
        for(unknown in listOf(JsonObject(full-"coach"-"status"),JsonObject(full-"coach"+("extra" to JsonNull)),JsonObject(full-"coach"+("deletedAt" to JsonPrimitive(3))))){
            assertEquals(unknown,LegacyParticipationCanonical.project("participation",unknown))
        }
    }
}
