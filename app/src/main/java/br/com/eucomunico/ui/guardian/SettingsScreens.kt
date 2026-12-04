package br.com.eucomunico.ui.guardian

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.eucomunico.BuildConfig
import br.com.eucomunico.R
import br.com.eucomunico.domain.model.AgeRange
import br.com.eucomunico.domain.model.AppSettings
import br.com.eucomunico.domain.model.CardSize
import br.com.eucomunico.domain.model.GridDensity
import br.com.eucomunico.domain.model.SkillLevel
import br.com.eucomunico.domain.security.PinHasher
import br.com.eucomunico.speech.SpeechProblem
import br.com.eucomunico.speech.SpeechStatus
import br.com.eucomunico.speech.VoiceInfo
import br.com.eucomunico.speech.VoiceSelector
import br.com.eucomunico.ui.components.BigButton
import br.com.eucomunico.ui.components.ConfirmDialog
import br.com.eucomunico.ui.theme.AppColors
import java.util.Locale
import kotlin.math.roundToInt

@Composable
private fun StatusMessage(message: String?) {
    if (message == null) return
    Text(
        message,
        color = AppColors.Green,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier
            .testTag("status-message")
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
fun ProfileScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    GuardianScaffold("Perfil da criança", onBack) {
        val current = settings ?: return@GuardianScaffold
        SectionCard("Como a tela vai ficar") {
            Text(
                if (current.cardsOnlyMode) {
                    "Somente cartões: cada toque fala a palavra, sem montar frase."
                } else {
                    "Montagem de frase: os cartões escolhidos formam uma frase."
                },
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.testTag("profile-mode"),
            )
            LabeledSwitch(
                title = "Painel simples",
                supporting = "Sugestão pelos níveis: " +
                    (if (current.simplePanelSuggested) "ligado" else "desligado") +
                    ". Você pode escolher; ao mudar um nível, a sugestão volta a valer.",
                checked = current.cardsOnlyMode,
                onChange = { value -> viewModel.update { it.copy(simplePanelChoice = value) } },
                modifier = Modifier.testTag("switch-simple-panel"),
            )
            Text(
                "O painel simples é sugerido quando a leitura ou a fala está abaixo de " +
                    "Intermediário e a outra não é Avançada. A idade fica registrada, mas não " +
                    "muda a tela.",
            )
        }
        SectionCard("Idade") {
            RadioGroup(AgeRange.entries.toList(), current.ageRange, { it.displayName }) { age ->
                viewModel.update { it.copy(ageRange = age) }
            }
        }
        SectionCard("Nível de leitura") {
            RadioGroup(
                SkillLevel.entries.toList(), current.readingLevel,
                { "Leitura: ${it.displayName}" },
            ) { level ->
                // Tocar no nível já marcado não desfaz a escolha manual.
                if (level != current.readingLevel) {
                    viewModel.update { it.copy(readingLevel = level, simplePanelChoice = null) }
                }
            }
        }
        SectionCard("Nível de fala") {
            RadioGroup(
                SkillLevel.entries.toList(), current.speechLevel,
                { "Fala: ${it.displayName}" },
            ) { level ->
                if (level != current.speechLevel) {
                    viewModel.update { it.copy(speechLevel = level, simplePanelChoice = null) }
                }
            }
        }
    }
}

@Composable
fun AppearanceScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    GuardianScaffold("Aparência e sugestões", onBack) {
        val current = settings ?: return@GuardianScaffold
        SectionCard("Tamanho dos cartões") {
            RadioGroup(CardSize.entries.toList(), current.cardSize, { it.displayName }) { size ->
                viewModel.update { it.copy(cardSize = size) }
            }
        }
        SectionCard("Quantidade de opções por página") {
            RadioGroup(
                GridDensity.entries.toList(), current.gridDensity, { it.displayName },
            ) { density -> viewModel.update { it.copy(gridDensity = density) } }
        }
        SectionCard("Comportamento") {
            LabeledSwitch(
                title = "Sugestões automáticas",
                supporting = "Acrescenta sozinho “quero” ou “com”, sempre marcados como " +
                    "sugestão.",
                checked = current.automaticSuggestionsEnabled,
                onChange = { value ->
                    viewModel.update { it.copy(automaticSuggestionsEnabled = value) }
                },
                modifier = Modifier.testTag("switch-suggestions"),
            )
            LabeledSwitch(
                title = "Barra de sugestões",
                supporting = "Mostra palavras para completar a frase. Elas só entram quando " +
                    "são tocadas.",
                checked = current.suggestionBarEnabled,
                onChange = { value ->
                    viewModel.update { it.copy(suggestionBarEnabled = value) }
                },
                modifier = Modifier.testTag("switch-suggestion-bar"),
            )
            LabeledSwitch(
                title = "Som ao selecionar um cartão",
                checked = current.selectionSoundEnabled,
                onChange = { value -> viewModel.update { it.copy(selectionSoundEnabled = value) } },
            )
            LabeledSwitch(
                title = "Começar com a frase vazia",
                supporting = "Se ligado, a frase é apagada quando o aplicativo é aberto " +
                    "novamente depois de encerrado.",
                checked = current.clearPhraseOnStart,
                onChange = { value -> viewModel.update { it.copy(clearPhraseOnStart = value) } },
            )
        }
    }
}

