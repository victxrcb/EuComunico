package br.com.eucomunico

import br.com.eucomunico.data.ImageStorage
import br.com.eucomunico.data.RoomContentRepository
import br.com.eucomunico.data.RoomPhraseRepository
import br.com.eucomunico.data.local.AppDatabase
import br.com.eucomunico.domain.PersonalDataManager
import br.com.eucomunico.domain.phrase.PhraseSession
import br.com.eucomunico.domain.repository.ContentRepository
import br.com.eucomunico.domain.repository.SettingsRepository
import br.com.eucomunico.speech.SpeechService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

/** Injeção de dependências manual. Os testes montam o contêiner com implementações próprias. */
class AppContainer(
    database: AppDatabase,
    val settingsRepository: SettingsRepository,
    val speech: SpeechService,
    val imageStorage: ImageStorage,
    val scope: CoroutineScope,
) {
    val contentRepository: ContentRepository = RoomContentRepository(database)
    val phraseSession =
        PhraseSession(RoomPhraseRepository(database), settingsRepository, scope)
    val personalData =
        PersonalDataManager(contentRepository, phraseSession, settingsRepository, imageStorage)

    /** A área do responsável fica liberada apenas em memória, enquanto está aberta. */
    var guardianUnlocked: Boolean = false

    fun initialize() {
        scope.launch {
            try {
                contentRepository.ensureSeeded()
                imageStorage.deleteUnused(contentRepository.imageReferencesInUse())
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                // Sem armazenamento o aplicativo ainda abre; a próxima abertura tenta de novo.
            }
        }
        scope.launch {
            settingsRepository.settings
                .map { it.speechRate to it.selectedVoice }
                .distinctUntilChanged()
                .onEach { (rate, voice) -> speech.configure(rate, voice) }
                .collect()
        }
    }
}
