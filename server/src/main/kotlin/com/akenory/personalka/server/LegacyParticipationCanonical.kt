package com.akenory.personalka.server

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Read-only representation of exactly the historical participation shape already accepted by ordinary
 * Room migrations: confirmedStart was added nullable, coach was added with semantic default SELF.
 * No row is rewritten, no revision or seq is changed. Never replace an explicitly supplied value,
 * including JSON null. Unknown/extra/missing-required shapes are left unchanged and remain subject
 * to the exact canonical baseline/CAS/domain checks.
 */
internal object LegacyParticipationCanonical {
    private val defaults=mapOf("confirmedStart" to JsonNull,"coach" to JsonPrimitive("SELF"))
    private val current=setOf("id","trainingId","clientId","status","behavior","cancelReason","notifiedAt",
        "chargeOverridden","confirmedStart","coach","coachId","createdAt","updatedAt","version","deletedAt")
    fun project(entity:String,data:JsonObject):JsonObject{
        if(entity!="participation")return data
        val missing=current-data.keys
        if(missing.isEmpty()||!defaults.keys.containsAll(missing)||!current.containsAll(data.keys))return data
        // Explicit tombstones and malformed identity/revision metadata cannot become active baselines.
        if(data["deletedAt"]!=JsonNull||data["id"] !is JsonPrimitive||data["version"] !is JsonPrimitive||data["updatedAt"] !is JsonPrimitive)return data
        return JsonObject(data+defaults.filterKeys{it in missing})
    }
}
