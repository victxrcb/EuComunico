package br.com.eucomunico.sentencerules

import br.com.eucomunico.data.SeedContent
import br.com.eucomunico.domain.model.PhraseToken
import br.com.eucomunico.domain.model.SemanticType
import br.com.eucomunico.domain.model.TokenOrigin
import br.com.eucomunico.domain.phrase.PhraseComposer
import br.com.eucomunico.domain.phrase.toSpokenSentence
import br.com.eucomunico.testing.seedCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Sugestões para completar a frase: JVM pura, sem Android e sem rede. */
class CompletionEngineTest {

    private val composer = PhraseComposer()
    private val engine = CompletionEngine()
    private val cards = SeedContent.cards

    private fun compose(vararg keys: String, automatic: Boolean = false): List<PhraseToken> =
        keys.fold(emptyList()) { tokens, key ->
            composer.addCard(tokens, seedCard(key), automatic)
        }

    private fun links(vararg keys: String) =
        engine.between(compose(*keys)).map { it.word.visibleText }

    private fun nextWords(tokens: List<PhraseToken>) =
        engine.next(tokens, cards).map { it.word.visibleText }

    private fun List<PhraseToken>.pick(word: String, automatic: Boolean = false) =
        composer.accept(
            this,
            engine.next(this, cards).first { it.word.visibleText == word },
            automatic,
        )

    private fun List<PhraseToken>.link(word: String) = composer.accept(
        this,
        engine.between(this).first { it.word.visibleText == word },
        false,
    )

    private fun List<PhraseToken>.words() = map { it.visibleText }

    @Test
    fun `eu agua oferece quero e preciso de entre as palavras`() {
        assertEquals(listOf("Quero", "Preciso de"), links("eu", "agua"))
        val result = compose("eu", "agua").link("Quero")

        assertEquals("eu quero água", result.toSpokenSentence())
        assertEquals(TokenOrigin.SUGGESTION, result[1].origin)
    }

    @Test
    fun `necessidades sentidas usam estou com`() {
        listOf("dor", "sono", "frio", "calor").forEach {
            assertEquals(listOf("Estou com"), links("eu", it))
        }
        assertEquals(listOf("Quero ir ao", "Preciso ir ao"), links("eu", "banheiro"))
        assertEquals(listOf("Estou"), links("eu", "triste"))
    }

    @Test
    fun `preposicao concorda com o lugar`() {
        assertEquals("No", links("passear", "parque").first())
        assertEquals("Na", links("passear", "escola").first())
        assertEquals("Em", links("passear", "casa").first())
        assertEquals(listOf("Do"), links("gosto", "papai"))
        assertEquals(listOf("Da"), links("gosto", "mamae"))
    }

    @Test
    fun `cartao renomeado perde o genero conhecido`() {
        val renamed = seedCard("escola").copy(label = "Colégio", spokenText = "colégio")
        val tokens = composer.addCard(compose("passear"), renamed, false)

        assertEquals("Em", engine.between(tokens).first().word.visibleText)
    }

    @Test
    fun `monta uma frase inteira so tocando nas sugestoes`() {
        val result = emptyList<PhraseToken>()
            .pick("Eu").pick("Quero").pick("Passear").pick("Parque")
            .link("No")

        assertEquals("eu quero passear no parque", result.toSpokenSentence())
    }

    @Test
    fun `continuacoes dependem da ultima palavra`() {
        assertEquals(listOf("Eu", "Quero", "Sim", "Não"), nextWords(emptyList()))
        assertTrue(
            nextWords(compose("eu")).containsAll(listOf("Quero", "Não quero", "Estou", "Vou")),
        )
        assertTrue(nextWords(compose("eu", "quero")).containsAll(listOf("Brincar", "Água")))
        val estou = compose("eu").pick("Estou")
        assertTrue(nextWords(estou).containsAll(listOf("Feliz", "Triste", "Com")))
        assertEquals(listOf("Sono", "Dor", "Frio", "Calor"), nextWords(estou.pick("Com")))
    }

    @Test
    fun `parar nao recebe sugestao nenhuma`() {
        assertTrue(nextWords(compose("eu", "parar")).isEmpty())
        assertTrue(links("eu", "parar").isEmpty())
    }

    @Test
    fun `com negacao nada e proposto no meio da frase`() {
        listOf("nao", "nao_quero", "nao_gosto").forEach {
            assertTrue(engine.between(compose("eu", "agua", it)).isEmpty())
        }
        // Continuar no final é permitido: a criança decide.
        assertEquals(listOf("Quero", "Gosto"), nextWords(compose("eu", "nao")))
        val result = compose("eu", "nao").pick("Quero", automatic = true).pick("Brincar", true)
        assertEquals("eu não quero brincar", result.toSpokenSentence())
    }

