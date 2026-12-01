package com.magammemo.app.quickadd

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.magammemo.app.data.TaskRepository
import com.magammemo.app.magamApp
import com.magammemo.app.ui.editor.EditorSheet
import com.magammemo.app.ui.editor.EditorViewModel
import com.magammemo.app.ui.theme.MagamMemoTheme

/**
 * 잠금화면에서 잠금을 풀지 않고 새 과제만 적는 창.
 * 상시 알림의 "과제 추가", 빠른 설정 타일, 삼성 잠금화면 바로가기("과제 추가" 아이콘)가 이 화면을 연다.
 * 새 과제 입력창만 보여 주고, 목록이나 다른 과제 내용은 보여 주지 않는다.
 */
class QuickAddActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.WHITE, Color.WHITE),
        )
        setContent {
            MagamMemoTheme {
                QuickAddEditor(magamApp.repository, onSaved = ::saved, onClosed = ::finish)
            }
        }
    }

    private fun saved() {
        Toast.makeText(this, "과제를 저장했습니다", Toast.LENGTH_SHORT).show()
        finish()
    }
}

@Composable
private fun QuickAddEditor(repository: TaskRepository, onSaved: () -> Unit, onClosed: () -> Unit) {
    val factory = remember(repository) { viewModelFactory { initializer { EditorViewModel(repository) } } }
    val editor: EditorViewModel = viewModel(factory = factory)
    val state by editor.state.collectAsStateWithLifecycle()
    var opened by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { editor.open(null) }
    LaunchedEffect(state == null) {
        // 입력창이 한 번 열린 뒤 닫히면(닫기·쓸어내리기) 창을 끝낸다.
        if (state != null) opened = true else if (opened) onClosed()
    }

    state?.let { current ->
        EditorSheet(
            state = current,
            onDismiss = editor::close,
            onRequestClose = editor::requestClose,
            onKeepEditing = editor::keepEditing,
            onTitle = editor::title,
            onQuickDate = editor::quickDate,
            onPicker = editor::pick,
            onDate = editor::date,
            onTime = editor::time,
            onClearDue = editor::clearDue,
            onToggleCondition = editor::toggleCondition,
            onConditionInput = editor::conditionInput,
            onAddCondition = editor::addCondition,
            onToggleReminder = editor::toggleReminder,
            onReminderAmount = editor::reminderAmount,
            onReminderUnit = editor::reminderUnit,
            onAddReminder = editor::addReminder,
            onSave = { editor.save(onSaved) },
            onSavePast = { editor.save(onSaved, allowPast = true) },
            onDelete = {},
        )
    }
}
