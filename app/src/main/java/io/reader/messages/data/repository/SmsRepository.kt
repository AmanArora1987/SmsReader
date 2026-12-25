package io.reader.messages.data.repository

import android.content.ContentResolver
import android.provider.Telephony
import io.reader.messages.data.model.SmsMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

/**
 * Single source of truth for the SMS list (newest first).
 *
 * - [loadInbox] reads the messages already stored on the phone.
 * - [addIncoming] is called by SmsReceiver the moment a new SMS arrives.
 *
 * Anyone collecting [messages] sees both kinds of update immediately.
 */
class SmsRepository(private val contentResolver: ContentResolver) {

    private val _messages = MutableStateFlow<List<SmsMessage>>(emptyList())
    val messages: StateFlow<List<SmsMessage>> = _messages.asStateFlow()

    /** Replaces the list with the phone's SMS inbox. Needs the READ_SMS permission. */
    suspend fun loadInbox() {
        _messages.value = withContext(Dispatchers.IO) { queryInbox() }
    }

    /** Puts a just-received SMS at the top of the list. */
    fun addIncoming(message: SmsMessage) {
        _messages.update { current -> listOf(message) + current }
    }

    private fun queryInbox(): List<SmsMessage> {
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
