package io.reader.messages

import android.app.Application
import io.reader.messages.data.repository.SmsRepository

/**
 * Holds the single [SmsRepository] shared by the UI (ViewModel)
 * and the background [io.reader.messages.receiver.SmsReceiver].
 */
class SmsReaderApp : Application() {

    val smsRepository: SmsRepository by lazy { SmsRepository(contentResolver) }
}
