package com.zoo.stickerchat

import android.content.ContentProvider
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.File

class WhatsAppStickerProvider : ContentProvider() {

    companion object {
        const val PACK_ID = "zoo_audio_stickers"
        private const val AUTH_SUFFIX = ".stickercontentprovider"

        private const val CODE_METADATA = 1
        private const val CODE_PACK = 2
        private const val CODE_STICKERS_LIST = 3
        private const val CODE_STICKER_FILE = 4

        private val uriMatcher = UriMatcher(UriMatcher.NO_MATCH)

        init {
            uriMatcher.addURI("*$AUTH_SUFFIX", "", CODE_METADATA)
            uriMatcher.addURI("*$AUTH_SUFFIX", "metadata", CODE_METADATA)
            uriMatcher.addURI("*$AUTH_SUFFIX", "stickers/*", CODE_PACK)
            uriMatcher.addURI("*$AUTH_SUFFIX", "stickers/*/stickers", CODE_STICKERS_LIST)
            uriMatcher.addURI("*$AUTH_SUFFIX", "stickers/*/*", CODE_STICKER_FILE)
        }

        private const val STICKER_PACK_ID = "sticker_pack_id"
        private const val STICKER_PACK_NAME = "sticker_pack_name"
        private const val STICKER_PACK_PUBLISHER = "sticker_pack_publisher"
        private const val STICKER_PACK_TRAY_IMAGE_FILE = "sticker_pack_tray_image_file"
        private const val ANDROID_APP_DOWNLOAD_LINK = "android_app_download_link"
        private const val IOS_APP_DOWNLOAD_LINK = "ios_app_download_link"
        private const val PUBLISHER_EMAIL = "publisher_email"
        private const val PUBLISHER_WEBSITE = "publisher_website"
        private const val PRIVACY_POLICY_WEBSITE = "privacy_policy_website"
        private const val LICENSE_AGREEMENT_WEBSITE = "license_agreement_website"
        private const val IMAGE_DATA_VERSION = "image_data_version"
        private const val AVOID_CACHE = "avoid_cache"
        private const val STICKER_PACK_VERSION = "sticker_pack_version"
        private const val STICKER_FILE_NAME = "sticker_file_name"
        private const val EMOJIS = "emojis"
    }

    override fun onCreate(): Boolean = true

    private fun authority(): String = context?.packageName.orEmpty() + AUTH_SUFFIX

    private fun match(uri: Uri): Int {
        val rebuilt = Uri.parse("content://" + authority() + "/" + (uri.path?.trimStart('/') ?: ""))
        return uriMatcher.match(rebuilt)
    }

    override fun query(
        uri: Uri, projection: Array<out String>?, selection: String?,
        selectionArgs: Array<out String>?, sortOrder: String?
    ): Cursor? {
        val stickers = StickerStore.load(context ?: return null)
        if (stickers.isEmpty()) return emptyCursor(arrayOf(STICKER_PACK_ID))
        return when (match(uri)) {
            CODE_METADATA -> packMetadataCursor(stickers, projection)
            CODE_PACK -> packMetadataCursor(stickers, projection, uri.lastPathSegment)
            CODE_STICKERS_LIST -> stickersCursor(stickers, projection)
            else -> null
        }
    }

    private fun emptyCursor(columns: Array<String>): Cursor = MatrixCursor(columns)

    private fun packMetadataCursor(
        stickers: List<AudioSticker>,
        projection: Array<out String>?,
        packFilter: String? = null
    ): Cursor {
        val cols = projection ?: arrayOf(
            STICKER_PACK_ID, STICKER_PACK_NAME, STICKER_PACK_PUBLISHER,
            STICKER_PACK_TRAY_IMAGE_FILE, ANDROID_APP_DOWNLOAD_LINK, IOS_APP_DOWNLOAD_LINK,
            PUBLISHER_EMAIL, PUBLISHER_WEBSITE, PRIVACY_POLICY_WEBSITE,
            LICENSE_AGREEMENT_WEBSITE, IMAGE_DATA_VERSION, AVOID_CACHE, STICKER_PACK_VERSION
        )
        val cursor = MatrixCursor(cols)
        if (packFilter != null && packFilter != PACK_ID) return cursor
        val tray = StickerRenderer.trayFile(context!!, PACK_ID)
        cursor.addRow(cols.map { col ->
            when (col) {
                STICKER_PACK_ID -> PACK_ID
                STICKER_PACK_NAME -> "Zoo Audio Stickers"
                STICKER_PACK_PUBLISHER -> Prefs.profile(context!!)?.name ?: "Zoo"
                STICKER_PACK_TRAY_IMAGE_FILE -> tray.name
                ANDROID_APP_DOWNLOAD_LINK -> null
                IOS_APP_DOWNLOAD_LINK -> null
                PUBLISHER_EMAIL -> null
                PUBLISHER_WEBSITE -> null
                PRIVACY_POLICY_WEBSITE -> null
                LICENSE_AGREEMENT_WEBSITE -> null
                IMAGE_DATA_VERSION -> "1"
                AVOID_CACHE -> 0
                STICKER_PACK_VERSION -> 1
                else -> null
            }
        })
        return cursor
    }

    private fun stickersCursor(stickers: List<AudioSticker>, projection: Array<out String>?): Cursor {
        val cols = projection ?: arrayOf(STICKER_FILE_NAME, EMOJIS)
        val cursor = MatrixCursor(cols)
        stickers.forEach { st ->
            val file = StickerRenderer.stickerFile(context!!, st)
            cursor.addRow(cols.map { col ->
                when (col) {
                    STICKER_FILE_NAME -> file.name
                    EMOJIS -> st.emoji
                    else -> null
                }
            })
        }
        return cursor
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor? {
        val ctx = context ?: return null
        return when (match(uri)) {
            CODE_STICKER_FILE -> {
                val fileName = uri.lastPathSegment ?: return null
                val safe = File(fileName).name
                val file = File(File(ctx.filesDir, "wa_stickers"), safe)
                if (!file.exists()) return null
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            }
            else -> null
        }
    }

    override fun getType(uri: Uri): String = when (match(uri)) {
        CODE_STICKER_FILE -> "image/webp"
        else -> "vnd.android.cursor.dir/vnd.com.zoo.stickerchat.provider.sticker"
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(
        uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?
    ): Int = 0
}
