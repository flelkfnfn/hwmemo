package com.magammemo.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val dueAt: Long? = null,
    val conditions: List<String> = emptyList(),
    val extraReminders: List<Int> = emptyList(),
    val isDone: Boolean = false,
    val doneAt: Long? = null,
    val createdAt: Long,
)
