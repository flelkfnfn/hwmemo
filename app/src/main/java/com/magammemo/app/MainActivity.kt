package com.magammemo.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.magammemo.app.ui.alerts.AlertPermissions
import com.magammemo.app.ui.navigation.AppNavHost
import com.magammemo.app.ui.theme.MagamMemoTheme

class MainActivity : ComponentActivity() {
    private var editorRequest by mutableStateOf<EditorRequest?>(null)
    private var permissions by mutableStateOf(AlertPermissions())
    private var exactAlarmPrompt by mutableStateOf(false)
    private val notifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        refreshPermissions()
        promptExactAlarmOnce()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        takeEditorRequest(intent)
        magamApp.ensureScheduled()
        refreshPermissions()
        setContent {
            MagamMemoTheme {
                AppNavHost(
                    repository = magamApp.repository,
                    editorRequest = editorRequest,
                    permissions = permissions,
                    onRequestHandled = { editorRequest = null },
                    onTaskSaved = ::requestPermissionsOnce,
                    exactAlarmPrompt = exactAlarmPrompt,
                    onExactAlarmPrompt = { allow ->
                        exactAlarmPrompt = false
                        if (allow) fixExactAlarm()
                    },
                    onFixNotifications = ::fixNotifications,
                    onFixExactAlarm = ::fixExactAlarm,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // 설정 화면에서 돌아왔을 때 바뀐 권한을 반영한다.
        refreshPermissions()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        takeEditorRequest(intent)
    }

    private fun takeEditorRequest(intent: Intent) {
        val uri = intent.data ?: return
        if (intent.action != Intent.ACTION_VIEW || uri.scheme != TaskLinks.SCHEME || uri.host != TaskLinks.HOST) return
        val path = uri.pathSegments.singleOrNull() ?: return
        val id = if (path == TaskLinks.ADD) {
            null
        } else {
            path.toLongOrNull()?.takeIf { it > 0 } ?: return
        }
        editorRequest = EditorRequest(id)
        setIntent(Intent(this, MainActivity::class.java))
    }

    private fun refreshPermissions() {
        permissions = AlertPermissions(
            notifications = NotificationManagerCompat.from(this).areNotificationsEnabled(),
            exactAlarm = magamApp.alarms.canScheduleExact(),
        )
    }

    /** 첫 저장 때 알림 권한을 묻고, 이어서 정확한 알림 권한을 한 번 안내한다. */
    private fun requestPermissionsOnce() {
        val preferences = getSharedPreferences("permissions", MODE_PRIVATE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !preferences.getBoolean(NOTIFICATION_ASKED, false)
        ) {
            preferences.edit().putBoolean(NOTIFICATION_ASKED, true).apply()
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                // 결과 콜백에서 정확한 알림 안내로 이어진다.
                notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        promptExactAlarmOnce()
    }

    /** Android 14부터 정확한 알림 권한이 기본으로 꺼져 있어 첫 저장 뒤 한 번 안내한다. */
    private fun promptExactAlarmOnce() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || magamApp.alarms.canScheduleExact()) return
        val preferences = getSharedPreferences("permissions", MODE_PRIVATE)
        if (preferences.getBoolean(EXACT_ALARM_ASKED, false)) return
        preferences.edit().putBoolean(EXACT_ALARM_ASKED, true).apply()
        exactAlarmPrompt = true
    }

    private fun fixNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            val preferences = getSharedPreferences("permissions", MODE_PRIVATE)
            val asked = preferences.getBoolean(NOTIFICATION_ASKED, false)
            // 아직 묻지 않았거나 다시 물을 수 있으면 시스템 권한 창을 띄운다.
            if (!asked || shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                preferences.edit().putBoolean(NOTIFICATION_ASKED, true).apply()
                notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
        )
    }

    private fun fixExactAlarm() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
    }

    private companion object {
        const val NOTIFICATION_ASKED = "notification_requested"
        const val EXACT_ALARM_ASKED = "exact_alarm_requested"
    }
}

class EditorRequest(val taskId: Long?)
