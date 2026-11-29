package br.com.eucomunico.domain

import br.com.eucomunico.data.ImageStorage
import br.com.eucomunico.data.SeedContent
import br.com.eucomunico.domain.phrase.PhraseSession
import br.com.eucomunico.domain.repository.ContentRepository
import br.com.eucomunico.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.first

/** Ações do responsável sobre os dados guardados no aparelho. */
class PersonalDataManager(
    private val content: ContentRepository,
    private val phrase: PhraseSession,
    private val settings: SettingsRepository,
    private val images: ImageStorage,
) {
    /** Volta os itens originais ao padrão; mantém cartões e categorias criados. */
    suspend fun restoreInitialContent() {
        content.restoreBuiltInContent()
        images.deleteUnused(content.imageReferencesInUse())
    }

    /** Remove todas as fotografias, trocando-as por pictogramas. A frase atual é limpa. */
    suspend fun deletePhotos() {
        content.cards.first()
            .filter { it.imageReference.startsWith(ImageStorage.PREFIX) }
            .forEach { card ->
                val original = SeedContent.cards.firstOrNull { it.id == card.id }?.imageReference
                content.saveCard(card.copy(imageReference = original ?: DEFAULT_PICTURE))
            }
        phrase.clear()
        phrase.awaitIdle()
        images.deleteAll()
    }

    /** Apaga conteúdo criado, fotografias, frase, preferências e PIN. */
    suspend fun eraseEverything() {
        phrase.clear()
        phrase.awaitIdle()
        content.resetAll()
        images.deleteAll()
        settings.clear()
    }

    companion object {
        const val DEFAULT_PICTURE = "pic:estrela"
    }
}
