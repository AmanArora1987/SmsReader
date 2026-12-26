package io.reader.messages.ui.messages

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.reader.messages.R
import io.reader.messages.data.model.SmsMessage
import io.reader.messages.ui.theme.SmsReaderTheme

/**
 * Stateful entry point: owns the ViewModel and the permission request,
 * then passes plain data down to [MessagesScreen].
 */
@Composable
fun MessagesRoute(
    viewModel: MessagesViewModel = viewModel(factory = MessagesViewModel.Factory),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        // Only SMS access decides what the screen shows; notifications are optional.
        viewModel.onPermissionChecked(granted = SmsPermissions.areGranted(context))
    }

    // Ask for whatever is still missing (SMS access, notifications) when the screen is first shown.
    LaunchedEffect(Unit) {
        val missing = SmsPermissions.missing(context)
        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing)
        }
    }

    // Re-check every time the app comes to the foreground
    // (e.g. after the user changed the permission in system settings).
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onPermissionChecked(granted = SmsPermissions.areGranted(context))
    }

    MessagesScreen(
        uiState = uiState,
        onAllowClick = { permissionLauncher.launch(SmsPermissions.missing(context)) },
        onOpenSettingsClick = { openAppSettings(context) },
    )
}

/** Stateless screen: draws whatever [uiState] says. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessagesScreen(
    uiState: MessagesUiState,
    onAllowClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name)) }) },
    ) { innerPadding ->
        when {
            !uiState.hasSmsPermission -> PermissionRequest(
                onAllowClick = onAllowClick,
                onOpenSettingsClick = onOpenSettingsClick,
                modifier = Modifier.padding(innerPadding),
            )

            uiState.messages.isEmpty() -> EmptyInbox(
                modifier = Modifier.padding(innerPadding),
            )

            else -> MessageList(
                messages = uiState.messages,
                contentPadding = innerPadding,
            )
        }
    }
}

@Composable
private fun MessageList(
    messages: List<SmsMessage>,
    contentPadding: PaddingValues,
) {
    val listState = rememberLazyListState()

    // Jump to the top whenever a new message arrives so it is visible right away.
    LaunchedEffect(messages.firstOrNull()) {
        listState.animateScrollToItem(0)
    }

    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        modifier = Modifier.fillMaxSize(),
    ) {
        items(messages) { message ->
            MessageItem(message)
        }
    }
}

@Composable
private fun PermissionRequest(
    onAllowClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CenteredColumn(modifier) {
        Text(
            text = stringResource(R.string.permission_explanation),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onAllowClick) {
            Text(stringResource(R.string.permission_allow))
        }
        TextButton(onClick = onOpenSettingsClick) {
            Text(stringResource(R.string.permission_open_settings))
        }
    }
}

@Composable
private fun EmptyInbox(modifier: Modifier = Modifier) {
    CenteredColumn(modifier) {
        Text(
            text = stringResource(R.string.empty_inbox),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CenteredColumn(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        content()
    }
}

/** Opens this app's page in system settings, where a denied permission can be turned on. */
private fun openAppSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
    )
    context.startActivity(intent)
}

@Preview(showBackground = true)
@Composable
private fun MessagesScreenPreview() {
    SmsReaderTheme {
        MessagesScreen(
            uiState = MessagesUiState(
                hasSmsPermission = true,
                messages = listOf(
                    SmsMessage("+1 555 0100", "Your code is 482913", System.currentTimeMillis()),
                    SmsMessage("Alex", "Running 10 minutes late, see you soon!", System.currentTimeMillis()),
                ),
            ),
            onAllowClick = {},
            onOpenSettingsClick = {},
        )
    }
}
