package top.colter.dynamic.core.repository

import kotlin.time.Instant
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.insertAndGetId
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import top.colter.dynamic.core.data.EntityState
import top.colter.dynamic.core.data.Subscriber
import top.colter.dynamic.core.data.SubscriberType
import top.colter.dynamic.core.table.SubscriberTable
import top.colter.dynamic.core.tools.nowInstant

public object SubscriberRepository {
    public fun create(subscriber: Subscriber): Int {
        return transaction {
            SubscriberTable.insert {
                it[id] = subscriber.id
                it[platformId] = subscriber.platformId
                it[type] = subscriber.type
                it[targetId] = subscriber.targetId
                it[name] = subscriber.name
                it[state] = subscriber.state
                it[createTime] = Instant.fromEpochSeconds(subscriber.createTime)
                it[createUser] = subscriber.createUser
            }.insertedCount
        }
    }

    public fun replace(subscriber: Subscriber): Boolean {
        return transaction {
            SubscriberTable.update({ SubscriberTable.id eq subscriber.id }) {
                it[platformId] = subscriber.platformId
                it[type] = subscriber.type
                it[targetId] = subscriber.targetId
                it[name] = subscriber.name
                it[state] = subscriber.state
                it[createTime] = Instant.fromEpochSeconds(subscriber.createTime)
                it[createUser] = subscriber.createUser
            } > 0
        }
    }

    public fun findById(id: Int): Subscriber? {
        return transaction {
            SubscriberTable.selectAll().where { SubscriberTable.id eq id }.firstOrNull()?.toSubscriber()
        }
    }

    public fun findAll(): List<Subscriber> {
        return transaction {
            SubscriberTable.selectAll().map { it.toSubscriber() }
        }
    }

    public fun deleteById(id: Int): Boolean {
        return transaction {
            SubscriberTable.deleteWhere { SubscriberTable.id eq id } > 0
        }
    }

    public fun findByIds(ids: Collection<Int>): List<Subscriber> {
        if (ids.isEmpty()) return emptyList()
        return transaction {
            SubscriberTable
                .selectAll()
                .where { SubscriberTable.id inList ids }
                .map { it.toSubscriber() }
        }
    }

    public fun findByPlatformAndTarget(
        platformId: String,
        type: SubscriberType,
        targetId: String,
    ): Subscriber? {
        return transaction {
            SubscriberTable
                .selectAll()
                .where {
                    (SubscriberTable.platformId eq platformId) and
                        (SubscriberTable.type eq type) and
                        (SubscriberTable.targetId eq targetId)
                }
                .firstOrNull()
                ?.toSubscriber()
        }
    }

    public fun upsert(
        platformId: String,
        targetId: String,
        name: String,
        type: SubscriberType,
        state: EntityState = EntityState.ACTIVE,
        createUser: Int = 0,
    ): UpsertResult<Subscriber> {
        val existed = findByPlatformAndTarget(platformId, type, targetId)
        if (existed != null) {
            val updatedSubscriber = existed.copy(
                platformId = platformId,
                type = type,
                targetId = targetId,
                name = name,
                state = state,
            )
            val changed = updatedSubscriber != existed
            if (changed) {
                replace(updatedSubscriber)
            }
            return UpsertResult(
                value = updatedSubscriber,
                created = false,
                updated = changed,
            )
        }

        return transaction {
            val now = nowInstant()
            val id = SubscriberTable.insertAndGetId {
                it[SubscriberTable.type] = type
                it[SubscriberTable.platformId] = platformId
                it[SubscriberTable.targetId] = targetId
                it[SubscriberTable.name] = name
                it[SubscriberTable.state] = state
                it[createTime] = now
                it[SubscriberTable.createUser] = createUser
            }.value
            UpsertResult(
                value = Subscriber(
                    id = id,
                    platformId = platformId,
                    type = type,
                    targetId = targetId,
                    name = name,
                    state = state,
                    createTime = now.epochSeconds,
                    createUser = createUser,
                ),
                created = true,
                updated = false,
            )
        }
    }

    public fun ensure(
        platformId: String,
        targetId: String,
        name: String,
        type: SubscriberType,
    ): Subscriber {
        return upsert(
            platformId = platformId,
            targetId = targetId,
            name = name,
            type = type,
            state = EntityState.ACTIVE,
            createUser = 0,
        ).value
    }
}

public fun ResultRow.toSubscriber(): Subscriber = Subscriber(
    id = this[SubscriberTable.id].value,
    platformId = this[SubscriberTable.platformId],
    type = this[SubscriberTable.type],
    targetId = this[SubscriberTable.targetId],
    name = this[SubscriberTable.name],
    state = this[SubscriberTable.state],
    createTime = this[SubscriberTable.createTime].epochSeconds,
    createUser = this[SubscriberTable.createUser],
)
