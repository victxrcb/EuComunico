package br.com.eucomunico.ui.guardian

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.eucomunico.AppContainer
import br.com.eucomunico.data.ImageStorage
import br.com.eucomunico.domain.PersonalDataManager
import br.com.eucomunico.domain.model.AppSettings
import br.com.eucomunico.domain.model.Category
import br.com.eucomunico.domain.model.CommunicationCard
import br.com.eucomunico.domain.model.SemanticType
import br.com.eucomunico.domain.security.PinHasher
import br.com.eucomunico.speech.SpeakingTarget
import br.com.eucomunico.speech.SpeechState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException

data class ContentState(
    val categories: List<Category> = emptyList(),
    val cards: List<CommunicationCard> = emptyList(),
)

/** Categorias e cartões. */
class ContentViewModel(private val container: AppContainer) : ViewModel() {
    private val repository = container.contentRepository

    val state: StateFlow<ContentState> =
        combine(repository.categories, repository.cards, ::ContentState)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ContentState())

    fun addCategory(name: String, icon: String) {
        if (name.isNotBlank()) viewModelScope.launch { repository.addCategory(name, icon) }
    }

    fun updateCategory(category: Category) {
        if (category.name.isNotBlank()) {
            viewModelScope.launch {
                repository.updateCategory(category.copy(name = category.name.trim()))
            }
        }
    }

    fun moveCategory(id: String, delta: Int) {
        viewModelScope.launch { repository.moveCategory(id, delta) }
    }

    fun deleteCategory(id: String) {
        viewModelScope.launch {
            repository.deleteCategory(id)
            cleanUpPhotos()
        }
    }

    fun setCardEnabled(card: CommunicationCard, enabled: Boolean) {
        viewModelScope.launch { repository.saveCard(card.copy(enabled = enabled)) }
    }

    fun moveCard(id: String, delta: Int) {
        viewModelScope.launch { repository.moveCard(id, delta) }
    }

    fun deleteCard(id: String) {
        viewModelScope.launch {
            repository.deleteCard(id)
            cleanUpPhotos()
        }
    }

    private suspend fun cleanUpPhotos() =
        container.imageStorage.deleteUnused(repository.imageReferencesInUse())
}

data class CardDraft(
    val id: String,
    val categoryId: String,
    val label: String = "",
    val spokenText: String = "",
    val imageReference: String = PersonalDataManager.DEFAULT_PICTURE,
    val semanticType: SemanticType = SemanticType.OTHER,
    val enabled: Boolean = true,
    val isBuiltIn: Boolean = false,
    val displayOrder: Int = 0,
    val isNew: Boolean = true,
)

data class EditorState(
    val draft: CardDraft? = null,
    val categories: List<Category> = emptyList(),
    val importing: Boolean = false,
    val message: String? = null,
    /** O cartão foi salvo ou excluído: a tela deve fechar. */
    val finished: Boolean = false,
)

/**
 * Edição de um cartão. O rascunho fica no [SavedStateHandle] porque o seletor de fotos pode
 * fazer o sistema recriar a tela.
 */
