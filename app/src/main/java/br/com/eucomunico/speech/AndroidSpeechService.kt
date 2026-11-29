package br.com.eucomunico.speech

import android.content.Context
import android.media.AudioAttributes
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Fala com o [TextToSpeech] nativo usando somente vozes instaladas e offline.
 * Todos os métodos devem ser chamados na thread principal. O texto nunca é registrado em log.
 */
class AndroidSpeechService(context: Context) : SpeechService {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow(SpeechState())
    override val state: StateFlow<SpeechState> = _state.asStateFlow()

    private var engine: TextToSpeech? = null
    private var initialized = false
    private var engineVoices: List<Voice> = emptyList()
    private var rate = 1f
    private var preferredVoice: String? = null
    private var utteranceCounter = 0
    private var currentUtterance: String? = null

    /** Pedido feito enquanto o mecanismo ainda iniciava. */
    private var pending: Triple<String, SpeakingTarget, Long?>? = null

    override fun start() {
        if (engine != null) return
        initialized = false
        _state.value = SpeechState(SpeechStatus.INITIALIZING)
        var created: TextToSpeech? = null
        created = TextToSpeech(appContext) { status ->
            // O post só executa depois que `start` termina. Respostas de um mecanismo já
            // liberado são ignoradas.
            mainHandler.post { if (created === engine) onInitialized(status) }
        }
        engine = created
        // Um mecanismo que nunca responde não pode deixar o botão FALAR sem retorno.
        mainHandler.postDelayed(
            {
                if (created === engine && !initialized) {
                    unavailable(SpeechProblem.ENGINE_UNAVAILABLE)
                    initialized = true
                }
            },
            INIT_TIMEOUT_MILLIS,
        )
    }

    override fun refresh() {
        val current = engine
        if (current == null || (initialized && _state.value.status == SpeechStatus.UNAVAILABLE)) {
            // Um mecanismo novo enxerga vozes instaladas depois da inicialização anterior.
            shutdown()
            start()
        } else if (initialized) {
            selectVoice()
        }
    }

    override fun speak(text: String, target: SpeakingTarget, tokenId: Long?) {
        if (text.isBlank()) return
        val status = _state.value.status
        if (engine == null || status == SpeechStatus.UNAVAILABLE) {
            // Tenta novamente: o responsável pode ter instalado a voz.
            shutdown()
            pending = Triple(text, target, tokenId)
            start()
            return
        }
        if (!initialized) {
            pending = Triple(text, target, tokenId)
            return
        }
        val tts = engine ?: return
        // Revalida a voz antes de cada fala: nunca usar uma voz de rede.
        if (!selectVoice()) return
        tts.setSpeechRate(rate)
        val id = "fala-${++utteranceCounter}"
        currentUtterance = id
        _state.update { it.copy(speaking = target, speakingTokenId = tokenId, problem = null) }
        if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS) {
            finish(id, failed = true)
        }
    }

    override fun stop() {
        pending = null
        currentUtterance = null
        engine?.stop()
        _state.update { it.copy(speaking = null, speakingTokenId = null) }
    }

    override fun configure(rate: Float, voiceName: String?) {
        this.rate = rate
        val voiceChanged = preferredVoice != voiceName
        preferredVoice = voiceName
        if (voiceChanged && initialized && _state.value.speaking == null) selectVoice()
    }

    override fun shutdown() {
        pending = null
        currentUtterance = null
        initialized = false
        engineVoices = emptyList()
        engine?.let {
            it.stop()
            it.shutdown()
        }
        engine = null
        _state.value = SpeechState(SpeechStatus.INITIALIZING)
    }

    private fun onInitialized(status: Int) {
        val tts = engine ?: return
        initialized = true
        if (status != TextToSpeech.SUCCESS) {
            unavailable(SpeechProblem.ENGINE_UNAVAILABLE)
            return
        }
        tts.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build(),
        )
        tts.setOnUtteranceProgressListener(progressListener)
        val ready = selectVoice()
        val request = pending
        pending = null
        if (ready && request != null) speak(request.first, request.second, request.third)
    }

    /** Aplica a melhor voz offline em português. Retorna `false` se não houver nenhuma. */
    private fun selectVoice(): Boolean {
        val tts = engine ?: return false
        engineVoices = runCatching { tts.voices?.filterNotNull() }.getOrNull().orEmpty()
        val infos = engineVoices.map { it.toInfo() }
        val chosen = VoiceSelector.choose(infos, preferredVoice)
        val voice = engineVoices.firstOrNull { it.name == chosen?.name }
        if (chosen == null || voice == null || tts.setVoice(voice) != TextToSpeech.SUCCESS) {
            unavailable(SpeechProblem.NO_PORTUGUESE_VOICE)
            return false
        }
        _state.update {
            it.copy(
                status = SpeechStatus.READY,
                voices = VoiceSelector.usable(infos),
                activeVoice = chosen,
                problem = it.problem.takeIf { p -> p == SpeechProblem.PLAYBACK_FAILED },
            )
        }
        return true
    }

    private fun unavailable(problem: SpeechProblem) {
        pending = null
        currentUtterance = null
        _state.value = SpeechState(SpeechStatus.UNAVAILABLE, problem = problem)
    }

    private fun finish(utteranceId: String, failed: Boolean) {
        if (utteranceId != currentUtterance) return
        currentUtterance = null
        _state.update {
            it.copy(
                speaking = null,
                speakingTokenId = null,
                problem = if (failed) SpeechProblem.PLAYBACK_FAILED else null,
            )
        }
    }

    private val progressListener = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String) = Unit

        override fun onDone(utteranceId: String) {
            mainHandler.post { finish(utteranceId, failed = false) }
        }

        override fun onStop(utteranceId: String, interrupted: Boolean) {
            mainHandler.post { finish(utteranceId, failed = false) }
        }

        @Deprecated("Exigido pela API; versões atuais usam a variante com código de erro.")
        override fun onError(utteranceId: String) {
            mainHandler.post { finish(utteranceId, failed = true) }
        }

        override fun onError(utteranceId: String, errorCode: Int) {
            mainHandler.post { finish(utteranceId, failed = true) }
        }
    }

    private companion object {
        const val INIT_TIMEOUT_MILLIS = 10_000L
    }

    private fun Voice.toInfo() = VoiceInfo(
        name = name,
        localeTag = locale.toLanguageTag(),
        requiresNetwork = isNetworkConnectionRequired,
        installed = features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) != true,
        quality = quality,
    )
}
