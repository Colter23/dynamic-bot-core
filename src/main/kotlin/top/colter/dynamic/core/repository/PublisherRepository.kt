package top.colter.dynamic.core.repository

import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.SqlExpressionBuilder.neq
import org.jetbrains.exposed.sql.transactions.transaction
import top.colter.dynamic.core.data.Publisher
import top.colter.dynamic.core.table.PublisherPlatformTable
import top.colter.dynamic.core.table.PublisherTable


public object PublisherRepository {

    public fun create(publisher: Publisher): Int {
        return transaction {
            PublisherTable.insert {
                it[id] = publisher.id
                it[platform] = publisher.platform!!
                it[userId] = publisher.userId!!
                it[name] = publisher.name!!
                it[official] = publisher.official
                it[state] = publisher.state!!

                it[face] = publisher.face!!
                it[header] = publisher.header
                it[pendant] = publisher.pendant

                it[createTime] = publisher.createTime?.let { Instant.fromEpochSeconds(it) } ?: Clock.System.now()
                it[createUser] = publisher.createUser!!
            }.insertedCount
        }
    }

    public fun update(publisher: Publisher) {
        transaction {
            PublisherTable.update({ PublisherTable.id eq publisher.id }) {
                publisher.platform?.let { value -> it[platform] = value }
                publisher.userId?.let { value -> it[userId] = value }

                publisher.name?.let { value -> it[name] = value }
                publisher.official?.let { value -> it[official] = value }
                publisher.state?.let { value -> it[state] = value }

                publisher.face?.let { value -> it[face] = value }
                publisher.header?.let { value -> it[header] = value }
                publisher.pendant?.let { value -> it[pendant] = value }
            }
        }
    }

    public fun findById(id: Int): Publisher? {
        return transaction {
            (PublisherTable innerJoin PublisherPlatformTable).select(PublisherTable.id eq id).firstOrNull()?.toPublisher()
        }
    }

    public fun deleteById(id: Int) {
        transaction {
            PublisherTable.deleteWhere { PublisherTable.id eq id }
        }
    }

    public fun findByUserId(uid: String): Publisher? {
        return transaction {
            (PublisherTable innerJoin PublisherPlatformTable).select(PublisherTable.userId eq uid).firstOrNull()?.toPublisher()
        }
    }

    public fun deleteByUserId(uid: String) {
        transaction {
            PublisherTable.deleteWhere { userId eq uid }
        }
    }

    public fun findAll(): List<Publisher> {
        return PublisherTable.selectAll().toList().map { it.toPublisher() }
    }


    public fun find(): List<Publisher> {
        return PublisherTable.select(PublisherTable.subscribeNum neq 0,PublisherTable.state eq 1).map { it.toPublisher() }
    }
    
}


public fun ResultRow.toPublisher(): Publisher = Publisher(
    id = this[PublisherTable.id].value,
    platform = this[PublisherTable.platform],
//    type = PublisherType.valueOf(this[PublisherTable.id].value[1].digitToInt()),
    userId = this[PublisherTable.userId],
    name = this[PublisherTable.name],
    official = this[PublisherTable.official],
    state = this[PublisherTable.state],
    face = this[PublisherTable.face],
    header = this[PublisherTable.header],
    pendant = this[PublisherTable.pendant],
    createTime = this[PublisherTable.createTime].epochSeconds,
    createUser = this[PublisherTable.createUser]
)

