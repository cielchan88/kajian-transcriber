package com.kajian.transcriber.recorder.di

import com.kajian.transcriber.recorder.EnergyVad
import com.kajian.transcriber.recorder.VoiceActivityDetector
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RecorderModule {
    @Binds @Singleton
    abstract fun bindVad(impl: EnergyVad): VoiceActivityDetector
}
