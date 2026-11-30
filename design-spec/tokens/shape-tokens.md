# MedExam Material 3 Shape Tokens

## Shape Scale (Strict M3 Adherence)

| M3 Shape Token | Corner Radius | Usage |
|----------------|---------------|-------|
| **Extra Small** | 4dp | Text highlights, compact tags, inline badges |
| **Small** | 8dp | Filter chips, question palette tiles, badges, assist chips |
| **Medium** | 12dp | Option cards, subject list items, nested callouts, accordion cards |
| **Large** | 16dp | Primary content cards, dashboard modules, topic cards, dialogs |
| **Extra Large** | 28dp | Modal bottom sheets, full-screen dialogs, hero banners, flip cards |
| **Full (Pill)** | 9999dp (infinite) | Buttons, segmented controls, search bar, navigation active indicators, FAB |

---

## Component-to-Shape Mapping

| Component | Shape Token | Notes |
|-----------|-------------|-------|
| **Navigation Bar active indicator** | Full (Pill) | Secondary Container fill |
| **Navigation Rail active indicator** | Full (Pill) | 12dp horizontal padding |
| **Top App Bar** | None (0dp) | Surface Container background |
| **Search Bar** | Full (Pill) | Surface Container High |
| **Filter Chips / Assist Chips** | Small (8dp) | Outlined / Filled Tonal variants |
| **Segmented Buttons** | Full (Pill) | Container per segment |
| **Subject List Cards** | Large (16dp) | Surface Container Low |
| **Topic Accordion Cards** | Large (16dp) | Surface Container |
| **Option Cards (SBA)** | Medium (12dp) | Outlined → Primary Container on select |
| **MTF Statement Rows** | Medium (12dp) | Surface Container |
| **Question Palette Tiles** | Small (8dp) | 44×44dp rounded squares |
| **Hero Cards (Home/Results)** | Extra Large (28dp) | Filled Card in Primary/Secondary Container |
| **Modal Bottom Sheets** | Extra Large (28dp) top only | Drag handle: 32×4dp Full (Pill) |
| **Full-Screen Dialogs** | Extra Large (28dp) | |
| **Bottom Sheets (Side Sheet)** | Extra Large (28dp) start/end | |
| **Flashcard Flip Card** | Extra Large (28dp) | Elevated Card |
| **Image Bank Cards** | Large (16dp) | Surface Container Low |
| **Tooltip** | Small (8dp) | |
| **Snackbar** | Large (16dp) | |
| **FAB / Extended FAB** | Full (Pill) | |
| **Buttons (Filled, Tonal, Outlined)** | Full (Pill) | |
| **Text Fields** | Small (8dp) | |
| **Dividers** | None | 1dp hairline |
| **Progress Indicators (Linear)** | Full (Pill) | 4dp height |
| **Progress Indicators (Circular)** | Full (Pill) | 4dp stroke |

---

## Shape Hierarchy for Elevation (Tonal over Shadows)

Instead of drop shadows, MedExam uses **Surface Container roles** for elevation:

| Visual Elevation | Surface Role | Shape | Example Components |
|------------------|--------------|-------|-------------------|
| Level 0 (Canvas) | `surface` | None | Screen background |
| Level 1 (Low) | `surfaceContainerLow` | Large (16dp) | Standard cards, list items |
| Level 2 (Default) | `surfaceContainer` | Large (16dp) | Default content cards |
| Level 3 (Emphasized) | `surfaceContainerHigh` | Extra Large (28dp) | Hero cards, bottom sheets |
| Level 4 (Highest) | `surfaceContainerHighest` | Extra Large (28dp) | Modal dialogs, side sheets |

> **Rule**: No `elevation` or `shadow` props on cards. Use tonal surface containers exclusively.

---

## Compose Implementation

