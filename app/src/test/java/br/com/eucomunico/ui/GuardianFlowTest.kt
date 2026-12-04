package br.com.eucomunico.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.eucomunico.MainActivity
import br.com.eucomunico.domain.security.PinHasher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = TABLET_LANDSCAPE)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GuardianFlowTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun card(id: String) = runBlocking { testApp.container.contentRepository.getCard(id) }

    private fun photos() = File(testApp.filesDir, "card_images").listFiles().orEmpty()

    private fun openEditorOfMamae() {
        rule.enterGuardianArea()
        rule.scrollAndTap("section-CONTENT")
        rule.scrollAndTap("cards-of-category.pessoas")
        rule.scrollAndTap("edit-card.pessoas.mamae")
        rule.waitForTag("add-photo")
    }

    /** Responde ao Photo Picker como o sistema faria. */
    private fun pickPhoto() {
        val file = File(testApp.cacheDir, "escolhida.png")
        val bitmap = Bitmap.createBitmap(600, 400, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.GREEN)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }

        rule.scrollAndTap("add-photo")
        val shadow = shadowOf(rule.activity)
        val request = shadow.nextStartedActivityForResult
        assertNotNull(request)
        assertTrue(
            "deve usar o seletor de fotos: ${request.intent.action}",
            request.intent.action == MediaStore.ACTION_PICK_IMAGES ||
                request.intent.action == Intent.ACTION_OPEN_DOCUMENT,
        )
        rule.runOnUiThread {
            shadow.receiveResult(
                request.intent, Activity.RESULT_OK, Intent().setData(Uri.fromFile(file)),
            )
        }
        rule.waitForTag("editor-photo")
    }

    @Test
    fun `nivel abaixo do intermediario deixa so os cartoes e cada toque fala`() {
        rule.enterGuardianArea()
        rule.scrollAndTap("section-PROFILE")
        rule.waitForTag("profile-mode")
        rule.onNodeWithText("Fala: Básico").performScrollTo().performClick()
        rule.eventually("nível gravado") { testApp.settings.settings.value.cardsOnlyMode }
        rule.onNodeWithText("Voltar").performScrollTo().performClick()
        rule.waitForTag("section-PROFILE")
        rule.onNodeWithText("Voltar").performScrollTo().performClick()
        rule.startCommunicating()

        rule.onNodeWithTag("phrase-panel").assertDoesNotExist()
        rule.openCategory("pessoas")
        rule.tap("card-card.pessoas.mamae")

        assertEquals(listOf(card("card.pessoas.mamae")!!.spokenText), testApp.speech.spoken)
        assertTrue(rule.tokens().isEmpty())
    }

    @Test
    fun `interruptor troca o painel e mudar o nivel volta a sugestao`() {
        rule.enterGuardianArea()
        rule.scrollAndTap("section-PROFILE")
        rule.scrollAndTap("switch-simple-panel")
        rule.eventually("escolha gravada") { testApp.settings.settings.value.cardsOnlyMode }

        rule.onNodeWithText("Leitura: Avançado").performScrollTo().performClick()
        rule.eventually("sugestão de volta") {
            testApp.settings.settings.value.simplePanelChoice == null
        }
        assertTrue(!testApp.settings.settings.value.cardsOnlyMode)
    }

    @Test
    fun `inclui e remove fotografia`() {
        openEditorOfMamae()

        pickPhoto()
        rule.scrollAndTap("card-save")
        rule.eventually("condição") {
            card("card.pessoas.mamae")?.imageReference?.startsWith("file:") == true
        }
        assertEquals(1, photos().size)

        rule.scrollAndTap("edit-card.pessoas.mamae")
        rule.waitForTag("remove-photo")
        rule.onNodeWithContentDescription("Fotografia do cartão").assertExists()
        rule.scrollAndTap("remove-photo")
        rule.waitForTag("editor-pictogram")
        rule.scrollAndTap("card-save")

        rule.eventually("condição") { card("card.pessoas.mamae")?.imageReference == "pic:mamae" }
        rule.eventually("condição") { photos().isEmpty() }
    }

    @Test
    fun `cancelar a edicao descarta a fotografia copiada`() {
        openEditorOfMamae()
        pickPhoto()

        rule.onNodeWithText("Cancelar").performScrollTo().performClick()

        rule.waitForTag("edit-card.pessoas.mamae")
        rule.eventually("condição") { photos().isEmpty() }
        assertEquals("pic:mamae", card("card.pessoas.mamae")?.imageReference)
    }

    @Test
    fun `cria cartao que aparece para a crianca`() {
        rule.enterGuardianArea()
        rule.scrollAndTap("section-CONTENT")
        rule.scrollAndTap("cards-of-category.lugares")
        rule.scrollAndTap("new-card")
        rule.waitForTag("card-label")
        rule.performTextInputOn("card-label", "Vovolândia")
        rule.scrollAndTap("card-save")
        // Espera o editor fechar; o campo de texto dele também contém a palavra.
        rule.waitForTag("new-card")
        rule.waitForText("Vovolândia")
        val created = runBlocking {
            testApp.container.contentRepository.cards.first().single { it.label == "Vovolândia" }
        }
        assertEquals("vovolândia", created.spokenText)
        assertEquals("category.lugares", created.categoryId)

        // Volta até a abertura: cartões, categorias, início do responsável e abertura.
        repeat(3) {
            rule.activityRule.scenario.onActivity { a -> a.onBackPressedDispatcher.onBackPressed() }
            rule.waitForIdle()
        }
        rule.startCommunicating()
        rule.openCategory("lugares")
        rule.waitForTag("card-${created.id}")
    }

    @Test
    fun `cria renomeia e esconde categoria`() {
        rule.enterGuardianArea()
        rule.scrollAndTap("section-CONTENT")
        rule.scrollAndTap("new-category")
        rule.waitForTag("category-name")
        rule.onNodeWithTag("category-name").performTextReplacement("Favoritos")
        rule.tap("category-save")
        rule.waitForText("Favoritos")

        rule.onNodeWithContentDescription("Renomear Favoritos").performScrollTo().performClick()
        rule.waitForTag("category-name")
        rule.onNodeWithTag("category-name").performTextReplacement("Preferidos")
        rule.tap("category-save")
        rule.waitForText("Preferidos")

        rule.onNodeWithContentDescription("Subir Preferidos").performScrollTo().performClick()
        rule.eventually("condição") {
            runBlocking {
                testApp.container.contentRepository.categories.first()[5].name == "Preferidos"
            }
        }
    }

    @Test
    fun `restaurar conteudo exige confirmacao`() {
        runBlocking {
            val repository = testApp.container.contentRepository
            repository.ensureSeeded()
            repository.saveCard(repository.getCard("card.pessoas.eu")!!.copy(label = "Mudado"))
        }
        rule.enterGuardianArea()
        rule.scrollAndTap("section-PRIVACY")

        rule.scrollAndTap("restore-content")
        rule.onNodeWithText("Cancelar").performClick()
        assertEquals("Mudado", card("card.pessoas.eu")?.label)

        rule.scrollAndTap("restore-content")
        rule.onNodeWithText("Restaurar").performClick()
        rule.waitForTag("status-message")
        assertEquals("Eu", card("card.pessoas.eu")?.label)
    }

    @Test
    fun `desligar sugestoes na area do responsavel`() {
        rule.enterGuardianArea()
        rule.scrollAndTap("section-APPEARANCE")
        rule.scrollAndTap("switch-suggestions")

        rule.eventually("condição") { !testApp.settings.settings.value.automaticSuggestionsEnabled }
    }

    @Test
    fun `resposta errada nao libera`() {
        rule.tap("guardian-button")
        rule.performTextInputOn("gate-input", "1")
        rule.tap("gate-submit")

        rule.waitForText("Resposta incorreta.")
        rule.onNodeWithTag("section-CONTENT").assertDoesNotExist()
    }

    @Test
    fun `com pin definido exige o pin`() {
        runBlocking {
            testApp.settings.update { it.copy(guardianPinHash = PinHasher.hash("2580")) }
        }
        rule.tap("guardian-button")
        rule.waitForText("Digite o PIN do responsável.")
        rule.performTextInputOn("gate-input", "1111")
        rule.tap("gate-submit")
        rule.waitForText("PIN incorreto.")

        rule.performTextInputOn("gate-input", "2580")
        rule.tap("gate-submit")

        rule.waitForTag("section-CONTENT")
        rule.onNodeWithTag("section-CONTENT").assertIsDisplayed()
    }

    @Test
    fun `sair da area tranca de novo`() {
        rule.enterGuardianArea()
        rule.onNodeWithText("Voltar").performClick()
        rule.waitForTag("start-button")

        rule.tap("guardian-button")

        rule.waitForTag("gate-question")
        rule.onNodeWithTag("section-CONTENT").assertDoesNotExist()
    }
}