private fun openVoiceInstaller(context: Context, action: String): Boolean = try {
    context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
} catch (_: ActivityNotFoundException) {
    false
} catch (_: SecurityException) {
    false
}

private const val TTS_SETTINGS_ACTION = "com.android.settings.TTS_SETTINGS"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val speech by viewModel.speech.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var installError by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        onDispose { viewModel.stopVoice() }
    }

    GuardianScaffold("Voz", onBack) {
        val current = settings ?: return@GuardianScaffold
        SectionCard("Situação") {
            Text(
                when {
                    speech.status == SpeechStatus.INITIALIZING -> "Verificando a voz…"
                    speech.problem == SpeechProblem.ENGINE_UNAVAILABLE ->
                        "O mecanismo de voz do aparelho não respondeu."
                    speech.status == SpeechStatus.UNAVAILABLE ->
                        "Não há voz em português instalada que funcione sem internet."
                    speech.problem == SpeechProblem.PLAYBACK_FAILED ->
                        "A última reprodução falhou. Teste a voz ou escolha outra."
                    speech.activeVoice?.let(VoiceSelector::isBrazilian) == false ->
                        "Usando uma voz em português de outro país. Instale o português " +
                            "(Brasil) se preferir."
                    else -> "Voz em português pronta para uso sem internet."
                },
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.testTag("voice-status"),
            )
            Text(
                "Como instalar: toque em “Instalar dados de voz”, escolha " +
                    "“Português (Brasil)” e baixe os arquivos. A instalação precisa de " +
                    "internet uma única vez. Depois, volte aqui e toque em “Verificar novamente”.",
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BigButton("Instalar dados de voz", {
                    installError = !openVoiceInstaller(
                        context, TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA,
                    ) && !openVoiceInstaller(context, TTS_SETTINGS_ACTION)
                })
                SecondaryButton("Configurações de voz", {
                    installError = !openVoiceInstaller(context, TTS_SETTINGS_ACTION)
                })
                SecondaryButton("Verificar novamente", viewModel::refreshVoices)
            }
            if (installError) {
                Text(
                    "Não consegui abrir. Nas Configurações do Android, procure por " +
                        "“Conversão de texto em voz”.",
                    color = AppColors.Red,
                )
            }
        }

        SectionCard("Velocidade da voz") {
            var rate by remember(current.speechRate) { mutableFloatStateOf(current.speechRate) }
            fun save(value: Float) {
                rate = value.coerceIn(AppSettings.MIN_SPEECH_RATE, AppSettings.MAX_SPEECH_RATE)
                val chosen = rate
                viewModel.update { it.copy(speechRate = chosen) }
            }
            val percent = "${(rate * 100).roundToInt()}%"
            Text("Velocidade: $percent", style = MaterialTheme.typography.titleMedium)
            Slider(
                value = rate,
                onValueChange = { rate = (it * 10).roundToInt() / 10f },
                onValueChangeFinished = { save(rate) },
                valueRange = AppSettings.MIN_SPEECH_RATE..AppSettings.MAX_SPEECH_RATE,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        contentDescription = "Velocidade da voz"
                        stateDescription = percent
                    },
            )
            // Alternativa ao gesto de arrastar.
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton("Mais devagar", { save(((rate - 0.1f) * 10).roundToInt() / 10f) })
                SecondaryButton("Mais rápido", { save(((rate + 0.1f) * 10).roundToInt() / 10f) })
                BigButton("Testar voz", viewModel::testVoice, icon = R.drawable.ic_falar)
                if (speech.speaking != null) {
                    BigButton("Parar", viewModel::stopVoice, icon = R.drawable.ic_parar)
                }
            }
        }

        if (speech.voices.isNotEmpty()) {
            SectionCard("Voz instalada") {
                Text("Somente vozes que funcionam sem internet são listadas.")
                val names = speech.voices.map { it.name }
                val selected = speech.activeVoice?.name ?: names.first()
                RadioGroup(
                    options = names,
                    selected = selected,
                    label = { name -> voiceLabel(speech.voices, name) },
                ) { name -> viewModel.update { it.copy(selectedVoice = name) } }
            }
        }
    }
}

