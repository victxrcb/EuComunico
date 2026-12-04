package br.com.eucomunico.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import br.com.eucomunico.domain.model.AgeRange
import br.com.eucomunico.domain.model.AppSettings
import br.com.eucomunico.domain.model.CardSize
import br.com.eucomunico.domain.model.GridDensity
import br.com.eucomunico.domain.model.SkillLevel
import br.com.eucomunico.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    override val settings: Flow<AppSettings> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { it.toSettings() }

    override suspend fun update(transform: (AppSettings) -> AppSettings) {
        dataStore.edit { preferences ->
            preferences.write(transform(preferences.toSettings()))
        }
    }

    override suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    private object Keys {
        val cardSize = stringPreferencesKey("card_size")
        val gridDensity = stringPreferencesKey("grid_density")
        val speechRate = floatPreferencesKey("speech_rate")
        val voice = stringPreferencesKey("selected_voice")
        val suggestions = booleanPreferencesKey("automatic_suggestions")
        val suggestionBar = booleanPreferencesKey("suggestion_bar")
        val pinHash = stringPreferencesKey("guardian_pin_hash")
        val sound = booleanPreferencesKey("selection_sound")
        val clearOnStart = booleanPreferencesKey("clear_phrase_on_start")
        val ageRange = stringPreferencesKey("child_age_range")
        val readingLevel = stringPreferencesKey("child_reading_level")
        val speechLevel = stringPreferencesKey("child_speech_level")
        val simplePanel = booleanPreferencesKey("simple_panel_choice")
        val welcomeSeen = booleanPreferencesKey("welcome_seen")
    }

    private fun Preferences.toSettings(): AppSettings {
        val defaults = AppSettings()
        return AppSettings(
            cardSize = CardSize.entries.firstOrNull { it.name == this[Keys.cardSize] }
                ?: defaults.cardSize,
            gridDensity = GridDensity.entries.firstOrNull { it.name == this[Keys.gridDensity] }
                ?: defaults.gridDensity,
            speechRate = (this[Keys.speechRate] ?: defaults.speechRate)
                .coerceIn(AppSettings.MIN_SPEECH_RATE, AppSettings.MAX_SPEECH_RATE),
            selectedVoice = this[Keys.voice],
            automaticSuggestionsEnabled = this[Keys.suggestions] ?: defaults.automaticSuggestionsEnabled,
            suggestionBarEnabled = this[Keys.suggestionBar] ?: defaults.suggestionBarEnabled,
            guardianPinHash = this[Keys.pinHash],
            selectionSoundEnabled = this[Keys.sound] ?: defaults.selectionSoundEnabled,
            clearPhraseOnStart = this[Keys.clearOnStart] ?: defaults.clearPhraseOnStart,
            ageRange = AgeRange.entries.firstOrNull { it.name == this[Keys.ageRange] }
                ?: defaults.ageRange,
            readingLevel = SkillLevel.entries.firstOrNull { it.name == this[Keys.readingLevel] }
                ?: defaults.readingLevel,
            speechLevel = SkillLevel.entries.firstOrNull { it.name == this[Keys.speechLevel] }
                ?: defaults.speechLevel,
            simplePanelChoice = this[Keys.simplePanel],
            welcomeSeen = this[Keys.welcomeSeen] ?: defaults.welcomeSeen,
        )
    }

    private fun MutablePreferences.write(value: AppSettings) {
        this[Keys.cardSize] = value.cardSize.name
        this[Keys.gridDensity] = value.gridDensity.name
        this[Keys.speechRate] = value.speechRate
        this[Keys.suggestions] = value.automaticSuggestionsEnabled
        this[Keys.suggestionBar] = value.suggestionBarEnabled
        this[Keys.sound] = value.selectionSoundEnabled
        this[Keys.clearOnStart] = value.clearPhraseOnStart
        this[Keys.ageRange] = value.ageRange.name
        this[Keys.readingLevel] = value.readingLevel.name
        this[Keys.speechLevel] = value.speechLevel.name
        this[Keys.welcomeSeen] = value.welcomeSeen
        value.simplePanelChoice?.let { this[Keys.simplePanel] = it } ?: remove(Keys.simplePanel)
        value.selectedVoice?.let { this[Keys.voice] = it } ?: remove(Keys.voice)
        value.guardianPinHash?.let { this[Keys.pinHash] = it } ?: remove(Keys.pinHash)
    }
}
