package com.example.diniho_ny_baiboly

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.diniho_ny_baiboly.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.*
import kotlin.system.exitProcess

object UUIDSerializer : KSerializer<UUID> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("UUID", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: UUID) {
        encoder.encodeString(value.toString())
    }
    override fun deserialize(decoder: Decoder): UUID {
        return UUID.fromString(decoder.decodeString())
    }
}

data class SearchMatch(val boky: Boky, val toko: Toko, val andininy: Andininy)
data class FavoriteItem(val bokyAnarana: String, val tokoLaharana: Int, val andininy: Andininy, val dateAdded: String)
@Serializable
data class NaotyItem(
    @Serializable(with = UUIDSerializer::class)
    val id: UUID = UUID.randomUUID(),
    val title: String,
    val content: String,
    val date: String
)

private val canonicalBookOrder = listOf(
    "Genesisy", "Eksodosy", "Levitikosy", "Nomery", "Deoteronomia", "Josoa", "Mpitsara", "Rota",
    "1 Samoela", "2 Samoela", "1 Mpanjaka", "2 Mpanjaka", "1 Tantara", "2 Tantara", "Ezra", "Nehemia",
    "Estera", "Joba", "Salamo", "Ohabolana", "Mpitoriteny", "Tonon-kiran'i Solomona", "Isaia", "Jeremia",
    "Fitomaniana", "Ezekiela", "Daniela", "Hosea", "Joela", "Amosa", "Obadia", "Jona", "Mika", "Nahoma",
    "Habakoka", "Zefania", "Hagay", "Zakaria", "Malakia", "Matio", "Marka", "Lioka", "Jaona",
    "Asan'ny Apostoly", "Romana", "1 Korintianina", "2 Korintianina", "Galatianina", "Efesianina",
    "Filipianina", "Kolosianina", "1 Tesalonianina", "2 Tesalonianina", "1 Timoty", "2 Timoty",
    "Titosy", "Filemona", "Hebreo", "Jakoba", "1 Petera", "2 Petera", "1 Jaona", "2 Jaona", "3 Jaona",
    "Joda", "Apokalypsy"
)

private const val SECRET_SALT = "DinihoNyBaiboly_MasoMivoha_2024_Amena!"
private const val PREFIX = "DNB-V1-"

sealed class ActivationState {
    object Loading : ActivationState()
    data class Activated(val expiryTimestamp: Long?) : ActivationState()
    data class NotActivated(val hasExpired: Boolean) : ActivationState()
}


class MainActivity : ComponentActivity() {

    private var isLoading = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val splashScreen = installSplashScreen()

        splashScreen.setKeepOnScreenCondition { isLoading }

        setContent {
            BibleApp(onFinishedLoading = { isLoading = false })
        }
    }
}

fun loadBibleData(context: android.content.Context): List<Boky> {
    val bookFiles = context.assets.list("")?.filter { it.endsWith(".json") } ?: emptyList()
    val books = mutableListOf<Boky>()
    val json = Json { ignoreUnknownKeys = true; isLenient = true }
    bookFiles.forEach { fileName ->
        try {
            val jsonString = context.assets.open(fileName).bufferedReader().use { it.readText() }
            val boky = json.decodeFromString<Boky>(jsonString)
            books.add(boky)
        } catch (e: Exception) {
            Log.e("BibleApp", "Error parsing $fileName: ${e.message}")
        }
    }
    return books
}

fun loadIntroText(context: android.content.Context, bookName: String): String {
    return try {
        val fileName = "${bookName.lowercase().replace(" ", "_")}_intro.txt"
        context.assets.open(fileName).bufferedReader().use { it.readText() }
    } catch (e: Exception) {
        Log.e("BibleApp", "Tsy hita ny rakitra fitarihanteny ho an'ny '$bookName': ${e.message}")
        "Tsy misy fitarihanteny ho an'ity boky ity."
    }
}

@Composable
fun BibleApp(onFinishedLoading: () -> Unit) {
    val context = LocalContext.current
    val bibleData by remember {
        val loadedBooks = loadBibleData(context)
        val sortedBooks = loadedBooks.sortedBy { book ->
            val index = canonicalBookOrder.indexOf(book.anaranNyBoky)
            if (index == -1) Int.MAX_VALUE else index
        }
        mutableStateOf(sortedBooks)
    }

    val coroutineScope = rememberCoroutineScope()
    val activationManager = remember { ActivationManager(context) }

    var activationState by remember { mutableStateOf<ActivationState>(ActivationState.Loading) }

    val activationCount by activationManager.activationCountFlow.collectAsState(initial = 0)
    val themeMode by activationManager.themeModeFlow.collectAsState(initial = 0)
    var showCongratsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val timestamp = activationManager.expiryTimestampFlow.first()
        val isActive = activationManager.isCurrentlyActive(timestamp)

        if (isActive) {
            activationState = ActivationState.Activated(timestamp)
        } else {
            val hasExpired = timestamp != null
            if (hasExpired) {
                activationManager.clearActivationTimestamp()
                Toast.makeText(context, "Lany ny fe-potoana fampiasanao. Azafady, mila kaody vaovao ianao.", Toast.LENGTH_LONG).show()
            }
            activationState = ActivationState.NotActivated(hasExpired)
        }
        onFinishedLoading()
    }

    if (bibleData.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Tsy misy rakitra Baiboly hita.") }
        return
    }

    DINIHO_NY_BAIBOLYTheme(themeIndex = themeMode) {
        val gradientBrush = when (themeMode) {
            1 -> Brush.verticalGradient(colors = listOf(DeepBlue, LightPurple, DeepBlue))
            2 -> Brush.verticalGradient(colors = listOf(OceanBlue, OceanPurple, OceanRed))
            3 -> Brush.verticalGradient(colors = listOf(NatureGreen, NatureYellow, NatureGreen))
            4 -> Brush.verticalGradient(colors = listOf(RoyalPurpleDark, RoyalPurpleLight, RoyalPurpleDark))
            5 -> Brush.verticalGradient(colors = listOf(GoldenBlack, GoldenBrown, GoldenBlack))
            6 -> Brush.verticalGradient(colors = listOf(ForestGreenDark, ForestGreenMid, ForestGreenDark))
            7 -> Brush.verticalGradient(colors = listOf(RoseWhite, RosePink, RoseWhite))
            else -> Brush.verticalGradient(colors = listOf(DeepOrange, HotPink, DeepOrange))
        }

        Box(modifier = Modifier.fillMaxSize().background(gradientBrush)) {
            when (val state = activationState) {
                is ActivationState.Loading -> {
                    // Ny Splash Screen no miseho mandritra ity fotoana ity
                }
                is ActivationState.Activated -> {
                    MainContent(
                        bibleData = bibleData,
                        onThemeChange = { newMode ->
                            coroutineScope.launch { activationManager.saveThemeMode(newMode) }
                        },
                        activationManager = activationManager,
                        expiryTimestamp = state.expiryTimestamp
                    )
                }
                is ActivationState.NotActivated -> {
                    ActivationScreen(
                        hasExpired = state.hasExpired,
                        activationCount = activationCount,
                        onCodeVerified = {
                            coroutineScope.launch {
                                activationManager.saveNewActivation(activationCount)
                                activationState = ActivationState.Activated(activationManager.expiryTimestampFlow.first())
                            }
                            showCongratsDialog = true
                        }
                    )
                }
            }

            if (showCongratsDialog) {
                CongratsDialog(
                    onDismiss = {
                        showCongratsDialog = false
                    }
                )
            }
        }
    }
}

