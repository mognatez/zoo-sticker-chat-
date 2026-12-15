package com.zoo.stickerchat

import androidx.annotation.ColorInt

enum class Symbol { DOTS, PAW, BUTTERFLY, STRIPES, TRIANGLES, SHELL, EARS, BONE }

data class ZooTheme(
    val id: String,
    val name: String,
    val emoji: String,
    @ColorInt val color: Int,
    @ColorInt val symbolColor: Int,
    val darkText: Boolean,
    val symbol: Symbol
)

object Themes {
    val all = listOf(
        ZooTheme("ladybug", "Coccinella", "🐞", 0xFFE33538.toInt(), 0x33000000.toInt(), false, Symbol.DOTS),
        ZooTheme("cat", "Chat Noir", "🐈‍⬛", 0xFF2B2B2B.toInt(), 0xFF7FE817.toInt(), false, Symbol.PAW),
        ZooTheme("butterfly", "Farfalla", "🦋", 0xFF7B4FBE.toInt(), 0x33FFFFFF.toInt(), false, Symbol.BUTTERFLY),
        ZooTheme("bee", "Ape", "🐝", 0xFFFFC933.toInt(), 0x33000000.toInt(), true, Symbol.STRIPES),
        ZooTheme("fox", "Volpe", "🦊", 0xFFFF7A29.toInt(), 0x33FFFFFF.toInt(), false, Symbol.TRIANGLES),
        ZooTheme("turtle", "Tartaruga", "🐢", 0xFF3FA34D.toInt(), 0x33FFFFFF.toInt(), false, Symbol.SHELL),
        ZooTheme("mouse", "Topo", "🐭", 0xFF9AA0A6.toInt(), 0x33FFFFFF.toInt(), false, Symbol.EARS),
        ZooTheme("dog", "Cane", "🐶", 0xFFA9714B.toInt(), 0x33FFFFFF.toInt(), false, Symbol.BONE)
    )

    fun byId(id: String): ZooTheme = all.find { it.id == id } ?: all[0]

    fun onColor(theme: ZooTheme): Int = if (theme.darkText) 0xFF1B1B1B.toInt() else 0xFFFFFFFF.toInt()
}
