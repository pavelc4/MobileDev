package com.gdgoc.luminawalls.data.repository

import com.gdgoc.luminawalls.data.model.Wallpaper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.InetAddress
import java.util.concurrent.TimeUnit

/**
 * Repository data wallpaper (lokal dan remote).
 */
object WallpaperRepository {


    private val cloudflareDns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            return if (hostname.endsWith("workers.dev")) {
                listOf(
                    InetAddress.getByAddress(hostname, byteArrayOf(104.toByte(), 21.toByte(), 69.toByte(), 51.toByte())),
                    InetAddress.getByAddress(hostname, byteArrayOf(172.toByte(), 67.toByte(), 204.toByte(), 229.toByte())),
                )
            } else {
                Dns.SYSTEM.lookup(hostname)
            }
        }
    }

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .dns(cloudflareDns)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private const val BASE_URL = "https://lumiwalls.pavelc4.workers.dev"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // TODO: [Session 2] Inisialisasi daftar wallpaper dummy awal untuk kanvas Home Screen di bawah sini:


    private val initialWallpapers = listOf(
        Wallpaper(
            id = "1",
            title = "lone",
            author = "Yanto",
            category = "Anu",
            tags = listOf("Cyber", "Minimalist"),
        ),
        Wallpaper(
            id = "2",
            title = "Sunset Bloom",
            author = "Ariya",
            category = "Nature",
            tags = listOf("Nature", "Sunset"),
        ),
    )

    private val _wallpapers = MutableStateFlow<List<Wallpaper>>(initialWallpapers)
    val wallpapers: StateFlow<List<Wallpaper>> = _wallpapers.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {

        // TODO: [Session 5] Panggil loadWallpapers() saat menghubungkan API Cloudflare Worker di bawah sini:
        loadWallpapers()



    }

    suspend fun fetchWallpapersFromApi(category: String? = null): List<Wallpaper> = withContext(Dispatchers.IO) {

        // TODO: [Session 5] Eksekusi HTTP request ke BASE_URL via OkHttp dan deserialisasi JSON array ke List<Wallpaper> di bawah sini:
        // TODO: [Session 5] Eksekusi HTTP request ke BASE_URL via OkHttp dan deserialisasi JSON array ke List<Wallpaper> di bawah sini:
        return@withContext try {
            val urlString = if (category.isNullOrBlank() || category == "all") {
                "$BASE_URL/wallpapers"
            } else {
                "$BASE_URL/wallpapers?category=$category"
            }

            val request = Request.Builder()
                .url(urlString)
                .header("User-Agent", "LuminaWalls-App/1.0")
                .header("Accept", "application/json")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val jsonStr = response.body?.string().orEmpty()
                    val root = JSONObject(jsonStr)
                    val items = root.getJSONArray("items")
                    val result = mutableListOf<Wallpaper>()

                    for (i in 0 until items.length()) {
                        val item = items.getJSONObject(i)
                        val id = item.optString("id")
                        val title = item.optString("title")
                        val author = item.optString("author", "pavelc4")
                        val cat = item.optString("category", "all")
                        val imageUrl = item.optString("imageUrl")
                        val thumbUrl = item.optString("thumbUrl", imageUrl)
                        val downloadUrl = item.optString("downloadUrl", imageUrl)

                        result.add(
                            Wallpaper(
                                id = id,
                                title = title,
                                author = author,
                                category = cat,
                                imageUrl = imageUrl,
                                thumbUrl = thumbUrl,
                                downloadUrl = downloadUrl,
                                tags = if (cat.isNotBlank() && cat != "all") listOf(cat) else emptyList(),
                            )
                        )
                    }
                    if (result.isNotEmpty()) result else initialWallpapers
                } else {
                    initialWallpapers
                }
            }
        } catch (_: Exception) {
            initialWallpapers
        }


        emptyList()
    }

    fun loadWallpapers(category: String = "all", randomize: Boolean = false) {
        scope.launch {

            // TODO: [Session 5] Panggil fetchWallpapersFromApi() dan perbarui _wallpapers.value di bawah sini:
            // TODO: [Session 5] Panggil fetchWallpapersFromApi() dan perbarui _wallpapers.value di bawah sini:
            _isLoading.value = true
            val items = fetchWallpapersFromApi(category)
            _wallpapers.value = if (randomize) items.shuffled() else items
            _isLoading.value = false


        }
    }

    fun getWallpaperById(id: String): Wallpaper? {
        return _wallpapers.value.firstOrNull { it.id == id }
    }
}
