# MedExam Material 3 Iconography Tokens

---

## Icon System: Material Symbols Rounded

**Family**: Material Symbols Rounded (Google Fonts)
**Weights**: 
- **400 (Outlined)** — Inactive states, unselected navigation, outline chips
- **600 (Filled)** — Active states, selected navigation, filled buttons, emphasized actions

**Optical Sizes**: 
- **20dp** — Standard inline (chips, buttons, list items)
- **24dp** — Default UI (app bar actions, bottom nav, palette tiles)
- **28dp** — Emphasized (FAB, hero card icons)
- **32dp** — Large (empty states, onboarding)
- **40dp** — Avatar/icon containers (subject cards, topic headers)
- **48dp** — Hero (empty states, splash)

**Grades**: 
- **0 (Default)** — Standard
- **-25 (Lighter)** — Subtle/disabled states

---

## Navigation Icons (24dp, Weight 400/600)

| Destination | Outlined (Inactive) | Filled (Active) | Codepoint |
|-------------|---------------------|-----------------|-----------|
| **Home** | `home_outline` | `home` | `e88a` / `e88a` |
| **QBank** | `menu_book_outline` | `menu_book` | `e8a9` / `e8a9` |
| **PYPs** | `assignment_outline` | `assignment` | `e85d` / `e85d` |
| **Custom** | `tune_outline` | `tune` | `e429` / `e429` |
| **Stats** | `bar_chart_outline` | `bar_chart` | `e26b` / `e26b` |

---

## App Bar & Action Icons (24dp)

| Action | Icon | Codepoint | Usage |
|--------|------|-----------|-------|
| **Search** | `search` | `e8b6` | Top app bar, search expand |
| **Filter** | `filter_list` | `e3d3` | QBank, PYP, Custom Builder |
| **Sort** | `sort` | `e164` | Global filter sheet |
| **Exam Switcher** | `school` / `expand_more` | `e80c` / `e5cf` | Assist chip trailing |
| **Streak** | `local_fire_department` | `e46b` | Assist chip leading |
| **Sync Status** | `cloud_done` / `cloud_off` | `e2b8` / `e2c4` | Icon button with badge |
| **Font Size** | `format_size` | `e24d` | Solver top app bar |
| **Bookmark** | `bookmark_outline` / `bookmark` | `e899` / `e899` | Toggle button |
| **Bookmark Folder** | `folder_open` | `e2c7` | Long-press dialog |
| **Question Palette** | `grid_view` | `e3ee` | Solver top app bar |
| **Overflow Menu** | `more_vert` | `e5d4` | Solver top app bar |
| **Dark/AMOLED Toggle** | `dark_mode` / `contrast` | `e51c` / `e653` | Overflow menu |
| **Report Error** | `bug_report` | `e868` | Overflow menu |
| **Close/Pause** | `close` / `pause` | `e5cd` / `e037` | Solver leading |

---

## Subject Icons (40dp in 48dp tonal avatar containers)

Each subject gets a unique Material Symbol in a tinted circular container:

| Subject | Icon | Codepoint | Tint Color (Light) | Tint Color (Dark) |
|---------|------|-----------|-------------------|-------------------|
| **Anatomy** | `accessibility` | `e84e` | `primaryContainer` | `primaryContainer` |
| **Physiology** | `favorite` | `e87d` | `errorContainer` | `errorContainer` |
| **Biochemistry** | `science` | `e8ea` | `secondaryContainer` | `secondaryContainer` |
| **Pathology** | `biotech` | `e9db` | `tertiaryContainer` | `tertiaryContainer` |
| **Microbiology** | `bug_report` | `e868` | `successContainer` | `successContainer` |
| **Pharmacology** | `medication` | `e8cd` | `warningContainer` | `warningContainer` |
| **Forensic Medicine** | `gavel` | `e3d9` | `surfaceContainerHigh` | `surfaceContainerHigh` |
| **Community Medicine** | `groups` | `e7ef` | `primaryContainer` | `primaryContainer` |
| **Medicine** | `local_hospital` | `e541` | `errorContainer` | `errorContainer` |
| **Surgery** | `medical_services` | `e3d4` | `tertiaryContainer` | `tertiaryContainer` |
| **OBGYN** | `pregnant_woman` | `e31c` | `secondaryContainer` | `secondaryContainer` |
| **Pediatrics** | `child_care` | `e58c` | `successContainer` | `successContainer` |
| **Ophthalmology** | `visibility` | `e8f4` | `primaryContainer` | `primaryContainer` |
| **ENT** | `hearing` | `e023` | `tertiaryContainer` | `tertiaryContainer` |
| **Orthopedics** | `accessibility_new` | `e92c` | `warningContainer` | `warningContainer` |
| **Radiology** | `radiology` | `e3d0` | `surfaceContainerHigh` | `surfaceContainerHigh` |
| **Anesthesiology** | `bedtime` | `e7d5` | `secondaryContainer` | `secondaryContainer` |
| **Psychiatry** | `psychology` | `e8f1` | `tertiaryContainer` | `tertiaryContainer` |
| **Dermatology** | `skin` | `e3f1` | `successContainer` | `successContainer` |

