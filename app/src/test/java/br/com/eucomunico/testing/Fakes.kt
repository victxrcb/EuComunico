package br.com.eucomunico.testing

import androidx.room.Room
import br.com.eucomunico.AppContainer
import br.com.eucomunico.EuComunicoApp
import br.com.eucomunico.data.ImageStorage
import br.com.eucomunico.data.SeedContent
import br.com.eucomunico.data.local.AppDatabase
import br.com.eucomunico.domain.model.AppSettings
import br.com.eucomunico.domain.model.CommunicationCard
import br.com.eucomunico.domain.model.PhraseToken
import br.com.eucomunico.domain.repository.PhraseRepository
import br.com.eucomunico.domain.repository.SettingsRepository
import br.com.eucomunico.speech.SpeakingTarget
import br.com.eucomunico.speech.SpeechProblem
import br.com.eucomunico.speech.SpeechService
import br.com.eucomunico.speech.SpeechState
import br.com.eucomunico.speech.SpeechStatus
import br.com.eucomunico.speech.VoiceInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

class FakeSpeechService : SpeechService {
    private val voice = VoiceInfo("pt-br-local", "pt-BR", requiresNetwork = false, installed = true)
    private val ready = SpeechState(SpeechStatus.READY, voices = listOf(voice), activeVoice = voice)

    private val _state = MutableStateFlow(ready)
    override val state: StateFlow<SpeechState> = _state

    val spoken = mutableListOf<String>()
    var stopCount = 0
    var configuredRate: Float? = null

    override fun start() = Unit
    override fun refresh() = Unit

    override fun speak(text: String, target: SpeakingTarget, tokenId: Long?) {
        if (_state.value.status != SpeechStatus.READY) return
        spoken += text
        _state.update { it.copy(speaking = target, speakingTokenId = tokenId) }
    }

    override fun stop() {
        stopCount++
        _state.update { it.copy(speaking = null, speakingTokenId = null) }
    }

    override fun configure(rate: Float, voiceName: String?) {
        configuredRate = rate
    }

    override fun shutdown() = Unit

    fun finishSpeaking() = _state.update { it.copy(speaking = null, speakingTokenId = null) }

    fun fail(problem: SpeechProblem = SpeechProblem.NO_PORTUGUESE_VOICE) {
        _state.value = SpeechState(SpeechStatus.UNAVAILABLE, problem = problem)
    }
}

class FakeSettingsRepository(initial: AppSettings = AppSettings()) : SettingsRepository {
    private val current = MutableStateFlow(initial)
    override val settings = current

    override suspend fun update(transform: (AppSettings) -> AppSettings) = current.update(transform)

    override suspend fun clear() {
        current.value = AppSettings()
    }
}

class FakePhraseRepository(var stored: List<PhraseToken> = emptyList()) : PhraseRepository {
    var failOnSave = false

    override suspend fun load(): List<PhraseToken> = stored

    override suspend fun save(tokens: List<PhraseToken>) {
        if (failOnSave) error("disco cheio")
        stored = tokens
    }
}

/** Cartão da biblioteca inicial pela chave, como "eu" ou "passear". */
fun seedCard(key: String): CommunicationCard =
    SeedContent.cards.single { it.id.substringAfterLast('.') == key }

/** Aplicação usada nos testes: banco em memória e voz falsa. */
class TestApp : EuComunicoApp() {
    val speech = FakeSpeechService()
    /** Por padrão, como quem já passou pela apresentação do primeiro acesso. */
    val settings = FakeSettingsRepository(AppSettings(welcomeSeen = true))
    lateinit var database: AppDatabase
        private set

    override fun createContainer(): AppContainer {
        database = Room.inMemoryDatabaseBuilder(this, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        return AppContainer(
            database = database,
            settingsRepository = settings,
            speech = speech,
            imageStorage = ImageStorage(this),
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
        )
    }
}
