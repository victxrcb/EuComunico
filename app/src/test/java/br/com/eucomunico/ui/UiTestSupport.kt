package br.com.eucomunico.ui

import android.os.Looper
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.rules.ActivityScenarioRule
import br.com.eucomunico.MainActivity
import br.com.eucomunico.domain.model.PhraseToken
import br.com.eucomunico.testing.TestApp
import org.robolectric.Shadows.shadowOf

typealias AppRule = AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>

/** Tablet de referência: 2880 × 1800 px em densidade 2.0 (1440 × 900 dp). */
const val TABLET_LANDSCAPE = "w1440dp-h900dp-xlarge-long-notround-any-land-xhdpi-keyshidden-nonav"
const val TABLET_PORTRAIT = "w900dp-h1440dp-xlarge-long-notround-any-port-xhdpi-keyshidden-nonav"

private const val TIMEOUT = 10_000L

val testApp: TestApp get() = ApplicationProvider.getApplicationContext()

fun AppRule.tokens(): List<PhraseToken> = testApp.container.phraseSession.state.value.tokens

fun AppRule.words(): List<String> = tokens().map { it.visibleText }

fun AppRule.exists(matcher: SemanticsMatcher): Boolean =
    onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()

/** Espera uma condição de fora da tela, processando a fila da thread principal. */
fun AppRule.eventually(description: String, condition: () -> Boolean) =
    waitUntil(description, TIMEOUT) {
        shadowOf(Looper.getMainLooper()).idle()
        condition()
    }

fun AppRule.waitFor(matcher: SemanticsMatcher) =
    waitUntil("esperando ${matcher.description}", TIMEOUT) { exists(matcher) }

fun AppRule.waitForTag(tag: String) = waitFor(hasTestTag(tag))

fun AppRule.waitForText(text: String) = waitFor(hasText(text))

fun AppRule.tap(tag: String) {
    waitForTag(tag)
    onNodeWithTag(tag).performClick()
    waitForIdle()
}

/** Toca um item de uma tela rolável do responsável. */
fun AppRule.scrollAndTap(tag: String) {
    waitForTag(tag)
    onNodeWithTag(tag).performScrollTo().performClick()
    waitForIdle()
}

fun AppRule.startCommunicating() {
    tap("start-button")
    waitForTag("category-category.pessoas")
}

fun AppRule.openCategory(key: String) {
    if (exists(hasTestTag("back-to-categories"))) tap("back-to-categories")
    waitForTag("category-grid")
    onNodeWithTag("category-grid").performScrollToNode(hasTestTag("category-category.$key"))
    tap("category-category.$key")
    waitForTag("card-grid")
}

/** Abre a categoria, toca o cartão e espera a palavra entrar na frase. */
fun AppRule.choose(category: String, key: String) {
    openCategory(category)
    val tag = "card-card.$category.$key"
    val before = tokens().count { !it.isSuggestion }
    onNodeWithTag("card-grid").performScrollToNode(hasTestTag(tag))
    tap(tag)
    waitUntil("palavra $key na frase", TIMEOUT) { tokens().count { !it.isSuggestion } > before }
    waitForIdle()
}

/** Entra na área do responsável respondendo à conta. */
fun AppRule.enterGuardianArea() {
    tap("guardian-button")
    waitForTag("gate-question")
    val question = onNodeWithTag("gate-question").fetchSemanticsNode()
        .config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString()
    val (a, b) = Regex("\\d+").findAll(question).map { it.value.toInt() }.toList()
    performTextInputOn("gate-input", (a + b).toString())
    tap("gate-submit")
    waitForTag("section-CONTENT")
}

fun AppRule.performTextInputOn(tag: String, text: String) {
    waitForTag(tag)
    onNodeWithTag(tag).performScrollTo().performTextInput(text)
    waitForIdle()
}
