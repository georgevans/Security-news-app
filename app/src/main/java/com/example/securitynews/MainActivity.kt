package com.example.securitynews

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class Story(
    val header: String,
    val body: String,
    val link: String?,
    val pubDate: String?
)

@Serializable
data class Article(
    val article_id: String? = null,
    val title: String? = null,
    val description: String? = null,
    val link: String? = null,
    val pubDate: String? = null,
    val source_name: String? = null,
    val image_url: String? = null
)

@Serializable
data class NewsResponse(
    val status: String? = null,
    val totalResults: Int? = null,
    val results: List<Article>? = null
)

data class RegionFilter(
    val displayName: String,
    val countryCode: String
)

val regionFilters = listOf(
    RegionFilter("All", ""),
    RegionFilter("United States", "us"),
    RegionFilter("United Kingdom", "gb"),
    RegionFilter("Canada", "ca"),
    RegionFilter("Australia", "au"),
    RegionFilter("Germany", "de"),
    RegionFilter("France", "fr"),
    RegionFilter("Netherlands", "nl"),
    RegionFilter("Switzerland", "ch"),
    RegionFilter("Japan", "jp"),
    RegionFilter("South Korea", "kr"),
    RegionFilter("Singapore", "sg"),
    RegionFilter("India", "in"),
    RegionFilter("China", "cn")
)

data class AppSettings(
    val favoriteCategories: List<String> = listOf("Cybersecurity"),
    val numPages: Int = 10,
    val sortOption: String = "relevancy",
    val languageOption: String = "en"
)

object SettingsManager {
    private const val PREFS_NAME = "security_news_prefs"
    private const val KEY_FAVORITE_CATEGORIES = "favorite_categories"
    private const val KEY_NUM_PAGES = "num_pages"
    private const val KEY_SORT_OPTION = "sort_option"
    private const val KEY_LANGUAGE_OPTION = "language_option"

    fun saveSettings(context: Context, settings: AppSettings) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            putStringSet(KEY_FAVORITE_CATEGORIES, settings.favoriteCategories.toSet())
            putInt(KEY_NUM_PAGES, settings.numPages)
            putString(KEY_SORT_OPTION, settings.sortOption)
            putString(KEY_LANGUAGE_OPTION, settings.languageOption)
            apply()
        }
    }

    fun loadSettings(context: Context): AppSettings {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val categories = prefs.getStringSet(KEY_FAVORITE_CATEGORIES, setOf("Cybersecurity"))?.toList() ?: listOf("Cybersecurity")
        val numPages = prefs.getInt(KEY_NUM_PAGES, 10)
        val sortOption = prefs.getString(KEY_SORT_OPTION, "relevancy") ?: "relevancy"
        val languageOption = prefs.getString(KEY_LANGUAGE_OPTION, "en") ?: "en"

        return AppSettings(
            favoriteCategories = categories,
            numPages = numPages,
            sortOption = sortOption,
            languageOption = languageOption
        )
    }
}

sealed class NewsResult {
    data class Success(val articles: List<Article>) : NewsResult()
    data class Error(val message: String) : NewsResult()
}

val client = HttpClient(CIO) {
    install(ContentNegotiation) {
        json(Json { ignoreUnknownKeys = true })
    }
}

suspend fun fetchNews(
    apiKey: String,
    query: String,
    language: String,
    category: String,
    sort: String,
    size: Int,
    country: String = ""
): NewsResult {
    return try {
        val fullUrl =
            "https://newsdata.io/api/1/latest?apikey=$apiKey${if (country.isNotEmpty()) "&country=$country" else "&q=$query"}&category=$category&sort=$sort&size=$size&language=$language&removeduplicate=1"

        Log.d("API_REQUEST", "Full request URL: $fullUrl")

        val response: NewsResponse = client.get("https://newsdata.io/api/1/latest") {
            parameter("apikey", apiKey)
            if (country.isNotEmpty()) {
                parameter("country", country)
            }
            parameter("q", query)
            parameter("category", category)
            parameter("sort", sort)
            parameter("size", size)
            parameter("language", language)
            parameter("removeduplicate", 1)
        }.body()

        response.results?.firstOrNull()?.let { first ->
            Log.d(
                "FIRST_ARTICLE", """
                Title: ${first.title ?: "N/A"}
                Description: ${first.description ?: "N/A"}
                Link: ${first.link ?: "N/A"}
            """.trimIndent()
            )
        } ?: Log.w("FIRST_ARTICLE", "No articles found!")

        val articles = response.results ?: emptyList()
        if (articles.isEmpty()) {
            NewsResult.Error("No news articles found. Try different search terms or settings.")
        } else {
            NewsResult.Success(articles)
        }
    } catch (e: Exception) {
        Log.e("API_ERROR", "Error fetching news: ${e.message}", e)
        NewsResult.Error("Failed to load news: ${e.message ?: "Unknown error occurred"}")
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val apiKey = BuildConfig.NEWS_API_KEY

        setContent {
            var appSettings by remember { mutableStateOf(SettingsManager.loadSettings(this)) }
            val navController = rememberNavController()

            LaunchedEffect(appSettings) {
                SettingsManager.saveSettings(this@MainActivity, appSettings)
            }

            Log.d("API_KEY_CHECK", "KEY = $apiKey LANG = ${appSettings.languageOption} QUERYTERM = ${appSettings.favoriteCategories.firstOrNull() ?: "Cybersecurity"} CATEGORY = technology,crime,science SORT = ${appSettings.sortOption}")

            NavHost(navController = navController, startDestination = "home") {
                composable("home") {
                    HomeScreen(
                        apiKey = apiKey,
                        appSettings = appSettings,
                        navController = navController
                    )
                }

                composable("setting") {
                    SettingsScreen(
                        navController = navController,
                        currentSettings = appSettings,
                        onSettingsChanged = { newSettings ->
                            appSettings = newSettings
                        }
                    )
                }

                composable(
                    "details/{title}/{description}/{pubDate}/{link}",
                    arguments = listOf(
                        navArgument("title") { type = NavType.StringType },
                        navArgument("description") { type = NavType.StringType },
                        navArgument("pubDate") { type = NavType.StringType },
                        navArgument("link") { type = NavType.StringType }
                    )
                ) { backStackEntry ->
                    val title = backStackEntry.arguments?.getString("title") ?: ""
                    val description = backStackEntry.arguments?.getString("description") ?: ""
                    val pubDate = backStackEntry.arguments?.getString("pubDate")
                    val link = backStackEntry.arguments?.getString("link")

                    DetailScreen(title, description, pubDate, link, navController)
                }
            }
        }
    }
}

