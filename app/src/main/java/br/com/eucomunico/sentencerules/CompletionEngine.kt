package br.com.eucomunico.sentencerules

import br.com.eucomunico.domain.model.CommunicationCard
import br.com.eucomunico.domain.model.PhraseToken
import br.com.eucomunico.domain.model.SemanticType

/**
 * Sugestão oferecida à criança. Só entra na frase se for tocada.
 *
 * @param beforeTokenId palavra antes da qual a sugestão entra; nulo acrescenta ao final.
 * @param anchorIds numa ligação, as duas palavras vizinhas; no final, a última palavra
 *   (vazio se a frase está vazia).
 */
data class Completion(
    val ruleId: String,
    val word: SuggestedWord,
    val beforeTokenId: Long? = null,
    val anchorIds: List<Long> = emptyList(),
    val previousText: String? = null,
    val nextText: String? = null,
)

/**
 * Ajuda a completar a frase, de forma determinística e offline. Faz dois tipos de proposta:
 * uma palavra de ligação **entre** duas escolhas, ou uma **próxima palavra** no final.
 * Não altera a frase: quem decide é a criança.
 */
class CompletionEngine(
    private val negation: SentenceRuleEngine = SentenceRuleEngine(),
) {
    /** Lista curta para a barra de sugestões: primeiro as ligações, depois as próximas palavras. */
    fun suggestions(
        tokens: List<PhraseToken>,
        cards: List<CommunicationCard>,
        limit: Int,
    ): List<Completion> {
        val links = between(tokens).take(MAX_LINKS_IN_BAR)
        return (links + next(tokens, cards)).take(limit)
    }

    /**
     * Ligações possíveis entre palavras vizinhas, das mais recentes para as mais antigas.
     * Nenhuma é oferecida quando há negação: uma palavra no meio poderia inverter o sentido.
     */
    fun between(tokens: List<PhraseToken>): List<Completion> {
        if (negation.isBlocked(tokens)) return emptyList()
        return (1 until tokens.size)
            .sortedByDescending {
                maxOf(tokens[it - 1].insertionOrder, tokens[it].insertionOrder)
            }
            .flatMap { index ->
                val previous = tokens[index - 1]
                val current = tokens[index]
                if (previous.isSuggestion || current.isSuggestion) return@flatMap emptyList()
                linkWords(previous, current).map { link(it, previous, current) }
            }
    }

    /** Palavras que costumam continuar a frase a partir da última. */
    fun next(tokens: List<PhraseToken>, cards: List<CommunicationCard>): List<Completion> {
        val last = tokens.lastOrNull()
        val context = if (last == null) "inicio" else contextOf(last)
        val inPhrase = tokens.mapNotNull { it.cardId }.toSet()
        return candidates(tokens)
            .flatMap { candidate -> candidate.resolve(cards, inPhrase) }
            .distinctBy { it.visibleText }
            .filterNot { it.spokenText.equals(last?.spokenText, ignoreCase = true) }
            .map {
                Completion(
                    ruleId = "proxima-$context",
                    word = it,
                    anchorIds = listOfNotNull(last?.id),
                    previousText = last?.visibleText,
                )
            }
    }

    /** Tudo o que pode ser acrescentado junto da palavra [tokenId] ("Ver sugestões"). */
    fun around(
        tokens: List<PhraseToken>,
        tokenId: Long,
        cards: List<CommunicationCard>,
    ): List<Completion> {
        val links = between(tokens).filter { tokenId in it.anchorIds }
        val after = if (tokens.lastOrNull()?.id == tokenId) next(tokens, cards) else emptyList()
        return links + after
    }

    /** Outras palavras que podem ocupar o lugar de uma sugestão já presente na frase. */
    fun replacements(
        tokens: List<PhraseToken>,
        tokenId: Long,
        cards: List<CommunicationCard>,
    ): List<Completion> {
        val index = tokens.indexOfFirst { it.id == tokenId }
        if (index < 0) return emptyList()
        val target = tokens[index]
        if (!target.fromSuggestion) return emptyList()
        val options = if (target.isSuggestion) {
            val previous = tokens.getOrNull(index - 1)
            val following = tokens.getOrNull(index + 1)
            if (previous == null || following == null || negation.isBlocked(tokens)) emptyList()
            else linkWords(previous, following).map { link(it, previous, following) }
        } else {
            next(tokens.subList(0, index), cards)
        }
        return options.filterNot {
            it.word.visibleText.equals(target.visibleText, ignoreCase = true)
        }
    }

    private fun link(word: SuggestedWord, previous: PhraseToken, current: PhraseToken) = Completion(
        ruleId = "ligacao-${contextOf(previous)}-${contextOf(current)}",
        word = word,
        beforeTokenId = current.id,
        anchorIds = listOf(previous.id, current.id),
        previousText = previous.visibleText,
        nextText = current.visibleText,
    )

    private fun contextOf(token: PhraseToken) = token.semanticType.name.lowercase()

    /** Palavras que ligam [a] a [b], da mais provável para a menos provável. */
    private fun linkWords(a: PhraseToken, b: PhraseToken): List<SuggestedWord> {
        val from = a.semanticType
        val to = b.semanticType
        val spoken = a.spokenText.trim().lowercase()
        val place = b.cardId to b.visibleText
        val action = to == SemanticType.ACTION || to == SemanticType.MOVEMENT_ACTION
        return with(SuggestedWords) {
            when {
                from == SemanticType.SELF && action ->
                    listOf(QUERO, VOU, PRECISO, GOSTO_DE)
                from == SemanticType.SELF && to == SemanticType.NEED -> when (b.cardId) {
                    "card.necessidades.banheiro" -> listOf(QUERO_IR_AO, PRECISO_IR_AO)
                    in FELT_NEEDS -> listOf(ESTOU_COM)
                    else -> listOf(QUERO, PRECISO_DE)
                }
                from == SemanticType.SELF && to == SemanticType.FEELING -> listOf(ESTOU)
                from == SemanticType.SELF && to == SemanticType.PLACE -> listOf(
                    Prepositions.amAt(place.first, place.second),
                    Prepositions.goingTo(place.first, place.second),
                )
                from == SemanticType.WANT && to == SemanticType.PLACE ->
                    listOf(Prepositions.goTo(place.first, place.second))
                from == SemanticType.WANT && b.cardId == "card.necessidades.banheiro" ->
                    listOf(IR_AO)
                from == SemanticType.WANT && to == SemanticType.PERSON -> listOf(FICAR_COM)
                from == SemanticType.WANT && to == SemanticType.FEELING -> listOf(FICAR)
                from == SemanticType.MOVEMENT_ACTION && to == SemanticType.PERSON ->
                    listOf(COM, Prepositions.nearTo(b.cardId, b.visibleText))
                from == SemanticType.ACTION && to == SemanticType.PERSON -> listOf(COM)
                from == SemanticType.MOVEMENT_ACTION && to == SemanticType.PLACE -> listOf(
                    Prepositions.at(place.first, place.second),
                    Prepositions.to(place.first, place.second),
                )
                from == SemanticType.ACTION && to == SemanticType.PLACE ->
                    listOf(Prepositions.at(place.first, place.second))
                from == SemanticType.CONNECTOR && spoken == "vou" && to == SemanticType.PLACE ->
                    listOf(Prepositions.to(place.first, place.second))
                from == SemanticType.CONNECTOR && spoken == "estou" && to == SemanticType.PLACE ->
                    listOf(Prepositions.at(place.first, place.second))
                from == SemanticType.LIKE && spoken == "gosto" && to in LIKEABLE ->
                    listOf(Prepositions.of(b.cardId, b.visibleText))
                from == to && to in JOINABLE -> listOf(E)
                else -> emptyList()
            }
        }
    }

    private sealed interface Candidate {
        data class Link(val word: SuggestedWord) : Candidate
        data class Card(val key: String) : Candidate
        data class AllOf(val type: SemanticType) : Candidate

        fun resolve(cards: List<CommunicationCard>, inPhrase: Set<String>): List<SuggestedWord> =
            when (this) {
                is Link -> listOf(word)
                // Cartões desativados pelo responsável não são sugeridos.
                is Card -> cards.filter { it.id.substringAfterLast('.') == key && it.isBuiltIn }
                    .map { it.asSuggestedWord() }
                // Os cartões criados pelo responsável vêm primeiro: são os mais pessoais.
                is AllOf -> cards.filter { it.semanticType == type && it.id !in inPhrase }
                    .sortedBy { it.isBuiltIn }
                    .map { it.asSuggestedWord() }
            }
    }

    private fun candidates(tokens: List<PhraseToken>): List<Candidate> {
        val last = tokens.lastOrNull()
            ?: return cards("eu", "quero", "sim", "nao")
        val spoken = last.spokenText.trim().lowercase()
        val beforeLast = tokens.getOrNull(tokens.lastIndex - 1)
        return with(SuggestedWords) {
            when (last.semanticType) {
                SemanticType.SELF ->
                    cards("quero", "nao_quero") + links(ESTOU, VOU) + cards("gosto")
                SemanticType.WANT -> when {
                    spoken.endsWith(" ao") -> cards("banheiro")
                    spoken.startsWith("preciso") ->
                        cards("agua", "comida", "ajuda", "descanso")
                    else -> cards("brincar", "agua", "comer", "passear", "comida", "ajuda")
                }
                SemanticType.NEGATION -> when (spoken) {
                    "não" -> cards("quero", "gosto")
                    "não quero" -> cards("brincar", "comer", "beber", "dormir", "estudar", "passear")
                    "não gosto" -> links(Prepositions.of(null, ""))
                    else -> emptyList()
                }
                SemanticType.LIKE -> {
                    val activities = cards("brincar", "passear", "comer", "assistir")
                    if (spoken.endsWith(" de")) activities
                    else links(Prepositions.of(null, "")) + activities
                }
                SemanticType.FEELING -> links(E)
                SemanticType.NEED -> links(POR_FAVOR, E)
                SemanticType.PERSON -> links(E, POR_FAVOR)
                SemanticType.PLACE -> links(COM, E, POR_FAVOR)
                SemanticType.YES -> cards("quero") + links(POR_FAVOR)
                SemanticType.MOVEMENT_ACTION ->
                    links(COM) + cards("parque", "escola", "casa", "clinica")
                SemanticType.ACTION -> when (last.cardId) {
                    "card.acoes.beber" -> cards("agua") + links(COM)
                    "card.acoes.comer" -> cards("comida") + links(COM)
                    else -> links(COM) + cards("casa", "escola", "parque")
                }
                // "Parar" pode ser um protesto ou um pedido urgente: nada é sugerido.
                SemanticType.SENSITIVE_ACTION -> emptyList()
                SemanticType.OTHER -> links(E, COM, POR_FAVOR)
                SemanticType.CONNECTOR -> afterConnector(spoken, beforeLast)
            }
        }
    }

    private fun afterConnector(spoken: String, before: PhraseToken?): List<Candidate> = when {
        spoken == "estou" ->
            cards("feliz", "triste", "bravo", "calmo", "medo") + links(SuggestedWords.COM)
        spoken == "estou com" || (spoken == "com" && before?.spokenText == "estou") ->
            cards("sono", "dor", "frio", "calor")
        spoken.endsWith("com") -> listOf(Candidate.AllOf(SemanticType.PERSON))
        spoken == "vou" -> cards("passear", "brincar", "parque", "escola", "casa", "dormir")
        spoken == "preciso" -> cards("ajuda", "agua", "descanso", "dormir")
        spoken == "preciso de" -> cards("ajuda", "agua", "comida", "descanso")
        spoken.endsWith(" ao") -> cards("banheiro")
        spoken == "ficar" -> cards("calmo", "feliz")
        spoken == "e" -> before?.let { listOf(Candidate.AllOf(it.semanticType)) }.orEmpty()
        spoken.startsWith("para") || spoken.startsWith("vou para") ||
            spoken.startsWith("ir para") || spoken in setOf("em", "no", "na") ||
            spoken.startsWith("estou ") ->
            listOf(Candidate.AllOf(SemanticType.PLACE))
        spoken in setOf("de", "do", "da") ->
            cards("brincar", "passear", "comer", "assistir", "agua")
        else -> emptyList()
    }

    private fun cards(vararg keys: String): List<Candidate> = keys.map { Candidate.Card(it) }

    private fun links(vararg words: SuggestedWord): List<Candidate> =
        words.map { Candidate.Link(it) }

    private companion object {
        const val MAX_LINKS_IN_BAR = 2

        /** Necessidades que se sentem: "estou com sono", e não "quero sono". */
        val FELT_NEEDS = setOf(
            "card.necessidades.sono",
            "card.necessidades.dor",
            "card.necessidades.frio",
            "card.necessidades.calor",
        )
        val LIKEABLE = setOf(
            SemanticType.ACTION, SemanticType.MOVEMENT_ACTION, SemanticType.PERSON,
            SemanticType.PLACE, SemanticType.NEED,
        )
        val JOINABLE = setOf(SemanticType.PERSON, SemanticType.NEED, SemanticType.FEELING)
    }
}
