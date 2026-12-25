package io.reader.messages.ui.messages

import io.reader.messages.data.model.SmsMessage

/** Everything the messages screen needs to draw itself. */
data class MessagesUiState(
    val hasSmsPermission: Boolean = false,
    val messages: List<SmsMessage> = emptyList(),
)