@Composable
fun AppHeader(appName: String, date: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.DarkGray)
            .padding(16.dp)
    ) {
        Text(text = date, color = Color.White)
        Text(text = appName, color = Color.White)
    }
}

@Composable
fun AppFooter(navController: NavHostController? = null, onRefreshNews: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.DarkGray)
            .padding(8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        Button(onClick = {
            navController?.navigate("home") {
                popUpTo("home") { inclusive = true }
            }
            onRefreshNews?.invoke()
        }) { Text("Home") }

        Button(onClick = {
            navController?.navigate("setting") {
                popUpTo("setting") { inclusive = true }
            }
        }) { Text("Settings") }
    }
}

@Composable
fun StoryBlock(story: Story, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(4.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Gray),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = story.header, color = Color.White, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = story.body, color = Color.White, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
        }
    }
}

@Composable
fun Timeline(stories: List<Story>, onArticleClick: (Story) -> Unit) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(8.dp)
    ) {
        stories.forEach { story ->
            StoryBlock(story = story, onClick = { onArticleClick(story) })
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavHostController,
    currentSettings: AppSettings,
    onSettingsChanged: (AppSettings) -> Unit
) {
    var categoryInput by remember { mutableStateOf("") }
    var favoriteCategories by remember { mutableStateOf(currentSettings.favoriteCategories.toMutableList()) }

    val favoriteList = favoriteCategories.toList()

    var numPages by remember { mutableStateOf(currentSettings.numPages.toFloat()) }
    var sortOption by remember { mutableStateOf(currentSettings.sortOption) }
    var languageOption by remember { mutableStateOf(currentSettings.languageOption) }

    LaunchedEffect(favoriteList, numPages, sortOption, languageOption) {
        onSettingsChanged(
            AppSettings(
                favoriteCategories = favoriteList,
                numPages = numPages.toInt(),
                sortOption = sortOption,
                languageOption = languageOption
            )
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Settings", color = Color.White) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.DarkGray
                )
            )
        },
        bottomBar = {
            AppFooter(navController = navController)
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            Text("Favourite Categories", fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = categoryInput,
                onValueChange = { categoryInput = it },
                placeholder = { Text("Enter category") },
                keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (categoryInput.isNotBlank() && !favoriteCategories.contains(categoryInput)) {
                        favoriteCategories = favoriteCategories.toMutableList().apply { add(categoryInput.trim()) }
                        categoryInput = ""
                    }
                }),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(modifier = Modifier.padding(start = 8.dp)) {
                favoriteCategories.forEach { cat ->
                    Text(
                        text = cat,
                        modifier = Modifier
                            .clickable {
                                favoriteCategories = favoriteCategories.toMutableList().apply { remove(cat) }
                            }
                            .padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (favoriteCategories.isNotEmpty()) {
                    Text("Click a category to remove it", fontSize = 12.sp, color = Color.Gray)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))

            Text("Number of pages loaded on open: ${numPages.toInt()}", fontWeight = FontWeight.Bold)
            Slider(
                value = numPages,
                onValueChange = { numPages = it },
                valueRange = 1f..25f,
                steps = 24
            )
            Spacer(modifier = Modifier.height(24.dp))

            Text("Sort by:", fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            val sortOptions = listOf(
                "relevancy" to "Relevancy",
                "pubdateasc" to "Publish Date (Ascending)",
                "source" to "Source"
            )

            var sortExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = sortExpanded,
                onExpandedChange = { sortExpanded = !sortExpanded }
            ) {
                OutlinedTextField(
                    value = sortOptions.find { it.first == sortOption }?.second ?: sortOption,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Select sort option") },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = sortExpanded)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = sortExpanded,
                    onDismissRequest = { sortExpanded = false }
                ) {
                    sortOptions.forEach { (value, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                sortOption = value
                                sortExpanded = false
                            }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))

            Text("Select language:", fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            val languageOptions = listOf(
                "fr" to "French",
                "en" to "English",
                "zh" to "Chinese",
                "nl" to "Dutch",
                "de" to "German",
                "it" to "Italian",
                "pl" to "Polish",
                "es" to "Spanish"
            )

            var languageExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = languageExpanded,
                onExpandedChange = { languageExpanded = !languageExpanded }
            ) {
                OutlinedTextField(
                    value = languageOptions.find { it.first == languageOption }?.second ?: languageOption,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Select language") },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = languageExpanded)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = languageExpanded,
                    onDismissRequest = { languageExpanded = false }
                ) {
                    languageOptions.forEach { (code, name) ->
                        DropdownMenuItem(
                            text = { Text(name) },
                            onClick = {
                                languageOption = code
                                languageExpanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RegionFilterCarousel(
    selectedCountry: String,
    onCountrySelected: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF2C2C2C))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        regionFilters.forEach { region ->
            val isSelected = selectedCountry == region.countryCode
            FilterChip(
                selected = isSelected,
                onClick = { onCountrySelected(region.countryCode) },
                label = { Text(region.displayName) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = Color.White,
                    containerColor = Color.DarkGray,
                    labelColor = Color.LightGray
                )
            )
        }
    }
}

@Composable
fun HomeScreen(
    apiKey: String,
    appSettings: AppSettings,
    navController: NavHostController
) {
    var stories by remember { mutableStateOf<List<Story>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var refreshTrigger by remember { mutableStateOf(0) }
    var selectedCountry by remember { mutableStateOf("") }
    val currentDate = LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
    val coroutineScope = rememberCoroutineScope()

    val defaultQuery = if (appSettings.favoriteCategories.isNotEmpty()) {
        appSettings.favoriteCategories.joinToString(" OR ")
    } else {
        "Cybersecurity"
    }

    val loadNews: () -> Unit = {
        coroutineScope.launch {
            isLoading = true
            errorMessage = null

            when (val result = fetchNews(
                apiKey = apiKey,
                query = defaultQuery,
                language = appSettings.languageOption,
                category = "technology,crime,science",
                sort = appSettings.sortOption,
                size = appSettings.numPages,
                country = selectedCountry
            )) {
                is NewsResult.Success -> {
                    stories = result.articles.map {
                        Story(
                            header = it.title ?: "No title",
                            body = it.description ?: "No description",
                            link = it.link,
                            pubDate = it.pubDate
                        )
                    }
                    isLoading = false
                }
                is NewsResult.Error -> {
                    errorMessage = result.message
                    stories = emptyList()
                    isLoading = false
                }
            }
        }
    }

    LaunchedEffect(refreshTrigger, appSettings) {
        loadNews()
    }

    LaunchedEffect(selectedCountry) {
        loadNews()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            AppFooter(navController = navController, onRefreshNews = { refreshTrigger++ })
        }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            AppHeader(appName = "Today's Security News", date = currentDate)
            RegionFilterCarousel(
                selectedCountry = selectedCountry,
                onCountrySelected = { selectedCountry = it }
            )

            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color.White)
                    }
                }
                errorMessage != null -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                text = "⚠️ Error Loading News",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = errorMessage ?: "Unknown error",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.LightGray,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            Button(onClick = { refreshTrigger++ }) {
                                Text("Retry")
                            }
                        }
                    }
                }
                stories.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No news stories available",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
                else -> {
                    Timeline(stories = stories) { story ->
                        navController.navigate(
                            "details/${Uri.encode(story.header)}/${Uri.encode(story.body)}/${Uri.encode(story.pubDate ?: "")}/${Uri.encode(story.link ?: "")}"
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DetailScreen(
        title: String,
        description: String,
        pubDate: String?,
        link: String?,
        navController: NavHostController
    ) {
    val context = LocalContext.current

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = { AppFooter(navController = navController) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .background(Color.Black)
                .padding(16.dp)
        ) {
            AppHeader(
                appName = "Article Details",
                date = LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = title, style = MaterialTheme.typography.titleLarge, color = Color.White)
            Spacer(modifier = Modifier.height(8.dp))
            pubDate?.let {
                Text(
                    text = "Published: $it",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            Text(text = description, style = MaterialTheme.typography.bodyLarge, color = Color.LightGray)
            Spacer(modifier = Modifier.height(24.dp))
            link?.let {
                Text(
                    text = "Click to read full article",
                    color = MaterialTheme.colorScheme.primary,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(it))
                        context.startActivity(intent)
                    }
                )
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
