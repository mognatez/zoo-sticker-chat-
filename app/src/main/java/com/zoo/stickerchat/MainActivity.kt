package com.zoo.stickerchat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {

    private lateinit var profile: Prefs.Profile
    private lateinit var theme: ZooTheme

    private lateinit var chatsRecycler: RecyclerView
    private lateinit var makerPage: View
    private lateinit var profilePage: View
    private lateinit var statusDot: View
    private lateinit var statusText: TextView

    private val chats = mutableListOf<Convo>()
    private val results = mutableListOf<SoundResult>()
    private val main = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val p = Prefs.profile(this)
        if (p == null) {
            startActivity(Intent(this, OnboardingActivity::class.java))
            finish()
            return
        }
        profile = p
        theme = Themes.byId(profile.themeId)

        setContentView(R.layout.activity_main)

        val header = findViewById<LinearLayout>(R.id.header)
        header.background = Pattern.tileDrawable(theme)

        findViewById<TextView>(R.id.txtAvatar).text = theme.emoji
        findViewById<TextView>(R.id.txtName).text = profile.name
        findViewById<TextView>(R.id.txtCommunity).text = getString(R.string.community_of, theme.name)

        val idChip = findViewById<TextView>(R.id.chipId)
        idChip.text = getString(R.string.my_id, profile.id)
        idChip.setOnClickListener { copyId() }

        statusDot = findViewById(R.id.statusDot)
        statusText = findViewById(R.id.txtStatus)

        chatsRecycler = findViewById(R.id.chatsRecycler)
        chatsRecycler.layoutManager = LinearLayoutManager(this)
        chatsRecycler.adapter = ChatsAdapter()

        findViewById<LinearLayout>(R.id.btnNewChat).setOnClickListener { askPeerId() }

        makerPage = findViewById(R.id.pageMaker)
        setupMaker()

        profilePage = findViewById(R.id.pageProfile)
        setupProfile()

        val nav = findViewById<BottomNavigationView>(R.id.bottomNav)
        nav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_chats -> showPage(0)
                R.id.nav_maker -> showPage(1)
                R.id.nav_profile -> showPage(2)
            }
            true
        }

        MqttChat.onStatus = { online ->
            main.post { updateStatus(online) }
        }
        updateStatus(MqttChat.connected)
    }

    private fun showPage(index: Int) {
        chatsRecycler.parent.let { }
        findViewById<View>(R.id.pageChats).visibility = if (index == 0) View.VISIBLE else View.GONE
        makerPage.visibility = if (index == 1) View.VISIBLE else View.GONE
        profilePage.visibility = if (index == 2) View.VISIBLE else View.GONE
        if (index == 0) refreshChats()
    }

    private fun updateStatus(online: Boolean) {
        statusDot.setBackgroundResource(
            if (online) R.drawable.bg_dot_on else R.drawable.bg_dot_off
        )
        statusText.text = getString(if (online) R.string.online else R.string.connecting)
    }

    override fun onResume() {
        super.onResume()
        refreshChats()
    }

    private fun refreshChats() {
        chats.clear()
        chats.addAll(ChatStore.load(this))
        chatsRecycler.adapter?.notifyDataSetChanged()
        findViewById<TextView>(R.id.txtNoChats).visibility =
            if (chats.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun copyId() {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Zoo ID", profile.id))
        Toast.makeText(this, R.string.id_copied, Toast.LENGTH_SHORT).show()
    }

    private fun askPeerId() {
        val input = EditText(this).apply {
            hint = getString(R.string.peer_id_hint)
            setTextColor(Color.WHITE)
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.new_chat_title)
            .setMessage(R.string.new_chat_msg)
            .setView(input)
            .setPositiveButton(R.string.open) { _, _ ->
                val id = input.text.toString().trim().uppercase()
                if (id.length >= 6 && id != profile.id) {
                    openChat(id, "", "ladybug")
                } else {
                    Toast.makeText(this, R.string.invalid_id, Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun openChat(peerId: String, peerName: String, peerTheme: String) {
        val i = Intent(this, ChatActivity::class.java)
        i.putExtra("peerId", peerId)
        i.putExtra("peerName", peerName)
        i.putExtra("peerTheme", peerTheme)
        startActivity(i)
    }

    private fun setupProfile() {
        findViewById<TextView>(R.id.txtProfileAvatar).text = theme.emoji
        findViewById<LinearLayout>(R.id.profileBanner).background = Pattern.tileDrawable(theme)
        findViewById<TextView>(R.id.txtProfileName).text = profile.name
        findViewById<TextView>(R.id.txtProfileId).text = profile.id
        findViewById<TextView>(R.id.txtProfileTheme).text = getString(R.string.community_of, theme.name)
        findViewById<LinearLayout>(R.id.btnCopyId).setOnClickListener { copyId() }
        findViewById<LinearLayout>(R.id.btnShareId).setOnClickListener {
            val send = Intent(Intent(Intent.ACTION_SEND)).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, getString(R.string.share_id_text, profile.name, profile.id))
            }
            startActivity(Intent.createChooser(send, getString(R.string.share_id)))
        }
        findViewById<LinearLayout>(R.id.btnWaStickers).setOnClickListener { addToWhatsApp() }
    }

    private fun addToWhatsApp() {
        val stickers = StickerStore.load(this)
        if (stickers.isEmpty()) {
            Toast.makeText(this, R.string.no_stickers_wa, Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val i = Intent("com.whatsapp.intent.action.ENABLE_STICKER_PACK")
                .putExtra("sticker_pack_id", WhatsAppStickerProvider.PACK_ID)
                .putExtra("sticker_pack_authority", "$packageName.stickercontentprovider")
            startActivity(i)
        } catch (e: Exception) {
            Toast.makeText(this, R.string.open_wa_manual, Toast.LENGTH_LONG).show()
        }
    }

    private fun setupMaker() {
        val input = findViewById<EditText>(R.id.inputSearch)
        val recycler = findViewById<RecyclerView>(R.id.resultsRecycler)
        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = ResultsAdapter()

        findViewById<LinearLayout>(R.id.btnSearch).setOnClickListener {
            hideKeyboard(input)
            doSearch(input.text.toString())
        }
        input.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {}
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {
                if (s != null && s.length == 1) return
            }
        })
        refreshMyStickers()
    }

    private fun hideKeyboard(v: View) {
        (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
            .hideSoftInputFromWindow(v.windowToken, 0)
    }

    private fun doSearch(query: String) {
        if (query.trim().length < 2) {
            Toast.makeText(this, R.string.search_hint, Toast.LENGTH_SHORT).show()
            return
        }
        findViewById<TextView>(R.id.txtSearching).visibility = View.VISIBLE
        thread {
            val found = MyInstants.search(query)
            main.post {
                findViewById<TextView>(R.id.txtSearching).visibility = View.GONE
                results.clear()
                results.addAll(found)
                (findViewById<RecyclerView>(R.id.resultsRecycler).adapter as ResultsAdapter)
                    .notifyDataSetChanged()
                if (found.isEmpty()) {
                    Toast.makeText(this, R.string.no_results, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun refreshMyStickers() {
        val strip = findViewById<RecyclerView>(R.id.myStickersStrip)
        strip.layoutManager = GridLayoutManager(this, 1, GridLayoutManager.HORIZONTAL, false)
        strip.adapter = MyStickersAdapter()
    }

    private inner class MyStickersAdapter : RecyclerView.Adapter<MyStickersAdapter.VH>() {
        private val items = StickerStore.load(this@MainActivity)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_sticker_grid, parent, false)
            return VH(v)
        }

        override fun getItemCount() = items.size

        override fun onBindViewHolder(h: VH, pos: Int) {
            val st = items[pos]
            h.img.setImageBitmap(StickerRenderer.render(st.emoji, st.color, 128, withPlay = true))
            h.itemView.setOnClickListener {
                SoundPlayer.play(st.mp3)
            }
            h.itemView.setOnLongClickListener {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle(st.title)
                    .setItems(arrayOf(
                        getString(R.string.send_in_chat),
                        getString(R.string.delete)
                    )) { _, which ->
                        when (which) {
                            0 -> sendInChat(st)
                            1 -> {
                                StickerStore.remove(this@MainActivity, st.id)
                                refreshMyStickers()
                            }
                        }
                    }
                    .show()
                true
            }
        }

        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val img: ImageView = v.findViewById(R.id.stickerImg)
        }
    }

    private fun sendInChat(sticker: AudioSticker) {
        val chats = ChatStore.load(this)
        val names = chats.map { it.peerName }
        if (names.isEmpty()) {
            Toast.makeText(this, R.string.no_chats_yet, Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.send_to)
            .setItems(names.toTypedArray()) { _, which ->
                val convo = chats[which]
                MqttChat.ensure(profile.id)
                MqttChat.send(convo.peerId, ChatStore.toJson(profile, "sticker", "", sticker))
                ChatStore.append(this, convo.peerId, ChatMsg(
                    from = profile.id, name = profile.name, theme = profile.themeId,
                    type = "sticker", text = "", stickerId = sticker.id,
                    emoji = sticker.emoji, color = sticker.color, mp3 = sticker.mp3,
                    title = sticker.title, ts = System.currentTimeMillis(), mine = true
                ))
                Toast.makeText(this, R.string.sent, Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private inner class ResultsAdapter : RecyclerView.Adapter<ResultsAdapter.VH>() {
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_sound, parent, false)
            return VH(v)
        }

        override fun getItemCount() = results.size

        override fun onBindViewHolder(h: VH, pos: Int) {
            val s = results[pos]
            h.title.text = s.title
            val color = StickerStore.colorFor(s.title)
            h.icon.background?.setTint(color)
            h.itemView.setOnClickListener { SoundPlayer.play(s.mp3) }
            h.btnAdd.setOnClickListener {
                EmojiPickerDialog.pick(this@MainActivity) { emoji ->
                    val st = AudioSticker(
                        id = "st" + System.currentTimeMillis(),
                        title = s.title,
                        mp3 = s.mp3,
                        emoji = emoji,
                        color = color
                    )
                    StickerStore.add(this@MainActivity, st)
                    refreshMyStickers()
                    Toast.makeText(this@MainActivity, R.string.sticker_saved, Toast.LENGTH_SHORT).show()
                }
            }
            h.btnSend.setOnClickListener { sendInChat(AudioSticker("tmp", s.title, s.mp3, "🎵", color)) }
        }

        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val title: TextView = v.findViewById(R.id.soundTitle)
            val icon: View = v.findViewById(R.id.soundIcon)
            val btnAdd: TextView = v.findViewById(R.id.btnAdd)
            val btnSend: TextView = v.findViewById(R.id.btnSend)
        }
    }

    private inner class ChatsAdapter : RecyclerView.Adapter<ChatsAdapter.VH>() {
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_chat, parent, false)
            return VH(v)
        }

        override fun getItemCount() = chats.size

        override fun onBindViewHolder(h: VH, pos: Int) {
            val c = chats[pos]
            val t = Themes.byId(c.peerTheme)
            h.avatar.text = t.emoji
            h.avatar.background?.setTint(t.color)
            h.name.text = c.peerName
            val last = c.msgs.lastOrNull()
            h.preview.text = when {
                last == null -> getString(R.string.say_hi)
                last.type == "sticker" -> getString(R.string.preview_sticker, last.emoji)
                else -> last.text
            }
            h.itemView.setOnClickListener { openChat(c.peerId, c.peerName, c.peerTheme) }
            h.itemView.setOnLongClickListener {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle(R.string.delete_chat)
                    .setPositiveButton(R.string.delete) { _, _ ->
                        val list = ChatStore.load(this@MainActivity)
                        list.removeAll { it.peerId == c.peerId }
                        ChatStore.save(this@MainActivity, list)
                        refreshChats()
                    }
                    .setNegativeButton(android.R.string.cancel, null)
                    .show()
                true
            }
        }

        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val avatar: TextView = v.findViewById(R.id.chatAvatar)
            val name: TextView = v.findViewById(R.id.chatName)
            val preview: TextView = v.findViewById(R.id.chatPreview)
        }
    }
}
