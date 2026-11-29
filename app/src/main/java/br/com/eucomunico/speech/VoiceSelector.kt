package br.com.eucomunico.speech

import java.util.Locale

/** Escolha de voz, separada do Android para poder ser testada. */
object VoiceSelector {

    /**
     * Vozes em português que funcionam sem internet. Vozes de rede são excluídas porque
     * enviariam as frases da criança a um servidor. O português do Brasil vem primeiro.
     */
    fun usable(voices: Collection<VoiceInfo>): List<VoiceInfo> = voices
        .filter { it.installed && !it.requiresNetwork && language(it) == "pt" }
        .sortedWith(
            compareByDescending<VoiceInfo> { isBrazilian(it) }
                .thenByDescending { it.quality }
                .thenBy { it.name },
        )

    /** A voz escolhida pelo responsável, se ainda for utilizável; senão, a melhor. */
    fun choose(voices: Collection<VoiceInfo>, preferredName: String?): VoiceInfo? {
        val usable = usable(voices)
        return usable.firstOrNull { it.name == preferredName } ?: usable.firstOrNull()
    }

    fun isBrazilian(voice: VoiceInfo): Boolean =
        Locale.forLanguageTag(voice.localeTag).country.equals("BR", ignoreCase = true)

    private fun language(voice: VoiceInfo): String =
        Locale.forLanguageTag(voice.localeTag).language
}