> **Implementation**: Icons rendered at 40dp inside 48dp circular `Surface` with subject-specific `containerColor`.

---

## Question State Icons (24dp)

| State | Icon | Codepoint | Container Color |
|-------|------|-----------|-----------------|
| **Correct** | `check_circle` | `e86c` | `successContainer` |
| **Incorrect** | `cancel` | `e5c9` | `errorContainer` |
| **Marked for Review** | `flag` | `e14b` | `tertiaryContainer` |
| **Guessed** | `help` / `psychology` | `e887` / `e8f1` | `warningContainer` |
| **Bookmarked** | `bookmark` | `e899` | `primaryContainer` |
| **Unattempted** | `radio_button_unchecked` | `e837` | `surfaceVariant` |
| **Locked (CBT)** | `lock` | `e897` | `surfaceVariant` |

---

## Media & IBQ Icons (24dp)

| Media Type | Icon | Codepoint |
|------------|------|-----------|
| **Image/Photo** | `image` | `e3f4` |
| **X-Ray / Radiology** | `radiology` | `e3d0` |
| **ECG** | `monitor_heart` | `e5e2` |
| **CT/MRI** | `mri_scanner` | `e3d1` |
| **Pathology Slide** | `biotech` | `e9db` |
| **Dermatology** | `skin` | `e3f1` |
| **Instrument** | `construction` | `e3b5` |
| **Ophthalmology** | `visibility` | `e8f4` |
| **Video** | `videocam` | `e04d` |
| **Audio** | `volume_up` | `e04f` |

---

## Revision & Special Feature Icons

| Feature | Icon | Codepoint | Usage |
|---------|------|-----------|-------|
| **Mistake Notebook** | `edit_note` | `e062` | Home grid, nav |
| **Flashcards** | `style` | `e41b` | Home grid, SRS screen |
| **Image Bank** | `photo_library` | `e421` | Home grid, IBQ screen |
| **Bookmarks** | `bookmark` | `e899` | Home grid, manager |
| **Weak Areas** | `trending_down` | `e8e6` | Analytics |
| **Strong Areas** | `trending_up` | `e8e5` | Analytics |
| **Time Trap** | `timer_off` | `e423` | Analytics matrix |
| **High Yield** | `star` | `e838` | Tags, badges |
| **Repeat Topic** | `repeat` | `e042` | PYT connector |
| **Pearl/Treasure** | `lightbulb` / `diamond` | `e0b7` / `e87b` | Explanation pearl card |
| **Audio Play** | `volume_up` | `e04f` | Explanation audio |
| **Speed 1x/1.5x/2x** | `speed` | `e4eb` | Audio playback bar |
| **Zoom** | `zoom_in` / `zoom_out` | `e8ff` / `e900` | IBQ lightbox |
| **Brightness/Contrast** | `contrast` | `e653` | Radiology lightbox slider |
| **Flip Card** | `flip_camera_android` | `e87a` | Flashcard, IBQ flip |
| **Folder Create** | `create_new_folder` | `e2c7` | Bookmarks FAB |

---

## Feedback & System Icons

| State | Icon | Codepoint |
|-------|------|-----------|
| **Success/Check** | `check_circle` | `e86c` |
| **Error/Alert** | `error` | `e000` |
| **Warning** | `warning` | `e002` |
| **Info** | `info` | `e88e` |
| **Loading** | `progress_activity` | `e8d5` |
| **Empty State** | `inbox` / `sentiment_dissatisfied` | `e156` / `e813` |
| **Offline** | `cloud_off` | `e2c4` |
| **Sync** | `sync` | `e627` |
| **Download** | `download` | `e2c4` |
| **Upload** | `upload` | `e2c5` |

