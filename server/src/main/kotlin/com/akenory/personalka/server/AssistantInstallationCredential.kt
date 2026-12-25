package com.akenory.personalka.server

import io.ktor.server.application.ApplicationCall

/** Exact isolated installation proof header; never logged, no query/path/raw secret storage. */
internal fun ApplicationCall.installationProofCredential():AssistantInstallationLeaseProof.Credential? {
    val id=request.headers["X-Personalka-Installation"]?:return null
    val secret=request.headers["X-Personalka-Installation-Secret"]?:return null
    if(!id.matches(Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"))||!secret.matches(Regex("[A-Za-z0-9_-]{43}")))return null
    return AssistantInstallationLeaseProof.Credential(id,secret)
}
