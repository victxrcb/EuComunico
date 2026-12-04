package br.com.eucomunico.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.eucomunico.data.local.AppDatabase
import br.com.eucomunico.domain.PersonalDataManager
import br.com.eucomunico.domain.model.AgeRange
import br.com.eucomunico.domain.model.AppSettings
import br.com.eucomunico.domain.model.SkillLevel
import br.com.eucomunico.domain.model.CardSize
import br.com.eucomunico.domain.model.GridDensity
import br.com.eucomunico.domain.model.SemanticType
import br.com.eucomunico.domain.model.TokenOrigin
import br.com.eucomunico.domain.phrase.PhraseComposer
import br.com.eucomunico.domain.phrase.PhraseSession
import br.com.eucomunico.sentencerules.CompletionEngine
import br.com.eucomunico.testing.FakeSettingsRepository
import br.com.eucomunico.testing.seedCard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class SettingsPersistenceTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `configuracoes sao persistidas`() = runBlocking {
        val file = File(context.filesDir, "teste.preferences_pb")
        val changed = AppSettings(
            ageRange = AgeRange.FROM_4_TO_6,
            readingLevel = SkillLevel.INITIAL,
            speechLevel = SkillLevel.ADVANCED,
            simplePanelChoice = true,
            welcomeSeen = true,
            cardSize = CardSize.LARGE,
            gridDensity = GridDensity.FEW,
            speechRate = 1.2f,
            selectedVoice = "pt-br-x-abc-local",
            automaticSuggestionsEnabled = false,
            suggestionBarEnabled = false,
            guardianPinHash = "v1:1:a:b",
            selectionSoundEnabled = true,
            clearPhraseOnStart = true,
        )

        // Primeira "execução" do aplicativo.
        val firstJob = Job()
        val first = DataStoreSettingsRepository(
            PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + firstJob)) { file },
        )
        assertEquals(AppSettings(), first.settings.first())
        first.update { changed }
        first.update { it.copy(speechRate = 1.1f) }
        firstJob.cancelAndJoin()

        // Segunda execução lê do mesmo arquivo.
        val secondScope = CoroutineScope(Dispatchers.IO + Job())
        val second = DataStoreSettingsRepository(
            PreferenceDataStoreFactory.create(scope = secondScope) { file },
        )
        assertEquals(changed.copy(speechRate = 1.1f), second.settings.first())

        second.update { it.copy(guardianPinHash = null, selectedVoice = null) }
        assertEquals(null, second.settings.first().guardianPinHash)
        second.clear()
        assertEquals(AppSettings(), second.settings.first())
        secondScope.cancel()
    }
}

