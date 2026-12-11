package com.dayflow.app.di

import android.content.Context
import com.dayflow.app.data.local.DayflowDatabase
import com.dayflow.app.data.local.dao.CategoryDao
import com.dayflow.app.data.local.dao.FocusSessionDao
import com.dayflow.app.data.local.dao.NoteDao
import com.dayflow.app.data.local.dao.ReminderDao
import com.dayflow.app.data.local.dao.SubtaskDao
import com.dayflow.app.data.local.dao.TaskDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): DayflowDatabase =
        DayflowDatabase.build(context)

    @Provides
    fun provideTaskDao(db: DayflowDatabase): TaskDao = db.taskDao()

    @Provides
    fun provideCategoryDao(db: DayflowDatabase): CategoryDao = db.categoryDao()

    @Provides
    fun provideSubtaskDao(db: DayflowDatabase): SubtaskDao = db.subtaskDao()

    @Provides
    fun provideReminderDao(db: DayflowDatabase): ReminderDao = db.reminderDao()

    @Provides
    fun provideNoteDao(db: DayflowDatabase): NoteDao = db.noteDao()

    @Provides
    fun provideFocusSessionDao(db: DayflowDatabase): FocusSessionDao = db.focusSessionDao()
}
