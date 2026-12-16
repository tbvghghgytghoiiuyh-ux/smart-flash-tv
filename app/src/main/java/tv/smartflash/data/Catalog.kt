package tv.smartflash.data

import androidx.compose.ui.graphics.Color

/** A streaming/utility app the launcher knows how to open. */
data class KnownApp(
    val id: String,
    val name: String,
    /** Package names to try, phone and TV editions. */
    val packages: List<String>,
    /** Official web address, used when the app is not installed. */
    val webUrl: String?,
    val color: Color,
    val kidsSafe: Boolean = false,
)

enum class ContentType { MOVIE, SERIES }

/** Demo catalogue entry (real streaming catalogues need each provider's own account and API). */
data class Title(
    val id: String,
    val name: String,
    val type: ContentType,
    val genre: String,
    val year: Int,
    val rating: String,
    val description: String,
    val colors: List<Color>,
    val kids: Boolean = false,
)

data class TvBrand(val name: String, val os: String, val notes: String)

object Catalog {
    val apps = listOf(
        KnownApp("youtube", "YouTube", listOf("com.google.android.youtube.tv", "com.google.android.youtube", "com.amazon.firetv.youtube"), "https://www.youtube.com", Color(0xFFFF0033)),
        KnownApp("netflix", "Netflix", listOf("com.netflix.ninja", "com.netflix.mediaclient"), "https://www.netflix.com", Color(0xFFE50914)),
        KnownApp("disney", "Disney+", listOf("com.disney.disneyplus"), "https://www.disneyplus.com", Color(0xFF113CCF), kidsSafe = true),
        KnownApp("prime", "Prime Video", listOf("com.amazon.amazonvideo.livingroom", "com.amazon.avod.thirdpartyclient"), "https://www.primevideo.com", Color(0xFF00A8E1)),
        KnownApp("spotify", "Spotify", listOf("com.spotify.tv.android", "com.spotify.music"), "https://open.spotify.com", Color(0xFF1DB954)),
        KnownApp("twitch", "Twitch", listOf("tv.twitch.android.app", "tv.twitch.android.viewer"), "https://www.twitch.tv", Color(0xFF9146FF)),
        KnownApp("browser", "Web Browser", emptyList(), "https://www.google.com", Color(0xFF4285F4)),
        KnownApp("settings", "Settings", emptyList(), null, Color(0xFF607D8B)),
        KnownApp("youtube_kids", "YouTube Kids", listOf("com.google.android.youtube.tvkids", "com.google.android.apps.youtube.kids"), "https://www.youtubekids.com", Color(0xFFFF4E45), kidsSafe = true),
    )
    val defaultShortcutIds = listOf("youtube", "netflix", "disney", "prime", "spotify", "twitch", "browser", "settings")
    fun app(id: String) = apps.firstOrNull { it.id == id }

    val brands = listOf(
        TvBrand("Samsung", "Tizen OS", "Tizen does not run Android apps. Use an Android TV / Google TV / Fire TV stick in an HDMI port to get this experience."),
        TvBrand("LG", "webOS", "webOS does not run Android apps. Plug a Google TV or Fire TV streaming device into HDMI."),
        TvBrand("Sony", "Google TV / Android TV", "Most Sony Bravia models since 2015 run Android TV or Google TV: install this APK directly on the TV."),
        TvBrand("Philips", "Android TV / Google TV / Saphi", "Philips Android TV and Google TV models can install this APK. Saphi models need an HDMI streaming device."),
        TvBrand("TCL", "Google TV / Android TV / Roku", "TCL Google TV and Android TV models can install this APK. Roku TV models need an HDMI streaming device."),
        TvBrand("Hisense", "VIDAA / Google TV / Android TV", "Hisense Google TV and Android TV models can install this APK. VIDAA models need an HDMI streaming device."),
        TvBrand("Panasonic", "My Home Screen / Fire TV / Android TV", "Panasonic Fire TV and Android TV models can install this APK. My Home Screen models need an HDMI streaming device."),
        TvBrand("Xiaomi", "Google TV / Android TV (PatchWall)", "Xiaomi TVs run Android TV or Google TV and can install this APK."),
        TvBrand("Toshiba", "Fire TV / VIDAA / Android TV", "Toshiba Fire TV and Android TV models can install this APK. VIDAA models need an HDMI streaming device."),
        TvBrand("Other", "Unknown", "If your TV runs Android TV, Google TV or Fire OS, install this APK on it. Otherwise connect an Android-based streaming device over HDMI."),
    )

