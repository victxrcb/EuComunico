package br.com.eucomunico.sentencerules

import br.com.eucomunico.domain.model.PhraseToken

/**
 * Motor determinístico e offline das sugestões **automáticas**. Apenas propõe inserções: não
 * altera, não remove e não reordena nenhuma palavra da frase.
 */
class SentenceRuleEngine(
    private val rules: List<SentenceRule> = DefaultSentenceRules.all,
) {
    /**
     * Proposta para a palavra [tokenId], escolhida pela criança, em relação à palavra
     * imediatamente anterior na frase. Retorna `null` quando não há regra ou há ambiguidade.
     */
    fun proposalBefore(tokens: List<PhraseToken>, tokenId: Long): SuggestionProposal? {
        val index = tokens.indexOfFirst { it.id == tokenId }
        if (index <= 0) return null
        if (isBlocked(tokens)) return null

        val current = tokens[index]
        val previous = tokens[index - 1]
        if (current.isSuggestion || previous.isSuggestion) return null

        val earlier = tokens.subList(0, index).filterNot { it.isSuggestion }
        val rule = rules.firstOrNull { rule ->
            previous.semanticType in rule.previous &&
                current.semanticType in rule.current &&
                (rule.requiresEarlierAnyOf.isEmpty() ||
                    earlier.any { it.semanticType in rule.requiresEarlierAnyOf })
        } ?: return null

        val required = earlier.lastOrNull { it.semanticType in rule.requiresEarlierAnyOf }
        return SuggestionProposal(
            ruleId = rule.id,
            word = rule.word,
            beforeTokenId = current.id,
            anchorIds = listOfNotNull(required?.id, previous.id, current.id).distinct(),
        )
    }

    /** Verdadeiro se há negação entre as palavras escolhidas pela criança. */
    fun isBlocked(tokens: List<PhraseToken>): Boolean = tokens.any {
        !it.isSuggestion &&
            (it.semanticType in DefaultSentenceRules.blockingTypes || it.looksNegative())
    }
}
