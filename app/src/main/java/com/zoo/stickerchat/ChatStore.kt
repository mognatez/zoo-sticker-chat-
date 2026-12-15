package com.zoo.stickerchat

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.json.JSONObject

data class ChatMsg(
    val from: String,
    val name: String,
    val theme: String,
    val type: String,
    val text: String,
    val stickerId: String = "",
    val emoji: String = "",
    val color: Int = 0,
    val mp3: String = "",
    val title: String = "",
    val ts: Long,
    val mine: Boolean
)

data class Convo(
    val peerId: String,
    var peerName: String,
    var peerTheme: String,
    val msgs: MutableList<ChatMsg> = mutableListOf()
)

object ChatStore {
    private val gson = Gson()
    private const val KEY = "convos_json"

    fun load(context: Context): MutableList<Convo> {
        val json = context.getSharedPreferences("zoo", Context.MODE_PRIVATE).getString(KEY, null) ?: return mutableListOf()
        return try {
            gson.fromJson(json, object : TypeToken<MutableList<Convo>>() {}.type) ?: mutableListOf()
        } catch (e: Exception) {
            mutableListOf()
        }
    }

    fun save(context: Context, list: List<Convo>) {
        context.getSharedPreferences("zoo", Context.MODE_PRIVATE)
            .edit().putString(KEY, gson.toJson(list)).apply()
    }

    fun convoFor(context: Context, peerId: String, peerName: String = "", peerTheme: String = "ladybug"): Convo {
        val list = load(context)
        val existing = list.find { it.peerId == peerId }
        if (existing != null) {
            if (peerName.isNotEmpty()) existing.peerName = peerName
            if (peerTheme.isNotEmpty()) existing.peerTheme = peerTheme
            save(context, list)
            return existing
        }
        val convo = Convo(peerId, peerName.ifEmpty { peerId }, peerTheme)
        list.add(0, convo)
        save(context, list)
        return convo
    }

    fun append(context: Context, peerId: String, msg: ChatMsg) {
        val list = load(context)
        val convo = list.find { it.peerId == peerId }
            ?: Convo(peerId, msg.name.ifEmpty { peerId }, msg.theme).also { list.add(0, it) }
        if (msg.name.isNotEmpty()) convo.peerName = msg.name
        if (msg.theme.isNotEmpty()) convo.peerTheme = msg.theme
        convo.msgs.add(msg)
        save(context, list)
    }

    fun toJson(me: Prefs.Profile, type: String, text: String, sticker: AudioSticker?): String {
        val o = JSONObject()
        o.put("v", 1)
        o.put("from", me.id)
        o.put("name", me.name)
        o.put("theme", me.themeId)
        o.put("type", type)
        o.put("text", text)
        o.put("ts", System.currentTimeMillis())
        if (sticker != null) {
            o.put("stickerId", sticker.id)
            o.put("emoji", sticker.emoji)
            o.put("color", sticker.color)
            o.put("mp3", sticker.mp3)
            o.put("title", sticker.title)
        }
        return o.toString()
    }

    fun fromJson(json: String, mine: Boolean): ChatMsg? {
        return try {
            val o = JSONObject(json)
            if (o.optInt("v") != 1) return null
            ChatMsg(
                from = o.getString("from"),
                name = o.optString("name", "Sconosciuto"),
                theme = o.optString("theme", "ladybug"),
                type = o.optString("type", "text"),
                text = o.optString("text", ""),
                stickerId = o.optString("stickerId", ""),
                emoji = o.optString("emoji", "🎵"),
                color = o.optInt("color", 0xFF2196F3.toInt()),
                mp3 = o.optString("mp3", ""),
                title = o.optString("title", "Sticker"),
                ts = o.optLong("ts", System.currentTimeMillis()),
                mine = mine
            )
        } catch (e: Exception) {
            null
        }
    }
}
