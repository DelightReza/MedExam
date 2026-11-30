# MedExam Material 3 Typography Tokens

## Font Families

| Role | Font Family | Weight | Usage |
|------|-------------|--------|-------|
| **Primary** | `Roboto` / `Google Sans` | 400 (Regular), 500 (Medium), 700 (Bold) | All UI text |
| **Tabular Figures** | `Roboto` / `Google Sans` | 400, 500, 700 | Timers, marks, accuracy stats, question counters |
| **Monospace (Code/Formula)** | `JetBrains Mono` / `Roboto Mono` | 400, 500 | Formula display, calculation steps |

### Font Feature Settings (CSS / Compose)
```css
/* Enable tabular lining figures for all numeric displays */
font-variant-numeric: tabular-nums lining-nums;
font-feature-settings: "tnum" 1, "lnum" 1;
```

---

## Material 3 Type Scale (Strict Adherence)

| M3 Role | Font Size | Line Height | Letter Spacing | Font Weight | Use Case |
|---------|-----------|-------------|----------------|-------------|----------|
| **Display Large** | 57sp | 64sp | -0.25sp | 400 | Hero exam scores (results screen) |
| **Display Medium** | 45sp | 52sp | 0sp | 400 | |
| **Display Small** | 36sp | 44sp | 0sp | 400 | **Hero exam scores, large results** |
| **Headline Large** | 32sp | 40sp | 0sp | 400 | |
| **Headline Medium** | 28sp | 36sp | 0sp | 400 | **Collapsing top bar titles** |
| **Headline Small** | 24sp | 32sp | 0sp | 400 | Section headers, dialog titles |
| **Title Large** | 22sp | 28sp | 0sp | 500 | Card titles, screen subtitles |
| **Title Medium** | 16sp | 24sp | 0.15sp | 500 | **Subject & card headers, list item titles** |
| **Title Small** | 14sp | 20sp | 0.1sp | 500 | Chip labels, small card headers |
| **Body Large** | 16sp | 24sp | 0.5sp | 400 | **Clinical vignettes (adjustable S/M/L/XL)** |
| **Body Medium** | 14sp | 20sp | 0.25sp | 400 | Explanation text, option text |
| **Body Small** | 12sp | 16sp | 0.4sp | 400 | Metadata, timestamps, footnotes |
| **Label Large** | 14sp | 20sp | 0.1sp | 500 | Button labels, large chips |
| **Label Medium** | 12sp | 16sp | 0.5sp | 500 | **Chips, badges, exam tags** |
| **Label Small** | 11sp | 16sp | 0.5sp | 500 | Small badges, compact metadata |

---

## User-Adjustable Body Large Scale (Clinical Vignettes)

| Size Setting | Font Size | Line Height | Letter Spacing | Use Case |
|--------------|-----------|-------------|----------------|----------|
| **Small (S)** | 14sp | 21sp (1.5×) | 0.5sp | Dense reading |
| **Medium (M)** | 16sp | 24sp (1.5×) | 0.5sp | **Default** |
| **Large (L)** | 18sp | 27sp (1.5×) | 0.5sp | Comfortable reading |
| **Extra Large (XL)** | 20sp | 30sp (1.5×) | 0.5sp | Accessibility / low vision |

> **Rule**: Line height always 1.5× font size for Body Large at all scale settings.

---

## Compose Implementation

```kotlin
// Type.kt
@Immutable
data class MedExamTypography(
    // Display
    val displayLarge: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 57.sp,
        lineHeight = 64.sp,
        letterSpacing = -0.25.sp,
    ),
    val displayMedium: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 45.sp,
        lineHeight = 52.sp,
        letterSpacing = 0.sp,
    ),
    val displaySmall: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = 0.sp,
    ),
    // Headline
    val headlineLarge: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = 0.sp,
    ),
    val headlineMedium: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = 0.sp,
    ),
    val headlineSmall: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.sp,
    ),
    // Title
    val titleLarge: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp,
    ),
    val titleMedium: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp,
    ),
    val titleSmall: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    // Body
    val bodyLarge: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp,
    ),
    val bodyMedium: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.25.sp,
    ),
    val bodySmall: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp,
    ),
    // Label
    val labelLarge: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    val labelMedium: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp,
    ),
    val labelSmall: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp,
    ),
) {
    // Adjustable Body Large variants for clinical vignettes
    fun bodyLarge(size: FontSizeSetting): TextStyle = when (size) {
        FontSizeSetting.SMALL -> bodyLarge.copy(fontSize = 14.sp, lineHeight = 21.sp)
        FontSizeSetting.MEDIUM -> bodyLarge
        FontSizeSetting.LARGE -> bodyLarge.copy(fontSize = 18.sp, lineHeight = 27.sp)
        FontSizeSetting.EXTRA_LARGE -> bodyLarge.copy(fontSize = 20.sp, lineHeight = 30.sp)
    }
}

enum class FontSizeSetting { SMALL, MEDIUM, LARGE, EXTRA_LARGE }

// Tabular figures text style for numbers
val tabularFiguresStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontFeatureSettings = "tnum 1, lnum 1",
)

// Usage in Compose:
// Text(text = "48s", style = typography.labelMedium.merge(tabularFiguresStyle))
```

---

## Responsive Typography (Breakpoint Adjustments)

| Breakpoint | Display Small | Headline Medium | Title Medium | Body Large |
|------------|---------------|-----------------|--------------|------------|
| **Compact (< 600dp)** | 36sp | 28sp | 16sp | 16sp (adjustable) |
| **Medium (600-840dp)** | 40sp | 30sp | 16sp | 17sp |
| **Expanded (> 840dp)** | 44sp | 32sp | 18sp | 18sp |

> Tablet/web gets slightly larger display/headline roles for comfortable reading distance.