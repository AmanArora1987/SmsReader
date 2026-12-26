package io.reader.messages.data.repository

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Telephony
import androidx.core.content.ContextCompat
import io.reader.messages.data.model.SmsMessage

/**
 * Reads chat (RCS) messages.
 *
 * Chat messages are not SMS, so they never appear in the SMS inbox. Google Messages keeps
 * a copy of each one in the phone's MMS store, and that copy is what this class reads.
 * Ordinary MMS that contain text are stored the same way, so they are included too.
 */
class ChatInbox(private val context: Context) {

    private val contentResolver = context.contentResolver
    private val preferences = context.getSharedPreferences("chat_inbox", Context.MODE_PRIVATE)

    /** The received chat messages, newest first. */
    fun readAll(): List<SmsMessage> = readRows(newerThanId = 0).map { it.message }

    /**
     * Sets the starting point for [takeNew]: everything already on the phone counts as old.
     * Does nothing after the first call.
     */
    @Synchronized
    fun startTracking() {
        if (preferences.contains(KEY_LAST_ID)) return
        if (!canReadMessages()) return
        saveLastId(newestId())
    }

    /** The chat messages that arrived since the last call. Each one is returned only once. */
    @Synchronized
    fun takeNew(): List<SmsMessage> {
        if (!preferences.contains(KEY_LAST_ID)) {
            startTracking()
            return emptyList()
        }
        val rows = readRows(newerThanId = preferences.getLong(KEY_LAST_ID, 0))
        if (rows.isEmpty()) return emptyList()

        saveLastId(rows.maxOf { it.id })
        return rows.map { it.message }.reversed() // oldest first, the order they arrived in
    }

    private fun readRows(newerThanId: Long): List<Row> {
        if (!canReadMessages()) return emptyList()

        val cursor = contentResolver.query(
            Telephony.Mms.Inbox.CONTENT_URI,
            arrayOf(Telephony.Mms._ID, Telephony.Mms.DATE),
            "${Telephony.Mms._ID} > ?",
            arrayOf(newerThanId.toString()),
            "${Telephony.Mms.DATE} DESC LIMIT $MAX_MESSAGES",
        ) ?: return emptyList()

        return cursor.use {
            buildList {
                while (it.moveToNext()) {
                    val id = it.getLong(0)
                    // Skip messages with no plain text, such as a picture on its own.
                    val text = readText(id) ?: continue
                    add(
                        Row(
                            id = id,
                            message = SmsMessage(
                                sender = readSender(id),
                                body = text,
                                timestamp = it.getLong(1) * 1000, // stored in seconds
                            ),
                        )
                    )
                }
            }
        }
    }

    /** The text of a message is stored separately, in one or more "parts". */
    private fun readText(messageId: Long): String? {
        val cursor = contentResolver.query(
            PARTS_URI,
            arrayOf(PART_TEXT),
            "$PART_MESSAGE_ID = ? AND $PART_CONTENT_TYPE = 'text/plain'",
            arrayOf(messageId.toString()),
            null,
        ) ?: return null

        val text = cursor.use {
            buildString {
                while (it.moveToNext()) append(it.getString(0).orEmpty())
            }
        }
        return text.ifBlank { null }
    }

    /** The sender is stored separately too, in the message's address list. */
    private fun readSender(messageId: Long): String {
        val cursor = contentResolver.query(
            Uri.parse("content://mms/$messageId/addr"),
            arrayOf(ADDRESS),
            "$ADDRESS_TYPE = $ADDRESS_TYPE_FROM",
            null,
            null,
        ) ?: return ""

        return cursor.use { if (it.moveToFirst()) it.getString(0).orEmpty() else "" }
    }

    private fun newestId(): Long {
        val cursor = contentResolver.query(
            Telephony.Mms.Inbox.CONTENT_URI,
            arrayOf(Telephony.Mms._ID),
            null,
            null,
            "${Telephony.Mms._ID} DESC LIMIT 1",
        ) ?: return 0

        return cursor.use { if (it.moveToFirst()) it.getLong(0) else 0 }
    }

    private fun saveLastId(id: Long) {
        preferences.edit().putLong(KEY_LAST_ID, id).apply()
    }

    private fun canReadMessages(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) ==
            PackageManager.PERMISSION_GRANTED

    private data class Row(val id: Long, val message: SmsMessage)

    private companion object {
        const val KEY_LAST_ID = "last_seen_id"

        /** Reading is one extra lookup per message, so only the most recent ones are loaded. */
        const val MAX_MESSAGES = 200

        // Names used by the phone's MMS store.
        val PARTS_URI: Uri = Uri.parse("content://mms/part")
        const val PART_MESSAGE_ID = "mid"
        const val PART_CONTENT_TYPE = "ct"
        const val PART_TEXT = "text"
        const val ADDRESS = "address"
        const val ADDRESS_TYPE = "type"
        const val ADDRESS_TYPE_FROM = 137
    }
}
