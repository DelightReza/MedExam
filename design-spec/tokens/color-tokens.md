# MedExam Material 3 Color Tokens

## Clinical Teal Seed Color
**Primary Seed**: `#006A6A` (Clinical Teal) — Professional, medical-trustworthy, accessible on both light/dark

---

## Light Theme Tonal Palette (Generated from #006A6A)

| Role | Token | Hex | Usage |
|------|-------|-----|-------|
| **Primary** | `primary` | `#006A6A` | Primary actions, active states, FAB |
| | `onPrimary` | `#FFFFFF` | Text on primary |
| | `primaryContainer` | `#97F0EF` | Filled buttons (tonal), selected chips, hero cards |
| | `onPrimaryContainer` | `#002020` | Text on primary container |
| **Secondary** | `secondary` | `#4A6363` | Secondary actions, filter chips |
| | `onSecondary` | `#FFFFFF` | |
| | `secondaryContainer` | `#CCE8E8` | Secondary filled tonal cards, banners |
| | `onSecondaryContainer` | `#062020` | |
| **Tertiary** | `tertiary` | `#6A4A6A` | Review/marked states, royal purple accent |
| | `onTertiary` | `#FFFFFF` | |
| | `tertiaryContainer` | `#F0D8F0` | Marked-for-review cards, tertiary accents |
| | `onTertiaryContainer` | `#240024` | |
| **Error** | `error` | `#BA1A1A` | Incorrect answers, destructive actions |
| | `onError` | `#FFFFFF` | |
| | `errorContainer` | `#FFDAD6` | Incorrect answer cards, error banners |
| | `onErrorContainer` | `#410002` | |
| **Success (Custom)** | `success` | `#006A3A` | Correct answers, positive feedback |
| | `onSuccess` | `#FFFFFF` | |
| | `successContainer` | `#A5F2C8` | Correct answer cards, success banners |
| | `onSuccessContainer` | `#00220A` | |
| **Warning (Custom)** | `warning` | `#8C5A00` | Guessed/caution states |
| | `onWarning` | `#FFFFFF` | |
| | `warningContainer` | `#FFE8A3` | Guessed answer cards, caution banners |
| | `onWarningContainer` | `#2E1A00` | |
| **Neutral** | `surface` | `#FEFEFD` | Canvas background |
| | `onSurface` | `#1A1C1C` | Primary text |
| | `surfaceVariant` | `#DCE3E3` | Dividers, outlines, disabled |
| | `onSurfaceVariant` | `#424949` | Secondary text, icons |
| | `inverseSurface` | `#2F3131` | |
| | `inverseOnSurface` | `#F0F0EF` | |
| | `outline` | `#727979` | Outlined card borders |
| | `outlineVariant` | `#C2C9C9` | Input field borders |
| **Surface Containers (Elevation)** | `surfaceContainerLowest` | `#FFFFFF` | Lowest elevation (toolbar) |
| | `surfaceContainerLow` | `#F5FBFB` | Standard cards, list items |
| | `surfaceContainer` | `#EBF2F2` | Default cards, list containers |
| | `surfaceContainerHigh` | `#E1E9E9` | Emphasized cards, bottom sheets |
| | `surfaceContainerHighest` | `#D7E0E0` | Highest emphasis, modal sheets |

---

## Dark Theme Tonal Palette (Generated from #006A6A)

| Role | Token | Hex | Usage |
|------|-------|-----|-------|
| **Primary** | `primary` | `#5FDCD9` | Primary actions (lighter for dark) |
| | `onPrimary` | `#003737` | |
| | `primaryContainer` | `#005050` | Filled tonal buttons, selected chips |
| | `onPrimaryContainer` | `#A5F2F0` | |
| **Secondary** | `secondary` | `#B0CBCB` | Secondary actions |
| | `onSecondary` | `#1E3636` | |
| | `secondaryContainer` | `#344D4D` | Secondary filled cards |
| | `onSecondaryContainer` | `#CCE8E8` | |
| **Tertiary** | `tertiary` | `#D8B8D8` | Review states |
| | `onTertiary` | `#3A1A3A` | |
| | `tertiaryContainer` | `#503050` | Marked-for-review cards |
| | `onTertiaryContainer` | `#F0D8F0` | |
| **Error** | `error` | `#FFB4AB` | Incorrect answers |
| | `onError` | `#690005` | |
| | `errorContainer` | `#93000A` | Incorrect answer cards |
| | `onErrorContainer` | `#FFDAD6` | |
| **Success (Custom)** | `success` | `#8AE8A3` | Correct answers |
| | `onSuccess` | `#00381A` | |
| | `successContainer` | `#00522A` | Correct answer cards |
| | `onSuccessContainer` | `#A5F2C8` | |
| **Warning (Custom)** | `warning` | `#FFD180` | Guessed/caution |
| | `onWarning` | `#3D2400` | |
| | `warningContainer` | `#5C3A00` | Guessed answer cards |
| | `onWarningContainer` | `#FFE8A3` | |
| **Neutral** | `surface` | `#121414` | Canvas background (Dark) |
| | `onSurface` | `#E2E2E1` | Primary text |
| | `surfaceVariant` | `#424949` | Dividers, outlines |
| | `onSurfaceVariant` | `#C2C9C9` | Secondary text |
| | `inverseSurface` | `#E2E2E1` | |
| | `inverseOnSurface` | `#1A1C1C` | |
| | `outline` | `#8C9393` | Outlined card borders |
| | `outlineVariant` | `#424949` | Input field borders |
| **Surface Containers (Elevation)** | `surfaceContainerLowest` | `#0D0E0E` | Lowest elevation |
| | `surfaceContainerLow` | `#1A1C1C` | Standard cards |
| | `surfaceContainer` | `#1E2020` | Default cards |
| | `surfaceContainerHigh` | `#282A2A` | Emphasized cards |
| | `surfaceContainerHighest` | `#323434` | Highest emphasis |

