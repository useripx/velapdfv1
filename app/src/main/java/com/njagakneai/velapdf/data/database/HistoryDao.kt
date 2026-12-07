package com.njagakneai.velapdf.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.njagakneai.velapdf.data.model.HistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(historyEntity: HistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistoryReturningId(historyEntity: HistoryEntity): Long

    @Query("SELECT * FROM history_table ORDER BY timestamp DESC")
    fun getAllHistory(): Flow<List<HistoryEntity>>

    @Query("UPDATE history_table SET fileName = :newFileName, filePath = :newFilePath WHERE id = :id")
    suspend fun updateHistoryNameAndPath(id: Int, newFileName: String, newFilePath: String)

    @Query("DELETE FROM history_table WHERE id = :id")
    suspend fun deleteHistoryById(id: Int)
    
    @Query("DELETE FROM history_table")
    suspend fun deleteAllHistory()
}
