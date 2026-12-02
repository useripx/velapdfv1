package com.njagakneai.velapdf.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.njagakneai.velapdf.data.model.AnalysisHistoryEntity
import com.njagakneai.velapdf.data.model.AnalysisHistoryFtsEntity
import com.njagakneai.velapdf.data.model.HistoryEntity

@Database(
    entities = [HistoryEntity::class, AnalysisHistoryEntity::class, AnalysisHistoryFtsEntity::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao
    abstract fun analysisHistoryDao(): AnalysisHistoryDao
}
