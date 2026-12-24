package com.example.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.R
import com.example.reminders.PhoneNotifications
import com.example.reminders.PhoneRuntime

@Composable
internal fun ReminderSettings(compact: Boolean = false) {
    val context = LocalContext.current
    val phone = remember(context) { PhoneNotifications(context) }
    var access by remember { mutableStateOf(phone.access()) }
    var failed by remember { mutableStateOf(false) }
    var asked by remember { mutableStateOf(false) }
    fun refresh() {
        access = phone.access()
        failed = false
        PhoneRuntime.request()
    }
    LifecycleResumeEffect(phone) {
        refresh()
        onPauseOrDispose { }
    }
    val prompt = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        asked = true
        refresh()
    }
    fun settings(exact: Boolean) {
        val app = "package:${context.packageName}".toUri()
        val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, app)
        val action = when {
            exact && Build.VERSION.SDK_INT >= 31 -> Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, app)
            Build.VERSION.SDK_INT >= 26 -> Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            else -> fallback
        }
        failed = runCatching { context.startActivity(action) }.recoverCatching {
            context.startActivity(fallback)
        }.isFailure
    }
    if (!compact) Text(stringResource(R.string.reminder_channel), style = MaterialTheme.typography.titleSmall)
    if (!access.enabled) {
        val request = Build.VERSION.SDK_INT >= 33 && !asked
        Text(stringResource(R.string.reminder_permission_help), style = MaterialTheme.typography.bodySmall)
        TodoTextButton(onClick = {
            if (Build.VERSION.SDK_INT >= 33 && request) prompt.launch(Manifest.permission.POST_NOTIFICATIONS)
            else settings(false)
        }) { Text(stringResource(if (request) R.string.reminder_permission else R.string.reminder_settings)) }
    } else {
        if (!access.exact) {
            Text(stringResource(R.string.reminder_approximate), style = MaterialTheme.typography.bodySmall)
            TodoTextButton(onClick = { settings(true) }) { Text(stringResource(R.string.reminder_enable_exact)) }
        } else if (!compact) {
            Text(stringResource(R.string.reminder_precise), style = MaterialTheme.typography.bodySmall)
        }
        if (!compact) TodoOutlinedButton(
            onClick = { failed = !phone.post(test = true) }, modifier = Modifier.fillMaxWidth()
        ) { Text(stringResource(R.string.reminder_test)) }
    }
    if (failed) Text(stringResource(R.string.reminder_test_failed), color = MaterialTheme.colorScheme.error)
}
