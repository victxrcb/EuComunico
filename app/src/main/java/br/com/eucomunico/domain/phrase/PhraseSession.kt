package br.com.eucomunico.domain.phrase

import br.com.eucomunico.domain.model.CommunicationCard
import br.com.eucomunico.domain.model.PhraseToken
import br.com.eucomunico.domain.repository.PhraseRepository
import br.com.eucomunico.domain.repository.SettingsRepository
import br.com.eucomunico.sentencerules.Completion
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

data class PhraseState(
    val tokens: List<PhraseToken> = emptyList(),
    val restored: Boolean = false,
)

/**
 * Frase atual da sessão. Vive no escopo da aplicação (sobrevive a rotação e navegação) e é
 * gravada a cada mudança. As operações são aplicadas em fila, na ordem em que foram pedidas,
 * e só depois que a frase salva foi restaurada.
 */
class PhraseSession(
    private val phraseRepository: PhraseRepository,
    private val settingsRepository: SettingsRepository,
    scope: CoroutineScope,
    private val composer: PhraseComposer = PhraseComposer(),
) {
    private val _state = MutableStateFlow(PhraseState())
    val state: StateFlow<PhraseState> = _state.asStateFlow()

    private val operations = Channel<suspend () -> Unit>(Channel.UNLIMITED)

    init {
        scope.launch {
            restore()
            for (operation in operations) operation()
        }
    }

    fun add(card: CommunicationCard) = change { tokens ->
        composer.addCard(tokens, card, automaticSuggestions())
    }

    fun remove(tokenId: Long) = change { composer.remove(it, tokenId) }

    fun removeLast() = change { composer.removeLast(it) }

    fun move(tokenId: Long, delta: Int) = change { composer.move(it, tokenId, delta) }

    fun clear() = change { emptyList() }

    fun accept(completion: Completion) = change {
        composer.accept(it, completion, automaticSuggestions())
    }

    fun replace(tokenId: Long, completion: Completion) = change {
        composer.replace(it, tokenId, completion)
    }

    private suspend fun automaticSuggestions() =
        settingsRepository.settings.first().automaticSuggestionsEnabled

    /** Suspende até que todas as operações pedidas antes desta chamada tenham sido gravadas. */
    suspend fun awaitIdle() {
        val done = CompletableDeferred<Unit>()
        operations.trySend { done.complete(Unit) }
        done.await()
    }

    private suspend fun restore() {
        val saved = guarded(emptyList()) {
            if (settingsRepository.settings.first().clearPhraseOnStart) {
                phraseRepository.save(emptyList())
                emptyList()
            } else {
                phraseRepository.load()
            }
        }
        _state.value = PhraseState(saved, restored = true)
    }

    private fun change(transform: suspend (List<PhraseToken>) -> List<PhraseToken>) {
        operations.trySend {
            val current = _state.value.tokens
            val next = guarded(current) { transform(current) }
            if (next != current) {
                // A tela é atualizada antes da gravação: a fala nunca espera o disco.
                _state.value = _state.value.copy(tokens = next)
                guarded(Unit) { phraseRepository.save(next) }
            }
        }
    }

    /** Uma falha de armazenamento não pode interromper a comunicação (e a frase não é registrada em log). */
    private suspend fun <T> guarded(fallback: T, block: suspend () -> T): T = try {
        block()
    } catch (cancel: CancellationException) {
        throw cancel
    } catch (_: Exception) {
        fallback
    }
}
