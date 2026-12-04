package br.com.eucomunico.ui.guardian

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import br.com.eucomunico.R
import br.com.eucomunico.domain.security.PinHasher
import br.com.eucomunico.ui.components.BigButton
import br.com.eucomunico.ui.theme.AppColors
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

@Composable
fun NumberField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    secret: Boolean,
    modifier: Modifier = Modifier,
    onDone: () -> Unit = {},
) {
    OutlinedTextField(
        value = value,
        onValueChange = { text -> onChange(text.filter { it in '0'..'9' }.take(PinHasher.MAX_LENGTH)) },
        label = { Text(label) },
        singleLine = true,
        textStyle = MaterialTheme.typography.headlineSmall,
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (secret) KeyboardType.NumberPassword else KeyboardType.Number,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = modifier.fillMaxWidth(),
    )
}

/**
 * Barreira contra acesso acidental: o PIN, quando definido; senão, uma conta simples.
 *
 * @param pinHash PIN gravado, ou nulo.
 */
@Composable
fun GateScreen(pinHash: String?, onUnlocked: () -> Unit, onBack: () -> Unit) {
    var answer by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val first by rememberSaveable { mutableIntStateOf(Random.nextInt(12, 30)) }
    val second by rememberSaveable { mutableIntStateOf(Random.nextInt(12, 30)) }
    var checking by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun submit() {
        if (checking) return
        checking = true
        scope.launch {
            val correct = if (pinHash == null) {
                answer.toIntOrNull() == first + second
            } else {
                withContext(Dispatchers.Default) { PinHasher.verify(answer, pinHash) }
            }
            checking = false
            if (correct) {
                onUnlocked()
            } else {
                answer = ""
                error = if (pinHash == null) "Resposta incorreta." else "PIN incorreto."
            }
        }
    }

    GuardianScaffold("Área do responsável", onBack) {
        SectionCard {
            Text(
                if (pinHash == null) {
                    "Para entrar, um adulto responde: quanto é $first + $second?"
                } else {
                    "Digite o PIN do responsável."
                },
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.testTag("gate-question"),
            )
            NumberField(
                label = if (pinHash == null) "Resposta" else "PIN",
                value = answer,
                onChange = {
                    answer = it
                    error = null
                },
                secret = pinHash != null,
                onDone = ::submit,
                modifier = Modifier.testTag("gate-input"),
            )
            error?.let {
                Text(
                    it,
                    color = AppColors.Red,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            BigButton(
                "Entrar",
                ::submit,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gate-submit"),
                enabled = answer.isNotEmpty() && !checking,
            )
        }
    }
}

enum class GuardianSection(val title: String, val description: String, val icon: Int) {
    CONTENT("Categorias e cartões", "Organize palavras, imagens e categorias", R.drawable.ic_editar),
    PROFILE("Perfil da criança", "Idade, leitura e fala", R.drawable.ic_responsavel),
    APPEARANCE("Aparência e sugestões", "Tamanho, quantidade e comportamento", R.drawable.ic_sugestao),
    VOICE("Voz", "Idioma, velocidade e teste de fala", R.drawable.ic_falar),
    SECURITY("PIN de acesso", "Proteja as configurações do responsável", R.drawable.ic_responsavel),
    PRIVACY("Dados e privacidade", "Veja e gerencie os dados deste aparelho", R.drawable.ic_limpar),
    ABOUT("Sobre e créditos", "Versão, finalidade e informações do projeto", R.drawable.ic_info),
}

@Composable
fun GuardianHomeScreen(onOpen: (GuardianSection) -> Unit, onExit: () -> Unit) {
    GuardianScaffold("Área do responsável", onExit) {
        GuardianSection.entries.forEach { section ->
            Surface(
                onClick = { onOpen(section) },
                shape = MaterialTheme.shapes.medium,
                color = Color.White,
                border = BorderStroke(1.dp, AppColors.Divider),
                shadowElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("section-${section.name}"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 88.dp)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Icon(
                            painterResource(section.icon),
                            contentDescription = null,
                            tint = AppColors.Blue,
                            modifier = Modifier.padding(12.dp).size(28.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(section.title, style = MaterialTheme.typography.titleLarge)
                        Text(
                            section.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppColors.SecondaryInk,
                        )
                    }
                    Icon(
                        painterResource(R.drawable.ic_proxima),
                        contentDescription = null,
                        tint = AppColors.SecondaryInk,
                        modifier = Modifier.width(24.dp),
                    )
                }
            }
        }
    }
}
