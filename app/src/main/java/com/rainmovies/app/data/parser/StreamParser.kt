package com.rainmovies.app.data.parser

import com.rainmovies.app.data.model.ParsedStream
import org.json.JSONObject
import java.net.URLEncoder

object StreamParser {
    private val TRACKERS = listOf(
        "udp://tracker.opentrackr.org:1337/announce",
        "udp://open.stealth.si:80/announce",
        "udp://tracker.torrent.eu.org:451/announce",
        "udp://tracker.dler.org:6969/announce",
        "udp://exodus.desync.com:6969/announce",
    )

    private val LANG_REGEXES = listOf(
        "Hindi" to Regex("\\b(hindi|hin|bollywood)\\b|🇮🇳", RegexOption.IGNORE_CASE),
        "English" to Regex("\\b(english|eng)\\b|🇬🇧|🇺🇸", RegexOption.IGNORE_CASE),
        "Tamil" to Regex("\\b(tamil|tam)\\b", RegexOption.IGNORE_CASE),
        "Telugu" to Regex("\\b(telugu|tel)\\b", RegexOption.IGNORE_CASE),
        "Malayalam" to Regex("\\b(malayalam|mal)\\b", RegexOption.IGNORE_CASE),
        "Kannada" to Regex("\\b(kannada|kan)\\b", RegexOption.IGNORE_CASE),
        "Punjabi" to Regex("\\b(punjabi|pun)\\b", RegexOption.IGNORE_CASE),
        "Bengali" to Regex("\\b(bengali|bangla|ben)\\b", RegexOption.IGNORE_CASE),
        "Japanese" to Regex("\\b(japanese|jpn|jap)\\b|🇯🇵", RegexOption.IGNORE_CASE),
        "Korean" to Regex("\\b(korean|kor)\\b|🇰🇷", RegexOption.IGNORE_CASE),
        "Chinese" to Regex("\\b(chinese|chi|mandarin|cantonese)\\b", RegexOption.IGNORE_CASE),
        "Spanish" to Regex("\\b(spanish|spa|latino|castellano)\\b", RegexOption.IGNORE_CASE),
        "French" to Regex("\\b(french|fre|fra|vff|truefrench)\\b", RegexOption.IGNORE_CASE),
        "German" to Regex("\\b(german|ger|deu|deutsch)\\b", RegexOption.IGNORE_CASE),
        "Italian" to Regex("\\b(italian|ita)\\b", RegexOption.IGNORE_CASE),
        "Portuguese" to Regex("\\b(portuguese|por|dublado|pt-br)\\b", RegexOption.IGNORE_CASE),
        "Russian" to Regex("\\b(russian|rus)\\b", RegexOption.IGNORE_CASE),
        "Arabic" to Regex("\\b(arabic|ara)\\b", RegexOption.IGNORE_CASE),
        "Turkish" to Regex("\\b(turkish|tur)\\b", RegexOption.IGNORE_CASE),
    )

    fun parse(raw: JSONObject, index: Int, imdbId: String, mediaType: String): ParsedStream {
        val rawName = raw.optString("name", "").replace("\n", " ").trim()
        val rawTitle = raw.optString("title", raw.optString("description", ""))
        val hints = raw.optJSONObject("behaviorHints")
        val hintName = hints?.optString("filename", "") ?: ""
        val combined = "$rawName $rawTitle $hintName"
        val firstLine = rawTitle.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() } ?: rawName
        val filename = hintName.ifBlank { firstLine }.ifBlank { "Stream ${index + 1}" }

        val (res, rank) = when {
            Regex("\\b(2160p|4k|uhd)\\b", RegexOption.IGNORE_CASE).containsMatchIn(combined) -> "4K" to 5
            Regex("\\b1080p\\b", RegexOption.IGNORE_CASE).containsMatchIn(combined) -> "1080p" to 4
            Regex("\\b720p\\b", RegexOption.IGNORE_CASE).containsMatchIn(combined) -> "720p" to 3
            Regex("\\b(480p|576p|sd)\\b", RegexOption.IGNORE_CASE).containsMatchIn(combined) -> "480p" to 2
            Regex("\\b(cam|hdcam|ts|telesync|scr)\\b", RegexOption.IGNORE_CASE).containsMatchIn(combined) -> "CAM" to 0
            else -> "Unknown" to 1
        }

