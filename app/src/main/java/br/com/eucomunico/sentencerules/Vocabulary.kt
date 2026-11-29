package br.com.eucomunico.sentencerules

import br.com.eucomunico.domain.model.CommunicationCard
import br.com.eucomunico.domain.model.SemanticType

/** Palavra que o sistema pode propor: de ligação ou um cartão da biblioteca. */
data class SuggestedWord(
    val visibleText: String,
    val spokenText: String,
    val imageReference: String?,
    val semanticType: SemanticType,
    val cardId: String? = null,
)

/** Palavras de ligação, verbos e expressões oferecidos como sugestão. Tudo fica no aparelho. */
object SuggestedWords {
    val QUERO = SuggestedWord("Quero", "quero", "pic:quero", SemanticType.WANT, "card.respostas.quero")
    val COM = link("Com", "com")

    val PRECISO = link("Preciso", "preciso")
    val PRECISO_DE = link("Preciso de", "preciso")
    val ESTOU = link("Estou", "estou")
    val ESTOU_COM = link("Estou com", "estou")
    val VOU = link("Vou", "vou")
    val GOSTO_DE = SuggestedWord("Gosto de", "gosto de", "pic:gosto", SemanticType.LIKE)
    val E = link("E", "e")
    val POR_FAVOR = link("Por favor", "por_favor")
    val FICAR = link("Ficar", "em")
    val FICAR_COM = link("Ficar com", "com")
    val IR_AO = link("Ir ao", "vou")
    val QUERO_IR_AO = SuggestedWord("Quero ir ao", "quero ir ao", "pic:quero", SemanticType.WANT)
    val PRECISO_IR_AO = link("Preciso ir ao", "preciso")

    internal fun link(text: String, picture: String) =
        SuggestedWord(text, text.lowercase(), "pic:$picture", SemanticType.CONNECTOR)
}

/** Gênero usado somente para escolher entre "no" e "na", "do" e "da". */
internal enum class Gender { MASCULINE, FEMININE, NONE }

/** Preposições que concordam com a palavra seguinte. */
internal object Prepositions {
    // Só os cartões originais têm gênero conhecido; os demais usam a forma sem artigo.
    private val genders = mapOf(
        "card.pessoas.mamae" to Gender.FEMININE,
        "card.pessoas.irma" to Gender.FEMININE,
        "card.pessoas.avo_f" to Gender.FEMININE,
        "card.pessoas.papai" to Gender.MASCULINE,
        "card.pessoas.irmao" to Gender.MASCULINE,
        "card.pessoas.avo_m" to Gender.MASCULINE,
        "card.lugares.escola" to Gender.FEMININE,
        "card.lugares.clinica" to Gender.FEMININE,
        "card.lugares.parque" to Gender.MASCULINE,
    )

    private fun gender(cardId: String?, word: String): Gender {
        val original = genders[cardId] ?: return Gender.NONE
        // O responsável pode ter renomeado o cartão: aí o gênero deixa de ser conhecido.
        val seedName = SEED_NAMES[cardId]
        return if (seedName.equals(word.trim(), ignoreCase = true)) original else Gender.NONE
    }

    private val SEED_NAMES = mapOf(
        "card.pessoas.mamae" to "Mamãe",
        "card.pessoas.irma" to "Irmã",
        "card.pessoas.avo_f" to "Avó",
        "card.pessoas.papai" to "Papai",
        "card.pessoas.irmao" to "Irmão",
        "card.pessoas.avo_m" to "Avô",
        "card.lugares.escola" to "Escola",
        "card.lugares.clinica" to "Clínica",
        "card.lugares.parque" to "Parque",
    )

    private fun choose(cardId: String?, word: String, none: String, masculine: String, feminine: String) =
        when (gender(cardId, word)) {
            Gender.MASCULINE -> masculine
            Gender.FEMININE -> feminine
            Gender.NONE -> none
        }

    fun at(cardId: String?, word: String) =
        SuggestedWords.link(choose(cardId, word, "Em", "No", "Na"), "em")

    fun to(cardId: String?, word: String) =
        SuggestedWords.link(choose(cardId, word, "Para", "Para o", "Para a"), "para")

    fun of(cardId: String?, word: String) =
        SuggestedWords.link(choose(cardId, word, "De", "Do", "Da"), "de")

    fun nearTo(cardId: String?, word: String) =
        SuggestedWords.link(choose(cardId, word, "Perto de", "Perto do", "Perto da"), "em")

    fun amAt(cardId: String?, word: String) =
        SuggestedWords.link(choose(cardId, word, "Estou em", "Estou no", "Estou na"), "estou")

    fun goingTo(cardId: String?, word: String) =
        SuggestedWords.link(choose(cardId, word, "Vou para", "Vou para o", "Vou para a"), "vou")

    fun goTo(cardId: String?, word: String) =
        SuggestedWords.link(choose(cardId, word, "Ir para", "Ir para o", "Ir para a"), "vou")
}

/** Palavra proposta a partir de um cartão, com a imagem e o texto que o responsável definiu. */
internal fun CommunicationCard.asSuggestedWord() =
    SuggestedWord(label, spokenText, imageReference, semanticType, id)