@Composable
fun MainContent(
    bibleData: List<Boky>,
    onThemeChange: (Int) -> Unit,
    activationManager: ActivationManager,
    expiryTimestamp: Long?
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    var currentScreen by remember { mutableStateOf("main") }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showSearchResultsSummaryDialog by remember { mutableStateOf(false) }
    var showSearchResultsDetailDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<SearchMatch>>(emptyList()) }
    var selectedBookResults by remember { mutableStateOf<List<SearchMatch>>(emptyList()) }
    var showIntroDialog by remember { mutableStateOf(false) }
    var showChapterSelectionDialog by remember { mutableStateOf(false) }
    var tempBook by remember { mutableStateOf<Boky?>(null) }
    var favorites by remember { mutableStateOf<List<FavoriteItem>>(emptyList()) }
    var showFavoritesDialog by remember { mutableStateOf(false) }
    var naotyList by remember { mutableStateOf<List<NaotyItem>>(emptyList()) }
    var showNaotyListDialog by remember { mutableStateOf(false) }
    var showAddEditNaotyDialog by remember { mutableStateOf(false) }
    var currentNaotyToEdit by remember { mutableStateOf<NaotyItem?>(null) }
    var showMombaDialog by remember { mutableStateOf(false) }

    val savedFavorites by activationManager.favoritesFlow.collectAsState(initial = emptySet())
    val savedNotesJson by activationManager.notesJsonFlow.collectAsState(initial = null)

    LaunchedEffect(savedFavorites) {
        favorites = savedFavorites.mapNotNull { favString ->
            val parts = favString.split("::")
            if (parts.size == 4) {
                val book = bibleData.find { it.anaranNyBoky == parts[0] }
                val chapter = book?.toko?.find { it.laharanNyToko == parts[1].toIntOrNull() }
                val verse = chapter?.andininy?.find { it.laharana == parts[2].toIntOrNull() }
                if (book != null && chapter != null && verse != null) FavoriteItem(parts[0], parts[1].toInt(), verse, parts[3]) else null
            } else null
        }
    }

    LaunchedEffect(savedNotesJson) {
        savedNotesJson?.let {
            if (it.isNotBlank()) {
                naotyList = try {
                    json.decodeFromString<List<NaotyItem>>(it)
                } catch (e: Exception) {
                    Log.e("MainContent", "Error decoding notes: ${e.message}")
                    emptyList()
                }
            } else {
                naotyList = emptyList()
            }
        }
    }

    var finalBook by remember { mutableStateOf(bibleData.find { it.anaranNyBoky.contains("Matio", ignoreCase = true) } ?: bibleData.first()) }
    var finalChapter by remember { mutableStateOf(finalBook.toko.first()) }
    var finalVerse by remember { mutableStateOf(finalChapter.andininy.first()) }

    fun navigateToNextVerse() {
        val currentVerseIndex = finalChapter.andininy.indexOf(finalVerse)
        if (currentVerseIndex < finalChapter.andininy.lastIndex) {
            finalVerse = finalChapter.andininy[currentVerseIndex + 1]
        } else {
            val currentChapterIndex = finalBook.toko.indexOf(finalChapter)
            if (currentChapterIndex < finalBook.toko.lastIndex) {
                finalChapter = finalBook.toko[currentChapterIndex + 1]
                finalVerse = finalChapter.andininy.first()
            }
        }
    }

    fun navigateToPreviousVerse() {
        val currentVerseIndex = finalChapter.andininy.indexOf(finalVerse)
        if (currentVerseIndex > 0) {
            finalVerse = finalChapter.andininy[currentVerseIndex - 1]
        } else {
            val currentChapterIndex = finalBook.toko.indexOf(finalChapter)
            if (currentChapterIndex > 0) {
                finalChapter = finalBook.toko[currentChapterIndex - 1]
                finalVerse = finalChapter.andininy.last()
            }
        }
    }

    fun performSearch(query: String) {
        if (query.isBlank()) return
        val results = mutableListOf<SearchMatch>()
        bibleData.forEach { boky ->
            boky.toko.forEach { toko ->
                toko.andininy.forEach { andininy ->
                    if (andininy.teny.contains(query, ignoreCase = true)) {
                        results.add(SearchMatch(boky, toko, andininy))
                    }
                }
            }
        }
        searchResults = results
        showSearchDialog = false
        showSearchResultsSummaryDialog = true
    }

    fun isFavorite(book: Boky, chapter: Toko, verse: Andininy): Boolean {
        return favorites.any { it.bokyAnarana == book.anaranNyBoky && it.tokoLaharana == chapter.laharanNyToko && it.andininy.laharana == verse.laharana }
    }

    fun addFavorite(book: Boky, chapter: Toko, verse: Andininy) {
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val currentDate = sdf.format(Date())
        val favString = "${book.anaranNyBoky}::${chapter.laharanNyToko}::${verse.laharana}::$currentDate"
        coroutineScope.launch {
            activationManager.saveFavorites(savedFavorites + favString)
        }
    }

    fun removeFavorite(book: Boky, chapter: Toko, verse: Andininy) {
        val favStringPrefix = "${book.anaranNyBoky}::${chapter.laharanNyToko}::${verse.laharana}"
        coroutineScope.launch {
            activationManager.saveFavorites(savedFavorites.filterNot { it.startsWith(favStringPrefix) }.toSet())
        }
    }

    fun addOrUpdateNaoty(id: UUID?, title: String, content: String) {
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        val currentDate = sdf.format(Date())
        val updatedList = if (id == null) {
            naotyList + NaotyItem(title = title, content = content, date = currentDate)
        } else {
            naotyList.map { if (it.id == id) it.copy(title = title, content = content, date = currentDate) else it }
        }
        coroutineScope.launch {
            activationManager.saveNotesJson(json.encodeToString(updatedList))
        }
    }

    fun deleteNaoty(naoty: NaotyItem) {
        val updatedList = naotyList - naoty
        coroutineScope.launch {
            activationManager.saveNotesJson(json.encodeToString(updatedList))
        }
    }

    val currentTheme by activationManager.themeModeFlow.collectAsState(initial = 0)
    BibleScreen(
        book = finalBook, chapter = finalChapter, verse = finalVerse,
        onNavigateToSelection = { currentScreen = "selection" },
        onNavigateToIntro = { showIntroDialog = true },
        onNextVerse = { navigateToNextVerse() },
        onPreviousVerse = { navigateToPreviousVerse() },
        onThemeChange = { onThemeChange((currentTheme + 1) % 8) },
        onSearchClick = { showSearchDialog = true },
        isFavorite = isFavorite(finalBook, finalChapter, finalVerse),
        onAddFavorite = { addFavorite(finalBook, finalChapter, finalVerse) },
        onRemoveFavorite = { removeFavorite(finalBook, finalChapter, finalVerse) },
        onFavoritesClick = { showFavoritesDialog = true },
        onNaotyClick = { showNaotyListDialog = true },
        onMombaClick = { showMombaDialog = true }
    )

    if (currentScreen == "selection") {
        BookListDialog(books = bibleData, onDismiss = { currentScreen = "main" }, onBookSelected = { book ->
            tempBook = book
            currentScreen = "chapter_selection"
        })
    }
    if (currentScreen == "chapter_selection") {
        ChapterAndVerseSelectionDialog(chapters = tempBook!!.toko, onDismiss = {
            currentScreen = "selection"
        }, onVerseSelected = { chapter, verse ->
            finalBook = tempBook!!
            finalChapter = chapter
            finalVerse = verse
            currentScreen = "main"
        })
    }
    if (showIntroDialog) {
        val introText = remember(finalBook.anaranNyBoky) {
            loadIntroText(context, finalBook.anaranNyBoky)
        }
        val parsedContent = remember(introText) {
            parseIntroText(introText)
        }
        IntroDialog(
            bookName = finalBook.anaranNyBoky,
            parsedContent = parsedContent,
            rawIntroText = introText,
            onDismiss = { showIntroDialog = false }
        )
    }
    if (showSearchDialog) {
        SearchInputDialog(onDismiss = { showSearchDialog = false }, onSearch = { query ->
            searchQuery = query
            performSearch(query)
        })
    }
    if (showSearchResultsSummaryDialog) {
        val matchesByBook = searchResults.groupBy { it.boky }
        SearchResultsSummaryDialog(results = matchesByBook, onDismiss = { showSearchResultsSummaryDialog = false }, onBookSelected = { boky ->
            selectedBookResults = matchesByBook[boky] ?: emptyList()
            showSearchResultsSummaryDialog = false
            showSearchResultsDetailDialog = true
        })
    }
    if (showSearchResultsDetailDialog) {
        SearchResultDetailDialog(
            query = searchQuery,
            matches = selectedBookResults,
            onDismiss = {
                showSearchResultsDetailDialog = false
                showSearchResultsSummaryDialog = true
            },
            onVerseSelected = { match ->
                finalBook = match.boky
                finalChapter = match.toko
                finalVerse = match.andininy
                showSearchResultsDetailDialog = false
            }
        )
    }
    if (showFavoritesDialog) {
        FavoritesDialog(
            favorites = favorites,
            onDismiss = { showFavoritesDialog = false },
            onVerseSelected = { favorite ->
                val boky = bibleData.find { it.anaranNyBoky == favorite.bokyAnarana }
                val toko = boky?.toko?.find { it.laharanNyToko == favorite.tokoLaharana }
                if (boky != null && toko != null) {
                    finalBook = boky
                    finalChapter = toko
                    finalVerse = favorite.andininy
                    showFavoritesDialog = false
                }
            }
        )
    }
    if (showNaotyListDialog) {
        NaotyListDialog(
            naotyList = naotyList,
            onDismiss = { showNaotyListDialog = false },
            onAddClick = {
                currentNaotyToEdit = null
                showAddEditNaotyDialog = true
            },
            onNaotyClick = { naoty ->
                currentNaotyToEdit = naoty
                showAddEditNaotyDialog = true
            },
            onDeleteClick = { naoty ->
                deleteNaoty(naoty)
            }
        )
    }
    if (showAddEditNaotyDialog) {
        AddEditNaotyDialog(
            naoty = currentNaotyToEdit,
            onDismiss = { showAddEditNaotyDialog = false },
            onSave = { id, title, content ->
                addOrUpdateNaoty(id, title, content)
                showAddEditNaotyDialog = false
            }
        )
    }
    if (showMombaDialog) {
        MombaDialog(
            onDismiss = { showMombaDialog = false }
        )
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BibleScreen(
    book: Boky, chapter: Toko, verse: Andininy,
    onNavigateToSelection: () -> Unit, onNavigateToIntro: () -> Unit, onNextVerse: () -> Unit,
    onPreviousVerse: () -> Unit, onThemeChange: () -> Unit, onSearchClick: () -> Unit,
    isFavorite: Boolean, onAddFavorite: () -> Unit, onRemoveFavorite: () -> Unit,
    onFavoritesClick: () -> Unit, onNaotyClick: () -> Unit, onMombaClick: () -> Unit
) {
    val context = LocalContext.current
    Scaffold(
        topBar = { MainTopAppBar(book.anaranNyBoky, chapter.laharanNyToko, verse.laharana, onNavigateToSelection, onNavigateToIntro) },
        bottomBar = { AppNavigationBar(onThemeChange, onSearchClick, onFavoritesClick, onNaotyClick, onMombaClick, onShareClick = {
            val shareIntent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_TEXT, "Mampiasa ny rindranasa Diniho ny Baiboly aho. Azonao alaina eto: https://drive.google.com/file/d/1rNHa_EhwvxjTZPSH-kUqW9pmImKNJw-z/view?usp=drivesdk")
                type = "text/plain"
            }
            context.startActivity(Intent.createChooser(shareIntent, "Hizara amin'ny alalan'ny"))
        }) },
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            item { VerseCard(verseText = verse.teny, onNext = onNextVerse, onPrevious = onPreviousVerse) }
            item { Spacer(modifier = Modifier.height(24.dp)) }
            item { CommentaryCard(
                book = book,
                chapter = chapter,
                verse = verse,
                isFavorite = isFavorite,
                onAddFavorite = onAddFavorite,
                onRemoveFavorite = onRemoveFavorite,
                onNext = onNextVerse,
                onPrevious = onPreviousVerse
            ) }
        }
    }
}

