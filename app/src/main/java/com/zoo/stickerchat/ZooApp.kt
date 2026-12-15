package com.zoo.stickerchat

import android.app.Application

class ZooApp : Application() {

    override fun onCreate() {
        super.onCreate()
        val profile = Prefs.profile(this) ?: return
        MqttChat.onMessage = { msg, _ ->
            ChatStore.append(this, msg.from, msg)
        }
        MqttChat.ensure(profile.id)
    }
}
