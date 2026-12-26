package io.reader.messages

import android.app.Application
import io.reader.messages.data.repository.SmsRepository
import io.reader.messages.notification.SmsNotifier

/**
 * Holds the objects shared by the UI (ViewModel) and the background
 * [io.reader.messages.receiver.SmsReceiver]: the message list and the notifier.
 */
class SmsReaderApp : Application() {

    val smsRepository: SmsRepository by lazy { SmsRepository(contentResolver) }

    val smsNotifier: SmsNotifier by lazy { SmsNotifier(this) }

    override fun onCreate() {
        super.onCreate()
        smsNotifier.createChannel()
    }
}
