package br.com.eucomunico.ui

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.eucomunico.MainActivity
import br.com.eucomunico.domain.model.AppSettings
import br.com.eucomunico.data.SeedContent
import br.com.eucomunico.domain.model.GridDensity
import br.com.eucomunico.speech.SpeechProblem
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = TABLET_LANDSCAPE)
class CommunicationFlowTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `apresentacao aparece no primeiro acesso e nao volta depois de fechada`() {
        rule.onNodeWithTag("welcome-dialog").assertDoesNotExist()
        testApp.settings.settings.value = AppSettings()
        rule.waitForTag("welcome-dialog")

        rule.tap("welcome-close")

        rule.eventually("apresentação fechada") { testApp.settings.settings.value.welcomeSeen }
        rule.onNodeWithTag("welcome-dialog").assertDoesNotExist()
    }

    @Test
    fun `da abertura ate a frase falada`() {
        rule.onNodeWithText("Eu Comunico").assertIsDisplayed()
        rule.onNodeWithTag("guardian-button").assertIsDisplayed()
        rule.startCommunicating()
        rule.onNodeWithTag("speak-button").assertIsNotEnabled()

        rule.choose("pessoas", "eu")
        rule.choose("acoes", "passear")
        rule.choose("pessoas", "mamae")

        assertEquals(listOf("Eu", "Quero", "Passear", "Com", "Mamãe"), rule.words())
        rule.onNodeWithTag("speak-button").assertIsEnabled().performClick()
        rule.waitForText("PARAR")
        assertEquals(listOf("eu quero passear com mamãe"), testApp.speech.spoken)
        rule.onNodeWithText("Falando a frase…").assertIsDisplayed()

        rule.onNodeWithTag("speak-button").performClick()
        rule.waitForText("FALAR")
        assertTrue(testApp.speech.stopCount > 0)
    }

    @Test
    fun `navega pelas seis categorias sem alterar a frase`() {
        rule.startCommunicating()
        rule.choose("pessoas", "eu")

        SeedContent.categories.forEach { category ->
            rule.openCategory(category.id.removePrefix("category."))
            rule.onNodeWithTag("board-title").assertTextContains(category.name)
            // O painel da frase continua na tela.
            rule.onNodeWithText("Minha Frase").assertIsDisplayed()
            SeedContent.cards.filter { it.categoryId == category.id }.forEach { card ->
                rule.onNodeWithTag("card-${card.id}").assertExists()
            }
            assertEquals(listOf("Eu"), rule.words())
        }
        rule.tap("back-to-categories")
        rule.waitForTag("category-grid")
        assertEquals(listOf("Eu"), rule.words())
    }

    @Test
    fun `sugestoes tem rotulo e podem ser removidas uma a uma`() {
        rule.startCommunicating()
        rule.choose("pessoas", "eu")
        rule.choose("acoes", "passear")

        rule.onNodeWithText("Sugestão", useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithContentDescription("Quero, sugestão do aplicativo").assertExists()
        rule.onNodeWithContentDescription("Remover sugestão Quero").performClick()
        rule.waitForIdle()

        assertEquals(listOf("Eu", "Passear"), rule.words())
        rule.onNodeWithText("Sugestão", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `apagar remove o ultimo e remover tira apenas o escolhido`() {
        rule.startCommunicating()
        rule.choose("necessidades", "agua")
        rule.choose("necessidades", "dor")
        rule.choose("necessidades", "frio")

        rule.onNodeWithContentDescription("Remover Dor").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(listOf("Água", "Frio"), rule.words())

        rule.tap("delete-button")
        assertEquals(listOf("Água"), rule.words())
    }

    @Test
    fun `ouvir reproduz somente uma palavra`() {
        rule.startCommunicating()
        rule.choose("pessoas", "papai")
        rule.choose("necessidades", "ajuda")

        rule.onNodeWithContentDescription("Ouvir Ajuda").performScrollTo().performClick()
        rule.waitForIdle()

        assertEquals(listOf("ajuda"), testApp.speech.spoken)
    }

    @Test
    fun `limpar tudo pede confirmacao`() {
        rule.startCommunicating()
        rule.choose("sentimentos", "feliz")
        rule.choose("lugares", "casa")

        rule.tap("clear-button")
        rule.onNodeWithText("Limpar toda a frase?").assertIsDisplayed()
        rule.onNodeWithText("Não, manter").performClick()
        rule.waitForIdle()
        assertEquals(listOf("Feliz", "Casa"), rule.words())

        rule.tap("clear-button")
        rule.onNodeWithText("Sim, limpar").performClick()
        rule.waitUntil { rule.words().isEmpty() }
        rule.waitForText("Toque nos cartões para montar sua frase.")
    }

    @Test
    fun `segurar por dois segundos abre ouvir remover e ver sugestoes`() {
        runBlocking {
            testApp.settings.update { it.copy(automaticSuggestionsEnabled = false) }
        }
        rule.startCommunicating()
        rule.choose("pessoas", "eu")
        rule.choose("acoes", "brincar")
        assertEquals(listOf("Eu", "Brincar"), rule.words())

        val id = rule.tokens().last().id
        val word = rule.onNodeWithTag("token-body-$id", useUnmergedTree = true)
        // Um toque simples ou um toque de um segundo não abre nada.
        word.performClick()
        rule.waitForIdle()
        word.performTouchInput {
            down(center)
            advanceEventTime(1_000)
            up()
        }
        rule.waitForIdle()
        rule.onNodeWithText("Ver sugestões").assertDoesNotExist()

        word.performTouchInput { longClick(durationMillis = 2_100) }
        rule.waitForText("Ver sugestões")
        rule.onNodeWithText("Ver sugestões").performClick()
        rule.waitForText("Adicionar “Quero” entre “Eu” e “Brincar”")
        rule.onNodeWithText("Adicionar “Quero” entre “Eu” e “Brincar”").performClick()
        rule.waitUntil { rule.words() == listOf("Eu", "Quero", "Brincar") }
    }

    @Test
    fun `reorganiza a frase pelo botao organizar`() {
        rule.startCommunicating()
        rule.choose("necessidades", "agua")
        rule.choose("pessoas", "eu")
        rule.onNodeWithText("Segure uma palavra por 2 segundos ou toque em Organizar.")
            .assertIsDisplayed()

        val id = rule.tokens().last().id
        rule.tap("organize-button")
        rule.tap("organize-$id")
        rule.waitForText("Mover para antes")
        rule.onNodeWithText("Mover para antes").performClick()
        rule.waitUntil { rule.words() == listOf("Eu", "Água") }
        rule.onNodeWithText("Fechar").performClick()
        rule.waitForIdle()

        rule.tap("speak-button")
        assertEquals(listOf("eu água"), testApp.speech.spoken)
    }

    @Test
    fun `barra de sugestoes completa a frase`() {
        rule.startCommunicating()
        rule.choose("pessoas", "eu")
        rule.choose("necessidades", "agua")
        assertEquals(listOf("Eu", "Água"), rule.words())

        rule.onNodeWithContentDescription("Sugestão: Adicionar “Quero” entre “Eu” e “Água”")
            .assertIsDisplayed()
            .performClick()
        rule.waitUntil { rule.words() == listOf("Eu", "Quero", "Água") }
        rule.onNodeWithContentDescription("Sugestão: Adicionar “Por favor” depois de “Água”")
            .performClick()
        rule.waitUntil { rule.words().size == 4 }

        rule.tap("speak-button")
        assertEquals(listOf("eu quero água por favor"), testApp.speech.spoken)
        rule.onNodeWithContentDescription("Por favor, escolhida nas sugestões").assertExists()
    }

    @Test
    fun `troca a palavra sugerida`() {
        rule.startCommunicating()
        rule.choose("pessoas", "eu")
        rule.choose("acoes", "brincar")
        assertEquals(listOf("Eu", "Quero", "Brincar"), rule.words())

        rule.tap("organize-button")
        rule.tap("organize-${rule.tokens()[1].id}")
        rule.waitForText("Trocar sugestão")
        rule.onNodeWithText("Trocar sugestão").performClick()
        rule.waitForText("Trocar por “Vou”")
        rule.onNodeWithText("Trocar por “Vou”").performClick()

        rule.waitUntil { rule.words() == listOf("Eu", "Vou", "Brincar") }
    }

    @Test
    fun `responsavel pode esconder a barra de sugestoes`() {
        runBlocking { testApp.settings.update { it.copy(suggestionBarEnabled = false) } }
        rule.startCommunicating()
        rule.choose("pessoas", "eu")

        rule.onNodeWithTag("suggestion-bar").assertDoesNotExist()
        rule.onNodeWithTag("suggestion-button").assertDoesNotExist()
    }

    @Test
    fun `erro de voz orienta e mantem a frase`() {
        rule.startCommunicating()
        rule.choose("necessidades", "agua")
        rule.onNodeWithTag("speech-error").assertDoesNotExist()

        testApp.speech.fail(SpeechProblem.NO_PORTUGUESE_VOICE)
        rule.waitForTag("speech-error")

        rule.onNodeWithText("Falta a voz em português. Chame um adulto.").assertIsDisplayed()
        rule.onNodeWithTag("speak-button").assertIsDisplayed()
        assertEquals(listOf("Água"), rule.words())

        rule.onNodeWithText("Área do responsável").performClick()
        rule.waitForTag("gate-question")
    }

    @Test
    fun `tela de voz explica como instalar`() {
        testApp.speech.fail(SpeechProblem.NO_PORTUGUESE_VOICE)
        rule.enterGuardianArea()
        rule.scrollAndTap("section-VOICE")

        rule.onNodeWithTag("voice-status").assert(
            hasText("Não há voz em português instalada que funcione sem internet."),
        )
        rule.onNodeWithText("Instalar dados de voz").assertExists()
    }

    @Test
    fun `poucas opcoes divide os cartoes em paginas`() {
        runBlocking { testApp.settings.update { it.copy(gridDensity = GridDensity.FEW) } }
        rule.startCommunicating()
        rule.openCategory("pessoas")

        rule.waitForText("Página 1 de 3")
        rule.onNodeWithTag("card-card.pessoas.amigo").assertDoesNotExist()
        rule.onNodeWithContentDescription("Próximos cartões").performClick()
        rule.waitForText("Página 2 de 3")
        rule.onNodeWithContentDescription("Próximos cartões").performClick()
        rule.waitForTag("card-card.pessoas.amigo")
        assertTrue(rule.exists(hasContentDescription("Cartões anteriores")))
        assertTrue(!rule.exists(hasTestTag("card-card.pessoas.eu")))
    }
}
