package com.kajian.transcriber.core.data.di

import android.content.Context
import androidx.room.Room
import com.kajian.transcriber.core.data.db.KajianDatabase
import com.kajian.transcriber.core.data.db.SegmentDao
import com.kajian.transcriber.core.data.db.SessionDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext ctx: Context): KajianDatabase =
        Room.databaseBuilder(ctx, KajianDatabase::class.java, "kajian.db").build()

    @Provides fun provideSessionDao(db: KajianDatabase): SessionDao = db.sessionDao()
    @Provides fun provideSegmentDao(db: KajianDatabase): SegmentDao = db.segmentDao()
}
