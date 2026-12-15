package com.zoo.stickerchat

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.regex.Pattern

data class SoundResult(val title: String, val mp3: String)

object MyInstants {

    fun search(query: String): List<SoundResult> {
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        val url = URL("https://www.myinstants.com/en/search/?name=$q")
        val html = httpGet(url) ?: return emptyList()
        return parse(html).distinctBy { it.mp3 }.take(24)
    }

    internal fun parse(html: String): List<SoundResult> {
        val out = mutableListOf<SoundResult>()
        val blockP = Pattern.compile("<div class=\"instant\">(.*?)<div class=\"result-page-instant-sharebox\"", Pattern.DOTALL)
        val playP = Pattern.compile("play\\('(/media/sounds/[^']+)'")
        val titleP = Pattern.compile("instant-link link-secondary\">([^<]+)</a>")
        val blocks = blockP.matcher(html)
        while (blocks.find()) {
            val block = blocks.group(1) ?: continue
            val pm = playP.matcher(block)
            val tm = titleP.matcher(block)
            if (pm.find()) {
                val mp3 = "https://www.myinstants.com" + pm.group(1)
                val title = if (tm.find()) tm.group(1)?.trim() ?: "Sound" else "Sound"
                out.add(SoundResult(title, mp3))
            }
        }
        return out
    }

    private fun httpGet(url: URL): String? {
        return try {
            val conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 15000
            conn.readTimeout = 15000
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) ZooStickerChat/1.0")
            val code = conn.responseCode
            if (code !in 200..299) return null
            conn.inputStream.bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            null
        }
    }
}
