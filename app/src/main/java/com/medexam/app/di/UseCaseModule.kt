package com.medexam.app.di

import com.medexam.app.domain.usecase.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object UseCaseModule {

    // Question Use Cases
    @Provides
    @Singleton
    fun provideGetQuestionsUseCase(repo: QuestionRepository): GetQuestionsUseCase =
        GetQuestionsUseCase(repo)

    @Provides
    @Singleton
    fun provideGetQuestionCountUseCase(repo: QuestionRepository): GetQuestionCountUseCase =
        GetQuestionCountUseCase(repo)

    @Provides
    @Singleton
    fun provideGetRandomQuestionsUseCase(repo: QuestionRepository): GetRandomQuestionsUseCase =
        GetRandomQuestionsUseCase(repo)

    @Provides
    @Singleton
    fun provideSearchQuestionsUseCase(repo: QuestionRepository): SearchQuestionsUseCase =
        SearchQuestionsUseCase(repo)

    @Provides
    @Singleton
    fun provideGetQuestionUseCase(repo: QuestionRepository): GetQuestionUseCase =
        GetQuestionUseCase(repo)

    @Provides
    @Singleton
    fun provideGetQuestionsByIdsUseCase(repo: QuestionRepository): GetQuestionsByIdsUseCase =
        GetQuestionsByIdsUseCase(repo)

    @Provides
    @Singleton
    fun provideToggleBookmarkUseCase(repo: QuestionRepository): ToggleBookmarkUseCase =
        ToggleBookmarkUseCase(repo)

    @Provides
    @Singleton
    fun provideIsBookmarkedUseCase(repo: QuestionRepository): IsBookmarkedUseCase =
        IsBookmarkedUseCase(repo)

    @Provides
    @Singleton
    fun provideGetBookmarkedQuestionsUseCase(repo: QuestionRepository): GetBookmarkedQuestionsUseCase =
        GetBookmarkedQuestionsUseCase(repo)

    @Provides
    @Singleton
    fun provideRecordAttemptUseCase(repo: QuestionRepository): RecordAttemptUseCase =
        RecordAttemptUseCase(repo)

    @Provides
    @Singleton
    fun provideGetExamsUseCase(repo: QuestionRepository): GetExamsUseCase =
        GetExamsUseCase(repo)

    @Provides
    @Singleton
    fun provideGetSubjectsUseCase(repo: QuestionRepository): GetSubjectsUseCase =
        GetSubjectsUseCase(repo)

    @Provides
    @Singleton
    fun provideGetTopicsUseCase(repo: QuestionRepository): GetTopicsUseCase =
        GetTopicsUseCase(repo)

    // Practice Use Cases
    @Provides
    @Singleton
    fun provideCreatePracticeSessionUseCase(
        practiceRepo: PracticeRepository,
        questionRepo: QuestionRepository
    ): CreatePracticeSessionUseCase = CreatePracticeSessionUseCase(practiceRepo, questionRepo)

    @Provides
    @Singleton
    fun provideGetPracticeSessionUseCase(repo: PracticeRepository): GetPracticeSessionUseCase =
        GetPracticeSessionUseCase(repo)

    @Provides
    @Singleton
    fun provideUpdatePracticeSessionUseCase(repo: PracticeRepository): UpdatePracticeSessionUseCase =
        UpdatePracticeSessionUseCase(repo)

    @Provides
    @Singleton
    fun provideSubmitAnswerUseCase(
        practiceRepo: PracticeRepository,
        questionRepo: QuestionRepository
    ): SubmitAnswerUseCase = SubmitAnswerUseCase(practiceRepo, questionRepo)

    @Provides
    @Singleton
    fun provideCompletePracticeSessionUseCase(repo: PracticeRepository): CompletePracticeSessionUseCase =
        CompletePracticeSessionUseCase(repo)

    @Provides
    @Singleton
    fun provideGetSessionResultUseCase(repo: PracticeRepository): GetSessionResultUseCase =
        GetSessionResultUseCase(repo)

    @Provides
    @Singleton
    fun provideGetRecentPracticeResultsUseCase(repo: PracticeRepository): GetRecentPracticeResultsUseCase =
        GetRecentPracticeResultsUseCase(repo)

    @Provides
    @Singleton
    fun provideGetPracticeResultsByModeUseCase(repo: PracticeRepository): GetPracticeResultsByModeUseCase =
        GetPracticeResultsByModeUseCase(repo)

    @Provides
    @Singleton
    fun provideDeletePracticeSessionUseCase(repo: PracticeRepository): DeletePracticeSessionUseCase =
        DeletePracticeSessionUseCase(repo)

    // Progress Use Cases
    @Provides
    @Singleton
    fun provideGetUserProgressUseCase(repo: ProgressRepository): GetUserProgressUseCase =
        GetUserProgressUseCase(repo)

    @Provides
    @Singleton
    fun provideGetSubjectProgressUseCase(repo: ProgressRepository): GetSubjectProgressUseCase =
        GetSubjectProgressUseCase(repo)

    @Provides
    @Singleton
    fun provideGetExamProgressUseCase(repo: ProgressRepository): GetExamProgressUseCase =
        GetExamProgressUseCase(repo)

    @Provides
    @Singleton
    fun provideGetDailyStatsUseCase(repo: ProgressRepository): GetDailyStatsUseCase =
        GetDailyStatsUseCase(repo)

    @Provides
    @Singleton
    fun provideRecordDailyActivityUseCase(repo: ProgressRepository): RecordDailyActivityUseCase =
        RecordDailyActivityUseCase(repo)

    @Provides
    @Singleton
    fun provideGetWeakAreasUseCase(repo: ProgressRepository): GetWeakAreasUseCase =
        GetWeakAreasUseCase(repo)

    @Provides
    @Singleton
    fun provideGetAchievementsUseCase(repo: ProgressRepository): GetAchievementsUseCase =
        GetAchievementsUseCase(repo)

    @Provides
    @Singleton
    fun provideGetStudyPlanUseCase(repo: ProgressRepository): GetStudyPlanUseCase =
        GetStudyPlanUseCase(repo)

    @Provides
    @Singleton
    fun provideSaveStudyPlanUseCase(repo: ProgressRepository): SaveStudyPlanUseCase =
        SaveStudyPlanUseCase(repo)

    @Provides
    @Singleton
    fun provideDeleteStudyPlanUseCase(repo: ProgressRepository): DeleteStudyPlanUseCase =
        DeleteStudyPlanUseCase(repo)

    // Mock Test Use Cases
    @Provides
    @Singleton
    fun provideGetMockTestsUseCase(repo: MockTestRepository): GetMockTestsUseCase =
        GetMockTestsUseCase(repo)

    @Provides
    @Singleton
    fun provideGetMockTestUseCase(repo: MockTestRepository): GetMockTestUseCase =
        GetMockTestUseCase(repo)

    @Provides
    @Singleton
    fun provideCreateMockTestAttemptUseCase(repo: MockTestRepository): CreateMockTestAttemptUseCase =
        CreateMockTestAttemptUseCase(repo)

    @Provides
    @Singleton
    fun provideGetMockTestAttemptUseCase(repo: MockTestRepository): GetMockTestAttemptUseCase =
        GetMockTestAttemptUseCase(repo)

    @Provides
    @Singleton
    fun provideSubmitMockTestAnswerUseCase(
        mockTestRepo: MockTestRepository,
        questionRepo: QuestionRepository
    ): SubmitMockTestAnswerUseCase = SubmitMockTestAnswerUseCase(mockTestRepo, questionRepo)

    @Provides
    @Singleton
    fun provideCompleteMockTestAttemptUseCase(repo: MockTestRepository): CompleteMockTestAttemptUseCase =
        CompleteMockTestAttemptUseCase(repo)

    @Provides
    @Singleton
    fun provideGetMockTestResultUseCase(repo: MockTestRepository): GetMockTestResultUseCase =
        GetMockTestResultUseCase(repo)

    @Provides
    @Singleton
    fun provideGetMockTestAttemptsUseCase(repo: MockTestRepository): GetMockTestAttemptsUseCase =
        GetMockTestAttemptsUseCase(repo)

    @Provides
    @Singleton
    fun provideGenerateCustomMockUseCase(repo: MockTestRepository): GenerateCustomMockUseCase =
        GenerateCustomMockUseCase(repo)

    @Provides
    @Singleton
    fun provideSaveMockTestUseCase(repo: MockTestRepository): SaveMockTestUseCase =
        SaveMockTestUseCase(repo)

    @Provides
    @Singleton
    fun provideDeleteMockTestUseCase(repo: MockTestRepository): DeleteMockTestUseCase =
        DeleteMockTestUseCase(repo)

    // Settings Use Cases
    @Provides
    @Singleton
    fun provideGetThemeModeUseCase(repo: SettingsRepository): GetThemeModeUseCase =
        GetThemeModeUseCase(repo)

    @Provides
    @Singleton
    fun provideSetThemeModeUseCase(repo: SettingsRepository): SetThemeModeUseCase =
        SetThemeModeUseCase(repo)

    @Provides
    @Singleton
    fun provideGetPracticeSettingsUseCase(repo: SettingsRepository): GetPracticeSettingsUseCase =
        GetPracticeSettingsUseCase(repo)

    @Provides
    @Singleton
    fun provideUpdatePracticeSettingsUseCase(repo: SettingsRepository): UpdatePracticeSettingsUseCase =
        UpdatePracticeSettingsUseCase(repo)

    @Provides
    @Singleton
    fun provideGetMockTestSettingsUseCase(repo: SettingsRepository): GetMockTestSettingsUseCase =
        GetMockTestSettingsUseCase(repo)

    @Provides
    @Singleton
    fun provideUpdateMockTestSettingsUseCase(repo: SettingsRepository): UpdateMockTestSettingsUseCase =
        UpdateMockTestSettingsUseCase(repo)

    @Provides
    @Singleton
    fun provideGetDisplaySettingsUseCase(repo: SettingsRepository): GetDisplaySettingsUseCase =
        GetDisplaySettingsUseCase(repo)

    @Provides
    @Singleton
    fun provideUpdateDisplaySettingsUseCase(repo: SettingsRepository): UpdateDisplaySettingsUseCase =
        UpdateDisplaySettingsUseCase(repo)

    @Provides
    @Singleton
    fun provideGetNotificationSettingsUseCase(repo: SettingsRepository): GetNotificationSettingsUseCase =
        GetNotificationSettingsUseCase(repo)

    @Provides
    @Singleton
    fun provideUpdateNotificationSettingsUseCase(repo: SettingsRepository): UpdateNotificationSettingsUseCase =
        UpdateNotificationSettingsUseCase(repo)

    @Provides
    @Singleton
    fun provideGetPrivacySettingsUseCase(repo: SettingsRepository): GetPrivacySettingsUseCase =
        GetPrivacySettingsUseCase(repo)

    @Provides
    @Singleton
    fun provideUpdatePrivacySettingsUseCase(repo: SettingsRepository): UpdatePrivacySettingsUseCase =
        UpdatePrivacySettingsUseCase(repo)

    @Provides
    @Singleton
    fun provideExportDataUseCase(repo: SettingsRepository): ExportDataUseCase =
        ExportDataUseCase(repo)

    @Provides
    @Singleton
    fun provideImportDataUseCase(repo: SettingsRepository): ImportDataUseCase =
        ImportDataUseCase(repo)

    @Provides
    @Singleton
    fun provideClearAllDataUseCase(repo: SettingsRepository): ClearAllDataUseCase =
        ClearAllDataUseCase(repo)
}