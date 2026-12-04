package br.com.eucomunico.domain

import br.com.eucomunico.domain.model.AppSettings
import br.com.eucomunico.domain.model.SkillLevel
import br.com.eucomunico.domain.model.SkillLevel.ADVANCED
import br.com.eucomunico.domain.model.SkillLevel.BASIC
import br.com.eucomunico.domain.model.SkillLevel.INITIAL
import br.com.eucomunico.domain.model.SkillLevel.INTERMEDIATE
import org.junit.Assert.assertEquals
import org.junit.Test

class PanelModeTest {

    @Test
    fun `sugestao do painel simples para todas as combinacoes`() {
        val simple = setOf(
            INITIAL to INITIAL, INITIAL to BASIC, INITIAL to INTERMEDIATE,
            BASIC to BASIC, BASIC to INTERMEDIATE,
        )
        for (reading in SkillLevel.entries) {
            for (speech in SkillLevel.entries) {
                val expected = reading to speech in simple || speech to reading in simple
                val settings = AppSettings(readingLevel = reading, speechLevel = speech)
                assertEquals("$reading + $speech", expected, settings.cardsOnlyMode)
            }
        }
    }

    @Test
    fun `escolha manual prevalece sobre a sugestao`() {
        assertEquals(true, AppSettings(simplePanelChoice = true).cardsOnlyMode)
        assertEquals(
            false,
            AppSettings(readingLevel = INITIAL, simplePanelChoice = false).cardsOnlyMode,
        )
    }
}
