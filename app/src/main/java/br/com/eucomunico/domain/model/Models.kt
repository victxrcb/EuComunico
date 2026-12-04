package br.com.eucomunico.domain.model

/**
 * Papel de uma palavra na frase. É usado somente pelo motor de regras para decidir se pode
 * sugerir palavras de ligação.
 */
enum class SemanticType(val displayName: String) {
    SELF("Eu"),
    PERSON("Pessoa"),
    FEELING("Sentimento"),
    NEED("Necessidade ou objeto"),
    ACTION("Ação"),
    MOVEMENT_ACTION("Ação de deslocamento (ir a algum lugar)"),
    SENSITIVE_ACTION("Ação sem sugestões"),
    PLACE("Lugar"),
    YES("Sim"),
    NEGATION("Negação (não, não quero)"),
    WANT("Quero"),
    LIKE("Gosto"),
    CONNECTOR("Palavra de ligação"),
    OTHER("Outra palavra"),
}

data class Category(
    val id: String,
    val name: String,
    val icon: String,
    val displayOrder: Int,
    val enabled: Boolean = true,
    val isBuiltIn: Boolean = false,
)

data class CommunicationCard(
    val id: String,
    val categoryId: String,
    val label: String,
    val spokenText: String,
    /** "pic:nome" para pictograma incluído no app ou "file:nome.jpg" para foto privada. */
    val imageReference: String,
    val displayOrder: Int,
    val enabled: Boolean = true,
    val isBuiltIn: Boolean = false,
    val semanticType: SemanticType = SemanticType.OTHER,
)

/**
 * De onde veio a palavra.
 *
 * - [USER]: cartão escolhido pela criança.
 * - [SUGGESTION]: palavra de ligação entre duas outras; sai junto se uma delas sair.
 * - [PICKED]: próxima palavra que a criança tocou nas sugestões; vale como escolha dela e
 *   nunca é removida sozinha.
 */
enum class TokenOrigin { USER, SUGGESTION, PICKED }

/**
 * Uma palavra da frase. Guarda uma cópia do texto e da imagem para que a frase continue
 * válida mesmo se o cartão for editado ou excluído depois.
 */
data class PhraseToken(
    val id: Long,
    val cardId: String?,
    val visibleText: String,
    val spokenText: String,
    val imageReference: String?,
    val semanticType: SemanticType,
    val origin: TokenOrigin,
    val insertionOrder: Long,
    val ruleId: String? = null,
    /** Escolhas da criança das quais uma sugestão depende. Vazio para escolhas da criança. */
    val anchorIds: List<Long> = emptyList(),
) {
    /** Ligação que depende das palavras vizinhas. */
    val isSuggestion: Boolean get() = origin == TokenOrigin.SUGGESTION

    /** Veio de uma sugestão: é mostrada em destaque. */
    val fromSuggestion: Boolean get() = origin != TokenOrigin.USER
}

enum class CardSize(val displayName: String) {
    SMALL("Pequeno"),
    MEDIUM("Médio"),
    LARGE("Grande"),
}

/** Quantidade aproximada de opções exibidas por vez (cartões por página). */
enum class GridDensity(val displayName: String, val cardsPerPage: Int) {
    FEW("Poucas (4)", 4),
    MEDIUM("Médias (9)", 9),
    MANY("Muitas (16)", 16),
}

/** Faixa etária informada pelo responsável. É só um registro: não muda a tela. */
enum class AgeRange(val displayName: String) {
    NOT_INFORMED("Não informada"),
    UP_TO_3("Até 3 anos"),
    FROM_4_TO_6("4 a 6 anos"),
    FROM_7_TO_9("7 a 9 anos"),
    FROM_10("10 anos ou mais"),
}

/** Nível de leitura ou de fala, do menor para o maior (a ordem é usada na comparação). */
enum class SkillLevel(val displayName: String) {
    INITIAL("Inicial"),
    BASIC("Básico"),
    INTERMEDIATE("Intermediário"),
    ADVANCED("Avançado"),
}

data class AppSettings(
    val cardSize: CardSize = CardSize.MEDIUM,
    val gridDensity: GridDensity = GridDensity.MEDIUM,
    val speechRate: Float = DEFAULT_SPEECH_RATE,
    val selectedVoice: String? = null,
    val automaticSuggestionsEnabled: Boolean = true,
    /** Palavras oferecidas para completar a frase, que só entram se tocadas. */
    val suggestionBarEnabled: Boolean = true,
    val guardianPinHash: String? = null,
    val selectionSoundEnabled: Boolean = false,
    val clearPhraseOnStart: Boolean = false,
    val ageRange: AgeRange = AgeRange.NOT_INFORMED,
    val readingLevel: SkillLevel = SkillLevel.INTERMEDIATE,
    val speechLevel: SkillLevel = SkillLevel.INTERMEDIATE,
    /** Escolha manual do responsável; nula segue a sugestão dos níveis. */
    val simplePanelChoice: Boolean? = null,
    /** A apresentação do primeiro acesso já foi fechada. */
    val welcomeSeen: Boolean = false,
) {
    /**
     * Sugere o painel simples quando um nível está abaixo de Intermediário e o outro não é
     * Avançado.
     */
    val simplePanelSuggested: Boolean
        get() = minOf(readingLevel, speechLevel) < SkillLevel.INTERMEDIATE &&
            maxOf(readingLevel, speechLevel) < SkillLevel.ADVANCED

    /** Sem montagem de frase: cada toque em um cartão fala a palavra. */
    val cardsOnlyMode: Boolean get() = simplePanelChoice ?: simplePanelSuggested

    companion object {
        const val DEFAULT_SPEECH_RATE = 0.9f
        const val MIN_SPEECH_RATE = 0.5f
        const val MAX_SPEECH_RATE = 1.5f
    }
}
