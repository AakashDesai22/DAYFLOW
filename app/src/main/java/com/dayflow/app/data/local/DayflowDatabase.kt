package com.dayflow.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.dayflow.app.data.local.dao.CategoryDao
import com.dayflow.app.data.local.dao.FocusSessionDao
import com.dayflow.app.data.local.dao.NoteDao
import com.dayflow.app.data.local.dao.ReminderDao
import com.dayflow.app.data.local.dao.SubtaskDao
import com.dayflow.app.data.local.dao.TaskDao
import com.dayflow.app.data.local.entity.CategoryEntity
import com.dayflow.app.data.local.entity.FocusSessionEntity
import com.dayflow.app.data.local.entity.NoteEntity
import com.dayflow.app.data.local.entity.ReminderEntity
import com.dayflow.app.data.local.entity.SubtaskEntity
import com.dayflow.app.data.local.entity.TaskEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [
        TaskEntity::class,
        CategoryEntity::class,
        SubtaskEntity::class,
        ReminderEntity::class,
        NoteEntity::class,
        FocusSessionEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class DayflowDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun categoryDao(): CategoryDao
    abstract fun subtaskDao(): SubtaskDao
    abstract fun reminderDao(): ReminderDao
    abstract fun noteDao(): NoteDao
    abstract fun focusSessionDao(): FocusSessionDao

    companion object {
        const val DATABASE_NAME = "dayflow_db"

        val defaultCategories: List<CategoryEntity> = listOf(
            CategoryEntity(id = 1L, name = "Personal", colorHex = 0xFF83A9D5L, iconName = "person", isDefault = true),
            CategoryEntity(id = 2L, name = "College", colorHex = 0xFF7E74B8L, iconName = "school", isDefault = true),
            CategoryEntity(id = 3L, name = "Work", colorHex = 0xFF202A44L, iconName = "work", isDefault = true),
            CategoryEntity(id = 4L, name = "Projects", colorHex = 0xFF86A995L, iconName = "folder", isDefault = true),
            CategoryEntity(id = 5L, name = "Health & Fitness", colorHex = 0xFF63B58AL, iconName = "fitness", isDefault = true),
            CategoryEntity(id = 6L, name = "Shopping", colorHex = 0xFFE8AF58L, iconName = "shopping", isDefault = true),
            CategoryEntity(id = 7L, name = "Other", colorHex = 0xFF8A94A6L, iconName = "label", isDefault = true)
        )

        fun build(context: Context): DayflowDatabase {
            lateinit var instance: DayflowDatabase
            instance = Room.databaseBuilder(
                context.applicationContext,
                DayflowDatabase::class.java,
                DATABASE_NAME
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                            instance.categoryDao().insertCategories(defaultCategories)
                        }
                    }
                })
                .build()
            return instance
        }
    }
}
