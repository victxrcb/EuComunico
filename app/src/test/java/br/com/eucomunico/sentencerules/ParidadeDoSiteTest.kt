package br.com.eucomunico.sentencerules

import br.com.eucomunico.data.SeedContent
import br.com.eucomunico.domain.model.PhraseToken
import br.com.eucomunico.domain.phrase.PhraseComposer
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Grava o comportamento das regras do aplicativo para a demonstração do site ser comparada com
 * ele (tools/conferir_motor.js). Só roda com a variável de ambiente CONFERIR_SITE=1.
 */
class ParidadeDoSiteTest {

    private val composer = PhraseComposer()
    private val completions = CompletionEngine()
    private val cards = SeedContent.cards

    @Test
    fun `grava o comportamento das regras`() {
        assumeTrue(System.getenv("CONFERIR_SITE") == "1")
        val lines = mutableListOf<String>()
        fun describe(tokens: List<PhraseToken>) =
            tokens.joinToString(";") { "${it.visibleText}/${it.spokenText}/${it.origin}" } +
                " => " + completions.suggestions(tokens, cards, 6).joinToString(";") {
                    "${it.word.visibleText}/${it.word.spokenText}/${it.beforeTokenId ?: "fim"}"
                }
        fun record(path: String, tokens: List<PhraseToken>) {
            lines += "$path :: ${describe(tokens)}"
        }

        record("", emptyList())
        cards.forEach { first ->
            val one = composer.addCard(emptyList(), first, true)
            record(first.id, one)
            cards.forEach { second ->
                val two = composer.addCard(one, second, true)
                record("${first.id},${second.id}", two)
                // Aceita cada sugestão oferecida e remove cada palavra.
                completions.suggestions(two, cards, 6).forEachIndexed { index, suggestion ->
                    val accepted = composer.accept(two, suggestion, true)
                    record("${first.id},${second.id},s$index", accepted)
                    completions.suggestions(accepted, cards, 6).forEachIndexed { next, again ->
                        record(
                            "${first.id},${second.id},s$index,s$next",
                            composer.accept(accepted, again, true),
                        )
                    }
                }
                two.forEachIndexed { index, token ->
                    record("${first.id},${second.id},r$index", composer.remove(two, token.id))
                }
                record("${first.id},${second.id},a", composer.removeLast(two))
            }
        }
        // Frases de três escolhas, com as pessoas "Eu" e "Mamãe" no início.
        listOf("card.pessoas.eu", "card.pessoas.mamae", "card.respostas.quero").forEach { id ->
            val one = composer.addCard(emptyList(), cards.first { it.id == id }, true)
            cards.forEach { second ->
                val two = composer.addCard(one, second, true)
                cards.forEach { third ->
                    record("$id,${second.id},${third.id}", composer.addCard(two, third, true))
                }
            }
        }
        File("build/paridade-site.txt").writeText(lines.joinToString("\n", postfix = "\n"))
    }
}
