package com.dayflow.app.data.repository

import com.dayflow.app.data.local.dao.NoteDao
import com.dayflow.app.data.local.entity.NoteEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NoteRepository @Inject constructor(
    private val noteDao: NoteDao
) {
    fun observeAllNotes(): Flow<List<NoteEntity>> = noteDao.observeAllNotes()

    fun observeRecentNotes(limit: Int = 5): Flow<List<NoteEntity>> = noteDao.observeRecentNotes(limit)

    fun observeNoteById(noteId: Long): Flow<NoteEntity?> = noteDao.observeNoteById(noteId)

    suspend fun getNoteById(noteId: Long): NoteEntity? = noteDao.getNoteById(noteId)

    suspend fun saveNote(note: NoteEntity): Long {
        val now = System.currentTimeMillis()
        val normalized = note.copy(
            title = note.title.trim(),
            content = note.content,
            category = note.category.ifBlank { "General" }.trim(),
            tags = note.tags.trim(),
            createdAt = if (note.id == 0L) now else note.createdAt,
            updatedAt = now
        )
        return if (normalized.id == 0L) {
            noteDao.insertNote(normalized)
        } else {
            noteDao.updateNote(normalized)
            normalized.id
        }
    }

    suspend fun togglePin(noteId: Long) {
        val note = noteDao.getNoteById(noteId) ?: return
        noteDao.updateNote(note.copy(isPinned = !note.isPinned, updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteNote(noteId: Long) {
        noteDao.deleteNoteById(noteId)
    }
}
