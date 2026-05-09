package com.kajian.transcriber.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [SessionEntity::class, SegmentEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class KajianDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao
    abstract fun segmentDao(): SegmentDao
}
