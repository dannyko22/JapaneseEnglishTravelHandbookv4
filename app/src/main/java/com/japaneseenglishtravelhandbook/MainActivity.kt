package com.japaneseenglishtravelhandbook

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.japaneseenglishtravelhandbook.ads.AdBanner
import com.japaneseenglishtravelhandbook.ads.InterstitialAdManager
import com.japaneseenglishtravelhandbook.data.PhraseEntity
import com.japaneseenglishtravelhandbook.tts.JapaneseTtsManager
import com.japaneseenglishtravelhandbook.tts.TtsStatus
import com.japaneseenglishtravelhandbook.ui.HandbookViewModel
import com.japaneseenglishtravelhandbook.ui.screens.AboutScreen
import com.japaneseenglishtravelhandbook.ui.screens.CategoriesScreen
import com.japaneseenglishtravelhandbook.ui.screens.CategoryPhrasesScreen
import com.japaneseenglishtravelhandbook.ui.screens.FavoritesScreen
import com.japaneseenglishtravelhandbook.ui.screens.NoteEditorScreen
import com.japaneseenglishtravelhandbook.ui.screens.NotepadListScreen
import com.japaneseenglishtravelhandbook.ui.screens.SearchScreen
import com.japaneseenglishtravelhandbook.ui.theme.JapaneseHandbookTheme
import kotlinx.coroutines.launch

private object Routes {
    const val CATEGORIES = "categories"
    const val SEARCH = "search"
    const val FAVORITES = "favorites"
    const val NOTEPAD = "notepad"
    const val PHRASES = "phrases/{category}"
    const val NOTE_EDITOR = "note_editor/{noteId}"
    const val ABOUT = "about"

    fun phrases(category: String): String = "phrases/${Uri.encode(category)}"
    fun noteEditor(noteId: Int): String = "note_editor/$noteId"
}

private enum class TopLevelTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME(Routes.CATEGORIES, "Home", Icons.Filled.Home),
    SEARCH(Routes.SEARCH, "Search", Icons.Filled.Search),
    FAVORITES(Routes.FAVORITES, "Favorites", Icons.Filled.Star),
    NOTEPAD(Routes.NOTEPAD, "Notepad", Icons.Filled.NoteAlt)
}

class MainActivity : ComponentActivity() {

    private lateinit var ttsManager: JapaneseTtsManager
    private lateinit var interstitialAdManager: InterstitialAdManager

