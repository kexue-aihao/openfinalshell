package io.github.openfinalshell.android.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConnectionProfileEditsTest {
    private val sshProfile = ConnectionProfile(
        id = "ssh-1",
        name = "before",
        host = "old.example",
        port = 22,
        username = "old-user",
        auth = ConnectionAuth(
            method = "privateKey",
            passwordRef = "password-ref",
            privateKeyId = "key-1",
            passphraseRef = "passphrase-ref"
        ),
        proxy = ConnectionProxy("http", "proxy.example", 8080, "proxy-user", "proxy-secret"),
        groupId = "group-1",
        note = "keep note",
        terminal = ConnectionTerminal(charset = "gbk", termType = "vt100", startupCommand = "tmux"),
        options = ConnectionOptions(
            keepaliveInterval = 45,
            readyTimeout = 90,
            legacyAlgorithms = true,
            autoReconnect = false,
            monitorEnabled = true,
            compress = true
        ),
        proxyMode = "custom",
        proxyId = "proxy-1",
        jumpHostId = "jump-1",
        color = "#abcdef",
        flag = "prod",
        lastUsedAt = 1234L
    )

    @Test
    fun `ssh edit changes only form fields and keeps hidden profile data`() {
        val updated = sshProfile.updatedSshProfile(
            name = "  after  ",
            host = "  new.example  ",
            port = 2222,
            username = "  new-user  ",
            passwordRef = "password-ref",
            privateKeyId = "key-1"
        )

        assertEquals("after", updated.name)
        assertEquals("new.example", updated.host)
        assertEquals(2222, updated.port)
        assertEquals("new-user", updated.username)
        assertEquals(sshProfile.copy(name = "after", host = "new.example", port = 2222, username = "new-user"), updated)
        assertEquals("passphrase-ref", updated.auth.passphraseRef)
    }

    @Test
    fun `changing private key clears the old profile passphrase reference`() {
        val updated = sshProfile.updatedSshProfile(
            name = sshProfile.name,
            host = sshProfile.host,
            port = sshProfile.port,
            username = sshProfile.username,
            passwordRef = "password-ref",
            privateKeyId = "key-2"
        )

        assertEquals("privateKey", updated.auth.method)
        assertEquals("key-2", updated.auth.privateKeyId)
        assertNull(updated.auth.passphraseRef)
        assertEquals("password-ref", updated.auth.passwordRef)
    }

    @Test
    fun `switching a private-key profile to password clears key references`() {
        val updated = sshProfile.updatedSshProfile(
            name = sshProfile.name,
            host = sshProfile.host,
            port = sshProfile.port,
            username = sshProfile.username,
            passwordRef = "new-password-ref",
            privateKeyId = null
        )

        assertEquals("password", updated.auth.method)
        assertNull(updated.auth.privateKeyId)
        assertNull(updated.auth.passphraseRef)
        assertEquals("new-password-ref", updated.auth.passwordRef)
    }

    @Test
    fun `local edit changes only name tier and start directory`() {
        val localProfile = ConnectionProfile(
            id = "local-1",
            name = "before",
            host = "localhost",
            username = "android",
            auth = ConnectionAuth("none"),
            protocol = LOCAL_SHELL_PROTOCOL,
            local = ConnectionLocal(tier = LocalShellTier.APP, userland = "custom-userland", startDirectory = "/old"),
            groupId = "local-group",
            note = "keep",
            options = ConnectionOptions(autoReconnect = false, compress = true),
            color = "#123456"
        )

        val updated = localProfile.updatedLocalProfile(
            name = "  after  ",
            tier = LocalShellTier.ADB,
            startDirectory = "  /sdcard/Download  "
        )

        assertEquals("after", updated.name)
        assertEquals(LocalShellTier.ADB, updated.local?.tier)
        assertEquals("custom-userland", updated.local?.userland)
        assertEquals("/sdcard/Download", updated.local?.startDirectory)
        assertEquals(localProfile.copy(name = "after", local = updated.local), updated)
    }
}
