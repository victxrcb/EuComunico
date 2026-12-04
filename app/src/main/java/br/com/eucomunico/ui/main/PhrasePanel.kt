package br.com.eucomunico.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.eucomunico.R
import br.com.eucomunico.accessibility.rememberReduceMotion
import br.com.eucomunico.domain.model.PhraseToken
import br.com.eucomunico.sentencerules.Completion
import br.com.eucomunico.speech.SpeakingTarget
import br.com.eucomunico.speech.SpeechProblem
import br.com.eucomunico.speech.SpeechState
import br.com.eucomunico.speech.SpeechStatus
import br.com.eucomunico.ui.components.BigButton
import br.com.eucomunico.ui.components.CardImage
import br.com.eucomunico.ui.components.ConfirmDialog
import br.com.eucomunico.ui.theme.AppColors

class PhraseActions(
    val remove: (Long) -> Unit,
    val removeLast: () -> Unit,
    val move: (tokenId: Long, delta: Int) -> Unit,
    val clearAll: () -> Unit,
    val speakPhrase: () -> Unit,
    val speakWord: (PhraseToken) -> Unit,
    val stopSpeaking: () -> Unit,
    val completionsFor: (Long) -> List<Completion>,
    val replacementsFor: (Long) -> List<Completion>,
    val accept: (Completion) -> Unit,
    val replace: (tokenId: Long, Completion) -> Unit,
    val openGuardianArea: () -> Unit,
)

private const val NONE = -1L

/** Tempo que a palavra precisa ser segurada para abrir o menu. */
const val HOLD_TO_OPEN_MILLIS = 2_000L

