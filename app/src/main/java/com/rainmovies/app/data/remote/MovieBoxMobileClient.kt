package com.rainmovies.app.data.remote

import android.util.Base64
import com.rainmovies.app.data.model.MediaSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Direct MovieBox Mobile BFF client (HMAC-MD5 signed).
 * Runs directly on the user's device so requests originate from their real
 * regional (IN) IP — avoiding datacenter HTTP 403 blocks on Vercel/Cloudflare.
 */
class MovieBoxMobileClient {
    private val secretKeyBytes = Base64.decode(
        "76iRl07s0xSN9jqmEWAt79EBJZulIQIsV64FZr2O",
        Base64.DEFAULT,
    )

    private val hosts = listOf(
        "https://api6.aoneroom.com",
        "https://api5.aoneroom.com",
        "https://api4.aoneroom.com",
        "https://api3.aoneroom.com",
        "https://api.inmoviebox.com",
    )

    private val userAgent =
        "com.community.oneroom/50020125 (Linux; U; Android 13; en_US; 23078RKD5C; Build/TQ2A.230405.003; Cronet/135.0.7012.3)"

    private val clientInfo = JSONObject()
        .put("package_name", "com.community.oneroom")
        .put("version_name", "4.0.02.0828.03")
        .put("version_code", 50020125)
        .put("os", "android")
        .put("os_version", "13")
        .put("install_ch", "ps")
        .put("device_id", "a1b2c3d4e5f60718293a4b5c6d7e8f90")
        .put("install_store", "ps")
        .put("gaid", "11111111-2222-3333-4444-555555555555")
        .put("brand", "Redmi")
        .put("model", "23078RKD5C")
        .put("system_language", "en")
        .put("net", "NETWORK_WIFI")
        .put("region", "IN")
        .put("timezone", "Asia/Kolkata")
        .put("sp_code", "40401")
        .put("X-Play-Mode", "2")
        .toString()

    private val http = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private data class CacheEntry(val data: List<MediaSummary>, val expiresAt: Long)
    private val cache = ConcurrentHashMap<String, CacheEntry>()
    private val ttlMs = 15L * 60 * 1000

    private fun md5Hex(input: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun clientToken(ts: Long): String {
        val s = ts.toString()
        return "$s,${md5Hex(s.reversed())}"
    }

    private fun sign(method: String, accept: String, path: String, sortedQuery: String, ts: Long): String {
        val canonUrl = if (sortedQuery.isNotEmpty()) "$path?$sortedQuery" else path
        val canon = listOf(method.uppercase(), accept, "", "", ts.toString(), "", canonUrl).joinToString("\n")
        val mac = Mac.getInstance("HmacMD5")
        mac.init(SecretKeySpec(secretKeyBytes, "HmacMD5"))
        val sig = Base64.encodeToString(mac.doFinal(canon.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
        return "$ts|2|$sig"
    }

    fun getCachedTab(tabId: Int, page: Int = 1): List<MediaSummary>? = cache["tab:$tabId:$page"]?.data

    suspend fun fetchTab(tabId: Int, page: Int = 1): List<MediaSummary> = withContext(Dispatchers.IO) {
        val key = "tab:$tabId:$page"
        val now = System.currentTimeMillis()
        cache[key]?.let { if (it.expiresAt > now) return@withContext it.data }

        val path = "/wefeed-mobile-bff/tab-operating"
        val sortedQuery = "page=$page&tabId=$tabId"
        val defaultType = if (tabId == 5 || tabId == 8 || tabId == 13) "series" else "movie"

        for (host in hosts) {
            val res = runCatching {
                val ts = System.currentTimeMillis()
                val url = "$host$path?$sortedQuery"
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", userAgent)
                    .header("Accept", "application/json")
                    .header("X-Client-Info", clientInfo)
                    .header("X-Client-Token", clientToken(ts))
                    .header("X-Tr-Signature", sign("GET", "application/json", path, sortedQuery, ts))
                    .header("X-Client-Status", "0")
                    .build()
                http.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use emptyList()
                    val json = JSONObject(resp.body?.string().orEmpty())
                    val items = json.optJSONObject("data")?.optJSONArray("items") ?: return@use emptyList()
                    val seen = mutableSetOf<String>()
                    val out = mutableListOf<MediaSummary>()
                    for (i in 0 until items.length()) {
                        val sec = items.getJSONObject(i)
                        val secTitle = sec.optString("title")
                        val lists = mutableListOf(sec.optJSONArray("subjects"))
                        sec.optJSONArray("groups")?.let { groups ->
                            for (g in 0 until groups.length()) {
                                lists.add(groups.getJSONObject(g).optJSONArray("subjects"))
                            }
                        }
                        for (arr in lists) {
                            if (arr == null) continue
                            for (j in 0 until arr.length()) {
                                val s = arr.getJSONObject(j)
                                val id = s.optString("subjectId")
                                val title = s.optString("title")
                                if (id.isBlank() || title.isBlank() || !seen.add(id)) continue
                                val cover = s.optJSONObject("cover")?.optString("url").orEmpty().ifBlank { null }
                                val st = s.optInt("subjectType", 0)
                                val type = if (st == 2) "series" else if (st == 1) "movie" else defaultType
                                val slug = s.optString("detailPath").ifBlank {
                                    URLEncoder.encode(title.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-'), "UTF-8")
                                }
                                out.add(
                                    MediaSummary(
                                        id = "mb:$id:$slug",
                                        type = type,
                                        name = title,
                                        poster = cover,
                                        imdbRating = s.optString("imdbRatingValue").ifBlank { null },
                                        year = secTitle.take(18).ifBlank { "Hindi" },
                                    )
                                )
                            }
                        }
                    }
                    out
                }
            }.getOrDefault(emptyList())

            if (res.isNotEmpty()) {
                cache[key] = CacheEntry(res, now + ttlMs)
                return@withContext res
            }
        }
        emptyList()
    }

    suspend fun fetchAllIndia(page: Int = 1): List<MediaSummary> = withContext(Dispatchers.IO) {
        val tabs = listOf(1, 2, 5, 8) // Trending, Movie, TV, Anime
        val lists = tabs.map { tid -> async { fetchTab(tid, page) } }.awaitAll()
        val seen = mutableSetOf<String>()
        lists.flatten().filter { seen.add(it.id) }
    }
}