// --- FANAVAOZANA NY LOHATENY ---
@Composable
fun MainTopAppBar(bookName: String, chapterNum: Int, verseNum: Int, onNavigateToSelection: () -> Unit, onNavigateToIntro: () -> Unit) {
    val context = LocalContext.current
    val titleCardBg = MaterialTheme.colorScheme.surface
    val buttonBgColor = MaterialTheme.colorScheme.surfaceVariant
    val buttonTextColor = MaterialTheme.colorScheme.onSurface

    Surface(modifier = Modifier.statusBarsPadding(), color = Color.Transparent) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = titleCardBg)
            ) {
                // Mampiasa BoxWithConstraints mba hahafahana manitsy ny haben'ny soratra
                BoxWithConstraints(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
                ) {
                    val containerWidth = maxWidth
                    // Manitsy ny haben'ny soratra miankina amin'ny sakan'ny efijery
                    val fontSize = (containerWidth.value / 8).coerceAtMost(38f).sp

                    Text(
                        text = "Diniho ny Baiboly",
                        fontSize = fontSize,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.Black,
                        maxLines = 1, // Tsy hidina andalana
                        overflow = TextOverflow.Visible, // Mipoitra kely raha tery loatra
                        softWrap = false // Manery ho andalana tokana
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.clip(RoundedCornerShape(50)).background(buttonBgColor).clickable { onNavigateToIntro() }.padding(horizontal = 16.dp, vertical = 8.dp)) { Text("Fitarihanteny", color = buttonTextColor, fontSize = 16.sp) }
                Text(text = "$bookName $chapterNum:$verseNum", modifier = Modifier.weight(1f).clickable { onNavigateToSelection() }, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextOnOrange, textAlign = TextAlign.Center)
                Box(modifier = Modifier.clip(RoundedCornerShape(50)).background(buttonBgColor).clickable {
                    Toast.makeText(context, "Ho avy amin'ny version 2.0", Toast.LENGTH_SHORT).show()
                }.padding(horizontal = 16.dp, vertical = 8.dp)) { Text("Rakibolana", color = buttonTextColor, fontSize = 16.sp) }
            }
        }
    }
}

