package br.com.eucomunico.ui.main

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.eucomunico.domain.model.AppSettings
import br.com.eucomunico.domain.model.Category
import br.com.eucomunico.domain.model.CommunicationCard
import br.com.eucomunico.domain.model.PhraseToken
import br.com.eucomunico.domain.phrase.PhraseSession
import br.com.eucomunico.domain.phrase.toSpokenSentence
import br.com.eucomunico.domain.repository.ContentRepository
import br.com.eucomunico.domain.repository.SettingsRepository
import br.com.eucomunico.sentencerules.Completion
import br.com.eucomunico.sentencerules.CompletionEngine
import br.com.eucomunico.speech.SpeakingTarget
import br.com.eucomunico.speech.SpeechService
import br.com.eucomunico.speech.SpeechState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Painel direito: categorias ou os cartões da categoria aberta. */
data class BoardState(
    val loading: Boolean = true,
    val categories: List<Category> = emptyList(),
    val openCategory: Category? = null,
    /** Cartões da página atual da categoria aberta. */
    val cards: List<CommunicationCard> = emptyList(),
    val page: Int = 0,
    val pageCount: Int = 1,
)

data class MainUiState(
    val board: BoardState = BoardState(),
    val tokens: List<PhraseToken> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val speech: SpeechState = SpeechState(),
    /** Vazia quando o responsável desliga a barra de sugestões. */
    val suggestions: List<Completion> = emptyList(),
)

/** Quantas sugestões, no máximo, aparecem de uma vez. */
const val MAX_SUGGESTIONS = 6

private data class Navigation(val categoryId: String?, val page: Int)

class MainViewModel(
    content: ContentRepository,
    settingsRepository: SettingsRepository,
    private val phrase: PhraseSession,
    private val speechService: SpeechService,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    private val navigation = combine(
        savedState.getStateFlow<String?>(KEY_CATEGORY, null),
        savedState.getStateFlow(KEY_PAGE, 0),
        ::Navigation,
    )

    private val board = combine(
        content.categories,
        content.cards,
        navigation,
        settingsRepository.settings,
    ) { categories, cards, nav, settings ->
        val enabled = categories.filter { it.enabled }
        val open = enabled.firstOrNull { it.id == nav.categoryId }
        val ofCategory = if (open == null) emptyList() else {
            cards.filter { it.categoryId == open.id && it.enabled }
        }
        val pages = ofCategory.chunked(settings.gridDensity.cardsPerPage)
        val page = nav.page.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
        BoardState(
            loading = categories.isEmpty(),
            categories = enabled,
            openCategory = open,
            cards = pages.getOrElse(page) { emptyList() },
            page = page,
            pageCount = pages.size.coerceAtLeast(1),
        )
    }

    private val completions = CompletionEngine()

    /** Cartões que podem ser sugeridos: ativos e em categorias ativas. */
    private val availableCards: StateFlow<List<CommunicationCard>> = combine(
        content.categories,
        content.cards,
    ) { categories, cards ->
        val enabled = categories.filter { it.enabled }.map { it.id }.toSet()
        cards.filter { it.enabled && it.categoryId in enabled }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val state: StateFlow<MainUiState> = combine(
        board,
        phrase.state,
        settingsRepository.settings,
        speechService.state,
        availableCards,
    ) { board, phraseState, settings, speech, cards ->
        val suggestions = if (settings.suggestionBarEnabled && phraseState.restored) {
            completions.suggestions(phraseState.tokens, cards, MAX_SUGGESTIONS)
        } else {
            emptyList()
        }
        MainUiState(board, phraseState.tokens, settings, speech, suggestions)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MainUiState())

    fun openCategory(id: String) {
        savedState[KEY_PAGE] = 0
        savedState[KEY_CATEGORY] = id
    }

    fun closeCategory() {
        savedState[KEY_CATEGORY] = null
        savedState[KEY_PAGE] = 0
    }

    fun showPage(page: Int) {
        savedState[KEY_PAGE] = page
    }

    /** Fala o cartão no modo somente cartões; nos demais, acrescenta à frase. */
    fun select(card: CommunicationCard) {
        if (state.value.settings.cardsOnlyMode) {
            speechService.speak(card.spokenText, SpeakingTarget.WORD)
        } else {
            phrase.add(card)
        }
    }

    fun remove(tokenId: Long) = phrase.remove(tokenId)

    fun removeLast() = phrase.removeLast()

    fun move(tokenId: Long, delta: Int) = phrase.move(tokenId, delta)

    fun clearAll() {
        speechService.stop()
        phrase.clear()
    }

    fun speakPhrase() = speechService.speak(
        phrase.state.value.tokens.toSpokenSentence(),
        SpeakingTarget.PHRASE,
    )

    fun speakWord(token: PhraseToken) =
        speechService.speak(token.spokenText, SpeakingTarget.WORD, token.id)

    fun stopSpeaking() = speechService.stop()

    fun completionsFor(tokenId: Long): List<Completion> =
        completions.around(phrase.state.value.tokens, tokenId, availableCards.value)
            .take(MAX_SUGGESTIONS)

    fun replacementsFor(tokenId: Long): List<Completion> =
        completions.replacements(phrase.state.value.tokens, tokenId, availableCards.value)
            .take(MAX_SUGGESTIONS)

    fun accept(completion: Completion) = phrase.accept(completion)

    fun replace(tokenId: Long, completion: Completion) = phrase.replace(tokenId, completion)

    private companion object {
        const val KEY_CATEGORY = "open_category"
        const val KEY_PAGE = "board_page"
    }
}