private fun voiceLabel(voices: List<VoiceInfo>, name: String): String {
    val index = voices.indexOfFirst { it.name == name }
    val voice = voices.getOrNull(index) ?: return name
    val portuguese = Locale.forLanguageTag("pt-BR")
    val country = Locale.forLanguageTag(voice.localeTag).getDisplayCountry(portuguese)
    return "Voz ${index + 1} — $country ($name)"
}

@Composable
fun SecurityScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    var pin by rememberSaveable { mutableStateOf("") }
    var confirmation by rememberSaveable { mutableStateOf("") }
    DisposableEffect(Unit) {
        viewModel.clearMessage()
        onDispose { viewModel.clearMessage() }
    }

    GuardianScaffold("PIN de acesso", onBack) {
        val current = settings ?: return@GuardianScaffold
        val hasPin = current.guardianPinHash != null
        SectionCard(if (hasPin) "Trocar o PIN" else "Criar um PIN (opcional)") {
            Text(
                "O PIN evita o acesso acidental pela criança. Anote-o: se for esquecido, só é " +
                    "possível recuperar o acesso apagando os dados do aplicativo nas " +
                    "Configurações do Android, o que remove as personalizações.",
            )
            NumberField(
                "Novo PIN (${PinHasher.MIN_LENGTH} a ${PinHasher.MAX_LENGTH} números)",
                pin, { pin = it }, secret = true,
                modifier = Modifier.testTag("pin-new"),
            )
            NumberField(
                "Repita o PIN", confirmation, { confirmation = it }, secret = true,
                modifier = Modifier.testTag("pin-confirm"),
            )
            if (confirmation.isNotEmpty() && confirmation != pin) {
                Text("Os dois números precisam ser iguais.", color = AppColors.Red)
            }
            BigButton(
                "Salvar PIN",
                {
                    viewModel.setPin(pin)
                    pin = ""
                    confirmation = ""
                },
                enabled = PinHasher.isValidPin(pin) && pin == confirmation,
                modifier = Modifier.testTag("pin-save"),
            )
            if (hasPin) SecondaryButton("Remover o PIN", viewModel::removePin)
            StatusMessage(message)
        }
    }
}

