package io.reader.messages.data.model

/** One received message as shown in the app: an SMS or a chat (RCS) message. */
data class SmsMessage(
    val sender: String,
    val body: String,
    val timestamp: Long, // when the phone received it, in epoch millis
)
