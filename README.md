# MedExam — Medical PG Exam Preparation App

An offline-first Android application built with Kotlin, Jetpack Compose, and Material Design 3 for **FMGE**, **INI-CET**, and **NEET PG** exam preparation across all 19 medical subjects.

## Features

- **19-Subject Question Bank & Exam Recalls**: Subject-wise, topic-wise, exam-wise, difficulty, and high-yield tag filtering (`#PYQ`, `#QBank`, `#DrugOfChoice`, `#InvestigationOfChoice`, `#MostCommon`, `#Slides`, `#Instruments`, `#RepeatTopic`).
- **SBA & INI-CET MTF Formats**: Full support for Single Best Answer (with automatic option randomization per session) and INI-CET Multiple True/False questions with exam-accurate marking schemes.
- **Exam Paper Simulator**: Timed and study modes for FMGE, INI-CET, and NEET PG recall papers with section timers and review navigation.
- **Custom Module Builder**: Build custom practice sets filtered by exam, year range, subjects, difficulty, and high-yield tags, with saved presets.
- **Active Revision Tools**: Mistake Notebook, Spaced-Repetition Flashcards (SM-2), Image Bank, and customizable Bookmark Folders.
- **Cumulative Analytics**: Real-time cumulative accuracy, coverage, net score projections, subject-wise heatmap, and recent paper history.
- **Offline-First + GitHub Sync**: All content is bundled directly inside APK assets for instant offline study and cached in Room SQLite, with one-tap updates from GitHub (`DelightReza/MedExam`).
- **Material 3 Theming**: Clinical Teal palette, optional Material You dynamic color, Light / Dark / AMOLED themes, adjustable clinical vignette reading font size, and haptic feedback.

## Content Structure

All study content lives in `/content/` (packaged into APK assets automatically via Gradle and fetched remotely from `raw.githubusercontent.com/DelightReza/MedExam/main/content/manifest.json`):

```text
content/
├── manifest.json                         # Master manifest (versioning & paths)
├── index.json                            # Root catalog indexing all 19 subjects & papers
├── pyqs_index.json                       # Flat index of all exam-wise recall questions
├── qbank_index.json                      # Flat index of all curated QBank questions
├── flashcards_index.json                 # Flat index of all per-subject flashcards
├── image_bank.json                       # Curated Image Bank metadata
├── papers/                               # Exam-specific paper metadata
│   ├── index.json                        # Papers catalog (exam counts, years, paths)
│   ├── fmge.json
│   ├── inicet.json
│   └── neetpg.json
└── {subject}/                            # 19 medical subjects (anatomy, medicine, ...)
    ├── index.json                        # Subject catalog (exams, qbank, flashcards)
    ├── fmge/
    │   ├── index.json                    # Years available for FMGE in this subject
    │   └── {year}/
    │       ├── index.json                # All QIDs & media in this year folder
    │       ├── QID_FMGE_*.json
    │       └── media/
    │           └── QIDMedia_*.jpg
    ├── inicet/
    │   ├── index.json
    │   └── {year}/
    │       ├── index.json
    │       ├── QID_INI_*.json
    │       └── media/
    │           └── QIDMedia_*.jpg
    ├── neetpg/
    │   ├── index.json
    │   └── {year}/
    │       ├── index.json
    │       ├── QID_NEET_*.json
    │       └── media/
    │           └── QIDMedia_*.jpg
    ├── qbank/
    │   ├── index.json                    # All QBank QIDs & subject packs
    │   ├── pack_medmcqa.json             # Curated MedMCQA (Apache-2.0) subject pack
    │   ├── QID_QB_*.json
    │   └── media/
    └── flashcards/
        ├── index.json                    # All flashcards in this subject
        └── fc_*.json
```

### Adding Questions, Flashcards, or Papers

1. Drop a new `QID_*.json`, `pack_*.json`, `fc_*.json`, or paper entry into its matching subject/exam/year folder (and place any media in `media/QIDMedia_*.jpg`).
2. To import or expand open-licensed **MedMCQA** (Apache-2.0) subject packs (e.g., 150 or more curated explained questions per subject):

```bash
python3 scripts/import_open_datasets.py --per-subject 150
python3 scripts/rebuild_indexes.py --bump-version
```

### Question JSON Schema

```json
{
  "qid": "QID_FMGE_2025_001",
  "sourceType": "PYQ",
  "subjectId": "medicine",
  "topicId": "med_wilson",
  "topicName": "Wilson's Disease & Hepatology",
  "exam": "FMGE",
  "year": 2025,
  "format": "CLINICAL_VIGNETTE",
  "difficulty": "MEDIUM",
  "stem": "Clinical vignette...",
  "options": ["Option A", "Option B", "Option C", "Option D"],
  "correctOptionIndex": 3,
  "explanationSummary": "Detailed explanation...",
  "distractorExclusions": ["Why other options are incorrect..."],
  "pearl": {
    "title": "High-Yield Pearl",
    "mnemonic": "...",
    "keyPoints": ["..."],
    "comparisonRows": [["Item", "Key Difference"]]
  },
  "highYieldTags": ["#PYQ", "#RepeatTopic"],
  "repeatTags": ["FMGE Jan 2025", "NEET PG 2023"],
  "referenceCitation": "Harrison's Principles of Internal Medicine",
  "avgTimeSec": 45
}
```

