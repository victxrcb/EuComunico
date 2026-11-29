package br.com.eucomunico.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val icon: String,
    val displayOrder: Int,
    val enabled: Boolean,
    val isBuiltIn: Boolean,
)

@Entity(
    tableName = "cards",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("categoryId")],
)
data class CardEntity(
    @PrimaryKey val id: String,
    val categoryId: String,
    val label: String,
    val spokenText: String,
    val imageReference: String,
    val displayOrder: Int,
    val enabled: Boolean,
    val isBuiltIn: Boolean,
    val semanticType: String,
)

@Entity(tableName = "phrase_tokens")
data class PhraseTokenEntity(
    @PrimaryKey val id: Long,
    /** Posição exibida na frase. */
    val position: Int,
    val cardId: String?,
    val visibleText: String,
    val spokenText: String,
    val imageReference: String?,
    val semanticType: String,
    val origin: String,
    val insertionOrder: Long,
    val ruleId: String?,
    val anchorIds: String,
)

@Dao
interface ContentDao {
    @Query("SELECT * FROM categories ORDER BY displayOrder, name")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM cards ORDER BY displayOrder, label")
    fun observeCards(): Flow<List<CardEntity>>

    @Query("SELECT * FROM categories ORDER BY displayOrder, name")
    suspend fun categories(): List<CategoryEntity>

    @Query("SELECT * FROM cards ORDER BY displayOrder, label")
    suspend fun cards(): List<CardEntity>

    @Query("SELECT * FROM cards WHERE categoryId = :categoryId ORDER BY displayOrder, label")
    suspend fun cardsOf(categoryId: String): List<CardEntity>

    @Query("SELECT * FROM cards WHERE id = :id")
    suspend fun card(id: String): CardEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategoriesIfMissing(items: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCardsIfMissing(items: List<CardEntity>)

    // @Upsert atualiza no lugar. REPLACE apagaria a categoria e, em cascata, os cartões.
    @Upsert
    suspend fun upsertCategories(items: List<CategoryEntity>)

    @Upsert
    suspend fun upsertCards(items: List<CardEntity>)

    @Query("DELETE FROM categories WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomCategory(id: String)

    @Query("DELETE FROM cards WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomCard(id: String)

    @Query("DELETE FROM cards")
    suspend fun deleteAllCards()

    @Query("DELETE FROM categories")
    suspend fun deleteAllCategories()
}

@Dao
interface PhraseDao {
    @Query("SELECT * FROM phrase_tokens ORDER BY position")
    suspend fun load(): List<PhraseTokenEntity>

    @Query("DELETE FROM phrase_tokens")
    suspend fun deleteAll()

    @Insert
    suspend fun insert(items: List<PhraseTokenEntity>)
}

@Database(
    entities = [CategoryEntity::class, CardEntity::class, PhraseTokenEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun contentDao(): ContentDao
    abstract fun phraseDao(): PhraseDao

    companion object {
        const val NAME = "eu_comunico.db"
    }
}
