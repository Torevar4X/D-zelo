package com.zelloD.data

import kotlinx.coroutines.flow.Flow

class DownloadRepository(private val downloadDao: DownloadDao) {
    val allDownloads: Flow<List<DownloadItem>> = downloadDao.getAllDownloads()

    suspend fun getDownloadById(id: Int): DownloadItem? = downloadDao.getDownloadById(id)

    suspend fun insertOrUpdate(item: DownloadItem): Long {
        return downloadDao.insertOrUpdate(item)
    }

    suspend fun update(item: DownloadItem) {
        downloadDao.update(item)
    }

    suspend fun deleteById(id: Int) {
        downloadDao.deleteById(id)
    }

    suspend fun clearHistory() {
        downloadDao.clearAllHistory()
    }
}
