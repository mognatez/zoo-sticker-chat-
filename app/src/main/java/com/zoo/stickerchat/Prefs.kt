package com.zoo.stickerchat

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    private const val FILE = "zoo"

    private fun sp(context: Context): SharedPreferences =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun profile(context: Context): Profile? {
        val s = sp(context)
        val id = s.getString("uid", null) ?: return null
        return Profile(
            id = id,
            name = s.getString("name", "") ?: "",
            themeId = s.getString("theme", "ladybug") ?: "ladybug"
        )
    }

    fun saveProfile(context: Context, profile: Profile) {
        sp(context).edit()
            .putString("uid", profile.id)
            .putString("name", profile.name)
            .putString("theme", profile.themeId)
            .apply()
    }

    data class Profile(val id: String, val name: String, val themeId: String)

    fun newUserId(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val sb = StringBuilder("ZOO-")
        val rnd = java.security.SecureRandom()
        repeat(6) { sb.append(chars[rnd.nextInt(chars.length)]) }
        return sb.toString()
    }
}
