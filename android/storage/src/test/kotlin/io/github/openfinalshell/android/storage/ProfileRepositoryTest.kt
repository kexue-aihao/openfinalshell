package io.github.openfinalshell.android.storage

import io.github.openfinalshell.android.core.model.ConnectionAuth
import io.github.openfinalshell.android.core.model.ConnectionOptions
import io.github.openfinalshell.android.core.model.ConnectionProfile
import io.github.openfinalshell.android.core.model.ConnectionProxy
import io.github.openfinalshell.android.core.model.updatedSshProfile
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileRepositoryTest {
    @Test
    fun `duplicate import keeps generated id in serialized profile`() = runBlocking {
        val dao = InMemoryProfileDao()
        val repository = ProfileRepository(dao)
        val source = ConnectionProfile(
            id = "source",
            name = "server",
            host = "example.test",
            username = "root",
            auth = ConnectionAuth(method = "password")
        )

        repository.upsertImported(
            kotlinx.serialization.json.JsonObject(
                kotlinx.serialization.json.buildJsonObject {
                    put("id", source.id)
                    put("name", source.name)
                    put("host", source.host)
                    put("port", source.port)
                    put("username", source.username)
                    put("auth", kotlinx.serialization.json.buildJsonObject { put("method", "password") })
                }
            ),
            idOverride = "duplicate"
        )

        assertEquals("duplicate", dao.find("duplicate")?.id)
        assertEquals("duplicate", repository.list().single().id)
    }

    @Test
    fun `regular upsert keeps hidden fields and last used time after an edit`() = runBlocking {
        val dao = InMemoryProfileDao()
        val repository = ProfileRepository(dao)
        val original = ConnectionProfile(
            id = "existing",
            name = "before",
            host = "old.example",
            port = 22,
            username = "root",
            auth = ConnectionAuth("privateKey", "password-ref", "key-1", "passphrase-ref"),
            proxy = ConnectionProxy("http", "proxy.example", 8080, "proxy", "proxy-ref"),
            groupId = "group",
            note = "keep",
            options = ConnectionOptions(autoReconnect = false, compress = true),
            proxyMode = "custom",
            proxyId = "proxy-1",
            jumpHostId = "jump-1",
            color = "#123456",
            flag = "prod",
            lastUsedAt = 1234L
        )
        repository.upsert(original)
        val stored = requireNotNull(dao.find("existing"))
        dao.upsert(
            stored.copy(profileJson = requireNotNull(stored.profileJson).dropLast(1) + ",\"desktopExtension\":{\"keep\":true}}")
        )

        val updated = original.updatedSshProfile(
            name = "after",
            host = "new.example",
            port = 2222,
            username = "admin",
            passwordRef = "password-ref",
            privateKeyId = "key-1"
        )
        repository.upsert(updated)

        assertEquals(1234L, dao.find("existing")?.lastUsedAt)
        assertEquals(true, dao.find("existing")?.profileJson?.contains("\"desktopExtension\":{\"keep\":true}"))
        assertEquals(updated, repository.list().single())

        repository.upsert(updated.copy(groupId = null, lastUsedAt = null))
        assertEquals(null, repository.find("existing")?.groupId)
        assertEquals(1234L, repository.find("existing")?.lastUsedAt)
        assertEquals(true, dao.find("existing")?.profileJson?.contains("\"desktopExtension\":{\"keep\":true}"))
    }

    private class InMemoryProfileDao : ProfileDao {
        private val rows = linkedMapOf<String, ProfileEntity>()
        override suspend fun list(): List<ProfileEntity> = rows.values.toList()
        override suspend fun find(id: String): ProfileEntity? = rows[id]
        override suspend fun upsert(profile: ProfileEntity) { rows[profile.id] = profile }
        override suspend fun delete(id: String) { rows.remove(id) }
    }
}
