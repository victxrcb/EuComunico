package br.com.eucomunico.domain.repository

import br.com.eucomunico.domain.model.AppSettings
import br.com.eucomunico.domain.model.Category
import br.com.eucomunico.domain.model.CommunicationCard
import br.com.eucomunico.domain.model.PhraseToken
import kotlinx.coroutines.flow.Flow

/** Categorias e cartões. Listas sempre ordenadas por `displayOrder`. */
interface ContentRepository {
    val categories: Flow<List<Category>>
    val cards: Flow<List<CommunicationCard>>

    /** Grava o conteúdo inicial se o banco estiver vazio. */
    suspend fun ensureSeeded()

    suspend fun getCard(id: String): CommunicationCard?

    suspend fun addCategory(name: String, icon: String): String
    suspend fun updateCategory(category: Category)
    /** Move a categoria uma posição. `delta` é -1 (subir) ou +1 (descer). */
    suspend fun moveCategory(id: String, delta: Int)
    /** Exclui uma categoria criada pelo responsável e seus cartões. */
    suspend fun deleteCategory(id: String)

    /** Insere ou atualiza. Um cartão novo ou que mudou de categoria vai para o fim dela. */
    suspend fun saveCard(card: CommunicationCard)
    suspend fun moveCard(id: String, delta: Int)
    suspend fun deleteCard(id: String)

    /** Volta os itens originais ao padrão, mantendo o que o responsável criou. */
    suspend fun restoreBuiltInContent()

    /** Apaga todo o conteúdo, inclusive o criado pelo responsável, e grava o padrão. */
    suspend fun resetAll()

    /** Referências de imagem em uso, para limpar fotos órfãs. */
    suspend fun imageReferencesInUse(): Set<String>
}

/** Frase em montagem, persistida para sobreviver ao encerramento do aplicativo. */
interface PhraseRepository {
    suspend fun load(): List<PhraseToken>
    suspend fun save(tokens: List<PhraseToken>)
}

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun update(transform: (AppSettings) -> AppSettings)
    suspend fun clear()
}
