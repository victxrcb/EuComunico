package br.com.eucomunico.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import br.com.eucomunico.AppContainer
import br.com.eucomunico.ui.components.LocalImageStorage
import br.com.eucomunico.ui.guardian.AboutScreen
import br.com.eucomunico.ui.guardian.AppearanceScreen
import br.com.eucomunico.ui.guardian.CardEditorScreen
import br.com.eucomunico.ui.guardian.CardEditorViewModel
import br.com.eucomunico.ui.guardian.CardsScreen
import br.com.eucomunico.ui.guardian.CategoriesScreen
import br.com.eucomunico.ui.guardian.ContentViewModel
import br.com.eucomunico.ui.guardian.GateScreen
import br.com.eucomunico.ui.guardian.GuardianHomeScreen
import br.com.eucomunico.ui.guardian.GuardianSection
import br.com.eucomunico.ui.guardian.PrivacyScreen
import br.com.eucomunico.ui.guardian.ProfileScreen
import br.com.eucomunico.ui.guardian.SecurityScreen
import br.com.eucomunico.ui.guardian.SettingsViewModel
import br.com.eucomunico.ui.guardian.VoiceScreen
import br.com.eucomunico.ui.main.MainScreen
import br.com.eucomunico.ui.main.MainViewModel
import br.com.eucomunico.ui.start.StartScreen
import br.com.eucomunico.ui.start.WelcomeDialog

object Routes {
    const val START = "start"
    const val MAIN = "main"
    const val GATE = "guardian/gate"
    const val HOME = "guardian/home"
    const val CATEGORIES = "guardian/categories"
    const val CARDS = "guardian/cards/{categoryId}"
    const val CARD = "guardian/card?cardId={cardId}&categoryId={categoryId}"

    fun cards(categoryId: String) = "guardian/cards/$categoryId"

    fun card(cardId: String?, categoryId: String) =
        "guardian/card?cardId=${cardId.orEmpty()}&categoryId=$categoryId"

    fun section(section: GuardianSection) = when (section) {
        GuardianSection.CONTENT -> CATEGORIES
        else -> "guardian/section/${section.name}"
    }
}

private fun factory(container: AppContainer) = viewModelFactory {
    initializer {
        val handle: SavedStateHandle = createSavedStateHandle()
        MainViewModel(
            container.contentRepository,
            container.settingsRepository,
            container.phraseSession,
            container.speech,
            handle,
        )
    }
    initializer { ContentViewModel(container) }
    initializer { CardEditorViewModel(container, createSavedStateHandle()) }
    initializer { SettingsViewModel(container) }
}

@Composable
private inline fun <reified T : ViewModel> appViewModel(container: AppContainer): T =
    viewModel(factory = factory(container))

/** Volta uma tela, ignorando toques repetidos durante a troca. */
private fun NavHostController.back() {
    if (previousBackStackEntry != null) popBackStack()
}

