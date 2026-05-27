package com.example.data

import kotlinx.coroutines.flow.Flow

class ContentRepository(private val dao: ContentDao) {
    val allItems: Flow<List<ContentItem>> = dao.getAllItemsFlow()
    val dailyAnalytics: Flow<List<DailyAnalytics>> = dao.getDailyAnalyticsFlow()

    suspend fun getItemById(id: Int): ContentItem? {
        return dao.getItemById(id)
    }

    suspend fun insert(item: ContentItem): Long {
        return dao.insertItem(item)
    }

    suspend fun update(item: ContentItem) {
        dao.updateItem(item)
    }

    suspend fun delete(item: ContentItem) {
        dao.deleteItem(item)
    }

    suspend fun deleteById(id: Int) {
        dao.deleteItemById(id)
    }

    suspend fun insertAnalytics(analytics: DailyAnalytics) {
        dao.insertDailyAnalytics(analytics)
    }
}
