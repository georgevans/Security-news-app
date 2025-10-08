package com.example.securitynews

import android.R
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import com.example.securitynews.ui.theme.SecurityNewsTheme


// Data class for stories
data class Story(val header: String, val body: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SecurityNewsTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Column(modifier = Modifier.padding(innerPadding).fillMaxHeight()) {
                        // Header
                        AppHeader(appName = "Today's Security News", date="10/08/2025")

                        // Sample stories
                        val sampleStories = listOf(
                            Story("Cyberattack hits Org", "Details about the incident go here."),
                            Story("New CVE Published", "Important vulnerabilities have been reported."),
                            Story("Security Patch Released", "A major software update fixes critical bugs.")
                        )

                        // Timeline
                        Timeline(stories = sampleStories)

                        // Footer
                        AppFooter()
                    }
                }
            }
        }
    }
}

@Preview
@Composable
fun AppPrev() {
    Column(modifier = Modifier) {
        // Header
        AppHeader(appName = "Today's Security News", date="10/08/2025")

        // Sample stories
        val sampleStories = listOf(
            Story("Cyberattack hits Org", "Details about the incident go here."),
            Story("New CVE Published", "Important vulnerabilities have been reported."),
            Story("Security Patch Released", "A major software update fixes critical bugs.")
        )

        // Timeline
        Timeline(stories = sampleStories)

        // Footer
        AppFooter()
    }
}

// Header composable
@Composable
fun AppHeader(appName: String, date: String) {
    Column ( modifier = Modifier
            .fillMaxWidth()
            .background(Color.DarkGray)
            .padding(16.dp)
    ){
        Text (
            text="$date",
            color = Color.White,
            )
        Text(
            text = "$appName",
            color = Color.White,
            )
    }
}

// Timeline composable (scrollable)
@Composable
fun Timeline(stories: List<Story>, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(8.dp)
    ) {
        stories.forEach { story ->
            StoryBlock(header = story.header, body = story.body)
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

// Styled StoryBlock
@Composable
fun StoryBlock(header: String, body: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Gray),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = header,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = body,
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

// Footer composable with buttons
@Composable
fun AppFooter() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.DarkGray)
            .padding(8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        Button(onClick = { print("Clicked Home") }) { Text("News") }
        Button(onClick = { /* Alerts action */ }) { Text("Alerts") }
        Button(onClick = { /* Settings action */ }) { Text("Settings") }
    }
}

// Preview for StoryBlock
@Preview(showBackground = true)
@Composable
fun StoryBlockPreview() {
    SecurityNewsTheme {
        StoryBlock(
            header = "Sample Header",
            body = "This is a sample news story to preview the card design."
        )
    }
}
