package top.colter.dynamic.core.repository

import kotlinx.datetime.Instant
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
import top.colter.dynamic.core.data.Subscriber
import top.colter.dynamic.core.data.SubscriberType
import top.colter.dynamic.core.table.SubscriberTable


public object SubscriberRepository {
    public fun create(subscriber: Subscriber): Int {
        return transaction {
            SubscriberTable.insert {
                it[id] = subscriber.id
                it[platform] = subscriber.platform
                it[type] = subscriber.type ?: SubscriberType.OTHER
                it[userId] = subscriber.userId
                it[name] = subscriber.name
                it[state] = subscriber.state

                it[createTime] = Instant.fromEpochSeconds(subscriber.createTime)
                it[createUser] = subscriber.createUser
            }.insertedCount
        }
    }

    public fun update(subscriber: Subscriber) {
        transaction {
            SubscriberTable.update({ SubscriberTable.id eq subscriber.id }) {
                it[platform] = subscriber.platform
                it[type] = subscriber.type ?: SubscriberType.OTHER
                it[userId] = subscriber.userId
                it[name] = subscriber.name
                it[state] = subscriber.state
            }
        }
    }

    public fun findById(id: Int): Subscriber? {
        return transaction {
            SubscriberTable.selectAll().where { SubscriberTable.id eq id }.firstOrNull()?.toSubscriber()
        }
    }

    public fun deleteById(id: Int) {
        transaction {
            SubscriberTable.deleteWhere { SubscriberTable.id eq id }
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

    public fun findByPlatformAndUserId(platform: String, userId: String): Subscriber? {
        return transaction {
            SubscriberTable
                .selectAll()
                .where { (SubscriberTable.platform eq platform) and (SubscriberTable.userId eq userId) }
                .firstOrNull()
                ?.toSubscriber()
        }
    }

    public fun ensure(platform: String, userId: String, name: String): Subscriber {
        val existed = findByPlatformAndUserId(platform, userId)
        if (existed != null) {
            if (existed.name != name || existed.state != 1) {
                update(existed.copy(name = name, state = 1))
                return existed.copy(name = name, state = 1)
            }
            return existed
        }

        return transaction {
            val now = Instant.fromEpochSeconds(kotlinx.datetime.Clock.System.now().epochSeconds)
            val id = SubscriberTable.insertAndGetId {
                it[type] = SubscriberType.OTHER
                it[SubscriberTable.platform] = platform
                it[SubscriberTable.userId] = userId
                it[SubscriberTable.name] = name
                it[state] = 1
                it[createTime] = now
                it[createUser] = 0
            }.value
            Subscriber(
                id = id,
                platform = platform,
                type = SubscriberType.OTHER,
                userId = userId,
                name = name,
                state = 1,
                createTime = now.epochSeconds,
                createUser = 0,
            )
        }
    }
}

public fun ResultRow.toSubscriber(): Subscriber = Subscriber(

//    platform = SubscriberPlatform.valueOf(this[SubscriberTable.id].value[0].digitToInt()),
//    type = SubscriberType.valueOf(this[SubscriberTable.id].value[1].digitToInt()),
    id = this[SubscriberTable.id].value,
    platform = this[SubscriberTable.platform],
    type = this[SubscriberTable.type],

    userId = this[SubscriberTable.userId],
    name = this[SubscriberTable.name],
    state = this[SubscriberTable.state],
    createTime = this[SubscriberTable.createTime].epochSeconds,
    createUser = this[SubscriberTable.createUser]
)