    @Test
    fun `ligacao antiga e recusada se uma negacao entrou depois`() {
        val tokens = compose("eu", "agua")
        val link = engine.between(tokens).first()
        val negated = composer.addCard(tokens, seedCard("nao"), false)

        assertEquals(negated, composer.accept(negated, link, false))
    }

    @Test
    fun `sugestao antiga nao e aplicada duas vezes`() {
        val tokens = compose("eu")
        val completion = engine.next(tokens, cards).first()
        val once = composer.accept(tokens, completion, false)

        assertEquals(once, composer.accept(once, completion, false))
    }

    @Test
    fun `palavra escolhida na barra nunca e removida sozinha`() {
        val tokens = compose("eu").pick("Quero").pick("Brincar")
        assertTrue(tokens.drop(1).all { it.origin == TokenOrigin.PICKED })

        val negated = composer.addCard(tokens, seedCard("nao"), true)
        assertEquals(listOf("Eu", "Quero", "Brincar", "Não"), negated.words())

        val withoutFirst = composer.remove(tokens, tokens.first().id)
        assertEquals(listOf("Quero", "Brincar"), withoutFirst.words())
    }

    @Test
    fun `palavra escolhida na barra tambem recebe a sugestao automatica`() {
        val result = compose("eu", "quero", automatic = true)
            .pick("Passear", automatic = true)
        val withMom = composer.addCard(result, seedCard("mamae"), true)

        assertEquals("eu quero passear com mamãe", withMom.toSpokenSentence())
    }

    @Test
    fun `troca a sugestao automatica mantendo o lugar`() {
        val tokens = compose("eu", "brincar", automatic = true)
        val suggestion = tokens[1]
        val options = engine.replacements(tokens, suggestion.id, cards)
        assertEquals(listOf("Vou", "Preciso", "Gosto de"), options.map { it.word.visibleText })

        val result = composer.replace(tokens, suggestion.id, options.first())

        assertEquals("eu vou brincar", result.toSpokenSentence())
        assertEquals(suggestion.insertionOrder, result[1].insertionOrder)
        assertTrue(result[1].isSuggestion)
        // A ligação continua dependendo das vizinhas.
        assertEquals(listOf("Eu"), composer.remove(result, result.last().id).words())
    }

    @Test
    fun `troca de palavra escolhida na barra retira as ligacoes que dependiam dela`() {
        val tokens = compose("eu").pick("Quero").pick("Passear")
            .let { composer.addCard(it, seedCard("mamae"), true) }
        assertEquals(listOf("Eu", "Quero", "Passear", "Com", "Mamãe"), tokens.words())

        val walk = tokens[2]
        val option = engine.replacements(tokens, walk.id, cards)
            .first { it.word.visibleText == "Brincar" }
        val result = composer.replace(tokens, walk.id, option)

        assertEquals(listOf("Eu", "Quero", "Brincar", "Mamãe"), result.words())
    }

    @Test
    fun `cartao da crianca nao pode ser trocado`() {
        val tokens = compose("eu", "agua")
        assertTrue(engine.replacements(tokens, tokens.first().id, cards).isEmpty())
    }

    @Test
    fun `so sugere cartoes disponiveis e prioriza os do responsavel`() {
        val aunt = seedCard("mamae").copy(
            id = "custom", label = "Tia Ana", spokenText = "tia Ana", isBuiltIn = false,
            displayOrder = 99,
        )
        val tokens = compose("eu").pick("Estou")
        val withoutFeelings = cards.filterNot { it.semanticType == SemanticType.FEELING }
        assertEquals(
            listOf("Com"),
            engine.next(tokens, withoutFeelings).map { it.word.visibleText },
        )

        val andPeople = compose("papai").pick("E")
        assertEquals(
            "Tia Ana",
            engine.next(andPeople, cards + aunt).first().word.visibleText,
        )
    }

    @Test
    fun `nenhuma sugestao remove ou reordena o que ja estava na frase`() {
        val keys = cards.map { it.id.substringAfterLast('.') }
        for (a in keys) for (b in keys) {
            val tokens = compose(a, b, automatic = true)
            engine.suggestions(tokens, cards, 6).forEach { completion ->
                val result = composer.accept(tokens, completion, true)
                assertTrue("$a $b ${completion.word.visibleText}", result.size > tokens.size)
                assertEquals(tokens, result.filter { it in tokens })
            }
        }
    }

    @Test
    fun `barra mostra no maximo o limite e comeca pelas ligacoes`() {
        val suggestions = engine.suggestions(compose("eu", "agua"), cards, 3)

        assertEquals(3, suggestions.size)
        assertEquals(
            listOf("Quero", "Preciso de"),
            suggestions.filter { it.beforeTokenId != null }.map { it.word.visibleText },
        )
    }
}
