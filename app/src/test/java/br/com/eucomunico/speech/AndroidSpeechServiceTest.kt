package br.com.eucomunico.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowTextToSpeech
import java.util.Locale
import java.util.concurrent.TimeUnit

/** Exercita o serviço real sobre o TextToSpeech simulado do Robolectric. */
@RunWith(AndroidJUnit4::class)
class AndroidSpeechServiceTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val service = AndroidSpeechService(context)

    @Before
    fun setUp() = ShadowTextToSpeech.reset()

    private fun voice(name: String, locale: String = "pt-BR", network: Boolean = false) =
        Voice(
            name, Locale.forLanguageTag(locale), Voice.QUALITY_HIGH, Voice.LATENCY_LOW,
            network, emptySet(),
        )

    private fun initialize(status: Int = TextToSpeech.SUCCESS): ShadowTextToSpeech {
        service.start()
        val shadow = shadowOf(ShadowTextToSpeech.getLastTextToSpeechInstance())
        shadow.onInitListener.onInit(status)
        ShadowLooper.idleMainLooper()
        return shadow
    }

    @Test
    fun `fica pronto com voz local em portugues e fala o texto`() {
        ShadowTextToSpeech.addVoice(voice("nuvem", network = true))
        ShadowTextToSpeech.addVoice(voice("local"))
        val shadow = initialize()

        assertEquals(SpeechStatus.READY, service.state.value.status)
        assertEquals("local", service.state.value.activeVoice?.name)
        assertEquals(listOf("local"), service.state.value.voices.map { it.name })

        service.speak("eu quero água", SpeakingTarget.PHRASE)

        assertEquals("eu quero água", shadow.lastSpokenText)
        assertEquals("local", shadow.currentVoice?.name)
        ShadowLooper.idleMainLooper()
        assertNull(service.state.value.speaking)
    }

    @Test
    fun `sem voz offline em portugues informa o problema e nao fala`() {
        ShadowTextToSpeech.addVoice(voice("nuvem", network = true))
        ShadowTextToSpeech.addVoice(voice("ingles", "en-US"))
        val shadow = initialize()

        assertEquals(SpeechStatus.UNAVAILABLE, service.state.value.status)
        assertEquals(SpeechProblem.NO_PORTUGUESE_VOICE, service.state.value.problem)

        service.speak("eu quero água", SpeakingTarget.PHRASE)
        ShadowLooper.idleMainLooper()
        assertNull(shadow.lastSpokenText)
    }

    @Test
    fun `mecanismo com falha informa o problema`() {
        initialize(TextToSpeech.ERROR)

        assertEquals(SpeechProblem.ENGINE_UNAVAILABLE, service.state.value.problem)
    }

    @Test
    fun `pedido durante a inicializacao e falado quando fica pronto`() {
        ShadowTextToSpeech.addVoice(voice("local"))
        service.speak("ajuda", SpeakingTarget.WORD)
        val shadow = initialize()

        assertEquals("ajuda", shadow.lastSpokenText)
    }

    @Test
    fun `depois de instalar a voz uma nova verificacao deixa pronto`() {
        initialize()
        assertEquals(SpeechStatus.UNAVAILABLE, service.state.value.status)
        ShadowTextToSpeech.addVoice(voice("local"))

        service.refresh()
        shadowOf(ShadowTextToSpeech.getLastTextToSpeechInstance())
            .onInitListener.onInit(TextToSpeech.SUCCESS)
        ShadowLooper.idleMainLooper()

        assertEquals(SpeechStatus.READY, service.state.value.status)
    }

    @Test
    fun `mecanismo que nunca responde vira erro`() {
        service.start()

        ShadowLooper.idleMainLooper(11, TimeUnit.SECONDS)

        assertEquals(SpeechProblem.ENGINE_UNAVAILABLE, service.state.value.problem)
    }

    @Test
    fun `shutdown libera o mecanismo`() {
        ShadowTextToSpeech.addVoice(voice("local"))
        val shadow = initialize()

        service.shutdown()

        assertTrue(shadow.isShutdown)
    }
}