---

## Compose Implementation

```kotlin
// Icons.kt
@Composable
fun MedExamIcon(
    imageVector: ImageVector,
    size: Dp = 24.dp,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    weight: Int = 400, // 400 outlined, 600 filled
    modifier: Modifier = Modifier
) {
    Icon(
        imageVector = imageVector.copy(
            defaultWidth = size,
            defaultHeight = size,
            // Apply weight via viewport scaling or use separate filled/outlined vectors
        ),
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

// Subject Icon Avatar (40dp icon in 48dp tonal container)
@Composable
fun SubjectIconAvatar(
    subject: SubjectCategory,
    modifier: Modifier = Modifier.size(48.dp)
) {
    val colors = MaterialTheme.colorScheme
    val (icon, containerColor) = subject.iconData

    Surface(
        modifier = modifier.clip(CircleShape),
        containerColor = containerColor,
        contentColor = colors.onSurface,
        tonalElevation = 0.dp,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.onSurface.copy(alpha = 0.8f),
            modifier = Modifier.size(40.dp).align(Alignment.Center)
        )
    }
}

// Navigation Bar Icon (switches weight on selection)
@Composable
fun NavBarIcon(
    selected: Boolean,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Icon(
        imageVector = if (selected) icon.filled() else icon.outlined(),
        contentDescription = null,
        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.size(24.dp)
    )
}

// Option Card Badge (A/B/C/D)
@Composable
fun OptionBadge(
    label: String,
    state: OptionState,
    modifier: Modifier = Modifier
) {
    val (containerColor, contentColor) = when (state) {
        OptionState.Default -> MaterialTheme.colorScheme.surfaceContainerLow to MaterialTheme.colorScheme.onSurface
        OptionState.Selected -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        OptionState.Correct -> MaterialTheme.colorScheme.successContainer to MaterialTheme.colorScheme.onSuccessContainer
        OptionState.Incorrect -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        OptionState.StruckThrough -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.38f) to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier
            .size(32.dp)
            .clip(CircleShape),
        containerColor = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.merge(tabularFiguresStyle),
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

// Palette Tile (44dp rounded square)
@Composable
fun PaletteTile(
    number: Int,
    status: PaletteStatus,
    modifier: Modifier = Modifier.size(44.dp)
) {
    val (containerColor, contentColor, icon) = when (status) {
        PaletteStatus.NotVisited -> MaterialTheme.colorScheme.surfaceContainerLow to MaterialTheme.colorScheme.onSurfaceVariant to null
        PaletteStatus.Answered -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer to Icons.Default.Check
        PaletteStatus.NotAnswered -> MaterialTheme.colorScheme.surfaceContainer to MaterialTheme.colorScheme.onSurfaceVariant to null
        PaletteStatus.Marked -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer to Icons.Default.Flag
        PaletteStatus.AnsweredAndMarked -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer to Icons.Default.Flag // + check overlay
        PaletteStatus.Locked -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f) to MaterialTheme.colorScheme.outline to Icons.Default.Lock
    }

    Surface(
        modifier = modifier.clip(MaterialTheme.shapes.small),
        containerColor = containerColor,
        contentColor = contentColor,
        border = if (status == PaletteStatus.AnsweredAndMarked) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else BorderStroke.Zero,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number.toString(),
                style = MaterialTheme.typography.labelLarge.merge(tabularFiguresStyle),
            )
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp),
                    tint = contentColor
                )
            }
        }
    }
}
```

---

## Icon Loading Strategy

```kotlin
// Use Material Symbols via Google Fonts (downloadable font)
// Or bundle as XML VectorDrawables for offline-first

// build.gradle.kts (app)
dependencies {
    implementation("androidx.compose.material:material-icons-extended") // Core set
    // For full Material Symbols Rounded, use downloadable font:
    implementation("com.google.android.gms:play-services-fonts:16.1.0")
}

// Font Request for Material Symbols Rounded
val materialSymbolsRounded = FontRequest(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    query = "Material Symbols Rounded",
    certificates = R.array.com_google_android_gms_fonts_certs
)

// Theme.kt
val MaterialSymbolsRounded = FontFamily(
    Font(materialSymbolsRounded, FontWeight.Normal),      // 400
    Font(materialSymbolsRounded, FontWeight.Medium),      // 500
    Font(materialSymbolsRounded, FontWeight.SemiBold),    // 600
)
```