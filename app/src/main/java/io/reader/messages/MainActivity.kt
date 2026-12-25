package io.reader.messages

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.reader.messages.ui.messages.MessagesRoute
import io.reader.messages.ui.theme.SmsReaderTheme

/** The only screen host. All UI lives in [MessagesRoute]. */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SmsReaderTheme {
                MessagesRoute()
            }
        }
    }
}
