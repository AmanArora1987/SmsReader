package io.reader.messages.ui.messages

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/** The runtime permissions the app asks for, and helpers to check them. */
object SmsPermissions {

    /** Without these the app cannot show any messages. */
    val REQUIRED = arrayOf(
        Manifest.permission.RECEIVE_SMS,
        Manifest.permission.READ_SMS,
    )

    /**
     * [REQUIRED] plus the notification permission, which only exists on Android 13+.
     * Notifications are optional: the message list works without them.
     */
    private val ALL: Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            REQUIRED + Manifest.permission.POST_NOTIFICATIONS
        } else {
            REQUIRED
        }

    /** True when the app can read and receive SMS. */
    fun areGranted(context: Context): Boolean =
        REQUIRED.all { permission -> isGranted(context, permission) }

    /** The permissions still to ask the user for. */
    fun missing(context: Context): Array<String> =
        ALL.filterNot { permission -> isGranted(context, permission) }.toTypedArray()

    private fun isGranted(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}
