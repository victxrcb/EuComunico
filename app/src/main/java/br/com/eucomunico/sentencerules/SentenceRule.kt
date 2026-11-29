package br.com.eucomunico.sentencerules

import br.com.eucomunico.domain.model.PhraseToken
import br.com.eucomunico.domain.model.SemanticType

/**
 * Regra declarativa: quando a criança escolhe uma palavra de um dos tipos [current] logo depois
 * de uma palavra de um dos tipos [previous], propõe [word] entre as duas.
 *
 * @param requiresEarlierAnyOf se não for vazio, exige que exista antes de `previous` (ou nele
 *   próprio) uma palavra escolhida pela criança de um desses tipos.
 */
data class SentenceRule(
    val id: String,
    val previous: Set<SemanticType>,
    val current: Set<SemanticType>,
    val word: SuggestedWord,
    val requiresEarlierAnyOf: Set<SemanticType> = emptySet(),
)

object DefaultSentenceRules {
    /** EU + ação → "quero" entre os dois. */
    val SELF_ACTION_WANT = SentenceRule(
        id = "eu-acao-quero",
        previous = setOf(SemanticType.SELF),
        current = setOf(SemanticType.ACTION, SemanticType.MOVEMENT_ACTION),
        word = SuggestedWords.QUERO,
    )

    /**
     * Ação de deslocamento + pessoa → "com" antes da pessoa. Exige "eu" ou "quero" antes,
     * porque "passear papai" pode significar que quem passeia é o papai.
     */
    val MOVEMENT_PERSON_WITH = SentenceRule(
        id = "deslocamento-pessoa-com",
        previous = setOf(SemanticType.MOVEMENT_ACTION),
        current = setOf(SemanticType.PERSON),
        word = SuggestedWords.COM,
        requiresEarlierAnyOf = setOf(SemanticType.SELF, SemanticType.WANT),
    )

    val all: List<SentenceRule> = listOf(SELF_ACTION_WANT, MOVEMENT_PERSON_WITH)

    /**
     * Se a criança escolheu qualquer uma destas palavras, nenhuma sugestão é feita: inserir
     * "quero" ou "com" perto de uma negação pode inverter o sentido da mensagem.
     */
    val blockingTypes: Set<SemanticType> = setOf(SemanticType.NEGATION)
}

/** Sugestão automática: inserir [word] imediatamente antes do token [beforeTokenId]. */
data class SuggestionProposal(
    val ruleId: String,
    val word: SuggestedWord,
    val beforeTokenId: Long,
    val anchorIds: List<Long>,
)

/** Identifica negação mesmo em cartões criados pelo responsável com outro tipo. */
internal fun PhraseToken.looksNegative(): Boolean {
    val words = spokenText.lowercase().split(Regex("[^\\p{L}]+")) +
        visibleText.lowercase().split(Regex("[^\\p{L}]+"))
    return words.any { it in setOf("não", "nao", "nunca", "nem", "nada", "ninguém", "sem", "jamais") }
}