        val quality = when {
            Regex("\\bremux\\b", RegexOption.IGNORE_CASE).containsMatchIn(combined) -> "REMUX"
            Regex("\\b(bluray|bdrip|brrip)\\b", RegexOption.IGNORE_CASE).containsMatchIn(combined) -> "BluRay"
            Regex("\\bweb-?dl\\b", RegexOption.IGNORE_CASE).containsMatchIn(combined) -> "WEB-DL"
            Regex("\\bwebrip\\b", RegexOption.IGNORE_CASE).containsMatchIn(combined) -> "WEBRip"
            Regex("\\bhdrip\\b", RegexOption.IGNORE_CASE).containsMatchIn(combined) -> "HDRip"
            else -> "WEB"
        }

        val hdr = buildList {
            if (Regex("\\b(dolby[\\s.-]?vision|dovi|\\bdv\\b)\\b", RegexOption.IGNORE_CASE).containsMatchIn(combined)) add("DV")
            if (Regex("\\bhdr10\\+\\b", RegexOption.IGNORE_CASE).containsMatchIn(combined)) add("HDR10+")
            else if (Regex("\\bhdr\\b", RegexOption.IGNORE_CASE).containsMatchIn(combined)) add("HDR")
        }

        val codec = when {
            Regex("\\bav1\\b", RegexOption.IGNORE_CASE).containsMatchIn(combined) -> "AV1"
            Regex("\\b(hevc|x265|h\\.?265)\\b", RegexOption.IGNORE_CASE).containsMatchIn(combined) -> "HEVC"
            Regex("\\b(x264|h\\.?264|avc)\\b", RegexOption.IGNORE_CASE).containsMatchIn(combined) -> "x264"
            else -> ""
        }

        val audio = when {
            Regex("\\batmos\\b", RegexOption.IGNORE_CASE).containsMatchIn(combined) -> "Atmos"
            Regex("\\btruehd\\b", RegexOption.IGNORE_CASE).containsMatchIn(combined) -> "TrueHD"
            Regex("\\b(ddp|dd\\+|eac3)\\b", RegexOption.IGNORE_CASE).containsMatchIn(combined) -> "DD+ 5.1"
            Regex("\\b5\\.1\\b").containsMatchIn(combined) -> "5.1"
            Regex("\\baac\\b", RegexOption.IGNORE_CASE).containsMatchIn(combined) -> "AAC"
            else -> ""
        }

        val seeders = Regex("👤\\s*(\\d+)").find(rawTitle)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
        val sizeText = Regex("💾\\s*([\\d.]+\\s*(?:TB|GB|MB|KB))", RegexOption.IGNORE_CASE)
            .find(rawTitle)?.groupValues?.getOrNull(1) ?: ""
        val provider = Regex("⚙️\\s*([^\\n]+)").find(rawTitle)?.groupValues?.getOrNull(1)?.trim() ?: "Torrentio"

        val debridTag = Regex("\\[([A-Z]{2,3}\\+?)\\]").find(rawName)?.groupValues?.getOrNull(1)
        val directUrl = raw.optString("url").ifBlank { null }
        val isCached = directUrl != null || (debridTag?.contains("+") == true)

        val languages = LANG_REGEXES.filter { it.second.containsMatchIn(combined) }.map { it.first }
        val infoHash = raw.optString("infoHash").ifBlank { null }
        val magnet = infoHash?.let {
            val dn = URLEncoder.encode(filename, "UTF-8")
            val tr = TRACKERS.joinToString("") { t -> "&tr=${URLEncoder.encode(t, "UTF-8")}" }
            "magnet:?xt=urn:btih:$it&dn=$dn$tr"
        }

        return ParsedStream(
            id = "${infoHash ?: directUrl ?: index}-$index",
            filename = filename,
            provider = provider,
            resolution = res,
            resolutionRank = rank,
            quality = quality,
            hdr = hdr,
            codec = codec,
            audio = audio,
            seeders = seeders,
            sizeText = sizeText,
            languages = languages,
            isCached = isCached,
            debridTag = debridTag,
            infoHash = infoHash,
            directUrl = directUrl,
            magnetUrl = magnet,
            stremioUrl = "stremio:///detail/$mediaType/$imdbId",
            vlcUrl = directUrl?.let { "vlc://$it" } ?: magnet?.let { "vlc://$it" },
        )
    }
}