```kotlin
// Shape.kt
@Immutable
data class MedExamShapes(
    // M3 Standard Shape Scale
    val extraSmall: CornerBasedShape = RoundedCornerShape(4.dp),   // Tags, highlights
    val small: CornerBasedShape = RoundedCornerShape(8.dp),        // Chips, palette tiles
    val medium: CornerBasedShape = RoundedCornerShape(12.dp),      // Option cards, list items
    val large: CornerBasedShape = RoundedCornerShape(16.dp),       // Content cards, modules
    val extraLarge: CornerBasedShape = RoundedCornerShape(28.dp),  // Sheets, dialogs, hero
    val full: CornerBasedShape = RoundedCornerShape(9999.dp),      // Buttons, pills, FAB

    // Specialized shapes
    val bottomSheetTop: CornerBasedShape = RoundedCornerShape(
        topStart = 28.dp, topEnd = 28.dp, bottomStart = 0.dp, bottomEnd = 0.dp
    ),
    val sideSheetStart: CornerBasedShape = RoundedCornerShape(
        topStart = 28.dp, topEnd = 0.dp, bottomStart = 28.dp, bottomEnd = 0.dp
    ),
    val sideSheetEnd: CornerBasedShape = RoundedCornerShape(
        topStart = 0.dp, topEnd = 28.dp, bottomStart = 0.dp, bottomEnd = 28.dp
    ),
    val dragHandle: CornerBasedShape = RoundedCornerShape(9999.dp), // 32×4dp pill
)

// Component shape mapping helpers
object MedExamComponentShapes {
    // Cards
    val subjectListCard = MedExamShapes().large
    val topicAccordionCard = MedExamShapes().large
    val optionCard = MedExamShapes().medium
    val mtfStatementRow = MedExamShapes().medium
    val heroCard = MedExamShapes().extraLarge
    val flashcard = MedExamShapes().extraLarge
    val imageBankCard = MedExamShapes().large
    val paletteTile = MedExamShapes().small

    // Sheets & Dialogs
    val modalBottomSheet = MedExamShapes().bottomSheetTop
    val fullScreenDialog = MedExamShapes().extraLarge
    val sideSheetStart = MedExamShapes().sideSheetStart
    val sideSheetEnd = MedExamShapes().sideSheetEnd

    // Navigation
    val navBarActiveIndicator = MedExamShapes().full
    val navRailActiveIndicator = MedExamShapes().full

    // Buttons & Inputs
    val button = MedExamShapes().full
    val fab = MedExamShapes().full
    val extendedFab = MedExamShapes().full
    val chip = MedExamShapes().small
    val segmentedButton = MedExamShapes().full
    val searchBar = MedExamShapes().full
    val textField = MedExamShapes().small

    // Progress
    val linearProgress = MedExamShapes().full
    val circularProgress = MedExamShapes().full
}
```

---

## Shape State Variants

### Option Card (SBA Mode) - State Transitions

| State | Shape | Container Color | Stroke |
|-------|-------|-----------------|--------|
| **Default** | Medium (12dp) | `surfaceContainerLow` | `outlineVariant` (1dp) |
| **Hover/Focus** | Medium (12dp) | `surfaceContainer` | `outline` (1dp) |
| **Selected** | Medium (12dp) | `primaryContainer` | `primary` (2dp) |
| **Correct (Revealed)** | Medium (12dp) | `successContainer` | `success` (2dp) |
| **Incorrect (Revealed)** | Medium (12dp) | `errorContainer` | `error` (2dp) |
| **Struck Through** | Medium (12dp) | `surfaceContainerLow` @ 38% opacity | `outlineVariant` (1dp) + strikethrough line |

### Question Palette Tile - Status Colors

| Status | Container | Label Color | Icon |
|--------|-----------|-------------|------|
| **Not Visited** | `surfaceContainerLow` | `onSurfaceVariant` | — |
| **Answered** | `primaryContainer` | `onPrimaryContainer` | check |
| **Not Answered** | `surfaceContainer` | `onSurfaceVariant` | — |
| **Marked for Review** | `tertiaryContainer` | `onTertiaryContainer` | flag |
| **Answered & Marked** | `tertiaryContainer` + `primary` ring | `onTertiaryContainer` | flag + check |
| **Locked (CBT)** | `surfaceVariant` @ 60% | `outline` | lock |

---

## Responsive Shape Adjustments

| Breakpoint | Card Radius | Sheet Radius | Button Radius |
|------------|-------------|--------------|---------------|
| **Compact (< 600dp)** | 16dp | 28dp | Full (Pill) |
| **Medium (600-840dp)** | 16dp | 28dp | Full (Pill) |
| **Expanded (> 840dp)** | 20dp | 32dp | Full (Pill) |

> Tablet/web: Slightly larger card radius (20dp) for comfortable touch targets at distance.