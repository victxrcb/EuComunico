package br.com.eucomunico.sentencerules

import br.com.eucomunico.data.SeedContent
import br.com.eucomunico.domain.model.PhraseToken
import br.com.eucomunico.domain.model.SemanticType
import br.com.eucomunico.domain.phrase.PhraseComposer
import br.com.eucomunico.testing.seedCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Testes puros de JVM: o motor não usa Android, banco nem rede. */
class SentenceRuleEngineTest {

    private val composer = PhraseComposer()

    private fun compose(vararg keys: String): List<PhraseToken> =
        keys.fold(emptyList()) { tokens, key ->
            composer.addCard(tokens, seedCard(key), automaticSuggestions = true)
        }

    /** Sugestões aparecem entre colchetes. */
    private fun render(vararg keys: String): String = compose(*keys).joinToString(" ") {
        if (it.isSuggestion) "[${it.visibleText.uppercase()}]" else it.visibleText.uppercase()
    }

    @Test
    fun `exemplo do requisito`() {
        assertEquals("EU [QUERO] PASSEAR [COM] MAMÃE", render("eu", "passear", "mamae"))
    }

    @Test
    fun `eu seguido de acao sugere quero`() {
        listOf("brincar", "comer", "beber", "dormir", "assistir", "estudar").forEach {
            assertEquals(
                "EU [QUERO] ${seedCard(it).label.uppercase()}",
                render("eu", it),
            )
        }
    }

    @Test
    fun `acao de deslocamento com quero explicito sugere com`() {
        assertEquals("QUERO PASSEAR [COM] PAPAI", render("quero", "passear", "papai"))
    }

    @Test
    fun `passear com pessoa sem sujeito claro nao sugere nada`() {
        assertEquals("PASSEAR PAPAI", render("passear", "papai"))
        assertEquals("MAMÃE PASSEAR PAPAI", render("mamae", "passear", "papai"))
    }

    @Test
    fun `acao comum seguida de pessoa nao sugere com`() {
        assertEquals("EU [QUERO] COMER MAMÃE", render("eu", "comer", "mamae"))
    }

    @Test
    fun `deslocamento seguido de eu nao sugere com`() {
        assertEquals("EU [QUERO] PASSEAR EU", render("eu", "passear", "eu"))
    }

    @Test
    fun `quero seguido de necessidade mantem a ordem`() {
        assertEquals("QUERO ÁGUA", render("quero", "agua"))
        assertEquals("EU QUERO ÁGUA", render("eu", "quero", "agua"))
    }

    @Test
    fun `quero ja escolhido nao e duplicado`() {
        assertEquals("EU QUERO BRINCAR", render("eu", "quero", "brincar"))
    }

    @Test
    fun `nao quero preserva explicitamente a negacao`() {
        assertEquals("NÃO QUERO", render("nao", "quero"))
        assertEquals("EU NÃO QUERO BRINCAR", render("eu", "nao", "quero", "brincar"))
        assertEquals("EU NÃO QUERO PASSEAR PAPAI", render("eu", "nao", "quero", "passear", "papai"))
    }

    @Test
    fun `nenhuma sugestao quando ha qualquer negacao`() {
        listOf("nao", "nao_quero", "nao_gosto").forEach { negation ->
            val before = compose(negation, "eu", "passear", "mamae")
            val after = compose("eu", "passear", "mamae", negation)
            assertTrue(before.none { it.isSuggestion })
            assertTrue(after.none { it.isSuggestion })
            assertEquals(4, before.size)
            assertEquals(4, after.size)
        }
    }

    @Test
    fun `negacao em cartao personalizado de outro tipo tambem bloqueia`() {
        val custom = seedCard("brincar").copy(
            id = "custom", label = "Não brincar", spokenText = "não brincar",
        )
        val tokens = composer.addCard(compose("eu"), custom, automaticSuggestions = true)

        assertEquals(listOf("Eu", "Não brincar"), tokens.map { it.visibleText })
    }

    @Test
    fun `parar nao recebe sugestao`() {
        assertEquals("EU PARAR", render("eu", "parar"))
    }

    @Test
    fun `eu seguido de sentimento ou lugar nao recebe sugestao`() {
        assertEquals("EU TRISTE", render("eu", "triste"))
        assertEquals("EU ESCOLA", render("eu", "escola"))
    }

    @Test
    fun `motor nunca remove reordena ou altera escolhas`() {
        val keys = SeedContent.cards.map { it.id.substringAfterLast('.') }
        // Todas as sequências de três cartões da biblioteca inicial.
        for (a in keys) for (b in keys) for (c in keys) {
            val chosen = compose(a, b, c).filterNot { it.isSuggestion }
            assertEquals(
                listOf(a, b, c).map { seedCard(it).label },
                chosen.map { it.visibleText },
            )
        }
    }

    @Test
    fun `regras vem de dados e podem ser substituidas`() {
        val silent = PhraseComposer(SentenceRuleEngine(rules = emptyList()))
        val tokens = silent.addCard(
            silent.addCard(emptyList(), seedCard("eu"), true), seedCard("passear"), true,
        )
        assertEquals(2, tokens.size)
        assertEquals(SemanticType.MOVEMENT_ACTION, tokens.last().semanticType)
    }
}
