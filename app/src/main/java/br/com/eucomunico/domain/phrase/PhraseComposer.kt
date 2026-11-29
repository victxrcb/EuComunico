package br.com.eucomunico.domain.phrase

import br.com.eucomunico.domain.model.CommunicationCard
import br.com.eucomunico.domain.model.PhraseToken
import br.com.eucomunico.domain.model.SemanticType
import br.com.eucomunico.domain.model.TokenOrigin
import br.com.eucomunico.sentencerules.Completion
import br.com.eucomunico.sentencerules.SentenceRuleEngine
import br.com.eucomunico.sentencerules.SuggestedWord
import br.com.eucomunico.sentencerules.SuggestionProposal
import br.com.eucomunico.sentencerules.looksNegative

/** Operações puras sobre a frase. A ordem da lista é a ordem exibida e falada. */
class PhraseComposer(
    private val engine: SentenceRuleEngine = SentenceRuleEngine(),
) {
    /** Acrescenta a escolha da criança ao final, sem alterar as escolhas anteriores. */
    fun addCard(
        tokens: List<PhraseToken>,
        card: CommunicationCard,
        automaticSuggestions: Boolean,
    ): List<PhraseToken> {
        val order = nextOrder(tokens)
        val added = PhraseToken(
            id = order,
            cardId = card.id,
            visibleText = card.label,
            spokenText = card.spokenText,
            imageReference = card.imageReference,
            semanticType = card.semanticType,
            origin = TokenOrigin.USER,
            insertionOrder = order,
        )
        return append(tokens, added, automaticSuggestions)
    }

    /**
     * Acrescenta uma sugestão que a criança tocou. Se a frase mudou desde que ela foi
     * exibida, nada acontece.
     */
    fun accept(
        tokens: List<PhraseToken>,
        completion: Completion,
        automaticSuggestions: Boolean,
    ): List<PhraseToken> {
        val before = completion.beforeTokenId
        if (before == null) {
            if (listOfNotNull(tokens.lastOrNull()?.id) != completion.anchorIds) return tokens
            val added = token(tokens, completion.word, TokenOrigin.PICKED, completion.ruleId)
            return append(tokens, added, automaticSuggestions)
        }
        val index = tokens.indexOfFirst { it.id == before }
        val neighbours = listOfNotNull(tokens.getOrNull(index - 1)?.id, tokens.getOrNull(index)?.id)
        if (index <= 0 || neighbours != completion.anchorIds || engine.isBlocked(tokens)) {
            return tokens
        }
        return insert(tokens, index, completion.word, completion.ruleId, completion.anchorIds)
    }

    /** Troca uma palavra que veio de sugestão por outra, no mesmo lugar. */
    fun replace(
        tokens: List<PhraseToken>,
        tokenId: Long,
        completion: Completion,
    ): List<PhraseToken> {
        val target = tokens.firstOrNull { it.id == tokenId && it.fromSuggestion } ?: return tokens
        val word = completion.word
        val changed = target.copy(
            cardId = word.cardId,
            visibleText = word.visibleText,
            spokenText = word.spokenText,
            imageReference = word.imageReference,
            semanticType = word.semanticType,
            ruleId = completion.ruleId,
        )
        // Ligações que dependiam da palavra antiga saem junto com ela.
        val result = tokens
            .filterNot { it.isSuggestion && tokenId in it.anchorIds }
            .map { if (it.id == tokenId) changed else it }
        return if (changed.isNegation()) result.filterNot { it.isSuggestion } else result
    }

    /** "APAGAR": desfaz a inserção mais recente, seja escolha ou sugestão. */
    fun removeLast(tokens: List<PhraseToken>): List<PhraseToken> {
        val last = tokens.maxByOrNull { it.insertionOrder } ?: return tokens
        return remove(tokens, last.id)
    }

    /**
     * Remove uma palavra. Se ela for uma escolha da criança, também saem as sugestões que
     * dependiam dela. Nenhuma outra escolha é removida.
     */
    fun remove(tokens: List<PhraseToken>, tokenId: Long): List<PhraseToken> =
        tokens.filterNot { it.id == tokenId || (it.isSuggestion && tokenId in it.anchorIds) }

    /**
     * Muda uma escolha da criança de posição ([delta] -1 para antes, +1 para depois). As
     * sugestões dependiam da ordem anterior e são retiradas. A ordem de inserção não muda,
     * então "APAGAR" continua desfazendo a última inclusão.
     */
    fun move(tokens: List<PhraseToken>, tokenId: Long, delta: Int): List<PhraseToken> {
        val chosen = tokens.filterNot { it.isSuggestion }
        val from = chosen.indexOfFirst { it.id == tokenId }
        val to = from + delta
        if (from < 0 || to !in chosen.indices) return tokens
        return chosen.toMutableList().apply { add(to, removeAt(from)) }
    }

    private fun append(
        tokens: List<PhraseToken>,
        added: PhraseToken,
        automaticSuggestions: Boolean,
    ): List<PhraseToken> {
        // Uma negação torna qualquer ligação anterior ambígua: todas são retiradas.
        val base = if (added.isNegation()) tokens.filterNot { it.isSuggestion } else tokens
        val result = base + added
        if (!automaticSuggestions) return result
        val proposal: SuggestionProposal =
            engine.proposalBefore(result, added.id) ?: return result
        val index = result.indexOfFirst { it.id == proposal.beforeTokenId }
        return insert(result, index, proposal.word, proposal.ruleId, proposal.anchorIds)
    }

    /** Insere uma ligação, sempre marcada como [TokenOrigin.SUGGESTION]. */
    private fun insert(
        tokens: List<PhraseToken>,
        index: Int,
        word: SuggestedWord,
        ruleId: String,
        anchorIds: List<Long>,
    ): List<PhraseToken> {
        val suggestion = token(tokens, word, TokenOrigin.SUGGESTION, ruleId, anchorIds)
        return tokens.toMutableList().apply { add(index, suggestion) }
    }

    private fun token(
        tokens: List<PhraseToken>,
        word: SuggestedWord,
        origin: TokenOrigin,
        ruleId: String,
        anchorIds: List<Long> = emptyList(),
    ): PhraseToken {
        val order = nextOrder(tokens)
        return PhraseToken(
            id = order,
            cardId = word.cardId,
            visibleText = word.visibleText,
            spokenText = word.spokenText,
            imageReference = word.imageReference,
            semanticType = word.semanticType,
            origin = origin,
            insertionOrder = order,
            ruleId = ruleId,
            anchorIds = anchorIds,
        )
    }

    private fun PhraseToken.isNegation() =
        semanticType == SemanticType.NEGATION || looksNegative()

    private fun nextOrder(tokens: List<PhraseToken>): Long =
        (tokens.maxOfOrNull { it.insertionOrder } ?: 0L) + 1L
}

/** Texto enviado ao sintetizador de voz. */
fun List<PhraseToken>.toSpokenSentence(): String =
    map { it.spokenText.trim() }.filter { it.isNotEmpty() }.joinToString(" ")
