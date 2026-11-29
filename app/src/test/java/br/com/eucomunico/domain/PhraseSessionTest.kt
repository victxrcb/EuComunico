package br.com.eucomunico.domain

import br.com.eucomunico.domain.model.AppSettings
import br.com.eucomunico.domain.model.TokenOrigin
import br.com.eucomunico.domain.phrase.PhraseSession
import br.com.eucomunico.domain.phrase.toSpokenSentence
import br.com.eucomunico.sentencerules.CompletionEngine
import br.com.eucomunico.testing.FakePhraseRepository
import br.com.eucomunico.testing.FakeSettingsRepository
import br.com.eucomunico.testing.seedCard
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PhraseSessionTest {

    private val repository = FakePhraseRepository()
    private val settings = FakeSettingsRepository(AppSettings(automaticSuggestionsEnabled = false))

    private fun TestScope.session() = PhraseSession(
        repository, settings, backgroundScope.plus(UnconfinedTestDispatcher(testScheduler)),
    )

    private fun PhraseSession.add(vararg keys: String) = keys.forEach { add(seedCard(it)) }

    private fun PhraseSession.words() = state.value.tokens.map { it.visibleText }

    private suspend fun suggestionsOn() =
        settings.update { it.copy(automaticSuggestionsEnabled = true) }

    @Test
    fun `selecionar cartoes preserva a ordem`() = runTest {
        val session = session()
        session.add("mamae", "agua", "eu", "feliz", "agua")

        assertEquals(listOf("Mamãe", "Água", "Eu", "Feliz", "Água"), session.words())
        assertEquals("mamãe água eu feliz água", session.state.value.tokens.toSpokenSentence())
        assertEquals(5, session.state.value.tokens.map { it.id }.distinct().size)
    }

    @Test
    fun `apagar remove somente o ultimo item`() = runTest {
        val session = session()
        session.add("eu", "agua", "casa")

        session.removeLast()

        assertEquals(listOf("Eu", "Água"), session.words())
    }

    @Test
    fun `apagar em frase vazia nao falha`() = runTest {
        val session = session()
        session.removeLast()
        assertTrue(session.words().isEmpty())
    }

    @Test
    fun `apagar desfaz a ultima insercao mesmo quando a sugestao esta no meio`() = runTest {
        suggestionsOn()
        val session = session()
        session.add("eu", "passear")
        assertEquals(listOf("Eu", "Quero", "Passear"), session.words())

        session.removeLast()
        assertEquals(listOf("Eu", "Passear"), session.words())

        session.removeLast()
        assertEquals(listOf("Eu"), session.words())
    }

    @Test
    fun `remover um cartao intermediario preserva os demais`() = runTest {
        val session = session()
        session.add("eu", "agua", "casa", "feliz")

        session.remove(session.state.value.tokens[1].id)

        assertEquals(listOf("Eu", "Casa", "Feliz"), session.words())
    }

    @Test
    fun `mover reorganiza sem perder escolhas e apagar segue a ordem de inclusao`() = runTest {
        val session = session()
        session.add("agua", "eu", "casa")

        session.move(session.state.value.tokens[1].id, -1)
        assertEquals(listOf("Eu", "Água", "Casa"), session.words())
        assertEquals(session.state.value.tokens, repository.stored)

        session.removeLast()
        assertEquals(listOf("Eu", "Água"), session.words())
    }

    @Test
    fun `mover alem das pontas nao muda nada`() = runTest {
        suggestionsOn()
        val session = session()
        session.add("eu", "brincar")
        val before = session.state.value.tokens

        session.move(before.first().id, -1)
        session.move(before.last().id, +1)

        assertEquals(before, session.state.value.tokens)
    }

    @Test
    fun `mover retira sugestoes sem criar novas`() = runTest {
        suggestionsOn()
        val session = session()
        session.add("eu", "passear", "mamae")

        session.move(session.state.value.tokens.last().id, -1)

        assertEquals(listOf("Eu", "Mamãe", "Passear"), session.words())
    }

    @Test
    fun `limpar tudo zera a composicao e a copia salva`() = runTest {
        val session = session()
        session.add("eu", "agua")

        session.clear()

        assertTrue(session.words().isEmpty())
        assertTrue(repository.stored.isEmpty())
    }

    @Test
    fun `sugestoes sao identificadas como SUGGESTION`() = runTest {
        suggestionsOn()
        val session = session()
        session.add("eu", "passear", "mamae")

        assertEquals(listOf("Eu", "Quero", "Passear", "Com", "Mamãe"), session.words())
        assertEquals(
            listOf(
                TokenOrigin.USER, TokenOrigin.SUGGESTION, TokenOrigin.USER,
                TokenOrigin.SUGGESTION, TokenOrigin.USER,
            ),
            session.state.value.tokens.map { it.origin },
        )
        assertTrue(session.state.value.tokens.filter { it.isSuggestion }.all { it.ruleId != null })
    }

    @Test
    fun `remover uma sugestao nao remove escolhas da crianca`() = runTest {
        suggestionsOn()
        val session = session()
        session.add("eu", "passear", "mamae")

        session.state.value.tokens.filter { it.isSuggestion }.forEach { session.remove(it.id) }

        assertEquals(listOf("Eu", "Passear", "Mamãe"), session.words())
        assertEquals("eu passear mamãe", session.state.value.tokens.toSpokenSentence())
    }

    @Test
    fun `sugestao removida nao volta sozinha`() = runTest {
        suggestionsOn()
        val session = session()
        session.add("eu", "passear")
        session.remove(session.state.value.tokens.single { it.isSuggestion }.id)

        session.add("casa")

        assertEquals(listOf("Eu", "Passear", "Casa"), session.words())
    }

    @Test
    fun `remover a escolha que originou a sugestao retira so a sugestao dependente`() = runTest {
        suggestionsOn()
        val session = session()
        session.add("eu", "passear", "mamae")

        session.remove(session.state.value.tokens.single { it.visibleText == "Mamãe" }.id)
        assertEquals(listOf("Eu", "Quero", "Passear"), session.words())

        session.remove(session.state.value.tokens.single { it.visibleText == "Eu" }.id)
        assertEquals(listOf("Passear"), session.words())
    }

    @Test
    fun `negacao nunca e descartada e retira sugestoes ambiguas`() = runTest {
        suggestionsOn()
        val session = session()
        session.add("eu", "passear", "nao")

        assertEquals(listOf("Eu", "Passear", "Não"), session.words())
        assertTrue(session.state.value.tokens.none { it.isSuggestion })

        session.add("quero", "mamae")
        assertEquals(listOf("Eu", "Passear", "Não", "Quero", "Mamãe"), session.words())
    }

    @Test
    fun `apagar depois de negacao nao ressuscita sugestoes`() = runTest {
        suggestionsOn()
        val session = session()
        session.add("eu", "brincar", "nao")

        session.removeLast()

        assertEquals(listOf("Eu", "Brincar"), session.words())
    }

    @Test
    fun `com sugestoes desligadas nada e acrescentado mas pode ser aceito manualmente`() = runTest {
        val session = session()
        session.add("eu", "passear")
        assertEquals(listOf("Eu", "Passear"), session.words())

        val link = CompletionEngine().between(session.state.value.tokens)
            .first { it.word.visibleText == "Quero" }
        session.accept(link)
        session.accept(link)

        assertEquals(listOf("Eu", "Quero", "Passear"), session.words())
        assertTrue(session.state.value.tokens[1].isSuggestion)
    }

    @Test
    fun `frase e restaurada depois de encerramento inesperado`() = runTest {
        suggestionsOn()
        session().add("eu", "passear")

        val reopened = session()

        assertEquals(listOf("Eu", "Quero", "Passear"), reopened.words())
        reopened.removeLast()
        assertEquals(listOf("Eu", "Passear"), reopened.words())
    }

    @Test
    fun `frase so e limpa na abertura quando configurado`() = runTest {
        session().add("eu")
        settings.update { it.copy(clearPhraseOnStart = true) }

        val reopened = session()

        assertTrue(reopened.words().isEmpty())
        assertTrue(repository.stored.isEmpty())
    }

    @Test
    fun `falha ao gravar nao interrompe a comunicacao`() = runTest {
        val session = session()
        repository.failOnSave = true

        session.add("eu", "agua")

        assertEquals(listOf("Eu", "Água"), session.words())
    }
}
