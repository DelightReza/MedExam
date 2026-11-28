package com.medexam.app.data.seed

import com.medexam.app.domain.DailySprint

/**
 * Sprint templates only — all PYQs, papers, flashcards, and IBQ items are fetched dynamically
 * from GitHub (DelightReza/MedExam) and cached locally in Room SQLite (zero hardcoded questions).
 */
object FlashcardsAndPapersData {

    val dailySprints: List<DailySprint> = listOf(
        DailySprint(
            id = "sprint_midday",
            title = "Mid-Day Sprint",
            subtitle = "50 Mixed PYQs · High-frequency repeats across 19 subjects",
            questionCount = 50,
            estimatedMinutes = 40,
            badge = "DAILY MARATHON",
            tagFilter = "#RepeatTopic"
        ),
        DailySprint(
            id = "sprint_latenight",
            title = "Late-Night Marathon",
            subtitle = "100 High-Yield PYQs · Clinical vignettes & IBQs",
            questionCount = 100,
            estimatedMinutes = 90,
            badge = "HIGH-YIELD",
            tagFilter = null
        ),
        DailySprint(
            id = "sprint_rapidfire",
            title = "5-Minute Rapid Fire",
            subtitle = "15 One-Liners · Drugs of choice & classic signs",
            questionCount = 15,
            estimatedMinutes = 5,
            badge = "RAPID FIRE",
            tagFilter = "#DrugOfChoice"
        )
    )
}
