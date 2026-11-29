package br.com.eucomunico.ui

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.eucomunico.MainActivity
import br.com.eucomunico.data.SeedContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private fun AppRule.bounds(tag: String): DpRect = onNodeWithTag(tag).getBoundsInRoot()

private fun DpRect.overlaps(other: DpRect): Boolean =
    left < other.right && other.left < right && top < other.bottom && other.top < bottom

/** Os comandos precisam estar inteiros na tela, sem sobreposição. */
private fun AppRule.assertCommandsFullyVisible() {
    val screen = onRoot().getBoundsInRoot()
    val buttons = listOf("speak-button", "delete-button", "clear-button")
    val rects = buttons.map { tag ->
        onNodeWithTag(tag).assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        bounds(tag)
    }
    rects.forEach {
        assertTrue("comando fora da tela: $it em $screen", it.left >= screen.left && it.top >= screen.top)
        assertTrue("comando cortado: $it em $screen", it.right <= screen.right && it.bottom <= screen.bottom)
    }
    for (i in rects.indices) for (j in i + 1 until rects.size) {
        assertTrue("${buttons[i]} sobrepõe ${buttons[j]}", !rects[i].overlaps(rects[j]))
    }
}

/** Nenhuma palavra visível pode ser partida no meio nem ficar cortada. */
private fun AppRule.assertNoBrokenWords() {
    val nodes = onAllNodes(
        SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult),
        useUnmergedTree = true,
    ).fetchSemanticsNodes()
    assertTrue(nodes.isNotEmpty())
    nodes.forEach { node ->
        val results = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        val layout = results.single()
        val text = layout.layoutInput.text.text
        assertTrue("texto cortado: $text", !layout.didOverflowHeight)
        for (line in 0 until layout.lineCount - 1) {
            val end = layout.getLineEnd(line)
            val atBoundary = text[end - 1].isWhitespace() || text[end].isWhitespace() ||
                text[end - 1] == '-'
            assertTrue("palavra partida: \"$text\" depois de \"${text.take(end)}\"", atBoundary)
        }
    }
}

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = TABLET_LANDSCAPE)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TabletLayoutTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `tela de 2880 por 1800 usa dois paineis 40 e 60`() {
        val metrics = rule.activity.resources.displayMetrics
        assertEquals(2880, metrics.widthPixels)
        assertEquals(1800, metrics.heightPixels)
        rule.startCommunicating()

        val phrase = rule.bounds("phrase-panel")
        val board = rule.bounds("board-panel")
        assertTrue("frase à esquerda", phrase.right <= board.left)
        val share = phrase.width.value / (phrase.width.value + board.width.value)
        assertEquals(0.40f, share, 0.01f)
        // As seis categorias aparecem sem rolar.
        SeedContent.categories.forEach {
            rule.onNodeWithTag("category-${it.id}").assertIsDisplayed()
        }
        rule.assertCommandsFullyVisible()
    }

    @Test
    fun `categoria com nove cartoes cabe na tela do tablet`() {
        rule.startCommunicating()
        rule.openCategory("pessoas")

        val board = rule.bounds("board-panel")
        SeedContent.cards.filter { it.categoryId == "category.pessoas" }.forEach {
            rule.onNodeWithTag("card-${it.id}").assertIsDisplayed()
                .assertHeightIsAtLeast(120.dp).assertWidthIsAtLeast(160.dp)
            assertTrue("${it.label} cortado", rule.bounds("card-${it.id}").bottom <= board.bottom)
        }
    }

    @Test
    fun `barra de sugestoes cabe embaixo das categorias`() {
        rule.startCommunicating()
        rule.choose("pessoas", "eu")
        rule.openCategory("pessoas")

        val board = rule.bounds("board-panel")
        val bar = rule.bounds("suggestion-bar")
        val screen = rule.onRoot().getBoundsInRoot()
        assertTrue("barra sobre os cartões", board.bottom <= bar.top)
        assertTrue("barra cortada", bar.bottom <= screen.bottom && bar.right <= screen.right)
        rule.onNodeWithTag("suggestion-0").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        rule.assertNoBrokenWords()
    }

    @Test
    fun `frase longa mantem os comandos visiveis`() {
        rule.startCommunicating()
        listOf("agua", "comida", "banheiro", "sono", "descanso", "dor", "ajuda", "calor", "frio")
            .forEach { rule.choose("necessidades", it) }

        rule.assertCommandsFullyVisible()
        rule.onNodeWithContentDescription("Remover Frio").assertIsDisplayed()
    }

    @Test
    fun `rotacao preserva a frase e a categoria aberta`() {
        rule.startCommunicating()
        rule.choose("pessoas", "eu")
        rule.choose("acoes", "brincar")
        val before = rule.words()

        RuntimeEnvironment.setQualifiers(TABLET_PORTRAIT)
        rule.activityRule.scenario.recreate()
        rule.waitForTag("card-grid")

        assertEquals(before, rule.words())
        rule.onNodeWithTag("board-title").assertIsDisplayed()
        val phrase = rule.bounds("phrase-panel")
        val board = rule.bounds("board-panel")
        assertTrue("em retrato a frase continua à esquerda", phrase.right <= board.left)
        val share = phrase.width.value / (phrase.width.value + board.width.value)
        assertEquals(0.40f, share, 0.01f)
        rule.assertCommandsFullyVisible()
        rule.assertNoBrokenWords()
        // Duas palavras por linha.
        val first = rule.bounds("token-${rule.tokens()[0].id}")
        val second = rule.bounds("token-${rule.tokens()[1].id}")
        assertEquals(first.top.value, second.top.value, 1f)

        RuntimeEnvironment.setQualifiers(TABLET_LANDSCAPE)
        rule.activityRule.scenario.recreate()
        rule.waitForTag("card-grid")
        assertEquals(before, rule.words())
        assertTrue(rule.bounds("phrase-panel").right <= rule.bounds("board-panel").left)
    }

    @Test
    fun `trocar de tela nao perde a frase`() {
        rule.startCommunicating()
        rule.choose("necessidades", "agua")
        rule.tap("back-to-categories")
        rule.onNodeWithContentDescription("Voltar à tela de início").assertExists()
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForTag("start-button")

        rule.startCommunicating()

        assertEquals(listOf("Água"), rule.words())
        rule.onNodeWithContentDescription("Água, escolhida").assertExists()
    }

    @Test
    fun `controles principais tem semantica e area de toque`() {
        rule.startCommunicating()
        rule.onNodeWithContentDescription("Apagar a última palavra").assertExists()
        rule.choose("pessoas", "eu")

        // Todo elemento clicável visível tem nome para o leitor de tela e pelo menos 48 dp.
        val clickables = rule.onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertTrue(clickables.size > 10)
        val density = rule.activity.resources.displayMetrics.density
        clickables.forEach { node ->
            val text = node.config.getOrNull(SemanticsProperties.Text).orEmpty()
            val description = node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
            assertTrue("clicável sem nome: ${node.config}", text.isNotEmpty() || description.isNotEmpty())
            val touch = node.touchBoundsInRoot
            assertTrue("baixo demais: $text $description", touch.height / density >= 47.5f)
            assertTrue("estreito demais: $text $description", touch.width / density >= 47.5f)
        }

        rule.onNodeWithContentDescription("Ouvir Eu").assertHasClickAction()
        rule.onNodeWithContentDescription("Remover Eu").assertHasClickAction()
        rule.onNodeWithTag("card-card.pessoas.mamae").assert(
            SemanticsMatcher("botão que adiciona à frase") {
                it.config.getOrNull(SemanticsProperties.Role) == Role.Button &&
                    it.config.getOrNull(SemanticsActions.OnClick)?.label == "adicionar à frase"
            },
        )
        rule.waitFor(hasTestTag("phrase-status"))
    }
}

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = TABLET_LANDSCAPE, fontScale = 2.0f)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LargeFontLandscapeTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `fonte em dobro nao corta comandos na horizontal`() {
        assertEquals(2.0f, rule.activity.resources.configuration.fontScale)
        rule.startCommunicating()
        rule.choose("pessoas", "professor")
        rule.choose("necessidades", "banheiro")

        rule.assertCommandsFullyVisible()
        rule.assertNoBrokenWords()
        rule.onNodeWithTag("back-to-categories").assertIsDisplayed()
        assertEquals(listOf("Professor ou professora", "Banheiro"), rule.words())
    }
}

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = TABLET_PORTRAIT, fontScale = 2.0f)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LargeFontPortraitTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `fonte em dobro nao corta comandos na vertical`() {
        rule.startCommunicating()
        rule.choose("necessidades", "agua")

        rule.assertCommandsFullyVisible()
        rule.assertNoBrokenWords()
        rule.onNodeWithTag("back-to-categories").assertIsDisplayed()
    }
}

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w640dp-h360dp-land-xhdpi", fontScale = 1.3f)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SmallWindowTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `janela pequena continua utilizavel`() {
        rule.startCommunicating()
        rule.choose("necessidades", "agua")

        rule.assertCommandsFullyVisible()
        rule.assertNoBrokenWords()
        // Sobra espaço para ver a frase acima dos comandos.
        assertTrue(rule.bounds("phrase-list").height >= 90.dp)
        assertEquals(listOf("Água"), rule.words())
    }
}

/** Telefone em pé com a maior fonte: o caso mais apertado. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h780dp-port-xhdpi", fontScale = 2.0f)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NarrowLargeFontTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `comandos continuam visiveis`() {
        rule.startCommunicating()
        rule.choose("necessidades", "agua")

        rule.assertCommandsFullyVisible()
        rule.assertNoBrokenWords()
        assertEquals(listOf("Água"), rule.words())
    }
}
