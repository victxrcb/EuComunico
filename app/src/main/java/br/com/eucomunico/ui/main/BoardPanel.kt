package br.com.eucomunico.ui.main

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.eucomunico.R
import br.com.eucomunico.accessibility.focusHighlight
import br.com.eucomunico.accessibility.rememberReduceMotion
import br.com.eucomunico.domain.model.CardSize
import br.com.eucomunico.domain.model.CommunicationCard
import br.com.eucomunico.ui.components.BigButton
import br.com.eucomunico.ui.components.CardImage
import br.com.eucomunico.ui.theme.AppColors
import kotlinx.coroutines.delay

class BoardActions(
    val openCategory: (String) -> Unit,
    val closeCategory: () -> Unit,
    val select: (CommunicationCard) -> Unit,
    val showPage: (Int) -> Unit,
    val goHome: () -> Unit,
)

private data class TileSize(val minWidth: Dp, val image: Dp)

private fun tileSize(size: CardSize): TileSize = when (size) {
    CardSize.SMALL -> TileSize(140.dp, 76.dp)
    CardSize.MEDIUM -> TileSize(184.dp, 108.dp)
    CardSize.LARGE -> TileSize(250.dp, 150.dp)
}

/** Painel de categorias e símbolos. Abrir uma categoria atualiza apenas este painel. */
@Composable
fun BoardPanel(
    board: BoardState,
    cardSize: CardSize,
    actions: BoardActions,
    modifier: Modifier = Modifier,
    cardsOnly: Boolean = false,
) {
    val open = board.openCategory
    Column(
        modifier.testTag("board-panel"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BoardHeader(board, actions)
        BoxWithConstraints(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            // Com fonte ampliada os cartões ficam mais largos para a palavra caber.
            val fontFactor = LocalDensity.current.fontScale.coerceIn(1f, 1.7f)
            // Quando o painel é baixo, o desenho encolhe para o cartão não ficar cortado.
            val imageLimit = (maxHeight * 0.45f).coerceAtLeast(40.dp)
            val gridState = rememberLazyGridState()
            LaunchedEffect(open?.id, board.page) { gridState.scrollToItem(0) }
            when {
                board.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                open == null && board.categories.isEmpty() -> Text(
                    "Nenhuma categoria está ativa. Peça ajuda a um adulto.",
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                )
                open == null -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(220.dp * fontFactor),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(4.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("category-grid"),
                    ) {
                        itemsIndexed(board.categories, key = { _, item -> item.id }) { _, category ->
                            val (background, border) = categoryColors(category.displayOrder)
                            Tile(
                                label = category.name,
                                image = category.icon,
                                imageSize = minOf(128.dp, imageLimit),
                                background = background,
                                border = border,
                                actionLabel = "abrir categoria",
                                feedback = null,
                                onClick = { actions.openCategory(category.id) },
                                modifier = Modifier.testTag("category-${category.id}"),
                            )
                        }
                    }
                }

                board.cards.isEmpty() -> Text(
                    "Não há cartões ativos nesta categoria.",
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                )

                else -> {
                    val size = tileSize(cardSize)
                    val (_, border) = categoryColors(open.displayOrder)
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Adaptive(size.minWidth * fontFactor),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(4.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("card-grid"),
                    ) {
                        itemsIndexed(board.cards, key = { _, item -> item.id }) { _, card ->
                            Tile(
                                label = card.label,
                                image = card.imageReference,
                                imageSize = minOf(size.image, imageLimit),
                                background = Color.White,
                                border = border,
                                actionLabel = if (cardsOnly) "ouvir" else "adicionar à frase",
                                feedback = if (cardsOnly) "Tocado" else "Adicionada",
                                onClick = { actions.select(card) },
                                modifier = Modifier.testTag("card-${card.id}"),
                            )
                        }
                    }
                }
            }
        }
        if (open != null && board.pageCount > 1) PageBar(board, actions)
    }
}

private fun categoryColors(order: Int): Pair<Color, Color> =
    AppColors.categoryColors[order.mod(AppColors.categoryColors.size)]

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BoardHeader(board: BoardState, actions: BoardActions) {
    val open = board.openCategory
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (open != null) {
            BigButton(
                "Voltar às categorias",
                actions.closeCategory,
                icon = R.drawable.ic_voltar,
                modifier = Modifier.testTag("back-to-categories"),
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .semantics(mergeDescendants = true) { heading() }
                .testTag("board-title"),
        ) {
            if (open != null) {
                CardImage(open.icon, Modifier.size(44.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                open?.name ?: "Categorias",
                style = MaterialTheme.typography.headlineSmall,
            )
        }
        if (open == null) {
            BigButton(
                "Início",
                actions.goHome,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = AppColors.Ink,
                ),
                border = BorderStroke(1.dp, AppColors.Divider),
                description = "Voltar à tela de início",
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PageBar(board: BoardState, actions: BoardActions) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        BigButton(
            "Anterior",
            { actions.showPage(board.page - 1) },
            icon = R.drawable.ic_anterior,
            enabled = board.page > 0,
            description = "Cartões anteriores",
        )
        Text(
            "Página ${board.page + 1} de ${board.pageCount}",
            style = MaterialTheme.typography.titleMedium,
        )
        BigButton(
            "Próxima",
            { actions.showPage(board.page + 1) },
            icon = R.drawable.ic_proxima,
            enabled = board.page < board.pageCount - 1,
            description = "Próximos cartões",
        )
    }
}

/**
 * Cartão grande. Quando [feedback] é informado, confirma o toque com marca e palavra (não só
 * cor) e um leve destaque, omitido se o aparelho estiver sem animações.
 */
@Composable
private fun Tile(
    label: String,
    image: String,
    imageSize: Dp,
    background: Color,
    border: Color,
    actionLabel: String,
    feedback: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = MaterialTheme.shapes.large
    val reduceMotion = rememberReduceMotion()
    var taps by remember { mutableIntStateOf(0) }
    var confirming by remember { mutableStateOf(false) }
    val scale = remember { Animatable(1f) }

    LaunchedEffect(taps) {
        if (taps == 0 || feedback == null) return@LaunchedEffect
        confirming = true
        if (!reduceMotion) {
            scale.snapTo(0.97f)
            scale.animateTo(1f)
        }
        delay(FEEDBACK_MILLIS)
        confirming = false
    }

    Surface(
        onClick = {
            taps++
            onClick()
        },
        shape = shape,
        color = background,
        border = BorderStroke(if (confirming) 3.dp else 1.dp, if (confirming) AppColors.Green else border),
        shadowElevation = if (confirming) 1.dp else 2.dp,
        interactionSource = interaction,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .focusHighlight(interaction, shape)
            .semantics {
                role = Role.Button
                // Mantém o clique e informa ao leitor de tela o que ele faz.
                onClick(label = actionLabel, action = null)
            },
    ) {
        Box {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 96.dp)
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CardImage(image, Modifier.size(imageSize))
                Text(
                    label,
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
            }
            if (confirming && feedback != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                        .background(AppColors.Green, MaterialTheme.shapes.small)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Icon(
                        painterResource(R.drawable.ic_confirmar), null,
                        Modifier.size(22.dp), tint = Color.White,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(feedback, color = Color.White, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

private const val FEEDBACK_MILLIS = 900L
