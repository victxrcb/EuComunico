package br.com.eucomunico.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.eucomunico.R
import br.com.eucomunico.accessibility.focusHighlight
import br.com.eucomunico.sentencerules.Completion
import br.com.eucomunico.ui.components.BigButton
import br.com.eucomunico.ui.components.CardImage
import br.com.eucomunico.ui.theme.AppColors

/** Frase completa que descreve a sugestão, para o leitor de tela e para os botões. */
fun Completion.describe(): String = when {
    beforeTokenId != null ->
        "Adicionar “${word.visibleText}” entre “$previousText” e “$nextText”"
    previousText != null -> "Adicionar “${word.visibleText}” depois de “$previousText”"
    else -> "Adicionar “${word.visibleText}”"
}

/**
 * Barra com palavras para completar a frase. Ocupa sempre o mesmo lugar, embaixo das
 * categorias, e nada entra na frase sem um toque.
 *
 * @param compact em painéis pequenos, um botão abre as sugestões numa janela.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SuggestionBar(
    suggestions: List<Completion>,
    compact: Boolean,
    onPick: (Completion) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (compact) {
        CompactSuggestions(suggestions, onPick, modifier)
        return
    }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val fontFactor = LocalDensity.current.fontScale.coerceIn(1f, 1.7f)
        val spacing = 8.dp
        val minWidth = 120.dp * fontFactor
        val fit = ((maxWidth - 16.dp + spacing) / (minWidth + spacing)).toInt().coerceAtLeast(1)
        // No máximo duas linhas, para os cartões continuarem visíveis.
        val rows = if (fit >= MAX_SUGGESTIONS) 1 else 2
        val columns = minOf(fit, MAX_SUGGESTIONS)
        val chipWidth = (maxWidth - 16.dp - spacing * (columns - 1)) / columns - 1.dp
        val chipHeight = 112.dp * fontFactor
        Surface(
            color = AppColors.SuggestionArea,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("suggestion-bar"),
        ) {
            Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SuggestionTitle()
                // A altura reservada evita que os cartões mudem de lugar.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing),
                    verticalArrangement = Arrangement.spacedBy(spacing),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = chipHeight),
                ) {
                    if (suggestions.isEmpty()) {
                        Text(
                            "Sem sugestões agora.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(8.dp),
                        )
                    }
                    suggestions.take(columns * rows).forEachIndexed { index, completion ->
                        SuggestionChip(
                            completion,
                            onClick = { onPick(completion) },
                            modifier = Modifier
                                .width(chipWidth)
                                .heightIn(min = chipHeight)
                                .testTag("suggestion-$index"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SuggestionTitle() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painterResource(R.drawable.ic_sugestao), null,
            Modifier.size(22.dp), tint = AppColors.Suggestion,
        )
        Spacer(Modifier.width(6.dp))
        Text(
            "Sugestões",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
    }
}

@Composable
private fun SuggestionChip(completion: Completion, onClick: () -> Unit, modifier: Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val shape = MaterialTheme.shapes.medium
    Surface(
        onClick = onClick,
        shape = shape,
        color = AppColors.SuggestionBackground,
        border = BorderStroke(3.dp, AppColors.Suggestion),
        interactionSource = interaction,
        modifier = modifier
            .focusHighlight(interaction, shape)
            .semantics {
                role = Role.Button
                contentDescription = "Sugestão: " + completion.describe()
            },
    ) {
        Column(
            Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            CardImage(completion.word.imageReference, Modifier.size(48.dp))
            Text(
                completion.word.visibleText,
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
            )
            if (completion.beforeTokenId != null) {
                Text(
                    "antes de ${completion.nextText}",
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CompactSuggestions(
    suggestions: List<Completion>,
    onPick: (Completion) -> Unit,
    modifier: Modifier,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    BigButton(
        "Sugestões",
        { open = true },
        icon = R.drawable.ic_sugestao,
        enabled = suggestions.isNotEmpty(),
        colors = ButtonDefaults.buttonColors(
            containerColor = AppColors.SuggestionBackground,
            contentColor = AppColors.Ink,
        ),
        border = BorderStroke(3.dp, AppColors.Suggestion),
        modifier = modifier
            .fillMaxWidth()
            .testTag("suggestion-button"),
    )
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text("Sugestões") },
            text = {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    suggestions.forEach { completion ->
                        BigButton(
                            completion.describe(),
                            {
                                onPick(completion)
                                open = false
                            },
                            Modifier.fillMaxWidth(),
                            R.drawable.ic_adicionar,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AppColors.Suggestion,
                            ),
                        )
                    }
                }
            },
            confirmButton = { BigButton("Fechar", { open = false }) },
        )
    }
}
