package com.zoo.stickerchat

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class ChatActivity : AppCompatActivity() {

    private lateinit var peerId: String
    private lateinit var convo: Convo
    private lateinit var recycler: RecyclerView
    private lateinit var adapter: MsgAdapter
    private lateinit var me: Prefs.Profile

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat)

        me = Prefs.profile(this) ?: run {
            finish(); return
        }
        peerId = intent.getStringExtra("peerId") ?: ""
        if (peerId.isEmpty()) { finish(); return }

        convo = ChatStore.convoFor(
            this, peerId,
            intent.getStringExtra("peerName") ?: "",
            intent.getStringExtra("peerTheme") ?: "ladybug"
        )

        val peerTheme = Themes.byId(convo.peerTheme)
        val header = findViewById<LinearLayout>(R.id.chatHeader)
        header.background = Pattern.tileDrawable(peerTheme)
        findViewById<TextView>(R.id.txtPeerAvatar).text = peerTheme.emoji
        findViewById<TextView>(R.id.txtPeerName).text = convo.peerName
        findViewById<TextView>(R.id.txtPeerCommunity).text = getString(R.string.community_of, peerTheme.name)
        findViewById<TextView>(R.id.txtPeerId).text = peerId

        findViewById<LinearLayout>(R.id.btnBack).setOnClickListener { finish() }

        recycler = findViewById(R.id.msgRecycler)
        recycler.layoutManager = LinearLayoutManager(this).apply {
            stackFromEnd = true
        }
        adapter = MsgAdapter()
        recycler.adapter = adapter

        val input = findViewById<EditText>(R.id.inputMsg)
        findViewById<LinearLayout>(R.id.btnSticker).setOnClickListener { showStickerPicker() }
        findViewById<LinearLayout>(R.id.btnSendText).setOnClickListener {
            val text = input.text.toString().trim()
            if (text.isEmpty()) return@setOnClickListener
            input.setText("")
            send("text", text, null)
        }
    }

    override fun onResume() {
        super.onResume()
        MqttChat.onMessage = { msg, fromId ->
            if (fromId == peerId) {
                runOnUiThread {
                    convo.msgs.add(msg)
                    adapter.notifyItemInserted(convo.msgs.size - 1)
                    recycler.scrollToPosition(convo.msgs.size - 1)
                }
            } else {
                ChatStore.append(this, msg.from, msg)
            }
        }
        MqttChat.ensure(me.id)
    }

    override fun onPause() {
        super.onPause()
        SoundPlayer.stop()
        MqttChat.onMessage = { msg, _ ->
            ChatStore.append(this, msg.from, msg)
        }
    }

    private fun send(type: String, text: String, sticker: AudioSticker?) {
        MqttChat.ensure(me.id)
        val json = ChatStore.toJson(me, type, text, sticker)
        MqttChat.send(peerId, json)
        val msg = ChatMsg(
            from = me.id, name = me.name, theme = me.themeId,
            type = type, text = text,
            stickerId = sticker?.id ?: "",
            emoji = sticker?.emoji ?: "",
            color = sticker?.color ?: 0,
            mp3 = sticker?.mp3 ?: "",
            title = sticker?.title ?: "",
            ts = System.currentTimeMillis(),
            mine = true
        )
        ChatStore.append(this, peerId, msg)
        convo.msgs.add(msg)
        adapter.notifyItemInserted(convo.msgs.size - 1)
        recycler.scrollToPosition(convo.msgs.size - 1)
    }

    private fun showStickerPicker() {
        val stickers = StickerStore.load(this)
        if (stickers.isEmpty()) {
            Toast.makeText(this, R.string.no_stickers_create, Toast.LENGTH_LONG).show()
            return
        }
        val grid = RecyclerView(this).apply {
            layoutManager = GridLayoutManager(this@ChatActivity, 4)
            adapter = StickerPickAdapter(stickers) { st ->
                send("sticker", "", st)
                (dialog)?.dismiss()
            }
            setPadding(24, 24, 24, 24)
        }
        dialog = AlertDialog.Builder(this)
            .setTitle(R.string.pick_sticker)
            .setView(grid)
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private var dialog: AlertDialog? = null

    private inner class StickerPickAdapter(
        private val items: List<AudioSticker>,
        private val onPick: (AudioSticker) -> Unit
    ) : RecyclerView.Adapter<StickerPickAdapter.VH>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_sticker_grid, parent, false)
            return VH(v)
        }

        override fun getItemCount() = items.size

        override fun onBindViewHolder(h: VH, pos: Int) {
            val st = items[pos]
            h.img.setImageBitmap(StickerRenderer.render(st.emoji, st.color, 128, withPlay = true))
            h.itemView.setOnClickListener { onPick(st) }
        }

        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val img: ImageView = v.findViewById(R.id.stickerImg)
        }
    }

    private inner class MsgAdapter : RecyclerView.Adapter<MsgAdapter.VH>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_msg, parent, false)
            return VH(v)
        }

        override fun getItemCount() = convo.msgs.size

        override fun onBindViewHolder(h: VH, pos: Int) {
            val m = convo.msgs[pos]
            val lp = h.bubble.layoutParams as LinearLayout.LayoutParams
            lp.gravity = if (m.mine) android.view.Gravity.END else android.view.Gravity.START
            h.bubble.layoutParams = lp
            h.bubble.background?.setTint(
                if (m.mine) 0xFF005C4B.toInt() else 0xFF1F2C34.toInt()
            )

            if (m.type == "sticker") {
                h.txtMsg.visibility = View.GONE
                h.imgSticker.visibility = View.VISIBLE
                h.txtTitle.visibility = if (m.title.isEmpty()) View.GONE else View.VISIBLE
                h.txtTitle.text = m.title
                val bmp = StickerRenderer.render(
                    if (m.emoji.isEmpty()) "🎵" else m.emoji,
                    if (m.color == 0) 0xFF2196F3.toInt() else m.color,
                    160, withPlay = true
                )
                h.imgSticker.setImageBitmap(bmp)
                h.bubble.setOnClickListener { playSticker(m, h) }
            } else {
                h.txtMsg.visibility = View.VISIBLE
                h.imgSticker.visibility = View.GONE
                h.txtTitle.visibility = View.GONE
                h.txtMsg.text = m.text
                h.bubble.setOnClickListener(null)
            }
        }

        private fun playSticker(m: ChatMsg, h: VH) {
            if (m.mp3.isEmpty()) return
            SoundPlayer.play(m.mp3)
        }

        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val bubble: LinearLayout = v.findViewById(R.id.bubble)
            val txtMsg: TextView = v.findViewById(R.id.txtMsg)
            val imgSticker: ImageView = v.findViewById(R.id.imgSticker)
            val txtTitle: TextView = v.findViewById(R.id.txtTitle)
        }
    }
}
