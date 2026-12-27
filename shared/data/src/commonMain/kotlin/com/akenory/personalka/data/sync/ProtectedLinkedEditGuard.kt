package com.akenory.personalka.data.sync

import androidx.room3.PooledConnection
import androidx.room3.immediateTransaction
import androidx.room3.useWriterConnection
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.domain.model.SwimStyle
import kotlinx.datetime.LocalDate

/** Fixed, redacted user-facing refusal. No row is changed by a refused ordinary domain action. */
class ProtectedLinkedEditConflict:IllegalStateException(MESSAGE){
    companion object{
        const val MESSAGE="Запись связана с защищённым результатом соревнования. Такое изменение пока недоступно. Данные не изменены."
    }
}

/** Fixed column names, never supplied by a user or an HTTP payload. */
internal enum class LinkedEditTarget(val column:String){
    COMPETITION("competitionId"),ENTRY("entryId"),START("id"),CLIENT("clientId"),RESULT("resultId")
}

/**
 * Must be called under the outer ordinary repository write transaction, before any mutation.
 * Check both local relationship and durable first/canonical/immutable evidence; no blanket owner lock.
 * A missing/revoked current session does not erase protected evidence or permit a destructive edit.
 */
internal suspend fun PersonalkaDatabase.requireNoProtectedLinked(target:LinkedEditTarget,id:String){
    val coach=coachDao().currentCoach()?.id?:return
    val guarded=useWriterConnection{conn->conn.immediateTransaction{
        val column=target.column
        if(exists("""SELECT 1 FROM competition_start s WHERE s.coachId=? AND s.$column=? AND
            (EXISTS(SELECT 1 FROM sync_cas_shadow sh WHERE sh.entity='competition_start' AND sh.rowId=s.id) OR
             EXISTS(SELECT 1 FROM sync_cas_pending p WHERE p.entity='competition_start' AND p.rowId=s.id) OR
             EXISTS(SELECT 1 FROM sync_cas_shadow sh WHERE sh.entity='result' AND sh.rowId=s.resultId) OR
             EXISTS(SELECT 1 FROM sync_cas_pending p WHERE p.entity='result' AND p.rowId=s.resultId)) LIMIT 1""",coach,id))
            return@immediateTransaction true
        for((table,json) in listOf("sync_cas_shadow" to "canonicalJson","sync_cas_pending" to "baseJson","sync_cas_pending" to "requestJson")){
            if(exists("""SELECT 1 FROM $table WHERE entity='competition_start' AND
                json_extract(CASE WHEN json_valid($json) THEN $json ELSE '{}' END,'$.coachId')=? AND
                json_extract(CASE WHEN json_valid($json) THEN $json ELSE '{}' END,?)=? LIMIT 1""",coach,"$."+column,id))
                return@immediateTransaction true
        }
        // A linked result marker may have reached local storage before the start shadow. Preserve the link.
        if(target==LinkedEditTarget.RESULT&&exists("""SELECT 1 FROM competition_start s WHERE s.coachId=? AND s.resultId=? AND
            (EXISTS(SELECT 1 FROM sync_cas_shadow sh WHERE sh.entity='result' AND sh.rowId=s.resultId) OR
             EXISTS(SELECT 1 FROM sync_cas_pending p WHERE p.entity='result' AND p.rowId=s.resultId)) LIMIT 1""",coach,id))
            return@immediateTransaction true
        false
    }}
    if(guarded)throw ProtectedLinkedEditConflict()
}

/** Ordinary linked-start save with a result cannot create a duplicate matching a protected result tuple. */
internal suspend fun PersonalkaDatabase.requireNoProtectedResultTuple(clientId:String,date:LocalDate,style:SwimStyle,distanceM:Int,poolM:Int){
    val coach=coachDao().currentCoach()?.id?:return
    val guarded=useWriterConnection{conn->conn.immediateTransaction{
        if(exists("""SELECT 1 FROM result r WHERE r.coachId=? AND r.clientId=? AND r.date=? AND r.style=? AND
            r.distanceM=? AND r.poolM=? AND r.kind='COMPETITION' AND
            (EXISTS(SELECT 1 FROM sync_cas_shadow sh WHERE sh.entity='result' AND sh.rowId=r.id) OR
             EXISTS(SELECT 1 FROM sync_cas_pending p WHERE p.entity='result' AND p.rowId=r.id)) LIMIT 1""",
            coach,clientId,date.toString(),style.name,distanceM,poolM))return@immediateTransaction true
        for((table,json) in listOf("sync_cas_shadow" to "canonicalJson","sync_cas_pending" to "baseJson","sync_cas_pending" to "requestJson")){
            val row="CASE WHEN json_valid($json) THEN $json ELSE '{}' END"
            if(exists("""SELECT 1 FROM $table WHERE entity='result' AND
                json_extract($row,'$.coachId')=? AND json_extract($row,'$.clientId')=? AND
                json_extract($row,'$.date')=? AND json_extract($row,'$.style')=? AND
                json_extract($row,'$.distanceM')=? AND json_extract($row,'$.poolM')=? AND
                json_extract($row,'$.kind')='COMPETITION' LIMIT 1""",
                coach,clientId,date.toString(),style.name,distanceM,poolM))return@immediateTransaction true
        }
        false
    }}
    if(guarded)throw ProtectedLinkedEditConflict()
}

private suspend fun PooledConnection.exists(sql:String,vararg args:Any):Boolean=usePrepared(sql){s->
    args.forEachIndexed{i,v->when(v){is Int->s.bindLong(i+1,v.toLong());is Long->s.bindLong(i+1,v);else->s.bindText(i+1,v.toString())}}
    s.step()
}