@RunWith(AndroidJUnit4::class)
class ContentRepositoryTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var database: AppDatabase
    private lateinit var content: RoomContentRepository

    @Before
    fun setUp() = runBlocking {
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        content = RoomContentRepository(database)
        content.ensureSeeded()
    }

    @After
    fun tearDown() = database.close()

    private suspend fun labels(categoryKey: String) = content.cards.first()
        .filter { it.categoryId == "category.$categoryKey" }
        .map { it.label }

    @Test
    fun `biblioteca inicial tem as seis categorias e todos os itens`() = runBlocking {
        assertEquals(
            listOf("Pessoas", "Sentimentos", "Necessidades", "Ações", "Lugares", "Respostas"),
            content.categories.first().map { it.name },
        )
        assertEquals(
            listOf(
                "Eu", "Mamãe", "Papai", "Irmão", "Irmã", "Avó", "Avô",
                "Professor ou professora", "Amigo ou amiga",
            ),
            labels("pessoas"),
        )
        assertEquals(
            listOf("Feliz", "Triste", "Bravo", "Com medo", "Calmo"),
            labels("sentimentos"),
        )
        assertEquals(
            listOf(
                "Água", "Comida", "Banheiro", "Sono", "Descanso", "Dor", "Ajuda", "Calor", "Frio",
            ),
            labels("necessidades"),
        )
        assertEquals(
            listOf(
                "Brincar", "Passear", "Comer", "Beber", "Dormir", "Assistir", "Estudar", "Parar",
            ),
            labels("acoes"),
        )
        assertEquals(listOf("Casa", "Escola", "Parque", "Clínica"), labels("lugares"))
        assertEquals(
            listOf("Sim", "Não", "Quero", "Não quero", "Gosto", "Não gosto"),
            labels("respostas"),
        )
    }

    @Test
    fun `semear de novo nao sobrescreve personalizacoes`() = runBlocking {
        content.saveCard(seedCard("mamae").copy(label = "Mãezinha"))

        content.ensureSeeded()

        assertEquals("Mãezinha", content.getCard("card.pessoas.mamae")?.label)
    }

    @Test
    fun `editar categoria mantem os cartoes`() = runBlocking {
        val category = content.categories.first().first()

        content.updateCategory(category.copy(name = "Minha família"))

        assertEquals(9, labels("pessoas").size)
    }

    @Test
    fun `reordena cartoes e categorias`() = runBlocking {
        content.moveCard("card.pessoas.mamae", -1)
        content.moveCategory("category.lugares", -1)
        content.moveCard("card.pessoas.mamae", -1) // já é o primeiro

        assertEquals(listOf("Mamãe", "Eu"), labels("pessoas").take(2))
        assertEquals(
            listOf("Pessoas", "Sentimentos", "Necessidades", "Lugares", "Ações", "Respostas"),
            content.categories.first().map { it.name },
        )
    }

    @Test
    fun `restaurar volta os originais e mantem o que foi criado`() = runBlocking {
        val custom = content.addCategory("Favoritos", "pic:estrela")
        val card = seedCard("agua").copy(
            id = "card.custom.1", categoryId = "category.pessoas", label = "Tia",
            isBuiltIn = false, semanticType = SemanticType.PERSON,
        )
        content.saveCard(card)
        content.saveCard(seedCard("eu").copy(label = "Euzinho", enabled = false))

        content.restoreBuiltInContent()

        assertEquals("Eu", content.getCard("card.pessoas.eu")?.label)
        assertEquals(true, content.getCard("card.pessoas.eu")?.enabled)
        assertEquals("Tia", labels("pessoas").last())
        assertEquals(custom, content.categories.first().last().id)
    }

    @Test
    fun `originais nao podem ser excluidos e apagar tudo volta ao inicio`() = runBlocking {
        content.deleteCard("card.pessoas.eu")
        content.deleteCategory("category.pessoas")
        assertEquals(9, labels("pessoas").size)
        val custom = content.addCategory("Favoritos", "pic:estrela")
        content.saveCard(
            seedCard("agua").copy(id = "card.custom.1", categoryId = custom, isBuiltIn = false),
        )

        content.resetAll()

        assertEquals(6, content.categories.first().size)
        assertEquals(SeedContent.cards.size, content.cards.first().size)
    }

    @Test
    fun `frase com sugestoes sobrevive ao fechamento do banco`() = runBlocking {
        val name = "frase_teste.db"
        context.deleteDatabase(name)
        val composer = PhraseComposer()
        var tokens = composer.addCard(emptyList(), seedCard("eu"), true)
        tokens = composer.addCard(tokens, seedCard("passear"), true)
        tokens = composer.addCard(tokens, seedCard("mamae"), true)
        val next = CompletionEngine().next(tokens, SeedContent.cards).first()
        tokens = composer.accept(tokens, next, true)
        assertEquals(TokenOrigin.PICKED, tokens.last().origin)

        val first = Room.databaseBuilder(context, AppDatabase::class.java, name).build()
        RoomPhraseRepository(first).save(tokens)
        first.close()
        val second = Room.databaseBuilder(context, AppDatabase::class.java, name).build()

        assertEquals(tokens, RoomPhraseRepository(second).load())
        second.close()
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PhotoStorageTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val storage = ImageStorage(context, Dispatchers.Unconfined)
    private lateinit var database: AppDatabase
    private lateinit var content: RoomContentRepository

    @Before
    fun setUp() = runBlocking {
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        content = RoomContentRepository(database)
        content.ensureSeeded()
    }

    @After
    fun tearDown() = database.close()

    private fun sourcePhoto(width: Int = 2000, height: Int = 1000): Uri {
        val file = File(context.cacheDir, "origem.png")
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.RED)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return Uri.fromFile(file)
    }

    private fun photoFiles() = File(context.filesDir, "card_images").listFiles().orEmpty()

    @Test
    fun `copia reduz e independe do arquivo de origem`() = runBlocking {
        val uri = sourcePhoto()
        val reference = storage.importPhoto(uri)
        File(uri.path!!).delete()

        assertTrue(reference.startsWith("file:"))
        assertFalse(reference.contains(context.filesDir.path))
        val stored = photoFiles().single()
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(stored.path, options)
        assertEquals(1024, options.outWidth)
        assertEquals(512, options.outHeight)
        assertEquals("image/jpeg", options.outMimeType)
        assertNotNull(ImageStorage(context, Dispatchers.Unconfined).load(reference))
    }

    @Test
    fun `arquivo invalido e recusado sem deixar lixo`() = runBlocking {
        val file = File(context.cacheDir, "texto.jpg").apply { writeText("não é imagem") }
        try {
            storage.importPhoto(Uri.fromFile(file))
            fail("deveria recusar")
        } catch (_: IOException) {
            assertTrue(photoFiles().isEmpty())
        }
    }

    @Test
    fun `referencia maliciosa nao sai da pasta`() = runBlocking {
        val secret = File(context.filesDir, "segredo.jpg").apply { writeText("x") }

        storage.delete("file:../segredo.jpg")

        assertTrue(secret.exists())
        assertFalse(storage.exists("file:../segredo.jpg"))
    }

    @Test
    fun `limpeza remove somente fotos sem uso`() = runBlocking {
        val used = storage.importPhoto(sourcePhoto())
        val unused = storage.importPhoto(sourcePhoto())
        content.saveCard(seedCard("mamae").copy(imageReference = used))

        storage.deleteUnused(content.imageReferencesInUse())

        assertTrue(storage.exists(used))
        assertFalse(storage.exists(unused))
    }

    @Test
    fun `excluir fotos e apagar tudo removem os arquivos`() = runBlocking {
        val scope = CoroutineScope(Dispatchers.Unconfined + Job())
        val settings = FakeSettingsRepository(AppSettings(guardianPinHash = "x"))
        val phrase = PhraseSession(RoomPhraseRepository(database), settings, scope)
        val manager = PersonalDataManager(content, phrase, settings, storage)
        val reference = storage.importPhoto(sourcePhoto())
        content.saveCard(seedCard("mamae").copy(imageReference = reference))
        phrase.add(seedCard("mamae").copy(imageReference = reference))
        phrase.awaitIdle()

        manager.deletePhotos()

        assertEquals("pic:mamae", content.getCard("card.pessoas.mamae")?.imageReference)
        assertTrue(photoFiles().isEmpty())
        assertTrue(RoomPhraseRepository(database).load().isEmpty())

        content.saveCard(seedCard("papai").copy(imageReference = storage.importPhoto(sourcePhoto())))
        content.addCategory("Favoritos", "pic:estrela")
        phrase.add(seedCard("eu"))

        manager.eraseEverything()

        assertTrue(photoFiles().isEmpty())
        assertEquals(6, content.categories.first().size)
        assertTrue(RoomPhraseRepository(database).load().isEmpty())
        assertEquals(AppSettings(), settings.settings.first())
        scope.cancel()
    }
}
