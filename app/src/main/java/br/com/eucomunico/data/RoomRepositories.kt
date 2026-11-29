package br.com.eucomunico.data

import androidx.room.withTransaction
import br.com.eucomunico.data.local.AppDatabase
import br.com.eucomunico.data.local.CardEntity
import br.com.eucomunico.data.local.CategoryEntity
import br.com.eucomunico.data.local.PhraseTokenEntity
import br.com.eucomunico.domain.model.Category
import br.com.eucomunico.domain.model.CommunicationCard
import br.com.eucomunico.domain.model.PhraseToken
import br.com.eucomunico.domain.model.SemanticType
import br.com.eucomunico.domain.model.TokenOrigin
import br.com.eucomunico.domain.repository.ContentRepository
import br.com.eucomunico.domain.repository.PhraseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class RoomContentRepository(private val database: AppDatabase) : ContentRepository {
    private val dao = database.contentDao()

    override val categories: Flow<List<Category>> =
        dao.observeCategories().map { list -> list.map { it.toDomain() } }

    override val cards: Flow<List<CommunicationCard>> =
        dao.observeCards().map { list -> list.map { it.toDomain() } }

    override suspend fun ensureSeeded() = database.withTransaction {
        // Insere apenas o que falta: não sobrescreve personalizações.
        dao.insertCategoriesIfMissing(SeedContent.categories.map { it.toEntity() })
        dao.insertCardsIfMissing(SeedContent.cards.map { it.toEntity() })
    }

    override suspend fun getCard(id: String): CommunicationCard? = dao.card(id)?.toDomain()

    override suspend fun addCategory(name: String, icon: String): String = database.withTransaction {
        val id = "category.custom.${UUID.randomUUID()}"
        val order = (dao.categories().maxOfOrNull { it.displayOrder } ?: -1) + 1
        dao.upsertCategories(
            listOf(CategoryEntity(id, name.trim(), icon, order, enabled = true, isBuiltIn = false)),
        )
        id
    }

    override suspend fun updateCategory(category: Category) =
        dao.upsertCategories(listOf(category.toEntity()))

    override suspend fun moveCategory(id: String, delta: Int) = database.withTransaction {
        val moved = dao.categories().move(delta) { it.id == id } ?: return@withTransaction
        dao.upsertCategories(moved.mapIndexed { index, item -> item.copy(displayOrder = index) })
    }

    override suspend fun deleteCategory(id: String) = database.withTransaction {
        // Um cartão original que porventura esteja aqui volta para a categoria de origem.
        val builtIn = dao.cardsOf(id).filter { it.isBuiltIn }.mapNotNull { card ->
            SeedContent.cards.firstOrNull { it.id == card.id }
                ?.let { card.copy(categoryId = it.categoryId) }
        }
        dao.upsertCards(builtIn)
        dao.deleteCustomCategory(id)
    }

    override suspend fun saveCard(card: CommunicationCard) = database.withTransaction {
        val existing = dao.card(card.id)
        val order = if (existing == null || existing.categoryId != card.categoryId) {
            (dao.cardsOf(card.categoryId).maxOfOrNull { it.displayOrder } ?: -1) + 1
        } else {
            card.displayOrder
        }
        dao.upsertCards(listOf(card.copy(displayOrder = order).toEntity()))
    }

    override suspend fun moveCard(id: String, delta: Int) = database.withTransaction {
        val card = dao.card(id) ?: return@withTransaction
        val moved = dao.cardsOf(card.categoryId).move(delta) { it.id == id } ?: return@withTransaction
        dao.upsertCards(moved.mapIndexed { index, item -> item.copy(displayOrder = index) })
    }

    override suspend fun deleteCard(id: String) = dao.deleteCustomCard(id)

    override suspend fun restoreBuiltInContent() = database.withTransaction {
        val customCategories = dao.categories().filterNot { it.isBuiltIn }
        dao.upsertCategories(
            SeedContent.categories.map { it.toEntity() } +
                customCategories.mapIndexed { index, item ->
                    item.copy(displayOrder = SeedContent.categories.size + index)
                },
        )
        val customByCategory = dao.cards().filterNot { it.isBuiltIn }.groupBy { it.categoryId }
        val reordered = customByCategory.flatMap { (categoryId, cards) ->
            val builtInCount = SeedContent.cards.count { it.categoryId == categoryId }
            cards.mapIndexed { index, item -> item.copy(displayOrder = builtInCount + index) }
        }
        dao.upsertCards(SeedContent.cards.map { it.toEntity() } + reordered)
    }

    override suspend fun resetAll() = database.withTransaction {
        dao.deleteAllCards()
        dao.deleteAllCategories()
        ensureSeeded()
    }

    override suspend fun imageReferencesInUse(): Set<String> =
        (dao.cards().map { it.imageReference } + dao.categories().map { it.icon }).toSet()

    /** Lista com o item movido uma posição, ou `null` se o movimento não é possível. */
    private fun <T> List<T>.move(delta: Int, match: (T) -> Boolean): List<T>? {
        val from = indexOfFirst(match)
        val to = from + delta
        if (from < 0 || to !in indices) return null
        return toMutableList().apply { add(to, removeAt(from)) }
    }
}

class RoomPhraseRepository(private val database: AppDatabase) : PhraseRepository {
    private val dao = database.phraseDao()

    override suspend fun load(): List<PhraseToken> = dao.load().map { it.toDomain() }

    override suspend fun save(tokens: List<PhraseToken>) = database.withTransaction {
        dao.deleteAll()
        dao.insert(tokens.mapIndexed { index, token -> token.toEntity(index) })
    }
}

private fun semanticTypeOf(name: String): SemanticType =
    SemanticType.entries.firstOrNull { it.name == name } ?: SemanticType.OTHER

private fun CategoryEntity.toDomain() =
    Category(id, name, icon, displayOrder, enabled, isBuiltIn)

private fun Category.toEntity() =
    CategoryEntity(id, name, icon, displayOrder, enabled, isBuiltIn)

private fun CardEntity.toDomain() = CommunicationCard(
    id, categoryId, label, spokenText, imageReference, displayOrder, enabled, isBuiltIn,
    semanticTypeOf(semanticType),
)

private fun CommunicationCard.toEntity() = CardEntity(
    id, categoryId, label, spokenText, imageReference, displayOrder, enabled, isBuiltIn,
    semanticType.name,
)

private fun PhraseTokenEntity.toDomain() = PhraseToken(
    id = id,
    cardId = cardId,
    visibleText = visibleText,
    spokenText = spokenText,
    imageReference = imageReference,
    semanticType = semanticTypeOf(semanticType),
    // Um valor desconhecido é tratado como escolha da criança, que nunca é removida sozinha.
    origin = TokenOrigin.entries.firstOrNull { it.name == origin } ?: TokenOrigin.USER,
    insertionOrder = insertionOrder,
    ruleId = ruleId,
    anchorIds = anchorIds.split(',').mapNotNull { it.toLongOrNull() },
)

private fun PhraseToken.toEntity(position: Int) = PhraseTokenEntity(
    id = id,
    position = position,
    cardId = cardId,
    visibleText = visibleText,
    spokenText = spokenText,
    imageReference = imageReference,
    semanticType = semanticType.name,
    origin = origin.name,
    insertionOrder = insertionOrder,
    ruleId = ruleId,
    anchorIds = anchorIds.joinToString(","),
)
