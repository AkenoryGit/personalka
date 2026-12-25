package com.akenory.personalka.server

import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.put
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.PosixFilePermissions

/** CI-only executable from test classpath. Refuses all nonfixture hosts/databases/identities and never uses SMTP. */
object AssistantMoveStageBrowserFixture {
    @JvmStatic fun main(args: Array<String>) {
        val env = System.getenv()
        require(env["TRENER_DB_URL"] == "jdbc:postgresql://127.0.0.1:5432/assistant_stage_test")
        require(env["TRENER_DB_USER"] == "assistant_fixture")
        require(env["TRENER_DOMAIN"] == "assistant.example.test" && env["TRENER_HOST"] == "127.0.0.1" && env["TRENER_PORT"] == "8090")
        require(env["TRENER_ASSISTANT_COACH_ID"] == "0193a1b2-0000-7000-8000-00000000000a")
        val config = ServerConfig.fromEnv(env)
        val access = requireNotNull(AssistantAccess.fromEnv(config.domain, env))
        require(access.mode == AssistantMode.DURABLE_OTP)
        val temp = Path.of(requireNotNull(env["RUNNER_TEMP"])).toAbsolutePath().normalize()
        val capture = Path.of(requireNotNull(env["ASSISTANT_OTP_CAPTURE"])).toAbsolutePath().normalize()
        require(capture.parent == temp && capture.fileName.toString() == "assistant-move-validation-code")
        val mailer = object : Mailer {
            override suspend fun send(to: String, subject: String, text: String) {
                require(to == "a@example.test") { "not a synthetic recipient" }
                val code = requireNotNull(Regex("[0-9]{6}").find(text)?.value)
                val admin = subject.startsWith("Код входа в админку:")
                if (!admin) require(!subject.contains(code)) { "code must not be in the subject" }
                val part = Files.createTempFile(temp, "assistant-otp-", ".tmp",
                    PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")))
                try {
                    Files.writeString(part, code)
                    Files.move(part, if (admin) temp.resolve("assistant-move-validation-admin-code") else capture, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
                } finally {
                    Files.deleteIfExists(part)
                }
                // Synthetic code only in private runner file, not logs or actual mail.
            }
        }
        val database = Database.connect(config)
        runBlocking {
            database.tx { c ->
                for ((id,email,at) in listOf(Triple("0193a1b2-0000-7000-8000-00000000000a", "a@example.test", "2026-12-25 01:23:00+00"), Triple("0193a1b2-0000-7000-8000-00000000000b", "b@example.test", "2026-12-25 01:24:00+00"))) {
                    c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at,synced_at) VALUES (?,?,?,?,now(),?::timestamptz) ON CONFLICT DO NOTHING", id,email,"Fixture",Passwords().hash("Fixture-only-password-123"),at)
                    c.update("INSERT INTO coach_feature (coach_id,feature) VALUES (?,'server_copy') ON CONFLICT DO NOTHING", id)
                }
            }
        }
        val auth=Auth(mailer,setOf("a@example.test"))
        val stage=runBlocking { database.tx { c ->
            val owner="0193a1b2-0000-7000-8000-00000000000a"
            c.update("INSERT INTO assistant_grant (coach_id,schedule_move_validation) VALUES (?,true)",owner)
            val phone=auth.accounts.openSession(c,owner,"Synthetic phone")
            val session=requireNotNull(auth.accounts.session(c,phone)).second
            val updated=System.currentTimeMillis()-1000
            val row=kotlinx.serialization.json.buildJsonObject {
                put("id", "stage-training");put("coachId","fixture-local");put("version",1);put("updatedAt",updated)
                put("start","2026-12-26T16:00");put("durationMin",50);put("typeId","fixture-pt");put("locationId","fixture-pool")
                put("status","PLANNED");put("owner","SELF");put("conductedBy","SELF")
            }
            c.update("""INSERT INTO sync_row (owner,entity,id,version,updated_at,device_id,data,seq,coach_id)
                VALUES (?,'training','stage-training',1,?,'fixture',?::jsonb,nextval('sync_seq'),?)""",owner,updated,row.toString(),owner)
            AssistantMoveValidationStage(session,"fixture-phone")
        } }
        embeddedServer(Netty, port = config.port, host = config.host) {
            trener(database, auth = auth, assistant = access, assistantValidation=stage)
        }.start(wait = true)
    }
}
