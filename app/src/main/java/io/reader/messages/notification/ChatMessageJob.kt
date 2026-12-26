package io.reader.messages.notification

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.provider.Telephony
import io.reader.messages.SmsReaderApp
import kotlin.concurrent.thread

/**
 * Shows a notification for new chat (RCS) messages.
 *
 * A chat message arrives without an "SMS received" broadcast, so SmsReceiver never hears
 * about it. Instead, Android starts this job whenever the phone's messages change,
 * even when the app is closed, and the job looks for chat messages it has not seen yet.
 */
class ChatMessageJob : JobService() {

    override fun onStartJob(params: JobParameters): Boolean {
        val app = application as SmsReaderApp

        thread {
            notifyNewMessages(app)
            // This kind of job runs only once, so ask for the next change before finishing.
            schedule(app)
            jobFinished(params, false)
        }
        return true // the work continues on the background thread
    }

    override fun onStopJob(params: JobParameters): Boolean = false

    private fun notifyNewMessages(app: SmsReaderApp) {
        val newMessages = app.chatInbox.takeNew()

        // When the app is open the list updates on its own, so a notification is not needed.
        if (app.isInForeground) return

        newMessages.forEach { message -> app.smsNotifier.showNewMessage(message) }
    }

    companion object {
        private const val JOB_ID = 1

        /** Starts watching for chat messages, unless that is already set up. */
        fun scheduleIfNeeded(context: Context) {
            val scheduler = context.getSystemService(JobScheduler::class.java)
            if (scheduler.getPendingJob(JOB_ID) == null) {
                schedule(context)
            }
        }

        private fun schedule(context: Context) {
            // The phone announces every change to its messages on this address.
            val messagesChanged = JobInfo.TriggerContentUri(
                Telephony.MmsSms.CONTENT_URI,
                JobInfo.TriggerContentUri.FLAG_NOTIFY_FOR_DESCENDANTS,
            )
            val job = JobInfo.Builder(JOB_ID, ComponentName(context, ChatMessageJob::class.java))
                .addTriggerContentUri(messagesChanged)
                // Wait a moment so the whole message (text and sender) has been saved.
                .setTriggerContentUpdateDelay(1_000)
                .setTriggerContentMaxDelay(5_000)
                .build()

            context.getSystemService(JobScheduler::class.java).schedule(job)
        }
    }
}
