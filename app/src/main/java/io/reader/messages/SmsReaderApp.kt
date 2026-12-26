package io.reader.messages

import android.app.Application
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import io.reader.messages.data.repository.ChatInbox
import io.reader.messages.data.repository.SmsRepository
import io.reader.messages.notification.ChatMessageJob
import io.reader.messages.notification.SmsNotifier

/**
 * Holds the objects shared by the UI (ViewModel) and the background parts
 * (SmsReceiver, ChatMessageJob): the message list, the chat inbox and the notifier.
 */
class SmsReaderApp : Application() {

    val chatInbox: ChatInbox by lazy { ChatInbox(this) }

    val smsRepository: SmsRepository by lazy { SmsRepository(contentResolver, chatInbox) }

    val smsNotifier: SmsNotifier by lazy { SmsNotifier(this) }

    /** True while the app's screen is visible to the user. */
    val isInForeground: Boolean
        get() = ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)

    override fun onCreate() {
        super.onCreate()
        smsNotifier.createChannel()
        ChatMessageJob.scheduleIfNeeded(this)
    }
}
