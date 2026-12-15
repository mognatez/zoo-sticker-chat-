package com.zoo.stickerchat

import android.os.Handler
import android.os.Looper
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended
import org.eclipse.paho.client.mqttv3.MqttClient
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.eclipse.paho.client.mqttv3.MqttMessage
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import java.util.UUID
import kotlin.concurrent.thread

object MqttChat {
    const val BROKER_TCP = "tcp://broker.emqx.io:1883"
    const val BROKER_WS = "wss://broker.emqx.io:8084/mqtt"
    private const val TOPIC_PREFIX = "zoochat/v1/"

    @Volatile var connected = false
        private set

    private var client: MqttClient? = null
    private var myId: String = ""
    private val main = Handler(Looper.getMainLooper())

    var onMessage: ((ChatMsg, String) -> Unit)? = null
    var onStatus: ((Boolean) -> Unit)? = null

    fun ensure(userId: String) {
        if (client != null && myId == userId && client?.isConnected == true) return
        if (client != null && myId == userId && connecting) return
        connect(userId)
    }

    @Volatile private var connecting = false

    private fun connect(userId: String) {
        myId = userId
        connecting = true
        thread {
            tryConnect(BROKER_TCP) || tryConnect(BROKER_WS)
            connecting = false
            main.post { onStatus?.invoke(connected) }
        }
    }

    private fun tryConnect(broker: String): Boolean {
        return try {
            val c = MqttClient(broker, "zoo-" + UUID.randomUUID().toString().take(12), MemoryPersistence())
            val opts = MqttConnectOptions().apply {
                isCleanSession = true
                connectionTimeout = 12
                keepAliveInterval = 45
                isAutomaticReconnect = true
            }
            c.connect(opts)
            c.subscribe(TOPIC_PREFIX + myId, 1)
            c.setCallback(object : MqttCallbackExtended {
                override fun connectComplete(reconnect: Boolean, serverURI: String?) {
                    connected = true
                    try { c.subscribe(TOPIC_PREFIX + myId, 1) } catch (e: Exception) {}
                    main.post { onStatus?.invoke(true) }
                }

                override fun connectionLost(cause: Throwable?) {
                    connected = false
                    main.post { onStatus?.invoke(false) }
                }

                override fun messageArrived(topic: String, message: MqttMessage) {
                    val msg = ChatStore.fromJson(String(message.payload), mine = false) ?: return
                    main.post { onMessage?.invoke(msg, msg.from) }
                }

                override fun deliveryComplete(token: IMqttDeliveryToken?) {}
            })
            client = c
            connected = true
            true
        } catch (e: Exception) {
            false
        }
    }

    fun send(peerId: String, json: String) {
        val c = client ?: return
        thread {
            try {
                c.publish(TOPIC_PREFIX + peerId, MqttMessage(json.toByteArray(Charsets.UTF_8)).apply { qos = 1 })
            } catch (e: Exception) {
            }
        }
    }

    fun shutdown() {
        try { client?.disconnect() } catch (e: Exception) {}
        client = null
        connected = false
    }
}