/** Painel "Minha Frase": sempre visível na tela principal. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhrasePanel(
    tokens: List<PhraseToken>,
    speech: SpeechState,
    actions: PhraseActions,
    modifier: Modifier = Modifier,
) {
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    var menuTokenId by rememberSaveable { mutableLongStateOf(NONE) }
    var organizing by rememberSaveable { mutableStateOf(false) }

    Surface(
        color = AppColors.Panel,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, AppColors.Divider),
        shadowElevation = 1.dp,
        modifier = modifier.testTag("phrase-panel"),
    ) {
        BoxWithConstraints {
            val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
            // Em janelas baixas, título e aviso rolam junto com a frase para que os
            // comandos continuem fixos e inteiros na tela.
            val tight = maxHeight < 340.dp * fontScale
            val oneRow = maxHeight < 640.dp && maxWidth >= 420.dp
            // Dois botões lado a lado ficam apertados: ícone acima da palavra.
            val slim = maxWidth < 420.dp
            // Largura considerando o tamanho da letra.
            val narrow = maxWidth / fontScale < 250.dp
            // Cabem duas palavras por linha mesmo com o tablet em pé.
            val minTokenWidth = 148.dp * (1f + (fontScale - 1f) * 0.6f)
            val available = maxWidth - 24.dp
            val columns = ((available + 8.dp) / (minTokenWidth + 8.dp)).toInt().coerceAtLeast(1)
            // A folga de 1 dp evita que o arredondamento em pixels derrube a última coluna.
            val tokenWidth = (available - 8.dp * (columns - 1)) / columns - 1.dp

            Column(
                Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!tight) {
                    PhraseHeader(tokens, speech) { organizing = true }
                    if (tokens.isNotEmpty()) {
                        Text(
                            "Segure uma palavra por 2 segundos ou toque em Organizar.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }

                TokenList(
                    tokens = tokens,
                    speech = speech,
                    tokenWidth = tokenWidth,
                    small = tight,
                    actions = actions,
                    onOptions = { menuTokenId = it },
                    modifier = Modifier.weight(1f),
                    top = {
                        if (tight) {
                            PhraseHeader(tokens, speech) { organizing = true }
                            SpeechProblemBanner(speech, actions.openGuardianArea)
                        }
                    },
                )

                if (!tight) SpeechProblemBanner(speech, actions.openGuardianArea)

                Commands(
                    empty = tokens.isEmpty(),
                    speaking = speech.speaking != null,
                    oneRow = oneRow,
                    narrow = narrow,
                    slim = slim,
                    actions = actions,
                    onClear = { confirmClear = true },
                )
            }
        }
    }

    if (confirmClear) {
        ConfirmDialog(
            title = "Limpar toda a frase?",
            message = "Todas as palavras de Minha Frase serão apagadas.",
            confirmText = "Sim, limpar",
            dismissText = "Não, manter",
            onConfirm = {
                confirmClear = false
                actions.clearAll()
            },
            onDismiss = { confirmClear = false },
        )
    }

    if (organizing && tokens.isNotEmpty()) {
        OrganizeDialog(
            tokens,
            onChoose = {
                organizing = false
                menuTokenId = it
            },
            onDismiss = { organizing = false },
        )
    }

    val menuToken = tokens.firstOrNull { it.id == menuTokenId }
    if (menuToken != null) {
        TokenMenu(menuToken, tokens, actions, onDismiss = { menuTokenId = NONE })
    }
}

/** Alternativa visível ao toque longo: escolher a palavra por um botão. */
@Composable
private fun OrganizeDialog(
    tokens: List<PhraseToken>,
    onChoose: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Qual palavra?") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                tokens.forEach { token ->
                    BigButton(
                        token.visibleText + if (token.fromSuggestion) " (sugestão)" else "",
                        { onChoose(token.id) },
                        Modifier
                            .fillMaxWidth()
                            .testTag("organize-${token.id}"),
                    )
                }
            }
        },
        confirmButton = { BigButton("Fechar", onDismiss) },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhraseHeader(tokens: List<PhraseToken>, speech: SpeechState, organize: () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Text(
                "Minha Frase",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            val last = tokens.maxByOrNull { it.insertionOrder }
            val status = when {
                speech.speaking == SpeakingTarget.PHRASE -> "Falando a frase…"
                speech.speaking == SpeakingTarget.WORD -> "Falando uma palavra…"
                last == null -> null
                else -> "Última: ${last.visibleText}" +
                    if (last.fromSuggestion) " (sugestão)" else ""
            }
            if (status != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .then(
                            if (speech.speaking != null) {
                                Modifier.background(AppColors.Highlight, MaterialTheme.shapes.small)
                            } else Modifier,
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
                        .testTag("phrase-status"),
                ) {
                    if (speech.speaking != null) {
                        Icon(painterResource(R.drawable.ic_falar), null, Modifier.size(24.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(status, style = MaterialTheme.typography.titleSmall)
                }
            }
        }
        if (tokens.isNotEmpty()) {
            BigButton(
                "Organizar",
                organize,
                modifier = Modifier.testTag("organize-button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = AppColors.Blue,
                ),
                description = "Organizar a frase",
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TokenList(
    tokens: List<PhraseToken>,
    speech: SpeechState,
    tokenWidth: Dp,
    small: Boolean,
    actions: PhraseActions,
    onOptions: (Long) -> Unit,
    modifier: Modifier,
    top: @Composable () -> Unit,
) {
    val scroll = rememberScrollState()
    val reduceMotion = rememberReduceMotion()
    val newest = tokens.maxOfOrNull { it.insertionOrder } ?: 0L
    var shown by remember { mutableLongStateOf(0L) }
    // Acompanha a última palavra só quando a frase cresce: remover não muda a posição.
    LaunchedEffect(newest) {
        val grew = newest > shown
        shown = newest
        if (!grew) return@LaunchedEffect
        if (reduceMotion) scroll.scrollTo(scroll.maxValue) else scroll.animateScrollTo(scroll.maxValue)
    }

    Column(
        modifier
            .fillMaxWidth()
            .testTag("phrase-list")
            .verticalScroll(scroll),
    ) {
        top()
        if (tokens.isEmpty()) {
            Text(
                "Toque nos cartões para montar sua frase.",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            tokens.forEach { token ->
                androidx.compose.runtime.key(token.id) {
                    TokenCard(
                        token = token,
                        speaking = speech.speakingTokenId == token.id,
                        small = small,
                        actions = actions,
                        onOptions = { onOptions(token.id) },
                        modifier = Modifier.width(tokenWidth),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TokenCard(
    token: PhraseToken,
    speaking: Boolean,
    small: Boolean,
    actions: PhraseActions,
    onOptions: () -> Unit,
    modifier: Modifier,
) {
    val openOptions by rememberUpdatedState(onOptions)
    var holding by remember { mutableStateOf(false) }
    val system = LocalViewConfiguration.current
    val longHold = remember(system) {
        object : ViewConfiguration by system {
            override val longPressTimeoutMillis: Long get() = HOLD_TO_OPEN_MILLIS
        }
    }
    val shape = MaterialTheme.shapes.medium
    val suggestion = token.fromSuggestion
    // Escolha: contorno contínuo. Sugestão: contorno tracejado, ícone e rótulo.
    val outline = if (suggestion) {
        Modifier.dashedBorder(AppColors.Suggestion)
    } else {
        Modifier.border(1.dp, AppColors.Divider, shape)
    }
    Surface(
        color = when {
            speaking -> AppColors.Highlight
            suggestion -> AppColors.SuggestionBackground
            else -> Color.White
        },
        shape = shape,
        modifier = modifier
            .testTag("token-${token.id}")
            .then(outline),
    ) {
        Column(
            Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CompositionLocalProvider(LocalViewConfiguration provides longHold) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        // Escurece enquanto o dedo está sobre a palavra.
                        .background(
                            if (holding) AppColors.Ink.copy(alpha = 0.12f) else Color.Transparent,
                            shape,
                        )
                        .pointerInput(token.id) {
                            detectTapGestures(
                                onPress = {
                                    holding = true
                                    tryAwaitRelease()
                                    holding = false
                                },
                                onLongPress = { openOptions() },
                            )
                        }
                        .semantics(mergeDescendants = true) {
                            contentDescription = token.visibleText + when {
                                token.isSuggestion -> ", sugestão do aplicativo"
                                suggestion -> ", escolhida nas sugestões"
                                else -> ", escolhida"
                            }
                            onLongClick("abrir opções") {
                                openOptions()
                                true
                            }
                        }
                        .testTag("token-body-${token.id}"),
                ) {
                    if (suggestion) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painterResource(R.drawable.ic_sugestao), null,
                                Modifier.size(18.dp), tint = AppColors.Suggestion,
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "Sugestão",
                                style = MaterialTheme.typography.labelMedium,
                                color = AppColors.Suggestion,
                            )
                        }
                    }
                    val imageSize = when {
                        small -> 36.dp
                        suggestion -> 52.dp
                        else -> 70.dp
                    }
                    CardImage(token.imageReference, Modifier.size(imageSize))
                    Text(
                        token.visibleText,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                modifier = Modifier.fillMaxWidth(),
            ) {
                TokenButton(
                    "Ouvir", R.drawable.ic_falar, "Ouvir ${token.visibleText}",
                    AppColors.Blue,
                ) { actions.speakWord(token) }
                TokenButton(
                    "Remover", R.drawable.ic_fechar,
                    if (token.isSuggestion) "Remover sugestão ${token.visibleText}"
                    else "Remover ${token.visibleText}",
                    AppColors.Red,
                ) { actions.remove(token.id) }
            }
        }
    }
}

@Composable
private fun TokenButton(
    text: String,
    icon: Int,
    description: String,
    color: Color,
    onClick: () -> Unit,
) {
    BigButton(
        text = text,
        icon = icon,
        onClick = onClick,
        vertical = true,
        description = description,
        style = MaterialTheme.typography.labelSmall,
        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = color),
        border = BorderStroke(2.dp, color),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
        modifier = Modifier.width(IntrinsicSize.Max),
    )
}

private fun Modifier.dashedBorder(color: Color): Modifier = drawWithContent {
    drawContent()
    val width = 4.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(width / 2, width / 2),
        size = Size(size.width - width, size.height - width),
        cornerRadius = CornerRadius(18.dp.toPx()),
        style = Stroke(
            width = width,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12.dp.toPx(), 8.dp.toPx())),
        ),
    )
}

@Composable
internal fun SpeechProblemBanner(speech: SpeechState, openGuardianArea: () -> Unit) {
    val message = when {
        speech.problem == SpeechProblem.PLAYBACK_FAILED ->
            "Não consegui falar agora. Tente de novo ou chame um adulto."
        speech.status != SpeechStatus.UNAVAILABLE -> return
        speech.problem == SpeechProblem.ENGINE_UNAVAILABLE ->
            "A voz do aparelho não está funcionando. Chame um adulto."
        else -> "Falta a voz em português. Chame um adulto."
    }
    Surface(
        color = AppColors.ErrorBackground,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, AppColors.Red),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("speech-error"),
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.semantics(mergeDescendants = true) {
                    liveRegion = LiveRegionMode.Polite
                },
            ) {
                Icon(
                    painterResource(R.drawable.ic_alerta), null,
                    Modifier.size(32.dp), tint = AppColors.Red,
                )
                Spacer(Modifier.width(8.dp))
                Text(message, style = MaterialTheme.typography.bodyMedium)
            }
            BigButton(
                "Área do responsável",
                openGuardianArea,
                icon = R.drawable.ic_responsavel,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Ink),
            )
        }
    }
}

/**
 * FALAR, APAGAR e LIMPAR TUDO, sempre fixos no pé do painel.
 *
 * @param oneRow os três lado a lado, para painéis baixos e largos.
 * @param narrow painel estreito: letras menores para nenhuma palavra ser partida.
 */
@Composable
private fun Commands(
    empty: Boolean,
    speaking: Boolean,
    oneRow: Boolean,
    narrow: Boolean,
    slim: Boolean,
    actions: PhraseActions,
    onClear: () -> Unit,
) {
    val stacked = oneRow || narrow
    val iconAbove = stacked || slim
    val height = if (narrow) 56.dp else 72.dp
    val small = if (narrow) MaterialTheme.typography.labelMedium
    else MaterialTheme.typography.labelLarge
    val speak: @Composable (Modifier) -> Unit = { modifier ->
        BigButton(
            text = if (speaking) "PARAR" else "FALAR",
            icon = if (speaking) R.drawable.ic_parar else R.drawable.ic_falar,
            onClick = if (speaking) actions.stopSpeaking else actions.speakPhrase,
            enabled = speaking || !empty,
            vertical = oneRow,
            minHeight = if (stacked) height else 80.dp,
            style = if (stacked) MaterialTheme.typography.labelLarge
            else MaterialTheme.typography.headlineSmall,
            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Green),
            modifier = modifier.testTag("speak-button"),
        )
    }
    val delete: @Composable (Modifier) -> Unit = { modifier ->
        BigButton(
            text = "APAGAR",
            icon = R.drawable.ic_apagar,
            onClick = actions.removeLast,
            enabled = !empty,
            vertical = iconAbove,
            minHeight = height,
            style = small,
            description = "Apagar a última palavra",
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = AppColors.Blue,
            ),
            modifier = modifier.testTag("delete-button"),
        )
    }
    val clear: @Composable (Modifier) -> Unit = { modifier ->
        BigButton(
            text = "LIMPAR TUDO",
            icon = R.drawable.ic_limpar,
            onClick = onClear,
            enabled = !empty,
            vertical = iconAbove,
            minHeight = height,
            style = small,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = AppColors.Red,
            ),
            border = BorderStroke(1.dp, AppColors.Red),
            modifier = modifier.testTag("clear-button"),
        )
    }
    Column(
        Modifier
            .fillMaxWidth()
            .testTag("commands"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!oneRow) speak(Modifier.fillMaxWidth())
        Row(
            Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val share = Modifier
                .weight(1f)
                .fillMaxHeight()
            if (oneRow) speak(share)
            delete(share)
            clear(share)
        }
    }
}

