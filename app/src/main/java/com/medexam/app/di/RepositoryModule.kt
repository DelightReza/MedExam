package com.medexam.app.di

import com.medexam.app.data.local.repository.*
import com.medexam.app.domain.repository.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideQuestionRepository(
        impl: QuestionRepositoryImpl
    ): QuestionRepository = impl

    @Provides
    @Singleton
    fun providePracticeRepository(
        impl: PracticeRepositoryImpl
    ): PracticeRepository = impl

    @Provides
    @Singleton
    fun provideProgressRepository(
        impl: ProgressRepositoryImpl
    ): ProgressRepository = impl

    @Provides
    @Singleton
    fun provideMockTestRepository(
        impl: MockTestRepositoryImpl
    ): MockTestRepository = impl

    @Provides
    @Singleton
    fun provideSettingsRepository(
        impl: SettingsRepositoryImpl
    ): SettingsRepository = impl
}