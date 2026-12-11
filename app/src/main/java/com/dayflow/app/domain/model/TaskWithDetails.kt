package com.dayflow.app.domain.model

import androidx.room.Embedded
import androidx.room.Relation
import com.dayflow.app.data.local.entity.CategoryEntity
import com.dayflow.app.data.local.entity.NoteEntity
import com.dayflow.app.data.local.entity.ReminderEntity
import com.dayflow.app.data.local.entity.SubtaskEntity
import com.dayflow.app.data.local.entity.TaskEntity

data class TaskWithDetails(
    @Embedded val task: TaskEntity,
    @Relation(
        parentColumn = "categoryId",
        entityColumn = "id"
    )
    val category: CategoryEntity?,
    @Relation(
        parentColumn = "id",
        entityColumn = "taskId"
    )
    val subtasks: List<SubtaskEntity> = emptyList(),
    @Relation(
        parentColumn = "id",
        entityColumn = "taskId"
    )
    val reminders: List<ReminderEntity> = emptyList(),
    @Relation(
        parentColumn = "id",
        entityColumn = "linkedTaskId"
    )
    val linkedNotes: List<NoteEntity> = emptyList()
)
