package io.reader.messages.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import io.reader.messages.SmsReaderApp
import io.reader.messages.data.model.SmsMessage

/**
 * The system calls this for every incoming SMS (registered in AndroidManifest.xml).
 * It turns the raw broadcast into an [SmsMessage], hands it to the repository
 * (which makes it appear on screen) and shows a notification for it.
 */
class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        // A long SMS arrives split into several parts; join them back into one text.
        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (parts.isNullOrEmpty()) return

        val message = SmsMessage(
            sender = parts.first().displayOriginatingAddress.orEmpty(),
            body = parts.joinToString(separator = "") { it.displayMessageBody.orEmpty() },
            timestamp = System.currentTimeMillis(),
        )

        val app = context.applicationContext as SmsReaderApp
        app.smsRepository.addIncoming(message)
        app.smsNotifier.showNewMessage(message)
    }
}
