# MedExam - Medical PG Exam Preparation App

A comprehensive Android app for FMGE, INI-CET, and NEET PG exam preparation with practice questions, mock tests, progress tracking, and spaced repetition.

## Features

### Core Features
- **Practice Modes**: Subject-wise, Topic-wise, Exam-wise, Mixed, Bookmarks, Incorrect, Unattempted, Weak Areas
- **Mock Tests**: Full-length, Previous Year Papers, Subject Mocks, Grand Tests, Custom Mock Builder
- **Progress Tracking**: Detailed analytics, weak area identification, achievements, study streaks
- **Spaced Repetition**: SRS-based review scheduling for long-term retention
- **Offline-First**: All content cached locally via Room database
- **GitHub Sync**: Dynamic content updates from GitHub repository

### Content Structure
```
content/
├── pyqs/                    # Previous Year Questions (exam-specific)
│   ├── fmge/                # FMGE questions by subject
│   ├── inicet/              # INI-CET questions by subject
│   ├── neetpg/              # NEET PG questions by subject
│   ├── media/               # Shared media files
│   └── index.json           # Master index
├── qbank/                   # Question Bank (curated, non-exam-specific)
│   ├── anatomy/
│   ├── physiology/
│   └── ...
│   ├── media/
│   └── index.json
├── flashcards.json          # Flashcards
├── papers.json              # Previous year paper metadata
└── manifest.json            # Content manifest for sync
```

### Question JSON Format
Each question is stored as an individual JSON file:
```json
{
  "qid": "fmge_2024_jan_anatomy_001",
  "exam": "FMGE",
  "year": 2024,
  "session": "JANUARY",
  "subject": "ANATOMY",
  "topic": "Neck Trauma",
  "format": "SINGLE_BEST_ANSWER",
  "difficulty": "MEDIUM",
  "stem": "Clinical vignette...",
  "options": [
    {"id": "A", "text": "Option A", "explanation": "...", "isCorrect": true},
    {"id": "B", "text": "Option B", "explanation": "...", "isCorrect": false}
  ],
  "correctOptionIds": ["A"],
  "explanation": "Detailed explanation...",
  "media": [
    {"id": "qid_1", "type": "IMAGE", "url": "content/pyqs/media/fmge_2024_jan_anatomy_001_1.png", "caption": "X-ray", "modality": "RADIOLOGY"}
  ],
  "highYieldTags": ["#HighYield", "#Trauma"],
  "repeatTags": ["Repeat: NEET PG 2023"]
}
```

## Architecture

### Clean Architecture Layers
```
presentation/          # Compose UI, ViewModels, Navigation
domain/                # Models, Repository Interfaces, Use Cases
data/                  # Repository Implementations, Room DAOs, Entities, Parsers
```

### Dependency Injection
- **Hilt** for DI across all layers
- Modules: `DatabaseModule`, `RepositoryModule`, `UseCaseModule`

### Local Database
- **Room** with 16 entities
- TypeConverters for complex types
- Flow-based observables

### Content Sync
- Fetches from `https://raw.githubusercontent.com/DelightReza/MedExam/main/content/manifest.json`
- Downloads question packs, papers, flashcards, image bank
- Auto-derives Image Bank entries from IBQ questions

## Building

### Prerequisites
- Android Studio Koala or later
- JDK 17+
- Android SDK 34

### Build Commands
```bash
# Debug build
./gradlew assembleDebug

# Release build
./gradlew assembleRelease

# Run tests
./gradlew test

# Run lint
./gradlew lint
```

## Project Structure

```
MedExam/
├── app/
│   ├── src/main/
│   │   ├── java/com/medexam/app/
│   │   │   ├── data/
│   │   │   │   ├── local/          # Room DAOs, Entities, Repository Impl
│   │   │   │   ├── parser/         # HTML to JSON parser
│   │   │   │   └── remote/         # GitHub content sync
│   │   │   ├── domain/
│   │   │   │   ├── model/          # Domain models
│   │   │   │   ├── repository/     # Repository interfaces
│   │   │   │   └── usecase/        # Use cases
│   │   │   ├── di/                 # Hilt modules
│   │   │   ├── presentation/
│   │   │   │   ├── navigation/     # NavGraph
│   │   │   │   ├── ui/             # Compose screens
│   │   │   │   └── viewmodel/      # ViewModels
│   │   │   └── MedExamApplication.kt
│   │   ├── res/
│   │   │   ├── values/             # Strings, Colors, Themes
│   │   │   ├── xml/                # Backup, Data extraction rules
│   │   │   └── drawable/           # Icons
│   │   └── AndroidManifest.xml
│   ├── build.gradle.kts
│   └── proguard-rules.pro
├── gradle/
│   ├── libs.versions.toml          # Version catalog
│   └── wrapper/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
└── README.md
```

## Key Classes

### Domain Models
- `ExamType`: FMGE, INI_CET, NEET_PG, AIIMS_PG, PGI_CHANDIGARH, JIPMER_PG
- `SubjectCategory`: 19 medical subjects with categories
- `Question` / `PyqQuestion` / `QBankQuestion`: Question models
- `PracticeSession` / `SessionResult`: Practice tracking
- `MockTest` / `MockTestAttempt` / `MockTestResult`: Mock test models
- `UserProgress` / `SubjectProgress` / `ExamProgress`: Progress tracking
- `WeakArea` / `Achievement` / `StudyPlan`: Advanced features

### Repositories
- `QuestionRepository`: Questions, exams, subjects, bookmarks
- `PracticeRepository`: Session management, answers, results
- `ProgressRepository`: User progress, stats, weak areas, achievements
- `MockTestRepository`: Mock tests, attempts, results, custom generation
- `SettingsRepository`: All app settings via DataStore

## Customization

### Adding New Subjects
1. Add to `SubjectCategory` enum in `domain/model/Subject.kt`
2. Add icon to drawable resources
3. Update `SubjectIconsAndHelpers.kt` if needed

### Adding New Question Formats
1. Add to `QuestionFormat` enum
2. Update UI components to handle new format
3. Update parser to recognize new format

### Changing Theme Colors
Edit `ui/theme/MedExamTheme.kt` and `res/values/colors.xml`

## License

MIT License - See LICENSE file for details.

## Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Run tests and lint
5. Submit a pull request
