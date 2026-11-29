package br.com.eucomunico.ui

import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.eucomunico.MainActivity
import br.com.eucomunico.speech.SpeechProblem
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Capturas para conferência visual, gravadas em app/build/capturas. */
private fun AppRule.capture(name: String) {
    waitForIdle()
    // Espera o selo "Adicionada" sumir.
    mainClock.advanceTimeBy(1_500)
    waitForIdle()
    onRoot().captureRoboImage("build/capturas/$name.png")
}

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = TABLET_LANDSCAPE)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `telas principais`() {
        rule.waitForTag("start-button")
        rule.capture("01-abertura")
        rule.startCommunicating()
        rule.capture("02-categorias")
        rule.choose("pessoas", "eu")
        rule.choose("acoes", "passear")
        rule.choose("pessoas", "mamae")
        rule.openCategory("pessoas")
        rule.capture("03-frase-pessoas")
        rule.openCategory("necessidades")
        testApp.speech.fail(SpeechProblem.NO_PORTUGUESE_VOICE)
        rule.waitForTag("speech-error")
        rule.capture("04-erro-voz")
        RuntimeEnvironment.setQualifiers(TABLET_PORTRAIT)
        rule.activityRule.scenario.recreate()
        rule.waitForTag("card-grid")
        rule.capture("05-retrato")
    }

    @Test
    fun `sugestoes para completar`() {
        rule.startCommunicating()
        rule.choose("pessoas", "eu")
        rule.choose("necessidades", "agua")
        rule.capture("11-sugestoes")
    }

    @Test
    fun `area do responsavel`() {
        rule.enterGuardianArea()
        rule.capture("06-responsavel")
        rule.scrollAndTap("section-CONTENT")
        rule.scrollAndTap("cards-of-category.pessoas")
        rule.scrollAndTap("edit-card.pessoas.mamae")
        rule.waitForTag("add-photo")
        rule.capture("07-editor")
    }
}

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = TABLET_LANDSCAPE, fontScale = 2.0f)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LargeFontScreenshotTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `fonte ampliada`() {
        rule.startCommunicating()
        rule.choose("pessoas", "eu")
        rule.choose("acoes", "passear")
        rule.openCategory("pessoas")
        rule.capture("08-fonte-2x")
    }
}

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w640dp-h360dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SmallScreenshotTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `janela pequena`() {
        rule.startCommunicating()
        rule.choose("necessidades", "agua")
        rule.capture("09-janela-pequena")
    }
}

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h780dp-port-xhdpi", fontScale = 2.0f)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NarrowLargeFontScreenshotTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `estreita com fonte em dobro`() {
        rule.startCommunicating()
        rule.choose("necessidades", "agua")
        rule.capture("10-estreita-fonte-2x")
    }
}
