package br.com.eucomunico.speech

import kotlinx.coroutines.flow.StateFlow

/** Voz instalada no aparelho. */
data class VoiceInfo(
    val name: String,
    val localeTag: String,
    val requiresNetwork: Boolean,
    val installed: Boolean,
    val quality: Int = 0,
)

enum class SpeechProblem {
    /** Nenhum mecanismo de voz disponível ou ele falhou ao iniciar. */
    ENGINE_UNAVAILABLE,

    /** Não há voz em português instalada e utilizável sem internet. */
    NO_PORTUGUESE_VOICE,

    /** A fala foi pedida, mas o mecanismo devolveu erro. */
    PLAYBACK_FAILED,
}

enum class SpeechStatus { INITIALIZING, READY, UNAVAILABLE }

/** O que está sendo falado agora. */
enum class SpeakingTarget { PHRASE, WORD }

data class SpeechState(
    val status: SpeechStatus = SpeechStatus.INITIALIZING,
    val speaking: SpeakingTarget? = null,
    /** Id do token da frase em reprodução, quando é uma única palavra. */
    val speakingTokenId: Long? = null,
    /** Vozes em português disponíveis offline. */
    val voices: List<VoiceInfo> = emptyList(),
    val activeVoice: VoiceInfo? = null,
    val problem: SpeechProblem? = null,
)

/** Fala local. Implementações nunca podem enviar o texto a servidores. */
interface SpeechService {
    val state: StateFlow<SpeechState>

    /** Prepara o mecanismo. Pode ser chamado várias vezes. */
    fun start()

    /** Verifica de novo as vozes (por exemplo, depois de o responsável instalar uma). */
    fun refresh()

    fun speak(text: String, target: SpeakingTarget, tokenId: Long? = null)

    fun stop()

    fun configure(rate: Float, voiceName: String?)

    /** Libera o mecanismo. [start] pode reativá-lo. */
    fun shutdown()
}
