package io.reader.messages.ui.messages

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.reader.messages.SmsReaderApp
import io.reader.messages.data.repository.SmsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Connects the screen to the [SmsRepository].
 * The screen only reads [uiState] and reports events back through the public functions.
 */
class MessagesViewModel(private val repository: SmsRepository) : ViewModel() {

    private val hasSmsPermission = MutableStateFlow(false)
    private var inboxWatcher: Job? = null

    val uiState: StateFlow<MessagesUiState> =
        combine(hasSmsPermission, repository.messages) { granted, messages ->
            MessagesUiState(hasSmsPermission = granted, messages = messages)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MessagesUiState(),
        )

    /** Called whenever the screen learns whether the SMS permission is granted. */
    fun onPermissionChecked(granted: Boolean) {
        hasSmsPermission.value = granted
        if (granted) {
            viewModelScope.launch { repository.loadInbox() }
            watchInbox()
        }
    }

    /** Reloads the list whenever the phone's messages change, e.g. when a chat message arrives. */
    private fun watchInbox() {
        if (inboxWatcher != null) return // already watching

        inboxWatcher = viewModelScope.launch {
            repository.inboxChanges().collect { repository.loadInbox() }
        }
    }

    companion object {
        /** Builds the ViewModel with the app-wide repository. */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SmsReaderApp
                MessagesViewModel(app.smsRepository)
            }
        }
    }
}
