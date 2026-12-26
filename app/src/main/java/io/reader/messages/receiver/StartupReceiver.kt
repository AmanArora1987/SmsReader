package io.reader.messages.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Called after the phone restarts and after the app is updated.
 *
 * Both events cancel the watch for chat messages. Receiving this broadcast starts the app,
 * and SmsReaderApp.onCreate sets the watch up again, so there is nothing left to do here.
 */
class StartupReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) = Unit
}
