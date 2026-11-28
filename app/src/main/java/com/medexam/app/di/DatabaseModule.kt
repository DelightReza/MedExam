package com.medexam.app.di

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.medexam.app.data.local.converter.Converters
import com.medexam.app.data.local.dao.*
import com.medexam.app.data.local.entity.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Database(
    entities = [
        QuestionEntity::class,
        SubjectEntity::class,
        ExamEntity::class,
        PracticeSessionEntity::class,
        SessionResultEntity::class,
        UserProgressEntity::class,
        SubjectProgressEntity::class,
        TopicProgressEntity::class,
        ExamProgressEntity::class,
        DailyStatEntity::class,
        AchievementEntity::class,
        WeakAreaEntity::class,
        StudyPlanEntity::class,
        MockTestEntity::class,
        MockTestAttemptEntity::class,
        MockTestResultEntity::class,
        TimeAnalysisEntity::class,
        MockTestConfigEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class MedExamDatabase : RoomDatabase() {
    abstract fun questionDao(): QuestionDao
    abstract fun subjectDao(): SubjectDao
    abstract fun examDao(): ExamDao
    abstract fun practiceSessionDao(): PracticeSessionDao
    abstract fun sessionResultDao(): SessionResultDao
    abstract fun progressDao(): ProgressDao
    abstract fun mockTestDao(): MockTestDao
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@dagger.hilt.android.qualifiers.ApplicationContext context: Context): MedExamDatabase {
        return Room.databaseBuilder(
            context,
            MedExamDatabase::class.java,
            "medexam.db"
        )
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    fun provideQuestionDao(database: MedExamDatabase): QuestionDao = database.questionDao()

    @Provides
    fun provideSubjectDao(database: MedExamDatabase): SubjectDao = database.subjectDao()

    @Provides
    fun provideExamDao(database: MedExamDatabase): ExamDao = database.examDao()

    @Provides
    fun providePracticeSessionDao(database: MedExamDatabase): PracticeSessionDao = database.practiceSessionDao()

    @Provides
    fun provideSessionResultDao(database: MedExamDatabase): SessionResultDao = database.sessionResultDao()

    @Provides
    fun provideProgressDao(database: MedExamDatabase): ProgressDao = database.progressDao()

    @Provides
    fun provideMockTestDao(database: MedExamDatabase): MockTestDao = database.mockTestDao()
}