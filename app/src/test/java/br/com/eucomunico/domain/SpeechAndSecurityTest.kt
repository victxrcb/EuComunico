package br.com.eucomunico.domain

import br.com.eucomunico.domain.security.PinHasher
import br.com.eucomunico.speech.VoiceInfo
import br.com.eucomunico.speech.VoiceSelector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceSelectorTest {
    private fun voice(
        name: String,
        tag: String = "pt-BR",
        network: Boolean = false,
        installed: Boolean = true,
        quality: Int = 300,
    ) = VoiceInfo(name, tag, network, installed, quality)

    @Test
    fun `nunca escolhe voz de rede nem voz nao instalada`() {
        val voices = listOf(
            voice("nuvem", network = true, quality = 500),
            voice("ausente", installed = false, quality = 500),
            voice("local"),
        )
        assertEquals("local", VoiceSelector.choose(voices, preferredName = "nuvem")?.name)
    }

    @Test
    fun `prefere portugues do Brasil`() {
        val voices = listOf(voice("portugal", "pt-PT", quality = 500), voice("brasil"))
        assertEquals("brasil", VoiceSelector.choose(voices, null)?.name)
    }

    @Test
    fun `respeita a voz escolhida pelo responsavel`() {
        val voices = listOf(voice("a"), voice("b"))
        assertEquals("b", VoiceSelector.choose(voices, "b")?.name)
        assertEquals("a", VoiceSelector.choose(voices, "removida")?.name)
    }

    @Test
    fun `sem voz em portugues retorna nulo`() {
        val voices = listOf(voice("en", "en-US"), voice("nuvem", network = true))
        assertNull(VoiceSelector.choose(voices, null))
    }
}

class PinHasherTest {
    @Test
    fun `verifica o pin correto e recusa os demais`() {
        val stored = PinHasher.hash("4821")
        assertTrue(PinHasher.verify("4821", stored))
        assertFalse(PinHasher.verify("4822", stored))
        assertFalse(PinHasher.verify("", stored))
    }

    @Test
    fun `nao grava o pin em texto puro e usa sal aleatorio`() {
        val first = PinHasher.hash("123456")
        assertFalse(first.contains("123456"))
        assertNotEquals(first, PinHasher.hash("123456"))
    }

    @Test
    fun `valor corrompido nao libera o acesso`() {
        assertFalse(PinHasher.verify("1234", ""))
        assertFalse(PinHasher.verify("1234", "v1:abc:xx:yy"))
        assertFalse(PinHasher.verify("1234", "v1:10:@@@:@@@"))
    }

    @Test
    fun `valida tamanho e digitos`() {
        assertTrue(PinHasher.isValidPin("1234"))
        assertFalse(PinHasher.isValidPin("123"))
        assertFalse(PinHasher.isValidPin("12a4"))
        assertFalse(PinHasher.isValidPin("123456789"))
    }
}