@Composable
fun AppRoot(container: AppContainer) {
    val navigation = rememberNavController()
    val entry by navigation.currentBackStackEntryAsState()
    val route = entry?.destination?.route

    // Sair da área do responsável a tranca novamente.
    LaunchedEffect(route) {
        if (route == Routes.START || route == Routes.MAIN) container.guardianUnlocked = false
    }

    CompositionLocalProvider(LocalImageStorage provides container.imageStorage) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            NavHost(
                navController = navigation,
                startDestination = Routes.START,
                // Troca imediata: previsível e sem movimento desnecessário.
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None },
            ) {
                composable(Routes.START) {
                    StartScreen(
                        onStart = dropUnlessResumed { navigation.navigate(Routes.MAIN) },
                        onGuardianArea = dropUnlessResumed { navigation.navigate(Routes.GATE) },
                    )
                    val viewModel = appViewModel<SettingsViewModel>(container)
                    val settings by viewModel.settings.collectAsStateWithLifecycle()
                    // Nulo enquanto carrega: a apresentação não pisca para quem já a viu.
                    if (settings?.welcomeSeen == false) {
                        WelcomeDialog { viewModel.update { it.copy(welcomeSeen = true) } }
                    }
                }
                composable(Routes.MAIN) {
                    MainScreen(
                        viewModel = appViewModel<MainViewModel>(container),
                        onHome = dropUnlessResumed { navigation.back() },
                        onGuardianArea = dropUnlessResumed { navigation.navigate(Routes.GATE) },
                    )
                }
                composable(Routes.GATE) {
                    val settings by appViewModel<SettingsViewModel>(container)
                        .settings.collectAsStateWithLifecycle()
                    // Só mostra a barreira depois de saber se há PIN.
                    settings?.let { loaded ->
                        GateScreen(
                            pinHash = loaded.guardianPinHash,
                            onUnlocked = {
                                container.guardianUnlocked = true
                                navigation.navigate(Routes.HOME) {
                                    popUpTo(Routes.GATE) { inclusive = true }
                                }
                            },
                            onBack = dropUnlessResumed { navigation.back() },
                        )
                    }
                }
                guarded(Routes.HOME, container, navigation) {
                    GuardianHomeScreen(
                        onOpen = { navigation.navigate(Routes.section(it)) },
                        onExit = dropUnlessResumed { navigation.back() },
                    )
                }
                guarded(Routes.CATEGORIES, container, navigation) {
                    CategoriesScreen(
                        viewModel = appViewModel<ContentViewModel>(container),
                        onOpenCards = { navigation.navigate(Routes.cards(it)) },
                        onBack = dropUnlessResumed { navigation.back() },
                    )
                }
                guarded(Routes.CARDS, container, navigation) { arguments ->
                    val categoryId = arguments.getValue(CardEditorViewModel.ARG_CATEGORY)
                    CardsScreen(
                        viewModel = appViewModel<ContentViewModel>(container),
                        categoryId = categoryId,
                        onEdit = { navigation.navigate(Routes.card(it, categoryId)) },
                        onNew = { navigation.navigate(Routes.card(null, categoryId)) },
                        onBack = dropUnlessResumed { navigation.back() },
                    )
                }
                guarded(
                    Routes.CARD, container, navigation,
                    optionalArguments = listOf(
                        CardEditorViewModel.ARG_CARD,
                        CardEditorViewModel.ARG_CATEGORY,
                    ),
                ) {
                    val editorId = remember { navigation.currentBackStackEntry?.id }
                    CardEditorScreen(
                        viewModel = appViewModel<CardEditorViewModel>(container),
                        onClose = {
                            // Fecha apenas o editor, mesmo se chamado duas vezes.
                            if (navigation.currentBackStackEntry?.id == editorId) navigation.back()
                        },
                    )
                }
                guarded("guardian/section/{section}", container, navigation) { arguments ->
                    val onBack = dropUnlessResumed { navigation.back() }
                    when (arguments["section"]) {
                        GuardianSection.PROFILE.name ->
                            ProfileScreen(appViewModel(container), onBack)
                        GuardianSection.APPEARANCE.name ->
                            AppearanceScreen(appViewModel(container), onBack)
                        GuardianSection.VOICE.name -> VoiceScreen(appViewModel(container), onBack)
                        GuardianSection.SECURITY.name ->
                            SecurityScreen(appViewModel(container), onBack)
                        GuardianSection.PRIVACY.name ->
                            PrivacyScreen(appViewModel(container), onBack)
                        else -> AboutScreen(onBack)
                    }
                }
            }
        }
    }
}

/**
 * Destino da área do responsável. Se ela estiver trancada (por exemplo, depois de o sistema
 * recriar o aplicativo), volta para a barreira.
 */
private fun androidx.navigation.NavGraphBuilder.guarded(
    route: String,
    container: AppContainer,
    navigation: NavHostController,
    optionalArguments: List<String> = emptyList(),
    content: @Composable (arguments: Map<String, String>) -> Unit,
) {
    val arguments = optionalArguments.map { name ->
        navArgument(name) {
            type = NavType.StringType
            defaultValue = ""
        }
    }
    composable(route, arguments = arguments) { entry ->
        // Avaliado ao entrar na tela: a que está saindo, já com a área trancada, não pode
        // reabrir a barreira.
        val allowed = remember(entry.id) { container.guardianUnlocked }
        if (allowed) {
            val values = listOf("categoryId", "cardId", "section").mapNotNull { key ->
                entry.arguments?.getString(key)?.let { key to it }
            }.toMap()
            content(values)
        } else {
            LaunchedEffect(Unit) {
                navigation.navigate(Routes.GATE) {
                    popUpTo(entry.destination.id) { inclusive = true }
                }
            }
        }
    }
}
