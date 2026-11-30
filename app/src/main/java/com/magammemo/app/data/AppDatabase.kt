package com.magammemo.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.time.LocalTime
import java.time.ZonedDateTime
import org.json.JSONArray

@Database(entities = [Task::class], version = 1, exportSchema = true)
@TypeConverters(TaskConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun tasks(): TaskDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "magam-memo.db")
                .addMigrations(*MIGRATIONS)
                .addCallback(object : Callback() {
                    // Database creation and sample inserts share the creation transaction.
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        val now = ZonedDateTime.now()
                        val today = now.toLocalDate()
                        // PRD 시연 순서와 맞춘 예시: 오늘 마감(PDF만, 1시간 전 알림) / 이틀 뒤 / 기한 미정
                        val examples = listOf(
                            Example(
                                "창직 기말 PRD", today.atTime(23, 59).atZone(now.zone),
                                listOf("PDF만", "LMS 제출"), listOf(60),
                            ),
                            Example(
                                "전공 발표 자료", today.plusDays(2).atTime(LocalTime.of(18, 0)).atZone(now.zone),
                                listOf("파일명 학번_이름"), emptyList(),
                            ),
                            Example("팀 프로젝트 자료 조사", null, listOf("팀 카톡 공지 확인"), emptyList()),
                        )
                        val converters = TaskConverters()
                        for (example in examples) {
                            db.execSQL(
                                """INSERT INTO tasks
                                    (title, dueAt, conditions, extraReminders, isDone, doneAt, createdAt)
                                    VALUES (?, ?, ?, ?, 0, NULL, ?)""".trimIndent(),
                                arrayOf(
                                    example.title,
                                    example.due?.toInstant()?.toEpochMilli(),
                                    converters.encodeConditions(example.conditions),
                                    converters.encodeReminders(example.reminders),
                                    now.toInstant().toEpochMilli(),
                                ),
                            )
                        }
                    }
                })
                .build()
    }
}

/**
 * 버전 간 마이그레이션. 엔티티를 바꿀 때 version 을 올리고 여기에 Migration(이전, 다음)을 더한다.
 * 빠뜨리면 기존 사용자의 앱이 시작할 때 종료되므로 destructive fallback 은 쓰지 않는다.
 */
internal val MIGRATIONS: Array<Migration> = arrayOf()

private class Example(
    val title: String,
    val due: ZonedDateTime?,
    val conditions: List<String>,
    val reminders: List<Int>,
)

class TaskConverters {
    @TypeConverter
    fun encodeConditions(values: List<String>): String = JSONArray(values).toString()

    @TypeConverter
    fun decodeConditions(value: String): List<String> = JSONArray(value).let { array ->
        List(array.length()) { array.getString(it) }
    }

    @TypeConverter
    fun encodeReminders(values: List<Int>): String = JSONArray(values).toString()

    @TypeConverter
    fun decodeReminders(value: String): List<Int> = JSONArray(value).let { array ->
        List(array.length()) { array.getInt(it) }
    }
}
