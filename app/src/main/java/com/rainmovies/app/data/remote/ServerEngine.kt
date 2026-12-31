package com.rainmovies.app.data.remote

import android.content.Context
import com.rainmovies.app.data.model.EmbedServer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URLEncoder

class ServerEngine(private val context: Context) {
    @Volatile
    private var toonIndex: JSONObject? = null

    private suspend fun loadIndex(): JSONObject? = withContext(Dispatchers.IO) {
        toonIndex?.let { return@withContext it }
        runCatching {
            val raw = context.assets.open("toonstream-index.json").bufferedReader().use { it.readText() }
            JSONObject(raw).also { toonIndex = it }
        }.getOrNull()
    }

    private fun norm(s: String): String =
        s.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()

    private fun hostLabel(url: String): String = when {
        url.contains("abyss") -> "Abyss"
        url.contains("vidmoly") -> "Vidmoly"
        url.contains("upns") -> "UPNShare"
        url.contains("gdmirror") -> "GDMirror"
        url.contains("raretoons") -> "RareToons"
        url.contains("filesforever") -> "FilesForever"
        else -> "Mirror"
    }

    private fun tsRank(url: String): Int = when {
        url.contains("abyss") -> 2
        url.contains("vidmoly") -> 3
        url.contains("upns") -> 4
        url.contains("gdmirror") -> 5
        url.contains("raretoons") -> 6
        url.contains("filesforever") -> 90
        else -> 7
    }

    suspend fun buildServers(
        title: String?,
        type: String,
        imdbId: String,
        season: Int = 1,
        episode: Int = 1,
        preferredDefaultId: String = "nontongo",
    ): List<EmbedServer> {
        val enc = URLEncoder.encode(imdbId, "UTF-8")
        val global = if (type == "series") {
            listOf(
                EmbedServer("nontongo", "NontonGo", "https://www.nontongo.win/embed/tv/$enc/$season/$episode", "global", "DEFAULT", 0),
                EmbedServer("vidfast", "VidFast", "https://vidfast.pro/tv/$enc/$season/$episode?autoPlay=true", "global", "VERIFIED", 5),
                EmbedServer("vidnest", "VidNest", "https://vidnest.fun/tv/$enc/$season/$episode", "global", "VERIFIED", 8),
                EmbedServer("autoembed", "AutoEmbed", "https://autoembed.pro/embed/tv/$enc/$season/$episode", "global", "HD", 10),
                EmbedServer("vidlink", "VidLink", "https://vidlink.pro/tv/$enc/$season/$episode", "global", "HD", 15),
                EmbedServer("2embed", "2Embed", "https://www.2embed.cc/embedtv/$enc&s=$season&e=$episode", "global", "BACKUP", 99),
            )
        } else {
            listOf(
                EmbedServer("nontongo", "NontonGo", "https://www.nontongo.win/embed/movie/$enc", "global", "DEFAULT", 0),
                EmbedServer("vidfast", "VidFast", "https://vidfast.pro/movie/$enc?autoPlay=true", "global", "VERIFIED", 5),
                EmbedServer("vidnest", "VidNest", "https://vidnest.fun/movie/$enc", "global", "VERIFIED", 8),
                EmbedServer("autoembed", "AutoEmbed", "https://autoembed.pro/embed/movie/$enc", "global", "HD", 10),
                EmbedServer("vidlink", "VidLink", "https://vidlink.pro/movie/$enc", "global", "HD", 12),
                EmbedServer("2embed", "2Embed", "https://www.2embed.cc/embed/$enc", "global", "BACKUP", 99),
            )
        }

        val tsList = mutableListOf<EmbedServer>()
        if (!title.isNullOrBlank()) {
            val idx = loadIndex()
            val bucket = idx?.optJSONObject(if (type == "series") "series" else "movies")
            if (bucket != null) {
                val target = norm(title)
                var key = if (bucket.has(target)) target else ""
                if (key.isEmpty()) {
                    val iter = bucket.keys()
                    while (iter.hasNext()) {
                        val k = iter.next()
                        if (k.startsWith("$target ") || target.startsWith("$k ") || (target.length >= 5 && k.contains(target))) {
                            key = k
                            break
                        }
                    }
                }
                if (key.isNotEmpty()) {
                    val arr = if (type == "series") {
                        bucket.optJSONObject(key)?.optJSONArray("$season:$episode")
                    } else {
                        bucket.optJSONArray(key)
                    }
                    if (arr != null) {
                        val urls = (0 until arr.length())
                            .map { arr.optString(it) }
                            .filter { it.startsWith("http") && !it.contains("streamruby.com") }
                            .distinct()
                            .sortedBy { tsRank(it) }
                            .take(5)
                        urls.forEachIndexed { i, u ->
                            val lbl = hostLabel(u)
                            tsList.add(
                                EmbedServer(
                                    id = "ts-$i-${lbl.lowercase()}",
                                    label = if (i == 0) lbl else "$lbl ${i + 1}",
                                    url = u,
                                    source = "toonstream",
                                    tag = if (u.contains("filesforever")) "BACKUP" else "HINDI",
                                    rank = tsRank(u),
                                )
                            )
                        }
                    }
                }
            }
        }

        val combined = (global + tsList).sortedBy {
            if (it.id == preferredDefaultId) -1 else it.rank
        }
        return combined
    }
}
