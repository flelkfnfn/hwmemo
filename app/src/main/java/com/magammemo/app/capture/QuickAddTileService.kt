package com.magammemo.app.capture

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.magammemo.app.TaskLinks

/** 상단바를 내려서 보이는 빠른 설정에 "과제 추가" 타일을 둔다. 누르면 새 과제 입력창이 열린다. */
class QuickAddTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        qsTile?.let {
            it.state = Tile.STATE_INACTIVE
            it.updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        // 잠금 상태에서는 잠금을 푼 뒤에 연다.
        if (isLocked) unlockAndRun { openEditor() } else openEditor()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun openEditor() {
        val intent = TaskLinks.intent(this).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(
                PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT),
            )
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
