package io.reader.messages.data.repository

import android.content.ContentResolver
import android.database.ContentObserver
import android.provider.Telephony
import io.reader.messages.data.model.SmsMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

/**
 * Single source of truth for the message list (newest first).
 *
 * - [loadInbox] reads the SMS and chat messages already stored on the phone.
 * - [addIncoming] is called by SmsReceiver the moment a new SMS arrives.
 * - [inboxChanges] tells when the phone's messages changed, so the list can be reloaded.
 *
 * Anyone collecting [messages] sees every update immediately.
 */
class SmsRepository(
    private val contentResolver: ContentResolver,
    private val chatInbox: ChatInbox,
) {

    private val _messages = MutableStateFlow<List<SmsMessage>>(emptyList())
    val messages: StateFlow<List<SmsMessage>> = _messages.asStateFlow()

    /** Replaces the list with the phone's SMS and chat messages. Needs the READ_SMS permission. */
    suspend fun loadInbox() {
        _messages.value = withContext(Dispatchers.IO) {
            // From the first load on, later chat messages count as new (see ChatMessageJob).
            chatInbox.startTracking()
            (querySmsInbox() + chatInbox.readAll()).sortedByDescending { it.timestamp }
        }
    }

    /** Puts a just-received SMS at the top of the list. */
    fun addIncoming(message: SmsMessage) {
        _messages.update { current -> listOf(message) + current }
    }

    /**
     * Emits each time a message is added to or changed on the phone.
     * This is how the app notices chat messages, which arrive without an "SMS received" broadcast.
     */
    fun inboxChanges(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(null) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        contentResolver.registerContentObserver(Telephony.MmsSms.CONTENT_URI, true, observer)
        awaitClose { contentResolver.unregisterContentObserver(observer) }
    }.conflate() // several quick changes need only one reload

    private fun querySmsInbox(): List<SmsMessage> {
        val columns = arrayOf(
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
        )
        val cursor = contentResolver.query(
            Telephony.Sms.Inbox.CONTENT_URI,
            columns,
            null,
            null,
            Telephony.Sms.Inbox.DEFAULT_SORT_ORDER, // "date DESC" = newest first
        ) ?: return emptyList()

        return cursor.use {
            val senderIndex = it.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
            val bodyIndex = it.getColumnIndexOrThrow(Telephony.Sms.BODY)
            val dateIndex = it.getColumnIndexOrThrow(Telephony.Sms.DATE)

            buildList {
                while (it.moveToNext()) {
                    add(
                        SmsMessage(
                            sender = it.getString(senderIndex).orEmpty(),
                            body = it.getString(bodyIndex).orEmpty(),
                            timestamp = it.getLong(dateIndex),
                        )
                    )
                }
            }
        }
    }
}
