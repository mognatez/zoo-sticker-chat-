package com.zoo.stickerchat

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class AudioSticker(
    val id: String,
    val title: String,
    val mp3: String,
    val emoji: String,
    val color: Int
)

object StickerStore {
    private val gson = Gson()
    private const val KEY = "stickers_json"

    fun load(context: Context): MutableList<AudioSticker> {
        val json = context.getSharedPreferences("zoo", Context.MODE_PRIVATE).getString(KEY, null) ?: return mutableListOf()
        return try {
            gson.fromJson(json, object : TypeToken<MutableList<AudioSticker>>() {}.type)
                ?: mutableListOf()
        } catch (e: Exception) {
            mutableListOf()
        }
    }

    fun save(context: Context, list: List<AudioSticker>) {
        context.getSharedPreferences("zoo", Context.MODE_PRIVATE)
            .edit().putString(KEY, gson.toJson(list)).apply()
    }

    fun add(context: Context, sticker: AudioSticker) {
        val list = load(context)
        list.removeAll { it.id == sticker.id }
        list.add(0, sticker)
        save(context, list)
    }

    fun remove(context: Context, id: String) {
        val list = load(context)
        list.removeAll { it.id == id }
        save(context, list)
    }

    fun byId(context: Context, id: String): AudioSticker? = load(context).find { it.id == id }

    fun colorFor(title: String): Int {
        val palette = intArrayOf(
            0xFFE33538.toInt(), 0xFFFF7A29.toInt(), 0xFFFFC933.toInt(), 0xFF3FA34D.toInt(),
            0xFF2196F3.toInt(), 0xFF7B4FBE.toInt(), 0xFFE91E8C.toInt(), 0xFF00BCD4.toInt()
        )
        return palette[(title.hashCode().let { if (it < 0) -it else it }) % palette.size]
    }
}