## Architecture

MedExam follows a clean MVVM architecture under package `com.medexam.app` with lightweight constructor injection:

```text
app/src/main/java/com/medexam/app/
├── MainActivity.kt                       # Edge-to-edge host activity
├── data/
│   ├── MedExamRepository.kt              # Offline seeding, GitHub sync, user progress
│   ├── local/
│   │   ├── MedExamDatabase.kt            # Room SQLite database
│   │   ├── MedExamDao.kt                 # Reactive Flow DAOs
│   │   ├── MedExamEntities.kt            # Cached content & user study entities
│   │   ├── CachedContentMapper.kt        # Entity <-> Domain mappers
│   │   └── PreferencesRepository.kt      # Jetpack DataStore preferences
│   ├── remote/
│   │   └── GitHubContentService.kt       # Bundled asset & raw GitHub JSON loader
│   └── seed/
│       ├── MedicalSubjectsData.kt        # 19 medical subjects & topic catalog
│       └── FlashcardsAndPapersData.kt    # Daily sprint templates
├── domain/
│   ├── Models.kt                         # Immutable domain models & exam schemes
│   └── SpacedRepetitionEngine.kt         # SM-2 flashcard scheduling algorithm
└── ui/
    ├── MedExamApp.kt                     # Adaptive NavigationBar / NavigationRail shell
    ├── viewmodel/MedExamViewModel.kt     # Unidirectional StateFlow UI state
    ├── components/                       # ClinicalMedia, GlobalFilterSheet, Helpers
    ├── screens/                          # Home, QBank, PypHub, Solver, Analytics, Revision, Settings
    └── theme/                            # Material 3 Color, Typography, Shapes, Theme
```

### Tech Stack
- **Language & UI**: Kotlin, Jetpack Compose, Material 3 (Adaptive `NavigationBar` / `NavigationRail`, Edge-to-Edge)
- **Persistence**: Room SQLite (KSP) + Jetpack Preferences DataStore
- **Networking & Images**: OkHttp + Coil Compose
- **SDK Targets**: `minSdk 24`, `compileSdk 36`, `targetSdk 36`, Java 11 bytecode (JDK 21 toolchain)

## Building & Release

### Local Commands
```bash
# Debug APK
./gradlew :app:assembleDebug

# Release APK (requires keystore env vars or signing config)
./gradlew :app:assembleRelease

# Release vital lint verification
./gradlew :app:lintVitalRelease
```

### GitHub Actions CI/CD
- **`.github/workflows/android.yml`**: Builds signed release APKs (`MedExam-v<versionName>.apk`) on manual `workflow_dispatch` (with optional GitHub Release creation) using repository secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD`.
- **`.github/workflows/rebuild-indexes.yml`**: Manually runs `scripts/rebuild_indexes.py` on `workflow_dispatch` (with optional manifest version bump), validates all content pointers, and commits/pushes updated `index.json` and `manifest.json` files.
- **`.github/workflows/import-open-datasets.yml`**: Manually runs `scripts/import_open_datasets.py` (with configurable `per_subject` count) followed by `scripts/rebuild_indexes.py`, then commits and pushes updated MedMCQA subject packs and indexes.

## Disclaimer

MedExam is an independent, unofficial educational study application and is **not affiliated with, endorsed by, or connected to NBEMS (National Board of Examinations in Medical Sciences), AIIMS, NMC, or any examination conducting authority**.

- **No Personal Recall or Unauthorized Extraction**: The authors and contributors of this project have **not** personally recalled, recorded, memorized, or leaked any confidential examination questions from any exam center.
- **Open-Licensed Datasets & Public Resources**: Subject QBank packs include curated, quality-filtered questions from the open-source **MedMCQA** dataset (`openlifescienceai/medmcqa`, licensed under the **Apache-2.0 License**, Pal et al., CHIL 2022) alongside publicly available internet educational resources and standard medical textbooks. We do **not** claim ownership or copyright over any third-party examination items.
- **Educational Purpose & Takedown Policy**: All material is provided solely for educational self-assessment and medical exam preparation. If any examination authority, publisher, or copyright holder believes any item should be attributed differently or removed, please open an issue or contact the repository maintainers for immediate removal.

## License

MIT License for application source code — See LICENSE file for details.
Open-dataset subject packs (`pack_medmcqa.json`) retain their upstream **Apache-2.0** license from MedMCQA.
