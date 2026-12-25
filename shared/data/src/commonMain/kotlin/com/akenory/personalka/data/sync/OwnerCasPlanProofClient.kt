package com.akenory.personalka.data.sync

import androidx.room3.withWriteTransaction
import com.akenory.personalka.data.account.serverCall
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.data.db.entity.TrainingEntity
import com.akenory.personalka.domain.sync.SyncRules
import io.ktor.client.HttpClient
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.content.TextContent
import kotlinx.serialization.json.*

/**
 * Isolated sync compatibility proof. No app entrypoint uses this class in production.
 * Base must be an unmodified exact canonical snapshot supplied by the synthetic test.
 * A real upgraded protocol needs a persistent base-seq shadow and durable operation ledger first.
 */
class OwnerCasPlanProofClient(
    private val db: PersonalkaDatabase, private val client: HttpClient, private val url:suspend ()->String,
) {
    class Prepared internal constructor(
        internal val operation:String, internal val epoch:String, internal val baseSeq:Long,
        internal val row:TrainingEntity,
    )
    class Ack internal constructor(
        internal val operation:String, val accepted:Boolean, val seq:Long?,
        internal val version:Long?, internal val updated:Long?,
    )

    /** Only one pending, exact old full snapshot except plan/version/timestamp. Refuse all other dirty fields. */
    suspend fun prepare(base:TrainingEntity,baseSeq:Long,epoch:String,operation:String):Prepared? = db.withWriteTransaction {
        val pending=db.syncDao().next(2).singleOrNull() ?: return@withWriteTransaction null
        val row=db.trainingDao().training(base.id) ?: return@withWriteTransaction null
        if(baseSeq<=0||epoch.isBlank()||operation.isBlank()||pending.entity!="training"||pending.rowId!=base.id||
            row.plan.isNullOrBlank()||row.plan==base.plan||base.sync.deletedAt!=null||
            pending.updatedAt!=row.sync.updatedAt||row.sync.updatedAt<=base.sync.updatedAt||
            row!=base.copy(plan=row.plan,sync=base.sync.touched(row.sync.updatedAt)))return@withWriteTransaction null
        Prepared(operation,epoch,baseSeq,row)
    }

    /** Send immutable snapshot; conflict or network error NEVER removes pending. Replay uses same operation id. */
    suspend fun send(token:String,device:String,p:Prepared):Ack{
        val body=buildJsonObject {
            put("schema_version",SyncRules.SCHEMA_VERSION);put("device_id",device)
            put("capability","owner_cas_plan_proof_v1");put("epoch",p.epoch);put("operation_id",p.operation)
            put("training_id",p.row.id);put("base_seq",p.baseSeq);put("version",p.row.sync.version)
            put("updated_at",p.row.sync.updatedAt);put("plan",p.row.plan)
        }
        val response=serverCall {
            client.post(url().trimEnd('/')+"/api/v1/sync/cas-proof/plan") {
                bearerAuth(token);setBody(TextContent(body.toString(),ContentType.Application.Json))
            }
        }
        if(response["status"]==JsonPrimitive("conflict"))return Ack(p.operation,false,null,null,null)
        fun n(key:String)=(response[key] as? JsonPrimitive)?.takeUnless{it.isString}?.longOrNull
        val seq=n("seq")
        val version=n("version")
        val updated=n("updated_at")
        if(response["status"]!=JsonPrimitive("accepted")||response["operation_id"]!=JsonPrimitive(p.operation)||
            seq==null||seq<=p.baseSeq||version!=p.row.sync.version.toLong()||updated!=p.row.sync.updatedAt)
            return Ack(p.operation,false,null,null,null)
        return Ack(p.operation,true,seq,version,updated)
    }

    /** Compare full local snapshot and pending inside one Room transaction, never just timestamp. */
    suspend fun acknowledge(p:Prepared,a:Ack):Boolean = db.withWriteTransaction {
        if(!a.accepted||a.operation!=p.operation||a.seq==null||a.seq<=p.baseSeq||
            a.version!=p.row.sync.version.toLong()||a.updated!=p.row.sync.updatedAt)return@withWriteTransaction false
        if(db.trainingDao().training(p.row.id)!=p.row)return@withWriteTransaction false
        val pending=db.syncDao().next(2).singleOrNull() ?:return@withWriteTransaction false
        if(pending.entity!="training"||pending.rowId!=p.row.id||pending.updatedAt!=p.row.sync.updatedAt)return@withWriteTransaction false
        db.syncDao().sent("training",p.row.id,p.row.sync.updatedAt)
        true
    }
}