private enum class DataAction(val title: String, val explanation: String, val confirm: String) {
    RESTORE(
        "Restaurar o conteúdo inicial?",
        "Os cartões e categorias originais voltam ao padrão, inclusive nome, imagem e ordem. " +
            "O que você criou é mantido.",
        "Restaurar",
    ),
    PHOTOS(
        "Excluir todas as fotografias?",
        "As fotos serão apagadas deste aparelho, os cartões voltam a usar pictogramas e a " +
            "frase atual é limpa.",
        "Excluir fotos",
    ),
    ERASE(
        "Apagar todos os dados personalizados?",
        "Serão apagados cartões e categorias criados, alterações, fotografias, a frase, as " +
            "preferências e o PIN. Não é possível desfazer.",
        "Apagar tudo",
    ),
}

@Composable
fun PrivacyScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val message by viewModel.message.collectAsStateWithLifecycle()
    var pending by rememberSaveable { mutableStateOf<String?>(null) }
    DisposableEffect(Unit) {
        viewModel.clearMessage()
        onDispose { viewModel.clearMessage() }
    }

    GuardianScaffold("Dados e privacidade", onBack) {
        SectionCard("O que fica guardado") {
            Text(
                "• Categorias e cartões, inclusive os que você criar.\n" +
                    "• Fotografias que você escolher (copiadas, sem dados de localização).\n" +
                    "• A frase que está sendo montada.\n" +
                    "• Preferências de tela e voz.\n" +
                    "• Faixa etária e níveis de leitura e fala, se você informar.\n" +
                    "• O PIN, guardado de forma codificada.",
            )
            Text(
                "Tudo fica somente neste aparelho, sem cópia na nuvem. O aplicativo não tem " +
                    "permissão de internet, não tem anúncios, não faz análise de uso nem " +
                    "rastreamento e não pede nome ou cadastro. A fala usa uma voz instalada no " +
                    "aparelho; o mecanismo de voz é fornecido pelo Android ou pelo fabricante.",
            )
            Text("Desinstalar o aplicativo apaga todos esses dados.")
        }
        SectionCard("Gerenciar") {
            SecondaryButton(
                "Restaurar o conteúdo inicial",
                { pending = DataAction.RESTORE.name },
                modifier = Modifier.testTag("restore-content"),
            )
            SecondaryButton(
                "Excluir fotografias",
                { pending = DataAction.PHOTOS.name },
                modifier = Modifier.testTag("delete-photos"),
            )
            BigButton(
                "Apagar todos os dados personalizados",
                { pending = DataAction.ERASE.name },
                colors = dangerColors(),
                modifier = Modifier.testTag("erase-all"),
            )
            StatusMessage(message)
        }
    }

    DataAction.entries.firstOrNull { it.name == pending }?.let { action ->
        ConfirmDialog(
            title = action.title,
            message = action.explanation,
            confirmText = action.confirm,
            dismissText = "Cancelar",
            onConfirm = {
                pending = null
                when (action) {
                    DataAction.RESTORE -> viewModel.restoreInitialContent()
                    DataAction.PHOTOS -> viewModel.deletePhotos()
                    DataAction.ERASE -> viewModel.eraseEverything()
                }
            },
            onDismiss = { pending = null },
        )
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    GuardianScaffold("Sobre e créditos", onBack) {
        SectionCard("Eu Comunico ${BuildConfig.VERSION_NAME}") {
            Text(
                "Ferramenta de Comunicação Aumentativa e Alternativa (CAA) para apoiar a " +
                    "comunicação no dia a dia.",
            )
            Text(
                "É um recurso complementar. Não faz diagnóstico, não é um tratamento e não " +
                    "substitui o acompanhamento de profissionais como fonoaudiólogos, " +
                    "terapeutas ocupacionais, psicólogos, médicos e educadores.",
                style = MaterialTheme.typography.titleMedium,
            )
        }
        SectionCard("Créditos") {
            Text(
                "Pictogramas, ícones da interface e sons: criados especificamente para o " +
                    "projeto Eu Comunico. Nenhum pictograma de terceiros é utilizado. " +
                    "Ícone do aplicativo: fornecido pelo responsável pelo projeto.",
            )
            Text(
                "Bibliotecas: Android Jetpack e Kotlin (licença Apache 2.0). A voz é fornecida " +
                    "pelo mecanismo de texto em voz instalado no aparelho.",
            )
        }
    }
}