---

## AMOLED Black Theme (Optional)

| Role | Token | Hex |
|------|-------|-----|
| `surface` | `#000000` | Pure black canvas |
| `surfaceContainerLow` | `#0A0A0A` | |
| `surfaceContainer` | `#121212` | |
| `surfaceContainerHigh` | `#1A1A1A` | |
| `surfaceContainerHighest` | `#222222` | |
| `onSurface` | `#FFFFFF` | |

---

## Exam-Specific Semantic Colors (Harmonized Containers)

| State | Light Container | Light On-Container | Dark Container | Dark On-Container |
|-------|-----------------|-------------------|----------------|-------------------|
| **Correct Answer** | `successContainer` (`#A5F2C8`) | `onSuccessContainer` (`#00220A`) | `successContainer` (`#00522A`) | `onSuccessContainer` (`#A5F2C8`) |
| **Incorrect Answer** | `errorContainer` (`#FFDAD6`) | `onErrorContainer` (`#410002`) | `errorContainer` (`#93000A`) | `onErrorContainer` (`#FFDAD6`) |
| **Marked for Review** | `tertiaryContainer` (`#F0D8F0`) | `onTertiaryContainer` (`#240024`) | `tertiaryContainer` (`#503050`) | `onTertiaryContainer` (`#F0D8F0`) |
| **Guessed / Caution** | `warningContainer` (`#FFE8A3`) | `onWarningContainer` (`#2E1A00`) | `warningContainer` (`#5C3A00`) | `onWarningContainer` (`#FFE8A3`) |
| **Locked / Unattempted** | `surfaceVariant` (`#DCE3E3`) | `outline` (`#727979`) | `surfaceVariant` (`#424949`) | `outline` (`#8C9393`) |

---

## High-Yield Tag Color Mapping (Harmonized Tertiary Variants)

| Tag | Light Container | Dark Container | Usage |
|-----|-----------------|----------------|-------|
| `#RepeatTopic` | `tertiaryContainer` (`#F0D8F0`) | `tertiaryContainer` (`#503050`) | Repeated across exams |
| `#DrugOfChoice` | `secondaryContainer` (`#CCE8E8`) | `secondaryContainer` (`#344D4D`) | Pharmacology |
| `#InvestigationOfChoice` | `primaryContainer` (`#97F0EF`) | `primaryContainer` (`#005050`) | Diagnostics |
| `#MostCommon` | `successContainer` (`#A5F2C8`) | `successContainer` (`#00522A`) | Epidemiology |
| `#RecentUpdates` | `errorContainer` (`#FFDAD6`) | `errorContainer` (`#93000A`) | New guidelines |
| `#Instruments` | `warningContainer` (`#FFE8A3`) | `warningContainer` (`#5C3A00`) | Surgery/Tools |
| `#Slides` | `surfaceContainerHigh` (`#E1E9E9`) | `surfaceContainerHigh` (`#282A2A`) | Pathology |
| `#Calculations` | `surfaceContainer` (`#EBF2F2`) | `surfaceContainer` (`#1E2020`) | Formulas |

---

## Compose Implementation

