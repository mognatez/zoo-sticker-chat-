package com.zoo.stickerchat

import android.os.Bundle
import android.widget.GridLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout

class OnboardingActivity : AppCompatActivity() {

    private var selectedTheme: ZooTheme = Themes.all[0]

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_onboarding)

        val nameInput = findViewById<EditText>(R.id.inputName)
        val grid = findViewById<GridLayout>(R.id.themeGrid)
        val enterBtn = findViewById<Button>(R.id.btnEnter)

        Themes.all.forEach { theme ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(8, 16, 8, 16)
                setBackgroundResource(R.drawable.bg_theme_card)
            }
            val avatar = TextView(this).apply {
                text = theme.emoji
                textSize = 34f
                gravity = Gravity.CENTER
                setBackgroundResource(R.drawable.bg_avatar_circle)
                background?.setTint(theme.color)
            }
            val label = TextView(this).apply {
                text = theme.name
                textSize = 13f
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
            }
            card.addView(avatar, LinearLayout.LayoutParams(96, 96).apply { gravity = Gravity.CENTER })
            card.addView(label, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { gravity = Gravity.CENTER; topMargin = 10 })

            card.setOnClickListener {
                selectedTheme = theme
                for (i in 0 until grid.childCount) {
                    grid.getChildAt(i).alpha = 0.45f
                }
                card.alpha = 1f
            }

            val p = GridLayout.LayoutParams().apply {
                width = 0
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(6, 6, 6, 6)
            }
            grid.addView(card, p)
        }

        enterBtn.setOnClickListener {
            val name = nameInput.text.toString().trim()
            if (name.isEmpty()) {
                Toast.makeText(this, R.string.enter_name, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val profile = Prefs.Profile(
                id = Prefs.newUserId(),
                name = name,
                themeId = selectedTheme.id
            )
            Prefs.saveProfile(this, profile)
            MqttChat.onMessage = { msg, _ ->
                ChatStore.append(this, msg.from, msg)
            }
            MqttChat.ensure(profile.id)
            finish()
        }
    }
}
