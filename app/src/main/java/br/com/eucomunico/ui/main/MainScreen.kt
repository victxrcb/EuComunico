package br.com.eucomunico.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.eucomunico.ui.components.rememberSelectionSound

@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onHome: () -> Unit,
    onGuardianArea: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sound = rememberSelectionSound(state.settings.selectionSoundEnabled)

    BackHandler(enabled = state.board.openCategory != null) { viewModel.closeCategory() }

    val phraseActions = PhraseActions(
        remove = viewModel::remove,
        removeLast = viewModel::removeLast,
        move = viewModel::move,
        clearAll = viewModel::clearAll,
        speakPhrase = viewModel::speakPhrase,
        speakWord = viewModel::speakWord,
        stopSpeaking = viewModel::stopSpeaking,
        completionsFor = viewModel::completionsFor,
        replacementsFor = viewModel::replacementsFor,
        accept = viewModel::accept,
        replace = viewModel::replace,
        openGuardianArea = onGuardianArea,
    )
    val boardActions = BoardActions(
        openCategory = viewModel::openCategory,
        closeCategory = viewModel::closeCategory,
        select = { card ->
            viewModel.select(card)
            // O bipe disputaria com a fala do cartão.
            if (!state.settings.cardsOnlyMode) sound()
        },
        showPage = viewModel::showPage,
        goHome = onHome,
    )

    val board: @Composable (Modifier) -> Unit = { modifier ->
        BoxWithConstraints(modifier) {
            val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
            // Em painéis pequenos a barra tomaria o painel inteiro: vira um botão.
            val compact = maxHeight < 480.dp * fontScale || maxWidth < 300.dp * fontScale
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BoardPanel(
                    state.board, state.settings.cardSize, boardActions,
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    cardsOnly = state.settings.cardsOnlyMode,
                )
                if (state.settings.cardsOnlyMode) {
                    // Sem o painel da frase, o aviso de voz indisponível aparece aqui.
                    SpeechProblemBanner(state.speech, onGuardianArea)
                } else if (state.settings.suggestionBarEnabled) {
                    SuggestionBar(
                        state.suggestions,
                        compact = compact,
                        onPick = {
                            viewModel.accept(it)
                            sound()
                        },
                    )
                }
            }
        }
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(16.dp),
    ) {
        // Frase à esquerda (40%) e categorias à direita (60%), também com o tablet em pé.
        // Só janelas estreitas, como um celular em pé, empilham os painéis.
        // Enquanto carrega não se sabe o modo: evita mostrar a frase e escondê-la em seguida.
        if (state.board.loading || state.settings.cardsOnlyMode) {
            board(Modifier.fillMaxSize())
        } else if (maxWidth >= 560.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                PhrasePanel(
                    state.tokens, state.speech, phraseActions,
                    Modifier
                        .weight(0.4f)
                        .fillMaxHeight(),
                )
                board(
                    Modifier
                        .weight(0.6f)
                        .fillMaxHeight(),
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                PhrasePanel(
                    state.tokens, state.speech, phraseActions,
                    Modifier
                        .weight(0.5f)
                        .fillMaxWidth(),
                )
                board(
                    Modifier
                        .weight(0.5f)
                        .fillMaxWidth(),
                )
            }
        }
    }
}
