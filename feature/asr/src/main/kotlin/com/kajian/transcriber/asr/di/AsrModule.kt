package com.kajian.transcriber.asr.di

import com.kajian.transcriber.asr.AsrEngine
import com.kajian.transcriber.asr.cloud.WhisperCloudEngine
import com.kajian.transcriber.asr.whisper.WhisperCppEngine
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * The active engine is currently fixed to on-device whisper.cpp.
 * Cloud mode is wired through [WhisperCloudEngine] but routing based
 * on the user preference is intentionally done at call time by an
 * upstream selector to avoid recreating Hilt graphs on toggle.
 */
@Module
@InstallIn(SingletonComponent::class)
object AsrModule {
    @Provides @Singleton
    fun provideAsrEngine(
        local: WhisperCppEngine,
    ): AsrEngine = local

    @Provides @Singleton
    fun provideCloudKeyProvider(): WhisperCloudEngine.ApiKeyProvider =
        WhisperCloudEngine.ApiKeyProvider { "" } // overridden in app module if cloud mode is enabled
}