class CardEditorViewModel(
    private val container: AppContainer,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val repository = container.contentRepository
    private val _state = MutableStateFlow(EditorState())
    val state: StateFlow<EditorState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val categories = repository.categories.first()
            val cardId: String? = savedState.get<String>(ARG_CARD)?.takeIf { it.isNotEmpty() }
            val existing = cardId?.let { repository.getCard(it) }
            var draft = existing?.let {
                CardDraft(
                    it.id, it.categoryId, it.label, it.spokenText, it.imageReference,
                    it.semanticType, it.enabled, it.isBuiltIn, it.displayOrder, isNew = false,
                )
            } ?: CardDraft(
                id = savedState.get<String>(KEY_NEW_ID)
                    ?: "card.custom.${UUID.randomUUID()}".also { savedState[KEY_NEW_ID] = it },
                categoryId = savedState.get<String>(ARG_CATEGORY)?.takeIf { it.isNotEmpty() }
                    ?: categories.firstOrNull()?.id.orEmpty(),
            )
            draft = restore(draft)
            _state.value = EditorState(draft, categories)
        }
    }

    fun edit(transform: (CardDraft) -> CardDraft) {
        val next = _state.value.draft?.let(transform) ?: return
        savedState[KEY_LABEL] = next.label
        savedState[KEY_SPOKEN] = next.spokenText
        savedState[KEY_IMAGE] = next.imageReference
        savedState[KEY_CATEGORY] = next.categoryId
        savedState[KEY_TYPE] = next.semanticType.name
        savedState[KEY_ENABLED] = next.enabled
        _state.update { it.copy(draft = next, message = null) }
    }

    fun importPhoto(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(importing = true, message = null) }
            try {
                val reference = container.imageStorage.importPhoto(uri)
                // O rascunho pode ainda estar carregando se a tela acabou de ser recriada.
                state.first { it.draft != null }
                edit { it.copy(imageReference = reference) }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                _state.update { it.copy(message = "Não foi possível abrir essa fotografia.") }
            } finally {
                _state.update { it.copy(importing = false) }
            }
        }
    }

    /** Troca a fotografia pelo pictograma original (ou pelo pictograma padrão). */
    fun removePhoto(originalPicture: String?) =
        edit { it.copy(imageReference = originalPicture ?: PersonalDataManager.DEFAULT_PICTURE) }

    fun testSpeech() {
        val draft = _state.value.draft ?: return
        container.speech.speak(draft.spokenText.ifBlank { draft.label }, SpeakingTarget.WORD)
    }

    fun save() {
        val draft = _state.value.draft ?: return
        if (draft.label.isBlank()) {
            _state.update { it.copy(message = "Escreva a palavra do cartão.") }
            return
        }
        viewModelScope.launch {
            repository.saveCard(
                CommunicationCard(
                    id = draft.id,
                    categoryId = draft.categoryId,
                    label = draft.label.trim(),
                    spokenText = draft.spokenText.trim().ifEmpty { draft.label.trim().lowercase() },
                    imageReference = draft.imageReference,
                    displayOrder = draft.displayOrder,
                    enabled = draft.enabled,
                    isBuiltIn = draft.isBuiltIn,
                    semanticType = draft.semanticType,
                ),
            )
            _state.update { it.copy(finished = true) }
        }
    }

    fun delete() {
        val draft = _state.value.draft ?: return
        viewModelScope.launch {
            repository.deleteCard(draft.id)
            _state.update { it.copy(finished = true) }
        }
    }

    override fun onCleared() {
        // Remove fotos importadas e não salvas, ou substituídas.
        container.scope.launch {
            container.imageStorage.deleteUnused(repository.imageReferencesInUse())
        }
    }

    private fun restore(base: CardDraft): CardDraft {
        val image = savedState.get<String>(KEY_IMAGE)?.takeIf {
            !it.startsWith(ImageStorage.PREFIX) || container.imageStorage.exists(it)
        }
        return base.copy(
            label = savedState[KEY_LABEL] ?: base.label,
            spokenText = savedState[KEY_SPOKEN] ?: base.spokenText,
            imageReference = image ?: base.imageReference,
            categoryId = savedState[KEY_CATEGORY] ?: base.categoryId,
            semanticType = savedState.get<String>(KEY_TYPE)
                ?.let { name -> SemanticType.entries.firstOrNull { it.name == name } }
                ?: base.semanticType,
            enabled = savedState[KEY_ENABLED] ?: base.enabled,
        )
    }

    companion object {
        const val ARG_CARD = "cardId"
        const val ARG_CATEGORY = "categoryId"
        private const val KEY_NEW_ID = "draft_id"
        private const val KEY_LABEL = "draft_label"
        private const val KEY_SPOKEN = "draft_spoken"
        private const val KEY_IMAGE = "draft_image"
        private const val KEY_CATEGORY = "draft_category"
        private const val KEY_TYPE = "draft_type"
        private const val KEY_ENABLED = "draft_enabled"
    }
}

/** Preferências, voz, PIN e dados pessoais. */
class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    val settings: StateFlow<AppSettings?> = container.settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val speech: StateFlow<SpeechState> = container.speech.state

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun update(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { container.settingsRepository.update(transform) }
    }

    fun testVoice() = container.speech.speak(
        "Olá! Eu quero me comunicar.",
        SpeakingTarget.PHRASE,
    )

    fun stopVoice() = container.speech.stop()

    fun refreshVoices() = container.speech.refresh()

    /** Grava o PIN já derivado; o cálculo é feito fora da thread principal. */
    fun setPin(pin: String) {
        viewModelScope.launch {
            val hash = withContext(Dispatchers.Default) { PinHasher.hash(pin) }
            container.settingsRepository.update { it.copy(guardianPinHash = hash) }
            _message.value = "PIN salvo."
        }
    }

    fun removePin() {
        viewModelScope.launch {
            container.settingsRepository.update { it.copy(guardianPinHash = null) }
            _message.value = "PIN removido."
        }
    }

    fun restoreInitialContent() = dataAction("Conteúdo inicial restaurado.") {
        container.personalData.restoreInitialContent()
    }

    fun deletePhotos() = dataAction("Fotografias excluídas.") {
        container.personalData.deletePhotos()
    }

    fun eraseEverything() = dataAction("Todos os dados personalizados foram apagados.") {
        container.personalData.eraseEverything()
    }

    fun clearMessage() {
        _message.value = null
    }

    private fun dataAction(success: String, action: suspend () -> Unit) {
        // No escopo da aplicação: sair da tela não interrompe uma exclusão pela metade.
        container.scope.launch {
            _message.value = try {
                action()
                success
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                "Não foi possível concluir. Tente novamente."
            }
        }
    }
}
