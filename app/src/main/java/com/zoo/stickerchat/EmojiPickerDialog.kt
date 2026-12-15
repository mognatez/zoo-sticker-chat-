package com.zoo.stickerchat

import android.app.AlertDialog
import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.AbsListView
import android.widget.AdapterView
import android.widget.BaseAdapter
import android.widget.GridView
import android.widget.TextView

object EmojiPickerDialog {

    private val EMOJIS = listOf(
        "😂", "😱", "🤣", "😎", "🥳", "😍", "😭", "🤯",
        "🎵", "🔊", "🥁", "🎸", "🎤", "🎺", "💥", "🔥",
        "🐞", "🐾", "🦋", "🐝", "🦊", "🐢", "🐭", "🐶",
        "👋", "👍", "💀", "🤖", "👑", "⚡", "🌟", "💯"
    )

    fun pick(context: Context, onPicked: (String) -> Unit) {
        val grid = GridView(context).apply {
            numColumns = 4
            gravity = Gravity.CENTER
            adapter = object : BaseAdapter() {
                override fun getCount() = EMOJIS.size
                override fun getItem(position: Int) = EMOJIS[position]
                override fun getItemId(position: Int) = position.toLong()
                override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                    val tv = (convertView as? TextView) ?: TextView(context).apply {
                        textSize = 30f
                        gravity = Gravity.CENTER
                        layoutParams = AbsListView.LayoutParams(160, 160)
                    }
                    tv.text = EMOJIS[position]
                    return tv
                }
            }
            onItemClickListener = AdapterView.OnItemClickListener { _, _, position, _ ->
                onPicked(EMOJIS[position])
                dialog?.dismiss()
            }
            setPadding(24, 24, 24, 24)
        }
        dialog = AlertDialog.Builder(context)
            .setTitle(R.string.choose_emoji)
            .setView(grid)
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private var dialog: AlertDialog? = null
}
