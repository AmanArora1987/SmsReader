package io.reader.messages.data.model

/** One SMS as shown in the app. */
data class SmsMessage(
    val sender: String,
    val body: String,
    val timestamp: Long, // when the phone received it, in epoch millis
)
