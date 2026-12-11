package com.dayflow.app.data.repository

import com.dayflow.app.data.local.DayflowDatabase
import com.dayflow.app.data.local.dao.CategoryDao
import com.dayflow.app.data.local.entity.CategoryEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CategoryRepository @Inject constructor(
    private val categoryDao: CategoryDao
) {
    fun observeAllCategories(): Flow<List<CategoryEntity>> = categoryDao.observeAllCategories()

    suspend fun getAllCategories(): List<CategoryEntity> {
        ensureDefaultCategories()
        return categoryDao.getAllCategories()
    }

    suspend fun ensureDefaultCategories() {
        if (categoryDao.getCategoryCount() == 0) {
            categoryDao.insertCategories(DayflowDatabase.defaultCategories)
        }
    }

    suspend fun insertCategory(category: CategoryEntity): Long = categoryDao.insertCategory(category)
}