private enum class MenuPage { ACTIONS, ADD, REPLACE }

@Composable
private fun TokenMenu(
    token: PhraseToken,
    tokens: List<PhraseToken>,
    actions: PhraseActions,
    onDismiss: () -> Unit,
) {
    var page by rememberSaveable(token.id) { mutableStateOf(MenuPage.ACTIONS) }
    val suggestionColors = ButtonDefaults.buttonColors(containerColor = AppColors.Suggestion)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(token.visibleText + if (token.fromSuggestion) " (sugestão)" else "")
        },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val full = Modifier.fillMaxWidth()
                if (page == MenuPage.ACTIONS) {
                    BigButton("Ouvir", { actions.speakWord(token) }, full, R.drawable.ic_falar)
                    BigButton(
                        "Remover",
                        {
                            actions.remove(token.id)
                            onDismiss()
                        },
                        full,
                        R.drawable.ic_fechar,
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.Red),
                    )
                    if (!token.isSuggestion) {
                        // O menu continua aberto para mover várias posições.
                        val chosen = tokens.filterNot { it.isSuggestion }
                        val position = chosen.indexOfFirst { it.id == token.id }
                        BigButton(
                            "Mover para antes",
                            { actions.move(token.id, -1) },
                            full,
                            R.drawable.ic_anterior,
                            enabled = position > 0,
                        )
                        BigButton(
                            "Mover para depois",
                            { actions.move(token.id, +1) },
                            full,
                            R.drawable.ic_proxima,
                            enabled = position < chosen.lastIndex,
                        )
                    }
                    if (token.fromSuggestion) {
                        BigButton(
                            "Trocar sugestão",
                            { page = MenuPage.REPLACE },
                            full,
                            R.drawable.ic_editar,
                            colors = suggestionColors,
                        )
                    }
                    BigButton(
                        "Ver sugestões",
                        { page = MenuPage.ADD },
                        full,
                        R.drawable.ic_sugestao,
                        colors = suggestionColors,
                    )
                } else {
                    val replacing = page == MenuPage.REPLACE
                    val options =
                        if (replacing) actions.replacementsFor(token.id)
                        else actions.completionsFor(token.id)
                    if (options.isEmpty()) {
                        Text(
                            if (replacing) "Não há outra palavra para trocar aqui."
                            else "Não há sugestões para esta palavra.",
                        )
                    }
                    options.forEach { option ->
                        BigButton(
                            if (replacing) "Trocar por “${option.word.visibleText}”"
                            else option.describe(),
                            {
                                if (replacing) actions.replace(token.id, option)
                                else actions.accept(option)
                                onDismiss()
                            },
                            full,
                            R.drawable.ic_adicionar,
                            colors = suggestionColors,
                        )
                    }
                }
            }
        },
        confirmButton = { BigButton("Fechar", onDismiss) },
    )
}