    private val viewModel: HandbookViewModel by viewModels {
        HandbookViewModel.factory((application as JapaneseHandbookApp).repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        ttsManager = JapaneseTtsManager(this)
        interstitialAdManager = InterstitialAdManager(this).apply { preload() }

        setContent {
            JapaneseHandbookTheme {
                JapaneseHandbookScaffold(
                    viewModel = viewModel,
                    ttsManager = ttsManager,
                    onCategoryNavigationTransition = {
                        interstitialAdManager.onNaturalTransition(this@MainActivity)
                    },
                    onRateApp = { openPlayStore() }
                )
            }
        }
    }

    override fun onDestroy() {
        ttsManager.shutdown()
        super.onDestroy()
    }

    private fun openPlayStore() {
        val packageId = packageName
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageId"))
        try {
            startActivity(marketIntent)
        } catch (_: ActivityNotFoundException) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$packageId")
            )
            startActivity(webIntent)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JapaneseHandbookScaffold(
    viewModel: HandbookViewModel,
    ttsManager: JapaneseTtsManager,
    onCategoryNavigationTransition: () -> Unit,
    onRateApp: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()

    val ttsStatus by ttsManager.status.collectAsStateWithLifecycle()
    val ttsSpeed by ttsManager.speed.collectAsStateWithLifecycle()
    val speakingPhraseId by ttsManager.speakingPhraseId.collectAsStateWithLifecycle()
    val ttsReady = ttsStatus is TtsStatus.Ready

    val isTopLevel = TopLevelTab.entries.any { it.route == currentRoute }
    val screenTitle = when {
        currentRoute == Routes.CATEGORIES -> "Japanese Speak"
        currentRoute == Routes.SEARCH -> "Search Phrases"
        currentRoute == Routes.FAVORITES -> "Favorites"
        currentRoute == Routes.NOTEPAD -> "Travel Notepad"
        currentRoute == Routes.ABOUT -> "About"
        currentRoute?.startsWith("phrases/") == true ->
            Uri.decode(backStackEntry?.arguments?.getString("category").orEmpty())
        currentRoute?.startsWith("note_editor/") == true -> {
            val id = backStackEntry?.arguments?.getInt("noteId") ?: 0
            if (id == 0) "New Note" else "Edit Note"
        }
        else -> "Japanese Speak"
    }

    fun copyPhrase(phrase: PhraseEntity) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(
            "Japanese Phrase",
            "${phrase.travelPhrase}\n${phrase.pronunciation}\n${phrase.homePhrase}"
        )
        clipboard.setPrimaryClip(clip)
        scope.launch {
            snackbarHostState.showSnackbar("Copied to clipboard")
        }
    }

    fun savePhraseToNotepad(phrase: PhraseEntity) {
        viewModel.savePhraseToNotepad(phrase) {
            scope.launch {
                snackbarHostState.showSnackbar("Saved to Notepad")
            }
        }
    }

    fun speakPhrase(phrase: PhraseEntity) {
        ttsManager.speak(phrase.id, phrase.travelPhrase)
    }

    var menuExpanded by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(screenTitle) },
                navigationIcon = {
                    if (!isTopLevel) {
                        IconButton(onClick = { navController.navigateUp() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                },
                actions = {
                    FilterChip(
                        selected = ttsSpeed.rate < 1.0f,
                        onClick = {
                            ttsManager.toggleSpeed()
                            scope.launch {
                                val nextLabel = if (ttsSpeed.rate < 1.0f) "Normal (1.0x)" else "Slow (0.65x)"
                                snackbarHostState.showSnackbar("TTS speed: $nextLabel")
                            }
                        },
                        label = { Text(ttsSpeed.label) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Speed,
                                contentDescription = "Toggle speech speed"
                            )
                        },
                        modifier = Modifier.padding(end = 4.dp)
                    )

                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(imageVector = Icons.Filled.MoreVert, contentDescription = "More options")
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("About") },
                            leadingIcon = { Icon(Icons.Filled.Info, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                navController.navigate(Routes.ABOUT) {
                                    launchSingleTop = true
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Rate App") },
                            leadingIcon = { Icon(Icons.Filled.Star, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onRateApp()
                            }
                        )
                    }
                }
            )
        },
        bottomBar = {
            Column {
                AdBanner()
                if (isTopLevel) {
                    NavigationBar {
                        TopLevelTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = currentRoute == tab.route,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.CATEGORIES,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.CATEGORIES) {
                CategoriesScreen(
                    categories = categories,
                    ttsStatus = ttsStatus,
                    onCategoryClick = { category ->
                        onCategoryNavigationTransition()
                        navController.navigate(Routes.phrases(category))
                    },
                    onSearchBannerClick = {
                        navController.navigate(Routes.SEARCH) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onInstallTtsClick = {
                        runCatching { context.startActivity(ttsManager.createInstallVoiceIntent()) }
                    }
                )
            }

            composable(
                route = Routes.PHRASES,
                arguments = listOf(navArgument("category") { type = NavType.StringType })
            ) { entry ->
                val category = Uri.decode(entry.arguments?.getString("category").orEmpty())
                val phrases by remember(category) {
                    viewModel.observePhrasesByCategory(category)
                }.collectAsStateWithLifecycle(initialValue = emptyList())

                CategoryPhrasesScreen(
                    phrases = phrases,
                    speakingPhraseId = speakingPhraseId,
                    ttsReady = ttsReady,
                    onSpeakClick = ::speakPhrase,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onCopyClick = ::copyPhrase,
                    onSaveToNotepadClick = ::savePhraseToNotepad
                )
            }

            composable(Routes.SEARCH) {
                SearchScreen(
                    query = searchQuery,
                    results = searchResults,
                    speakingPhraseId = speakingPhraseId,
                    ttsReady = ttsReady,
                    onQueryChange = viewModel::updateSearchQuery,
                    onSpeakClick = ::speakPhrase,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onCopyClick = ::copyPhrase,
                    onSaveToNotepadClick = ::savePhraseToNotepad
                )
            }

            composable(Routes.FAVORITES) {
                FavoritesScreen(
                    favorites = favorites,
                    speakingPhraseId = speakingPhraseId,
                    ttsReady = ttsReady,
                    onSpeakClick = ::speakPhrase,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onCopyClick = ::copyPhrase,
                    onSaveToNotepadClick = ::savePhraseToNotepad
                )
            }

            composable(Routes.NOTEPAD) {
                NotepadListScreen(
                    notes = notes,
                    onNoteClick = { noteId -> navController.navigate(Routes.noteEditor(noteId)) },
                    onCreateNoteClick = { navController.navigate(Routes.noteEditor(0)) },
                    onDeleteNoteClick = { noteId ->
                        viewModel.deleteNote(noteId)
                        scope.launch { snackbarHostState.showSnackbar("Note deleted") }
                    }
                )
            }

            composable(
                route = Routes.NOTE_EDITOR,
                arguments = listOf(navArgument("noteId") { type = NavType.IntType })
            ) { entry ->
                val noteId = entry.arguments?.getInt("noteId") ?: 0
                NoteEditorScreen(
                    noteId = noteId,
                    loadNote = viewModel::getNoteById,
                    onSave = { id, title, body ->
                        viewModel.saveNote(id, title, body) {
                            navController.navigateUp()
                        }
                    }
                )
            }

            composable(Routes.ABOUT) {
                AboutScreen(onRateAppClick = onRateApp)
            }
        }
    }
}
