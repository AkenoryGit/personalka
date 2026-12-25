package com.akenory.personalka.server

import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.PosixFilePermissions

/** CI-only executable from test classpath. Refuses all nonfixture hosts/databases/identities and never uses SMTP. */
object AssistantOtpBrowserFixture {
    @JvmStatic fun main(args: Array<String>) {
        val env = System.getenv()
        require(env["TRENER_DB_URL"] == "jdbc:postgresql://127.0.0.1:5432/assistant_stage_test")
        require(env["TRENER_DB_USER"] == "assistant_fixture")
        require(env["TRENER_DOMAIN"] == "assistant.example.test" && env["TRENER_HOST"] == "127.0.0.1" && env["TRENER_PORT"] == "8090")
        require(env["TRENER_ASSISTANT_COACH_ID"] == "0193a1b2-0000-7000-8000-00000000000a")
        val config = ServerConfig.fromEnv(env)
        val access = requireNotNull(AssistantAccess.fromEnv(config.domain, env))
        require(access.mode == AssistantMode.EMAIL_OTP)
        val temp = Path.of(requireNotNull(env["RUNNER_TEMP"])).toAbsolutePath().normalize()
        val capture = Path.of(requireNotNull(env["ASSISTANT_OTP_CAPTURE"])).toAbsolutePath().normalize()
        require(capture.parent == temp && capture.fileName.toString() == "assistant-otp-code")
        val mailer = object : Mailer {
            override suspend fun send(to: String, subject: String, text: String) {
                require(to == "a@example.test") { "not a synthetic recipient" }
                val code = requireNotNull(Regex("[0-9]{6}").find(text)?.value)
                require(!subject.contains(code)) { "code must not be in the subject" }
                val part = Files.createTempFile(temp, "assistant-otp-", ".tmp",
                    PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")))
                try {
                    Files.writeString(part, code)
                    Files.move(part, capture, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
                } finally {
                    Files.deleteIfExists(part)
                }
                // Synthetic code only in private runner file, not logs or actual mail.
            }
        }
        val database = Database.connect(config)
        embeddedServer(Netty, port = config.port, host = config.host) {
            trener(database, auth = Auth(mailer, emptySet()), assistant = access)
        }.start(wait = true)
    }
}
