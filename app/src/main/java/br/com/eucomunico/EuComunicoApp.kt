package br.com.eucomunico

import android.app.Application
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import br.com.eucomunico.data.DataStoreSettingsRepository
import br.com.eucomunico.data.ImageStorage
import br.com.eucomunico.data.local.AppDatabase
import br.com.eucomunico.speech.AndroidSpeechService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

open class EuComunicoApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = createContainer()
        container.initialize()
    }

    protected open fun createContainer(): AppContainer = AppContainer(
        database = Room.databaseBuilder(this, AppDatabase::class.java, AppDatabase.NAME).build(),
        settingsRepository = DataStoreSettingsRepository(
            PreferenceDataStoreFactory.create { preferencesDataStoreFile("settings") },
        ),
        speech = AndroidSpeechService(this),
        imageStorage = ImageStorage(this),
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
    )
}
