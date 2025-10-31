package com.example.securitynews

import java.time.LocalDate
import java.time.format.DateTimeFormatter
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import com.example.securitynews.ui.theme.SecurityNewsTheme
import android.net.Uri

// ---------- Data Models ----------

data class Story(val header: String, val body: String)

@Serializable
data class NewsResponse(val results: List<Article>? = null)

@Serializable
data class Article(val title: String? = null, val description: String? = null)

// ---------- Ktor HTTP Client ----------

val client = HttpClient(CIO) {
    install(ContentNegotiation) {
        json(Json { ignoreUnknownKeys = true })
    }
}

suspend fun fetchNews(apiKey: String, query: String): List<Article> {
    val response: NewsResponse = client.get("https://newsdata.io/api/1/latest") {
        parameter("apikey", apiKey)
        parameter("q", query)
        parameter("size", 10)
    }.body()

    return response.results ?: emptyList()
}

// ---------- Main Activity ----------

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val currentDate = LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
        val apiKey = BuildConfig.NEWS_API_KEY
        val defaultQuery = "Cybersecurity"
        Log.d("API_KEY_CHECK", "API Key = ${BuildConfig.NEWS_API_KEY}")

        setContent {
            val navController = rememberNavController()

            NavHost(navController = navController, startDestination = "home") {
                composable("home") {
                    HomeScreen(
                        apiKey = apiKey,
                        defaultQuery = defaultQuery,
                        onArticleClick = { article ->
                            navController.navigate(
                                "details/${Uri.encode(article.title ?: "")}/${Uri.encode(article.description ?: "")}"
                            )
                        }
                    )
                }

                composable(
                    "details/{title}/{description}",
                    arguments = listOf(
                        navArgument("title") { type = NavType.StringType },
                        navArgument("description") { type = NavType.StringType }
                    )
                ) { backStackEntry ->
                    val title = backStackEntry.arguments?.getString("title") ?: ""
                    val description = backStackEntry.arguments?.getString("description") ?: ""
                    DetailScreen(title = title, description = description)
                }
            }
        }
    }
}

// ---------- Composables ----------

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
fun AppFooter() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.DarkGray)
            .padding(8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        Button(onClick = { /* TODO */ }) { Text("News") }
        Button(onClick = { /* TODO */ }) { Text("Alerts") }
        Button(onClick = { /* TODO */ }) { Text("Settings") }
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

@Composable
fun HomeScreen(apiKey: String, defaultQuery: String, onArticleClick: (Article) -> Unit) {
    var stories by remember { mutableStateOf<List<Story>>(emptyList()) }
    val currentDate = LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy"))

    LaunchedEffect(Unit) {
        val articles = fetchNews(apiKey, defaultQuery)
        stories = articles.map {
            Story(
                header = it.title ?: "No title",
                body = it.description ?: "No description"
            )
        }
    }

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            AppHeader(appName = "Today's Security News", date = currentDate)
            Timeline(stories = stories) { story ->
                onArticleClick(
                    Article(title = story.header, description = story.body)
                )
            }
            AppFooter()
        }
    }
}

@Composable
fun DetailScreen(title: String, description: String) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = { AppFooter() } // keeps the footer pinned
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .background(Color.Black)
        ) {
            AppHeader(
                appName = "Article Detail",
                date = LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
            )

            // Scroll only the content area
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .weight(1f, fill = true) // take up remaining space
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.LightGray
                )
            }
        }
    }
}


@Preview(showBackground = true)
@Composable
fun StoryBlockPreview() {
    SecurityNewsTheme {
        StoryBlock(
            story = Story("Sample Header", "This is a sample news story."),
            onClick = {}
        )
    }
}
