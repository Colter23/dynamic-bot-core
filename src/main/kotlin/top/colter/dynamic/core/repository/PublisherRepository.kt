package top.colter.dynamic.core.repository

import kotlin.time.Instant
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.insertAndGetId
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import top.colter.dynamic.core.data.Publisher
import top.colter.dynamic.core.data.PublisherProfile
import top.colter.dynamic.core.table.PublisherTable
import top.colter.dynamic.core.tools.nowInstant

public data class UpsertResult<T>(
    val value: T,
    val created: Boolean,
    val updated: Boolean,
)

public object PublisherRepository {

    public fun create(publisher: Publisher): Int {
        return transaction {
            PublisherTable.insert {
                it[id] = publisher.id
                it[platformId] = publisher.platformId
                it[type] = publisher.type
                it[externalId] = publisher.externalId
                it[name] = publisher.name
                it[official] = publisher.official
                it[state] = publisher.state
                it[face] = publisher.face
                it[header] = publisher.header
                it[pendant] = publisher.pendant
                it[createTime] = Instant.fromEpochSeconds(publisher.createTime)
                it[createUser] = publisher.createUser
            }.insertedCount
        }
    }

    public fun replace(publisher: Publisher): Boolean {
        return transaction {
            PublisherTable.update({ PublisherTable.id eq publisher.id }) {
                it[platformId] = publisher.platformId
                it[type] = publisher.type
                it[externalId] = publisher.externalId
                it[name] = publisher.name
                it[official] = publisher.official
                it[state] = publisher.state
                it[face] = publisher.face
                it[header] = publisher.header
                it[pendant] = publisher.pendant
                it[createTime] = Instant.fromEpochSeconds(publisher.createTime)
                it[createUser] = publisher.createUser
            } > 0
        }
    }

    public fun findById(id: Int): Publisher? {
        return transaction {
            PublisherTable.selectAll().where { PublisherTable.id eq id }.firstOrNull()?.toPublisher()
        }
    }

    public fun deleteById(id: Int): Boolean {
        return transaction {
            PublisherTable.deleteWhere { PublisherTable.id eq id } > 0
        }
    }

    public fun findByPlatformAndExternalId(platformId: String, externalId: String): Publisher? {
        return transaction {
            PublisherTable
                .selectAll()
                .where { (PublisherTable.platformId eq platformId) and (PublisherTable.externalId eq externalId) }
                .firstOrNull()
                ?.toPublisher()
        }
    }

    public fun findAll(): List<Publisher> {
        return transaction {
            PublisherTable.selectAll().map { it.toPublisher() }
        }
    }

    public fun upsertProfile(profile: PublisherProfile, createUser: Int = 0): UpsertResult<Publisher> {
        val existed = findByPlatformAndExternalId(profile.platformId, profile.externalId)
        if (existed != null) {
            val updatedPublisher = existed.copy(
                platformId = profile.platformId,
                type = profile.type,
                externalId = profile.externalId,
                name = profile.name,
                official = profile.official,
                state = profile.state,
                face = profile.face,
                header = profile.header,
                pendant = profile.pendant,
            )
            val changed = updatedPublisher != existed
            if (changed) {
                replace(updatedPublisher)
            }
            return UpsertResult(
                value = updatedPublisher,
                created = false,
                updated = changed,
            )
        }

        return transaction {
            val now = nowInstant()
            val id = PublisherTable.insertAndGetId {
                it[platformId] = profile.platformId
                it[type] = profile.type
                it[externalId] = profile.externalId
                it[name] = profile.name
                it[official] = profile.official
                it[state] = profile.state
                it[face] = profile.face
                it[header] = profile.header
                it[pendant] = profile.pendant
                it[createTime] = now
                it[PublisherTable.createUser] = createUser
            }.value
            UpsertResult(
                value = Publisher(
                    id = id,
                    platformId = profile.platformId,
                    type = profile.type,
                    externalId = profile.externalId,
                    name = profile.name,
                    official = profile.official,
                    state = profile.state,
                    face = profile.face,
                    header = profile.header,
                    pendant = profile.pendant,
                    createTime = now.epochSeconds,
                    createUser = createUser,
                ),
                created = true,
                updated = false,
            )
        }
    }
}

public fun ResultRow.toPublisher(): Publisher = Publisher(
    id = this[PublisherTable.id].value,
    platformId = this[PublisherTable.platformId],
    type = this[PublisherTable.type],
    externalId = this[PublisherTable.externalId],
    name = this[PublisherTable.name],
    official = this[PublisherTable.official],
    state = this[PublisherTable.state],
    face = this[PublisherTable.face],
    header = this[PublisherTable.header],
    pendant = this[PublisherTable.pendant],
    createTime = this[PublisherTable.createTime].epochSeconds,
    createUser = this[PublisherTable.createUser],
)
