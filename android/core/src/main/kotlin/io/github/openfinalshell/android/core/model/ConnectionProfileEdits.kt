package io.github.openfinalshell.android.core.model

/**
 * Applies the editable SSH fields while preserving desktop-imported and Android-only profile data.
 * The caller resolves the credential reference before calling this pure copy operation.
 */
fun ConnectionProfile.updatedSshProfile(
    name: String,
    host: String,
    port: Int,
    username: String,
    passwordRef: String?,
    privateKeyId: String?
): ConnectionProfile {
    require(protocol != LOCAL_SHELL_PROTOCOL) { "local profile cannot use SSH fields" }
    require(name.isNotBlank() && host.isNotBlank() && username.isNotBlank()) {
        "name, host and username are required"
    }
    require(port in 1..65535) { "invalid SSH port" }
    val keepsPrivateKey = privateKeyId != null && privateKeyId == auth.privateKeyId
    val nextAuth = auth.copy(
        method = if (privateKeyId != null) "privateKey" else "password",
        passwordRef = passwordRef,
        privateKeyId = privateKeyId,
        passphraseRef = if (keepsPrivateKey) auth.passphraseRef else null
    )
    return copy(
        name = name.trim(),
        host = host.trim(),
        port = port,
        username = username.trim(),
        auth = nextAuth
    )
}

/** Applies the editable local-session fields without discarding its internal userland settings. */
fun ConnectionProfile.updatedLocalProfile(
    name: String,
    tier: String,
    startDirectory: String?
): ConnectionProfile {
    require(protocol == LOCAL_SHELL_PROTOCOL) { "not a local profile" }
    require(name.isNotBlank()) { "local session name is required" }
    require(tier in LocalShellTier.all) { "unknown local tier: $tier" }
    val current = requireNotNull(local) { "local profile settings are missing" }
    return copy(
        name = name.trim(),
        local = current.copy(
            tier = tier,
            startDirectory = startDirectory?.trim()?.ifEmpty { null }
        )
    )
}
