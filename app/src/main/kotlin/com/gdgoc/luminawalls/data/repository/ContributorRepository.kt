package com.gdgoc.luminawalls.data.repository

import com.gdgoc.luminawalls.data.model.Contributor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONArray

object ContributorRepository {

    // TODO: [Session 4] Masukkan URL repositori GitHub LuminaWalls kamu di bawah sini:



//    const val DEFAULT_REPO_URL = "https://github.com/gdgocwidyatama/MobileDev"
// TODO: [Session 4] Masukkan URL repositori GitHub LuminaWalls kamu di bawah sini:
const val DEFAULT_REPO_URL = "https://github.com/gdgocwidyatama/Substitution-MobileDev"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _contributors = MutableStateFlow<List<Contributor>>(emptyList())
    val contributors: StateFlow<List<Contributor>> = _contributors.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    @Volatile
    private var hasFetched = false

    fun refreshIfNeeded(targetUrlOrRepo: String = DEFAULT_REPO_URL) {
        if (hasFetched || _isLoading.value) return
        scope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                _contributors.value = fetchFromGitHub(targetUrlOrRepo)
                hasFetched = true
            } catch (e: Exception) {
                _error.value = e.message ?: "Gagal memuat contributor"
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun resolveApiUrl(target: String): String {
        val trimmed = target.trim().trimEnd('/')
        return when {
            trimmed.startsWith("https://api.github.com/repos/") -> {
                if (trimmed.contains("/contributors")) trimmed else "$trimmed/contributors?per_page=100"
            }
            trimmed.startsWith("https://github.com/") -> {
                val path = trimmed.removePrefix("https://github.com/")
                "https://api.github.com/repos/$path/contributors?per_page=100"
            }
            trimmed.contains("/") -> {
                "https://api.github.com/repos/$trimmed/contributors?per_page=100"
            }
            else -> "https://api.github.com/repos/pavelc4/auriya/contributors?per_page=100"
        }
    }

    suspend fun fetchFromGitHub(targetUrlOrRepo: String = DEFAULT_REPO_URL): List<Contributor> =
        withContext(Dispatchers.IO) {

            // TODO: [Session 4] Eksekusi REST API GitHub untuk mengambil daftar kontributor di bawah sini:
            val apiUrl = resolveApiUrl(targetUrlOrRepo)
            val connection = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("User-Agent", "LuminaWalls-Android")
                setRequestProperty("Accept", "application/vnd.github.v3+json")
            }

            try {
                val code = connection.responseCode
                if (code != HttpURLConnection.HTTP_OK) {
                    return@withContext emptyList()
                }

                val jsonText = connection.inputStream.bufferedReader().use { it.readText() }
                val jsonArray = JSONArray(jsonText)
                val result = mutableListOf<Contributor>()

                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    val login = obj.optString("login", "")
                    if (login.isBlank() || login.contains("[bot]")) continue

                    val avatarUrl = obj.optString("avatar_url", "")
                    val htmlUrl = obj.optString("html_url", "")

                    result.add(
                        Contributor(
                            name = login,
                            role = "Contributor",
                            github = htmlUrl,
                            bio = "contributor ",
                            avatarLetter = login.take(1).uppercase(),
                            avatarUrl = avatarUrl.ifBlank { null },
                        )
                    )
                }

                result
            } finally {
                connection.disconnect()
            }

        }
}
