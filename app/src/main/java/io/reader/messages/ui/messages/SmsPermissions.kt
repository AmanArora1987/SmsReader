package io.reader.messages.ui.messages

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

/** The runtime permissions the app needs, and a helper to check them. */
object SmsPermissions {

    val REQUIRED = arrayOf(
        Manifest.permission.RECEIVE_SMS,
        Manifest.permission.READ_SMS,
    )

    fun areGranted(context: Context): Boolean =
        REQUIRED.all { permission ->
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }
}
