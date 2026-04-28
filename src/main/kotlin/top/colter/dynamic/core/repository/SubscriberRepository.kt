package top.colter.dynamic.core.repository

import kotlinx.datetime.Instant
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.update
import top.colter.dynamic.core.data.Subscriber
import top.colter.dynamic.core.table.SubscriberTable


public object SubscriberRepository {
    public fun create(subscriber: Subscriber): Int {
        return transaction {
            SubscriberTable.insert {
//                it[platform] = subscriber.platform
//                it[type] = subscriber.type
                it[id] = subscriber.id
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
//                it[platform] = subscriber.platform
//                it[type] = subscriber.type
                it[id] = subscriber.id
                it[userId] = subscriber.userId
                it[name] = subscriber.name
                it[state] = subscriber.state
            }
        }
    }

    public fun findById(id: Int): Subscriber? {
        return transaction {
            SubscriberTable.select(SubscriberTable.id eq id).firstOrNull()?.toSubscriber()
        }
    }

    public fun deleteById(id: Int) {
        transaction {
            SubscriberTable.deleteWhere { SubscriberTable.id eq id }
        }
    }
    
}

public fun ResultRow.toSubscriber(): Subscriber = Subscriber(

//    platform = SubscriberPlatform.valueOf(this[SubscriberTable.id].value[0].digitToInt()),
//    type = SubscriberType.valueOf(this[SubscriberTable.id].value[1].digitToInt()),
    id = this[SubscriberTable.id].value,
    platform = this[SubscriberTable.platform],

    userId = this[SubscriberTable.userId],
    name = this[SubscriberTable.name],
    state = this[SubscriberTable.state],
    createTime = this[SubscriberTable.createTime].epochSeconds,
    createUser = this[SubscriberTable.createUser]
)