    private fun c(a: Long, b: Long) = listOf(Color(a), Color(b))

    val titles = listOf(
        Title("m1", "Neon Horizon", ContentType.MOVIE, "Sci-Fi", 2024, "PG-13", "A pilot races a solar storm to save a city in orbit.", c(0xFF2F7BFF, 0xFF9B4DFF)),
        Title("m2", "The Last Lighthouse", ContentType.MOVIE, "Drama", 2023, "PG", "A keeper's final winter on a remote northern island.", c(0xFF0F2027, 0xFF2C5364)),
        Title("m3", "Midnight Circuit", ContentType.MOVIE, "Action", 2025, "PG-13", "Street racers uncover a conspiracy under the city.", c(0xFFFF416C, 0xFFFF4B2B)),
        Title("m4", "Paper Planets", ContentType.MOVIE, "Animation", 2024, "G", "Two kids fold a map that leads to the stars.", c(0xFFF7971E, 0xFFFFD200), kids = true),
        Title("m5", "Silent Harbor", ContentType.MOVIE, "Thriller", 2022, "R", "A detective returns to the town she swore to forget.", c(0xFF232526, 0xFF414345)),
        Title("m6", "Wild Hearts", ContentType.MOVIE, "Romance", 2023, "PG-13", "Two rival chefs open restaurants on the same street.", c(0xFFEC008C, 0xFFFC6767)),
        Title("m7", "Jungle Friends", ContentType.MOVIE, "Family", 2025, "G", "A lost tiger cub finds a home with unlikely friends.", c(0xFF56AB2F, 0xFFA8E063), kids = true),
        Title("m8", "Quantum Run", ContentType.MOVIE, "Sci-Fi", 2025, "PG-13", "Every jump through time costs a memory.", c(0xFF00C6FF, 0xFF0072FF)),
        Title("s1", "Code Breakers", ContentType.SERIES, "Tech Drama", 2024, "TV-14", "A startup team hunts the bug that could end the internet.", c(0xFF11998E, 0xFF38EF7D)),
        Title("s2", "Kingdom of Ash", ContentType.SERIES, "Fantasy", 2023, "TV-MA", "Five houses fight for a throne made of fire.", c(0xFF870000, 0xFF190A05)),
        Title("s3", "Ocean Lab", ContentType.SERIES, "Documentary", 2025, "TV-G", "Scientists explore the deepest trenches on Earth.", c(0xFF1A2980, 0xFF26D0CE)),
        Title("s4", "Rocket Pups", ContentType.SERIES, "Kids", 2024, "TV-Y", "Brave puppies fly missions to help their town.", c(0xFFFF9A9E, 0xFFFAD0C4), kids = true),
        Title("s5", "The Night Desk", ContentType.SERIES, "Crime", 2022, "TV-14", "A newsroom investigates crimes the police ignore.", c(0xFF373B44, 0xFF4286F4)),
        Title("s6", "Funny Farm", ContentType.SERIES, "Comedy", 2025, "TV-PG", "City siblings inherit a very chaotic farm.", c(0xFFF2994A, 0xFFF2C94C), kids = true),
        Title("s7", "Starlight Academy", ContentType.SERIES, "Animation", 2024, "TV-Y7", "Young wizards learn to paint with starlight.", c(0xFF8E2DE2, 0xFF4A00E0), kids = true),
        Title("s8", "Frontier", ContentType.SERIES, "Western", 2023, "TV-14", "Settlers build a town at the edge of the map.", c(0xFFB79891, 0xFF94716B)),
    )
    fun title(id: String) = titles.firstOrNull { it.id == id }
    val movies get() = titles.filter { it.type == ContentType.MOVIE }
    val series get() = titles.filter { it.type == ContentType.SERIES }

    /** Customizable Home rows. */
    val homeRows = listOf(
        "continue" to "Continue watching",
        "recentApps" to "Recently opened apps",
        "favApps" to "Favorite apps",
        "movies" to "Recommended movies",
        "series" to "Recommended series",
        "popular" to "Popular entertainment",
    )
}
