package com.example.securitynews

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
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

// ---------- Data Models ----------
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

// ---------- Ktor HTTP Client ----------
val client = HttpClient(CIO) {
    install(ContentNegotiation) {
        json(Json { ignoreUnknownKeys = true })
    }
}

suspend fun fetchNews(apiKey: String, query: String, language: String, category: String, sort: String): List<Article> {
    val fullUrl =
        "https://newsdata.io/api/1/latest?apikey=$apiKey&q=$query&category=$category&sort=$sort&size=10&language=$language&removeduplicate=1"

    Log.d("API_REQUEST", "Full request URL: $fullUrl")

    val response: NewsResponse = client.get("https://newsdata.io/api/1/latest") {
        parameter("apikey", apiKey)
        parameter("q", query)
        parameter("category", category)
        parameter("sort", sort)
        parameter("size", 10)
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

    return response.results ?: emptyList()
}

// ---------- Main Activity ----------
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val apiKey = BuildConfig.NEWS_API_KEY
        val defaultQuery = "Cybersecurity"
        val language = "en"
        val category = "technology,crime,science"
        val sort = "relevancy"

        Log.d("API_KEY_CHECK", "KEY = $apiKey LANG = $language QUERYTERM = $defaultQuery CATEGORY = $category SORT = $sort")

        setContent {
            val navController = rememberNavController()

            NavHost(navController = navController, startDestination = "home") {
                composable("home") {
                    HomeScreen(
                        apiKey = apiKey,
                        defaultQuery = defaultQuery,
                        language = language,
                        category = category,
                        sort = sort,
                        navController = navController
                    )
                }

                composable("setting") {
                    SettingScreen(navController = navController)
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

// ---------- UI Components ----------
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

        Button(onClick = { /* Alerts */ }) { Text("Alerts") }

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

// ---------- Setting Screen ----------
@Composable
fun SettingScreen(navController: NavHostController) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = { AppFooter(navController = navController) }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.DarkGray)
                    .padding(16.dp)
            ) {
                Text(text = "Settings", color = Color.White)
            }
        }
    }
}

// ---------- Home Screen ----------
@Composable
fun HomeScreen(apiKey: String, defaultQuery: String, navController: NavHostController, language: String, category: String, sort: String) {
    var stories by remember { mutableStateOf<List<Story>>(emptyList()) }
    var refreshTrigger by remember { mutableStateOf(0) }
    val currentDate = LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy"))

    LaunchedEffect(refreshTrigger) {
        val articles = fetchNews(apiKey, defaultQuery, language, category, sort)
        stories = articles.map {
            Story(
                header = it.title ?: "No title",
                body = it.description ?: "No description",
                link = it.link,
                pubDate = it.pubDate
            )
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            AppFooter(navController = navController, onRefreshNews = { refreshTrigger++ })
        }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            AppHeader(appName = "Today's Security News", date = currentDate)
            if (stories.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color.White)
                }
            } else {
                Timeline(stories = stories) { story ->
                    navController.navigate(
                        "details/${Uri.encode(story.header)}/${Uri.encode(story.body)}/${Uri.encode(story.pubDate ?: "")}/${Uri.encode(story.link ?: "")}"
                    )
                }
            }
        }
    }
}

// ---------- Detail Screen ----------
@Composable
fun DetailScreen(title: String, description: String, pubDate: String?, link: String?, navController: NavHostController) {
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
            AppHeader(appName = "Article Details", date = LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy")))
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