```kotlin
// Color.kt
@Immutable
data class MedExamColors(
    // Primary
    val primary: Color = Color(0xFF006A6A),
    val onPrimary: Color = Color(0xFFFFFFFF),
    val primaryContainer: Color = Color(0xFF97F0EF),
    val onPrimaryContainer: Color = Color(0xFF002020),
    // Secondary
    val secondary: Color = Color(0xFF4A6363),
    val onSecondary: Color = Color(0xFFFFFFFF),
    val secondaryContainer: Color = Color(0xFFCCE8E8),
    val onSecondaryContainer: Color = Color(0xFF062020),
    // Tertiary
    val tertiary: Color = Color(0xFF6A4A6A),
    val onTertiary: Color = Color(0xFFFFFFFF),
    val tertiaryContainer: Color = Color(0xFFF0D8F0),
    val onTertiaryContainer: Color = Color(0xFF240024),
    // Error
    val error: Color = Color(0xFFBA1A1A),
    val onError: Color = Color(0xFFFFFFFF),
    val errorContainer: Color = Color(0xFFFFDAD6),
    val onErrorContainer: Color = Color(0xFF410002),
    // Success (Custom)
    val success: Color = Color(0xFF006A3A),
    val onSuccess: Color = Color(0xFFFFFFFF),
    val successContainer: Color = Color(0xFFA5F2C8),
    val onSuccessContainer: Color = Color(0xFF00220A),
    // Warning (Custom)
    val warning: Color = Color(0xFF8C5A00),
    val onWarning: Color = Color(0xFFFFFFFF),
    val warningContainer: Color = Color(0xFFFFE8A3),
    val onWarningContainer: Color = Color(0xFF2E1A00),
    // Neutral / Surface
    val surface: Color = Color(0xFFFEFEFD),
    val onSurface: Color = Color(0xFF1A1C1C),
    val surfaceVariant: Color = Color(0xFFDCE3E3),
    val onSurfaceVariant: Color = Color(0xFF424949),
    val outline: Color = Color(0xFF727979),
    val outlineVariant: Color = Color(0xFFC2C9C9),
    val inverseSurface: Color = Color(0xFF2F3131),
    val inverseOnSurface: Color = Color(0xFFF0F0EF),
    // Surface Containers (Elevation)
    val surfaceContainerLowest: Color = Color(0xFFFFFFFF),
    val surfaceContainerLow: Color = Color(0xFFF5FBFB),
    val surfaceContainer: Color = Color(0xFFEBF2F2),
    val surfaceContainerHigh: Color = Color(0xFFE1E9E9),
    val surfaceContainerHighest: Color = Color(0xFFD7E0E0),
) {
    // Semantic exam colors (light)
    val correctAnswerContainer = successContainer
    val correctAnswerOnContainer = onSuccessContainer
    val incorrectAnswerContainer = errorContainer
    val incorrectAnswerOnContainer = onErrorContainer
    val markedReviewContainer = tertiaryContainer
    val markedReviewOnContainer = onTertiaryContainer
    val guessedContainer = warningContainer
    val guessedOnContainer = onWarningContainer
    val lockedContainer = surfaceVariant
    val lockedOnContainer = outline
}

// Dark variant
val DarkMedExamColors = MedExamColors(
    primary = Color(0xFF5FDCD9),
    onPrimary = Color(0xFF003737),
    primaryContainer = Color(0xFF005050),
    onPrimaryContainer = Color(0xFFA5F2F0),
    secondary = Color(0xFFB0CBCB),
    onSecondary = Color(0xFF1E3636),
    secondaryContainer = Color(0xFF344D4D),
    onSecondaryContainer = Color(0xFFCCE8E8),
    tertiary = Color(0xFFD8B8D8),
    onTertiary = Color(0xFF3A1A3A),
    tertiaryContainer = Color(0xFF503050),
    onTertiaryContainer = Color(0xFFF0D8F0),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    success = Color(0xFF8AE8A3),
    onSuccess = Color(0xFF00381A),
    successContainer = Color(0xFF00522A),
    onSuccessContainer = Color(0xFFA5F2C8),
    warning = Color(0xFFFFD180),
    onWarning = Color(0xFF3D2400),
    warningContainer = Color(0xFF5C3A00),
    onWarningContainer = Color(0xFFFFE8A3),
    surface = Color(0xFF121414),
    onSurface = Color(0xFFE2E2E1),
    surfaceVariant = Color(0xFF424949),
    onSurfaceVariant = Color(0xFFC2C9C9),
    outline = Color(0xFF8C9393),
    outlineVariant = Color(0xFF424949),
    inverseSurface = Color(0xFFE2E2E1),
    inverseOnSurface = Color(0xFF1A1C1C),
    surfaceContainerLowest = Color(0xFF0D0E0E),
    surfaceContainerLow = Color(0xFF1A1C1C),
    surfaceContainer = Color(0xFF1E2020),
    surfaceContainerHigh = Color(0xFF282A2A),
    surfaceContainerHighest = Color(0xFF323434),
) {
    override val correctAnswerContainer = successContainer
    override val correctAnswerOnContainer = onSuccessContainer
    override val incorrectAnswerContainer = errorContainer
    override val incorrectAnswerOnContainer = onErrorContainer
    override val markedReviewContainer = tertiaryContainer
    override val markedReviewOnContainer = onTertiaryContainer
    override val guessedContainer = warningContainer
    override val guessedOnContainer = onWarningContainer
    override val lockedContainer = surfaceVariant
    override val lockedOnContainer = outline
}

// AMOLED variant
val AmoledMedExamColors = DarkMedExamColors.copy(
    surface = Color.Black,
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0A0A0A),
    surfaceContainer = Color(0xFF121212),
    surfaceContainerHigh = Color(0xFF1A1A1A),
    surfaceContainerHighest = Color(0xFF222222),
    onSurface = Color.White,
)
```