@Composable
fun VerseCard(verseText: String, onNext: () -> Unit, onPrevious: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .pointerInput(Unit) {
                var totalHorizontalDrag = 0f
                detectHorizontalDragGestures(
                    onDragStart = { totalHorizontalDrag = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        totalHorizontalDrag += dragAmount
                    },
                    onDragEnd = {
                        val swipeThreshold = 150f
                        if (totalHorizontalDrag < -swipeThreshold) {
                            onNext()
                        } else if (totalHorizontalDrag > swipeThreshold) {
                            onPrevious()
                        }
                    }
                )
            },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrevious) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Andininy teo aloha", tint = MaterialTheme.colorScheme.onSurface) }
            Text(text = verseText, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 22.sp, lineHeight = 32.sp, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
            IconButton(onClick = onNext) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Andininy manaraka", tint = MaterialTheme.colorScheme.onSurface) }
        }
    }
}

@Composable
fun CommentaryCard(
    book: Boky,
    chapter: Toko,
    verse: Andininy,
    isFavorite: Boolean,
    onAddFavorite: () -> Unit,
    onRemoveFavorite: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val commentaryBgColor = MaterialTheme.colorScheme.surfaceVariant

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .pointerInput(Unit) {
                var totalHorizontalDrag = 0f
                detectHorizontalDragGestures(
                    onDragStart = { totalHorizontalDrag = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        totalHorizontalDrag += dragAmount
                    },
                    onDragEnd = {
                        val swipeThreshold = 150f
                        if (totalHorizontalDrag < -swipeThreshold) {
                            onNext()
                        } else if (totalHorizontalDrag > swipeThreshold) {
                            onPrevious()
                        }
                    }
                )
            },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = commentaryBgColor)
    ) {
        Row(modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 16.dp), verticalAlignment = Alignment.Top) {
            Text(text = verse.famakafakana, modifier = Modifier.weight(1f), fontSize = 18.sp, lineHeight = (18 * 1.5).sp, color = MaterialTheme.colorScheme.onSurface)
            Column(modifier = Modifier.padding(start = 8.dp, end = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Column(modifier = Modifier.clickable {
                    val textToCopy = buildString { append("${book.anaranNyBoky} ${chapter.laharanNyToko}:${verse.laharana}"); appendLine(); appendLine("Andininy:"); append("\"${verse.teny}\""); appendLine(); appendLine(); appendLine("Famakafakana:"); append(verse.famakafakana); appendLine(); appendLine(); append("--Ampahany nalaina avy amin'ny \"Diniho ny Baiboly\" APK --") }
                    clipboardManager.setText(AnnotatedString(textToCopy))
                    Toast.makeText(context, "Voadika!", Toast.LENGTH_SHORT).show()
                }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(painter = painterResource(id = R.drawable.ic_bottom_copying), contentDescription = "Kopia", modifier = Modifier.size(24.dp), colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface))
                    Text("Kopia", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface)
                }
                Spacer(modifier = Modifier.height(16.dp))
                Column(modifier = Modifier.clickable { if (isFavorite) onRemoveFavorite() else onAddFavorite() }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(painter = painterResource(id = R.drawable.ic_bottom_favoris), contentDescription = "Tiana", modifier = Modifier.size(24.dp), colorFilter = if (isFavorite) ColorFilter.tint(Color.Red) else ColorFilter.tint(MaterialTheme.colorScheme.onSurface))
                    Text("Tiana", fontSize = 10.sp, color = if (isFavorite) Color.Red else MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

@Composable
fun AppNavigationBar(onThemeChange: () -> Unit, onSearchClick: () -> Unit, onFavoritesClick: () -> Unit, onNaotyClick: () -> Unit, onMombaClick: () -> Unit, onShareClick: () -> Unit) {
    var selectedItem by remember { mutableStateOf(-1) }
    val items = listOf("Fomba" to R.drawable.ic_mode, "Karoka" to R.drawable.ic_search, "Naoty" to R.drawable.ic_note, "Tiana" to R.drawable.ic_bottom_favoris, "Hizara" to R.drawable.ic_share, "Momba" to R.drawable.ic_info)

    LaunchedEffect(selectedItem) {
        if (selectedItem != -1) {
            delay(200)
            selectedItem = -1
        }
    }

    Surface(
        shadowElevation = 0.dp,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.3f),
        modifier = Modifier.navigationBarsPadding()
    ) {
        NavigationBar(
            containerColor = Color.Transparent,
            modifier = Modifier.height(80.dp)
        ) {
            items.forEachIndexed { index, item ->
                NavigationBarItem(
                    selected = selectedItem == index,
                    onClick = {
                        selectedItem = index
                        when (item.first) {
                            "Fomba" -> onThemeChange()
                            "Karoka" -> onSearchClick()
                            "Tiana" -> onFavoritesClick()
                            "Naoty" -> onNaotyClick()
                            "Hizara" -> onShareClick()
                            "Momba" -> onMombaClick()
                        }
                    },
                    icon = {
                        Image(
                            painter = painterResource(id = item.second),
                            contentDescription = item.first,
                            modifier = Modifier.size(28.dp)
                        )
                    },
                    label = {
                        Text(
                            text = item.first,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    },
                    alwaysShowLabel = true,
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onSurface,
                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                        unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                )
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchInputDialog(onDismiss: () -> Unit, onSearch: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Fikarohana") }, text = { OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Soraty eto ny teny hotadiavina...") }, singleLine = true) }, confirmButton = { Button(onClick = { if (text.isNotBlank()) onSearch(text) }) { Text("Hikaroka") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Hanafoana") } })
}

@Composable
fun SearchResultsSummaryDialog(results: Map<Boky, List<SearchMatch>>, onDismiss: () -> Unit, onBookSelected: (Boky) -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Valin'ny Fikarohana (${results.values.sumOf { it.size }} hita)") }, text = {
        if (results.isEmpty()) { Text("Tsy misy valiny hita.") }
        else { LazyColumn(modifier = Modifier.fillMaxWidth()) { items(results.entries.toList()) { (boky, matches) -> Row(modifier = Modifier.fillMaxWidth().clickable { onBookSelected(boky) }.padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) { Text(boky.anaranNyBoky, fontWeight = FontWeight.Bold); Text("${matches.size} hita") } } } }
    }, confirmButton = {}, dismissButton = { TextButton(onClick = onDismiss) { Text("Akatona") } })
}

@Composable
fun SearchResultDetailDialog(query: String, matches: List<SearchMatch>, onDismiss: () -> Unit, onVerseSelected: (SearchMatch) -> Unit) {
    val highlightColor = MaterialTheme.colorScheme.primary
    AlertDialog(onDismissRequest = onDismiss, title = { Text(matches.firstOrNull()?.boky?.anaranNyBoky ?: "Valiny") }, text = {
        LazyColumn { items(matches) { match -> Column(modifier = Modifier.fillMaxWidth().clickable { onVerseSelected(match) }.padding(vertical = 8.dp)) { Text("${match.toko.laharanNyToko}:${match.andininy.laharana}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall); Text(highlightSearchTerm(match.andininy.teny, query, highlightColor), style = MaterialTheme.typography.bodyMedium) } } }
    }, confirmButton = {}, dismissButton = { TextButton(onClick = onDismiss) { Text("Miverina") } })
}

fun highlightSearchTerm(fullText: String, query: String, color: Color): AnnotatedString {
    return buildAnnotatedString {
        var startIndex = 0
        while (startIndex < fullText.length) {
            val index = fullText.indexOf(query, startIndex, ignoreCase = true)
            if (index == -1) { append(fullText.substring(startIndex)); break }
            append(fullText.substring(startIndex, index))
            withStyle(style = SpanStyle(fontWeight = FontWeight.Bold, color = color, background = color.copy(alpha = 0.3f))) { append(fullText.substring(index, index + query.length)) }
            startIndex = index + query.length
        }
    }
}

sealed class IntroContentElement {
    data class MainHeading(val text: String) : IntroContentElement()
    data class SubHeading(val text: String) : IntroContentElement()
    data class Paragraph(val text: String) : IntroContentElement()
    object SectionDivider : IntroContentElement()
}

fun parseIntroText(rawText: String): List<IntroContentElement> {
    val elements = mutableListOf<IntroContentElement>()
    val lines = rawText.lines()

    val mainHeadingRegex = Regex("^([IVXLCDM]+)\\.\\s*(.*)")
    val subHeadingRegex = Regex("^[A-Z]\\.\\s*(.*)")

    var isFirstMainHeading = true

    for (line in lines) {
        if (line.isBlank()) continue

        val mainHeadingMatch = mainHeadingRegex.find(line)
        if (mainHeadingMatch != null) {
            if (!isFirstMainHeading) {
                elements.add(IntroContentElement.SectionDivider)
            }
            elements.add(IntroContentElement.MainHeading(line))
            isFirstMainHeading = false
            continue
        }

        val subHeadingMatch = subHeadingRegex.find(line)
        if (subHeadingMatch != null) {
            elements.add(IntroContentElement.SubHeading(line))
            continue
        }

        elements.add(IntroContentElement.Paragraph(line))
    }
    return elements
}

@Composable
fun IntroDialog(
    bookName: String,
    parsedContent: List<IntroContentElement>,
    rawIntroText: String,
    onDismiss: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Fitarihanteny - $bookName") },
        text = {
            SelectionContainer {
                LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
                    items(parsedContent) { element ->
                        when (element) {
                            is IntroContentElement.MainHeading -> {
                                Text(
                                    text = element.text,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 26.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                                )
                            }
                            is IntroContentElement.SubHeading -> {
                                Text(
                                    text = element.text,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
                                )
                            }
                            is IntroContentElement.Paragraph -> {
                                Text(
                                    text = element.text,
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }
                            is IntroContentElement.SectionDivider -> {
                                Divider(modifier = Modifier.padding(vertical = 16.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    clipboardManager.setText(AnnotatedString(rawIntroText))
                    Toast.makeText(context, "Voadika daholo ny fitarihanteny!", Toast.LENGTH_SHORT).show()
                }
            ) {
                Text("KOPIA DAHOLO")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("AKATONA") }
        }
    )
}


@Composable
fun BookListDialog(books: List<Boky>, onDismiss: () -> Unit, onBookSelected: (Boky) -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Safidio ny Boky") }, text = {
        LazyColumn { items(books) { book -> Text(text = book.anaranNyBoky, modifier = Modifier.fillMaxWidth().clickable { onBookSelected(book) }.padding(vertical = 12.dp), fontSize = 18.sp) } }
    }, confirmButton = {}, dismissButton = { if(onDismiss != {}) TextButton(onClick = onDismiss) { Text("AKATONA") } })
}

@Composable
fun ChapterAndVerseSelectionDialog(chapters: List<Toko>, onDismiss: () -> Unit, onVerseSelected: (Toko, Andininy) -> Unit) {
    var highlightedChapter by remember { mutableStateOf(chapters.first()) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Safidio ny Toko sy Andininy") }, text = {
        Row(modifier = Modifier.height(400.dp).fillMaxWidth()) {
            LazyColumn(modifier = Modifier.weight(1f)) { items(chapters) { chapter -> Text(text = "Toko ${chapter.laharanNyToko}", modifier = Modifier.fillMaxWidth().background(if (chapter == highlightedChapter) MaterialTheme.colorScheme.primaryContainer else Color.Transparent).clickable { highlightedChapter = chapter }.padding(vertical = 12.dp, horizontal = 16.dp), textAlign = TextAlign.Center) } }
            LazyColumn(modifier = Modifier.weight(1f)) { items(highlightedChapter.andininy) { verse -> Text(text = "${verse.laharana}", modifier = Modifier.fillMaxWidth().clickable { onVerseSelected(highlightedChapter, verse) }.padding(vertical = 12.dp, horizontal = 16.dp), textAlign = TextAlign.Center) } }
        }
    }, confirmButton = {}, dismissButton = { TextButton(onClick = onDismiss) { Text("MIVERINA") } })
}

@Composable
fun FavoritesDialog(favorites: List<FavoriteItem>, onDismiss: () -> Unit, onVerseSelected: (FavoriteItem) -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Ireo Andininy Tianao") }, text = {
        if (favorites.isEmpty()) { Text("Tsy mbola misy andininy tianao voatahiry.") }
        else {
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(favorites.reversed()) { favorite ->
                    Column(modifier = Modifier.fillMaxWidth().clickable { onVerseSelected(favorite) }.padding(vertical = 8.dp)) {
                        Text("${favorite.bokyAnarana} ${favorite.tokoLaharana}:${favorite.andininy.laharana}", fontWeight = FontWeight.Bold)
                        Text(favorite.andininy.teny, maxLines = 2, style = MaterialTheme.typography.bodySmall)
                        Text("Nampiana tamin'ny: ${favorite.dateAdded}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                        Divider(modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }
        }
    }, confirmButton = {}, dismissButton = { TextButton(onClick = onDismiss) { Text("Akatona") } })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NaotyListDialog(
    naotyList: List<NaotyItem>,
    onDismiss: () -> Unit,
    onAddClick: () -> Unit,
    onNaotyClick: (NaotyItem) -> Unit,
    onDeleteClick: (NaotyItem) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ny Naotinao") },
        text = {
            Box(modifier = Modifier.fillMaxHeight(0.7f)) {
                if (naotyList.isEmpty()) {
                    Text("Tsy mbola misy naoty voatahiry. Tsindrio ny '+' hanampiana vaovao.")
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth()) {
                        items(naotyList.reversed()) { naoty ->
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { onNaotyClick(naoty) },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(naoty.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(naoty.content, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                                        Text(naoty.date, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                                    }
                                    IconButton(onClick = { onDeleteClick(naoty) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Fafana")
                                    }
                                }
                                Divider(modifier = Modifier.padding(top = 4.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            FloatingActionButton(onClick = onAddClick, shape = CircleShape) {
                Icon(Icons.Default.Add, contentDescription = "Hanampy Naoty")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Akatona") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditNaotyDialog(
    naoty: NaotyItem?,
    onDismiss: () -> Unit,
    onSave: (id: UUID?, title: String, content: String) -> Unit
) {
    var title by remember { mutableStateOf(naoty?.title ?: "") }
    var content by remember { mutableStateOf(naoty?.content ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (naoty == null) "Naoty Vaovao" else "Hanova Naoty") },
        text = {
            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Lohateny") },
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Votoatiny") },
                    modifier = Modifier.height(200.dp)
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(naoty?.id, title, content) }) {
                Text("Hitahiry")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hanafoana") }
        }
    )
}

// --- FANAVAOZANA NY LAHATSORATRA MOMBA ---
@Composable
fun MombaDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Momba ny \"Diniho ny Baiboly\"") },
        text = {
            LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
                item {
                    Text("Version 1.0", style = MaterialTheme.typography.labelSmall, fontStyle = FontStyle.Italic)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(buildAnnotatedString {
                        append("Misaotra an Andriamanitra lehibe amin'ny tolo-tsaina nomeny sy ny fitantanany mahagaga ka nahafahana namita izao rindrambaiko miasa amin'ny finday \"android\" izao.\n\nTolorana fisaorana ihany koa ianao mpampiasa izay misafidy ny \"handinika ny Baiboly\" miaraka aminao. Ny Fanahy Masina anie hanampy anao hahatakatra izay sitrapon'Andriamanitra marina amin'ny alalan'ny fampiasana ity fitaovana ity!")
                    })
                }

                item { SectionTitle("Hasarobidin'ny Diniho ny Baiboly 1.0") }
                item { BulletPoint("Miainga avy amin'ny teny fototra grika sy hebreo manerana ny fanazavany.") }
                item { BulletPoint("Ezahany hazavaina ny tena zava-misy marina tamin'ny vanim-potoana nanoratana, izay vao mamoaka ny heviny izy.") }
                item { BulletPoint("Mifandray sy mifamatotra avokoa ny fanazavana rehetra fa tsy misy Andininy na Toko mahaleontena.") }
                item { BulletPoint("Nokendrena mba hanitsy ireo kolontsaina malagasy sy ny fanatontoloana miiba mamotika ny mino.") }
                item { BulletPoint("Natao hifanentana amin'ny fahaizan'ny sararambabe saingy manampy be kosa an ireo izay \"Mpitoriteny\".") }

                item { SectionTitle("Tetikasa Manaraka: Fanohanana ny Mpianatra") }
                item {
                    Text("Efa eo an-dalam-panatanterahana ny rindranasa natao manokana ho an'ny mpianatra ao amin'ny kilasy famaranana (Terminale). Fitaovana feno izy io, ka ahitana:\n" +
                            "•\tLesona feno isaky ny taranja, manaraka antsakany sy andavany ny fandaharam-pampianarana ofisialy.\n" +
                            "•\tFanazarana an-jatony isaky ny lesona, ahafahana mandrefy ny fahaizana.\n" +
                            "•\tLaza adina sy ny valiny feno (sujets types + corrigés) tamin'ireo taona nifandimby.\n" +
                            "•\t\"Quiz\" haingana hanomezana naoty eo no ho eo, hitsapana ny fahaizana.")
                }

                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Ho an'Andriamanitra irery ny voninahitra.",
                        modifier = Modifier.fillMaxWidth(),
                        fontStyle = FontStyle.Italic,
                        textAlign = TextAlign.Center
                    )
                }

                item { Divider(modifier = Modifier.padding(vertical = 16.dp)) }
                item {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text("Mpandrindra ny Tetikasa:", style = MaterialTheme.typography.labelMedium)
                        Text("Pastora Rakotonirina Pierrot Andrianotahiana", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Contact:", style = MaterialTheme.typography.labelMedium)
                        Text("033 33 829 45 / 034 94 197 28")
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Email:", style = MaterialTheme.typography.labelMedium)
                        Text("rakotonirinap177@gmail.com")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("AKATONA")
            }
        }
    )
}

@Composable
fun ActivationScreen(hasExpired: Boolean, activationCount: Int, onCodeVerified: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        ActivationDialog(
            hasExpired = hasExpired,
            activationCount = activationCount,
            onCodeVerified = onCodeVerified
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivationDialog(hasExpired: Boolean, activationCount: Int, onCodeVerified: () -> Unit) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val androidId = getAndroidId(context)
    var activationCode by remember { mutableStateOf("") }
    val currentActivationAttempt = activationCount + 1

    Dialog(
        onDismissRequest = { /* Tsy azo akatona */ },
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = false)
    ) {
        BackHandler {
            (context as? ComponentActivity)?.finishAndRemoveTask()
            exitProcess(0)
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(16.dp),
        ) {
            LazyColumn(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item {
                    Text(text = "Kaody Fampandehanana", color = Color(0xFFC2185B), fontSize = 32.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))
                    if (hasExpired) {
                        Text(
                            text = "Lany daty ny fahazoan-dalanao. Azafady, mifandraisa aminay indray mba hahazoana kaody vaovao.",
                            textAlign = TextAlign.Center,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    } else {
                        Text(text = "Miarahaba! Misaotra anao misafidy ny \"Diniho ny Baiboly\".", textAlign = TextAlign.Center, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = "Ho fanohanana ny fampandrosoana sy ny fanatsarana mitohy ity fitaovana ity, dia misy fandraisana anjara an-tsitrapo napetraka. Rehefa mifandray aminay ianao mba hahazo ny kaodinao, dia ho voalaza aminao ny toromarika momba izany (ny anjara biriky dia 10.000 Ar ho an'ny fampiasana feno sy tsy misy fetra).", textAlign = TextAlign.Center, fontSize = 12.sp)
                    }
                    Card(modifier = Modifier.padding(vertical = 12.dp), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1))) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            ContactRow("Antsoy:", "034 94 197 28 / 033 33 829 45", clipboardManager)
                            ContactRow("Facebook:", "Pierrot Andrianotahina Rakotonirina", clipboardManager)
                            ContactRow("Email:", "rakotonirinap177@gmail.com", clipboardManager)
                        }
                    }

                    Text("Ny Kaodinao (alefaso aminay):", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp).clip(RoundedCornerShape(8.dp)).background(Color.LightGray.copy(alpha = 0.5f)).clickable {
                            clipboardManager.setText(AnnotatedString(androidId + "_${currentActivationAttempt}"))
                            Toast.makeText(context, "Voadika: ${androidId}_${currentActivationAttempt}", Toast.LENGTH_SHORT).show()
                        }.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text("${androidId}_${currentActivationAttempt}", fontWeight = FontWeight.Bold, letterSpacing = 1.sp, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Image(painter = painterResource(id = R.drawable.ic_bottom_copying), contentDescription = "Kopia", modifier = Modifier.size(16.dp))
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Kaody Fampandehanana (avy aminay):", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    OutlinedTextField(
                        value = activationCode,
                        onValueChange = { activationCode = it },
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        placeholder = { Text("Soraty eto ny kaody", fontStyle = FontStyle.Italic, fontSize = 14.sp) },
                        singleLine = true
                    )

                    Button(
                        onClick = {
                            if (checkActivationCode(androidId, activationCode.trim(), currentActivationAttempt)) {
                                onCodeVerified()
                            } else {
                                Toast.makeText(context, "Diso ny kaody nampidirinao.", Toast.LENGTH_LONG).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFAD1457))
                    ) {
                        Text("HAMARINO", fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 6.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun ContactRow(label: String, value: String, clipboardManager: androidx.compose.ui.platform.ClipboardManager) {
    val context = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp).clickable {
            clipboardManager.setText(AnnotatedString(value))
            Toast.makeText(context, "Voadika: $value", Toast.LENGTH_SHORT).show()
        },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(end = 8.dp))
        Text(value, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Image(painter = painterResource(id = R.drawable.ic_bottom_copying), contentDescription = "Kopia", modifier = Modifier.size(16.dp))
    }
}

@Composable
fun CongratsDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Akatona")
                }
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_bottom_favoris),
                        contentDescription = "Fiarahabana",
                        modifier = Modifier.size(64.dp),
                        colorFilter = ColorFilter.tint(Color(0xFFFFD700))
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Tafiditra soa aman-tsara!",
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Misaotra anao! Azonao ampiasaina tanteraka ny rindranasa.",
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Tahirizo tsara ny kaody fampandehanana nomena anao. Io ihany no ampiasainao raha sendra mametraka indray ny rindranasa ianao.",
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall,
                        fontStyle = FontStyle.Italic
                    )
                }
            }
        }
    }
}


@SuppressLint("HardwareIds")
fun getAndroidId(context: android.content.Context): String {
    return Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
}

fun checkActivationCode(androidId: String, enteredCode: String, activationCount: Int): Boolean {
    val expectedCode = generateActivationCodeForCount(androidId, activationCount)
    return enteredCode.equals(expectedCode, ignoreCase = true)
}

fun generateActivationCodeForCount(androidId: String, activationCount: Int): String {
    val stringToHash = "$PREFIX$androidId$activationCount$SECRET_SALT"
    val bytes = MessageDigest.getInstance("SHA-256").digest(stringToHash.toByteArray())
    val hashedString = bytes.joinToString("") { "%02x".format(it) }
    return hashedString.substring(0, 8).uppercase()
}


@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
    )
}

@Composable
private fun BulletPoint(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text("• ", modifier = Modifier.padding(end = 8.dp))
        Text(text)
    }
}

@Preview(showBackground = true)
@Composable
fun DefaultPreview() {
    BibleApp(onFinishedLoading = {})
}