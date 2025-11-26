# Security News App

## Main function
This is a kotlin based android app which aggregates news stories based on filters set by the user.

## Features
- Browse latest news articles from variety of sources
- Filter news by country (10+ countries)
- Customizable favourite categories with OR search
- Adjustable number of articles for speed of loading
- Multiple sort options (relevancy, date, source)
- Multi-Language support
- Persistent settings storage
- Detailed article view with external links

## Screenshots

### Home page
![img_14.png](images/img_14.png)

### Home page with Country option selected
![img_13.png](images/img_13.png)

### Article view
![img.png](images/img.png)

### Settings page default
![img_8.png](images/img_8.png)

### Settings page language options
![img_9.png](images/img_9.png)

### Settings page sort options
![img_10.png](images/img_10.png)

### Settings page with new favourited category
![img_3.png](images/img_3.png)

#### Home page with new cetegory stories shown on page
![img_4.png](images/img_4.png)

#### Settings page with new favourited category removed
![img_5.png](images/img_5.png)

### Settings page with different language setting
![img_12.png](images/img_12.png)

#### Home page with new langauge setting
![img_11.png](images/img_11.png)

### Settings page with new sort by setting
![img_7.png](images/img_7.png)

## Technology used
- Kotlin
- Jetpack Compose
- Ktor client
- Navigation component
- SharedPreferences
- NewsData.io API

## Setup
1. Android studio
2. Clone repository
3. Get a NewsData.io API key (free one works fine)
4. Add the API key to the local.properties file as NEWS_API_KEY=YOURAPIKEY
5. Build and run

## Project Structure

### Main Components

#### MainActivity.kt
- Entry point
- Manages navigation between screen
- Handles app settings state and persistence using SettingsManager
- Loads saved settings on startup and auto-saves changes

#### HomeScreen
- Displays the main news feed with scrollable article cards
- Features a horizontal region carousel for  filtering
- Implements loading states, error handling, and retry functionality
- Automatically refreshes news when settings or region filters change

#### SettingsScreen
- Manages user preferences 
- Favorite categories input with add/remove functionality
- Dropdown menus for language and sort options
- Slider for adjusting number of articles loaded (1-10)

#### DetailScreen
- Shows full article information (title, description, publish date)
- Provides clickable link to read the complete article in browser

## Future enhancements
- Bookmarking
- Share functionality
- Dark and light theme toggle
- Push notifications
- Search within articles