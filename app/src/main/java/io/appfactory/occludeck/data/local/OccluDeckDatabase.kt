package io.appfactory.occludeck.data.local

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "decks")
data class DeckEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String, val createdAt: Long)

@Entity(
    tableName = "cards",
    foreignKeys = [
        ForeignKey(
            entity = DeckEntity::class,
            parentColumns = ["id"],
            childColumns = ["deckId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("deckId"), Index("due"), Index("groupId"), Index("ankiGuid")],
)
data class CardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deckId: Long,
    val type: String,
    val front: String,
    val back: String,
    val imagePath: String? = null,
    val masksJson: String? = null,
    val activeMask: Int = 0,
    @ColumnInfo(defaultValue = "0") val hideAll: Boolean = false,
    val clozeIndex: Int = 0,
    val groupId: String,
    val state: String = "NEW",
    val due: Long = 0L,
    val stability: Double = 0.0,
    val difficulty: Double = 0.0,
    val reps: Int = 0,
    val lapses: Int = 0,
    val lastReview: Long? = null,
    val createdAt: Long,
    val ankiGuid: String? = null,
)

@Entity(
    tableName = "review_logs",
    foreignKeys = [
        ForeignKey(
            entity = CardEntity::class,
            parentColumns = ["id"],
            childColumns = ["cardId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("cardId"), Index("reviewedAt")],
)
data class ReviewLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cardId: Long,
    val rating: Int,
    val stateBefore: String,
    val reviewedAt: Long,
    val stability: Double,
    val difficulty: Double,
    @ColumnInfo(defaultValue = "0") val scheduledDays: Double = 0.0,
)

data class DeckSummaryRow(val id: Long, val name: String, val total: Int, val newCount: Int, val dueCount: Int)

data class DeckWithCards(
    @Embedded val deck: DeckEntity,
    @Relation(parentColumn = "id", entityColumn = "deckId")
    val cards: List<CardEntity>,
)

@Dao
interface DeckDao {
    @Insert
    suspend fun insertDeck(deck: DeckEntity): Long

    @Query("UPDATE decks SET name = :name WHERE id = :id")
    suspend fun renameDeck(id: Long, name: String)

    @Query("DELETE FROM decks WHERE id = :id")
    suspend fun deleteDeck(id: Long)

    @Query("SELECT * FROM decks ORDER BY createdAt, id")
    suspend fun decks(): List<DeckEntity>

    @Transaction
    @Query("SELECT * FROM decks ORDER BY createdAt, id")
    fun observeDecksWithCards(): Flow<List<DeckWithCards>>

    @Query("SELECT * FROM decks WHERE name = :name LIMIT 1")
    suspend fun deckByName(name: String): DeckEntity?

    @Query(
        "SELECT d.id AS id, d.name AS name, " +
            "(SELECT COUNT(*) FROM cards c WHERE c.deckId = d.id) AS total, " +
            "(SELECT COUNT(*) FROM cards c WHERE c.deckId = d.id AND c.state = 'NEW') AS newCount, " +
            "(SELECT COUNT(*) FROM cards c WHERE c.deckId = d.id AND c.state != 'NEW' AND c.due <= :now) AS dueCount " +
            "FROM decks d ORDER BY d.createdAt, d.id",
    )
    suspend fun summaries(now: Long): List<DeckSummaryRow>
}

@Dao
interface CardDao {
    @Insert
    suspend fun insertCard(card: CardEntity): Long

    @Insert
    suspend fun insertCards(cards: List<CardEntity>): List<Long>

    @Update
    suspend fun updateCard(card: CardEntity)

    @Query("DELETE FROM cards WHERE id = :id")
    suspend fun deleteCardById(id: Long)

    @Query("SELECT * FROM cards WHERE id = :id")
    suspend fun card(id: Long): CardEntity?

    @Query("SELECT * FROM cards WHERE deckId = :deckId ORDER BY id")
    fun observeCards(deckId: Long): Flow<List<CardEntity>>

    @Query("SELECT * FROM cards WHERE deckId = :deckId ORDER BY id")
    suspend fun cards(deckId: Long): List<CardEntity>

    @Query("SELECT * FROM cards ORDER BY id")
    suspend fun allCards(): List<CardEntity>

    @Query("SELECT * FROM cards ORDER BY id")
    fun observeAllCards(): Flow<List<CardEntity>>

    @Query("SELECT * FROM cards WHERE groupId = :groupId ORDER BY activeMask, id")
    suspend fun cardsByGroup(groupId: String): List<CardEntity>
}

@Dao
interface ReviewDao {
    @Query("SELECT front FROM cards")
    suspend fun allFronts(): List<String>

    @Query("SELECT COUNT(*) FROM cards")
    suspend fun cardCount(): Int

    @Query("SELECT COUNT(*) FROM cards WHERE ankiGuid = :guid")
    suspend fun guidCount(guid: String): Int

    @Query(
        "SELECT * FROM cards WHERE (:deckId < 0 OR deckId = :deckId) AND state != 'NEW' AND due <= :now " +
            "ORDER BY due LIMIT 1",
    )
    suspend fun nextDue(deckId: Long, now: Long): CardEntity?

    @Query("SELECT * FROM cards WHERE (:deckId < 0 OR deckId = :deckId) AND state = 'NEW' ORDER BY id LIMIT 1")
    suspend fun nextNew(deckId: Long): CardEntity?

    @Query(
        "SELECT COUNT(*) FROM cards WHERE (:deckId < 0 OR deckId = :deckId) AND " +
            "((state != 'NEW' AND due <= :now) OR state = 'NEW')",
    )
    suspend fun remaining(deckId: Long, now: Long): Int

    @Insert
    suspend fun insertLog(log: ReviewLogEntity): Long

    @Query("SELECT COUNT(*) FROM review_logs WHERE reviewedAt >= :since")
    suspend fun reviewsSince(since: Long): Int

    @Query("SELECT COUNT(*) FROM review_logs WHERE cardId = :cardId")
    suspend fun logCount(cardId: Long): Int

    @Query("SELECT * FROM review_logs ORDER BY reviewedAt")
    fun observeAllLogs(): Flow<List<ReviewLogEntity>>
}

@Database(
    entities = [DeckEntity::class, CardEntity::class, ReviewLogEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class OccluDeckDatabase : RoomDatabase() {
    abstract fun deckDao(): DeckDao

    abstract fun cardDao(): CardDao

    abstract fun reviewDao(): ReviewDao

    companion object {
        fun create(context: Context): OccluDeckDatabase =
            Room.databaseBuilder(context.applicationContext, OccluDeckDatabase::class.java, "occludeck.db").build()

        fun inMemory(context: Context): OccluDeckDatabase =
            Room.inMemoryDatabaseBuilder(context.applicationContext, OccluDeckDatabase::class.java)
                .allowMainThreadQueries()
                .build()
    }
}
