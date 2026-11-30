# MedExam Material 3 Motion & Elevation Tokens

---

## Motion: Easing Curves (M3 Standard)

| Curve | Cubic-Bezier | Usage |
|-------|--------------|-------|
| **Emphasized (Default)** | `cubic-bezier(0.2, 0.0, 0, 1.0)` | Most transitions: card expand, screen navigation, sheet open/close |
| **Emphasized Decelerate** | `cubic-bezier(0.0, 0.0, 0.2, 1.0)` | Entering animations: fade in, scale up |
| **Emphasized Accelerate** | `cubic-bezier(0.4, 0.0, 1.0, 1.0)` | Exiting animations: fade out, scale down |
| **Standard** | `cubic-bezier(0.4, 0.0, 0.2, 1.0)` | Minor state changes: hover, focus, chip selection |
| **Linear** | `cubic-bezier(0.0, 0.0, 1.0, 1.0)` | Progress indicators, loading |

---

## Motion: Duration Tokens

| Duration Token | Time | Usage |
|----------------|------|-------|
| **Extra Short** | 50ms | Ripple, micro-interactions |
| **Short** | 100ms | Chip press, button press, toggle |
| **Medium (Default)** | 200ms | Standard transitions, sheet peek |
| **Long** | 300ms | **Container Transform**, Shared Axis, full sheet open |
| **Extra Long** | 400ms | Complex hero transitions, full-screen dialogs |

---

## Motion: Transition Patterns

### 1. Container Transform (Primary Navigation)
**Use**: Subject card → Topic drill-down, Home hero → Module start, Search → Results

```kotlin
// Compose: AnimatedContent with shared element transition
AnimatedContent(
    targetState = destination,
    transitionSpec = {
        // Container Transform: shared image/icon + container morph
        fadeIn(animationSpec = tween(300, easing = EmphasizedEasing)) +
        slideIntoContainer(animationSpec = tween(300, easing = EmphasizedEasing)) +
        scaleIn(animationSpec = tween(300, easing = EmphasizedEasing))
    } with
    fadeOut(animationSpec = tween(200, easing = EmphasizedAccelerateEasing)) +
    slideOutOfContainer(animationSpec = tween(200, easing = EmphasizedAccelerateEasing)) +
    scaleOut(animationSpec = tween(200, easing = EmphasizedAccelerateEasing))
) { state ->
    when (state) {
        is NavDestination.SubjectDetail -> SubjectDetailScreen(subject = state.subject)
        is NavDestination.TopicDrillDown -> TopicDrillDownScreen(topic = state.topic)
        // ...
    }
}
```

**Key Elements**:
- Shared element: Subject icon/avatar (40dp → 56dp)
- Container: `surfaceContainerLow` card → `surfaceContainer` detail header
- Duration: 300ms Emphasized

### 2. Shared Axis (Sequential Questions)
**Use**: Next/Previous between questions in solver, PYP section transitions

```kotlin
// Horizontal Shared Axis for question flow
HorizontalSharedAxisTransition(
    animationSpec = tween(250, easing = EmphasizedEasing)
)
```

- **Forward (Next)**: Slide from trailing edge (end → center)
- **Backward (Previous)**: Slide from leading edge (start → center)
- Shared axis: Vertical center alignment maintained
- Duration: 250ms Emphasized

### 3. Fade Through (Mode Switching)
**Use**: Practice Mode ↔ CBT Mode, Light ↔ Dark theme toggle

```kotlin
FadeThroughTransition(
    animationSpec = tween(300, easing = EmphasizedEasing)
)
```

### 4. Bottom Sheet / Side Sheet Transitions

| Sheet Type | Enter | Exit | Duration | Easing |
|------------|-------|------|----------|--------|
| **Modal Bottom Sheet** | Slide up + fade | Slide down + fade | 300ms | Emphasized |
| **Side Sheet (Tablet)** | Slide from start/end + fade | Slide to start/end + fade | 300ms | Emphasized |
| **Full-Screen Dialog** | Fade + scale (0.95→1.0) | Fade + scale (1.0→0.95) | 300ms | Emphasized |
| **Search Expand** | Height expand + fade | Height collapse + fade | 250ms | Emphasized |

---

## Motion: Component-Level Animations

| Component | Trigger | Animation | Duration | Easing |
|-----------|---------|-----------|----------|--------|
| **Button Press** | Press | Scale 0.95 + ripple | 100ms | Standard |
| **Chip Select** | Tap | Container color morph | 150ms | Standard |
| **Segmented Button** | Select | Indicator slide | 200ms | Emphasized |
| **Option Card Select** | Tap | Container fill + stroke | 150ms | Standard |
| **Palette Tile** | Tap/Update | Color morph + scale 1.05 | 100ms | Standard |
| **Progress Indicator** | Value change | Linear interpolate | 300ms | Linear |
| **Circular Progress** | Value change | Stroke trim animate | 500ms | EmphasizedDecelerate |
| **Accordion Expand** | Tap chevron | Height + rotation | 250ms | Emphasized |
| **Tab Switch** | Select | Indicator slide + crossfade | 200ms | Emphasized |
| **FAB Expand** | Press | Extended FAB label fade | 200ms | Emphasized |
| **Snackbar** | Show | Slide up + fade | 250ms | EmphasizedDecelerate |
| **Tooltip** | Long press | Scale 0.8→1.0 + fade | 150ms | EmphasizedDecelerate |

---

## Motion: Reduced Motion Support

**Always respect** `prefers-reduced-motion` / Android `Settings.Global.TRANSITION_ANIMATION_SCALE = 0`

```kotlin
// Compose: Conditional animation
val reducedMotion = LocalConfiguration.current.reducedMotionEnabled
val duration = if (reducedMotion) 0 else 300
val easing = if (reducedMotion) LinearEasing else EmphasizedEasing
```

---

## Elevation: Tonal Surface Hierarchy (No Drop Shadows)

MedExam **does not use** `elevation`, `shadow`, or `Box(Modifier.shadow())`.  
Elevation is communicated **exclusively through Surface Container roles**.

### Surface Container Elevation Scale

| Visual Level | Surface Token | Hex (Light) | Hex (Dark) | Typical Components |
|--------------|---------------|-------------|------------|-------------------|
| **Level 0** (Canvas) | `surface` | `#FEFEFD` | `#121414` | Screen background |
| **Level 1** (Low) | `surfaceContainerLowest` | `#FFFFFF` | `#0D0E0E` | Top app bar, search bar |
| **Level 2** (Card Default) | `surfaceContainerLow` | `#F5FBFB` | `#1A1C1C` | List items, standard cards |
| **Level 3** (Card Emphasized) | `surfaceContainer` | `#EBF2F2` | `#1E2020` | Content cards, topic cards |
| **Level 4** (High Emphasis) | `surfaceContainerHigh` | `#E1E9E9` | `#282A2A` | Hero cards, bottom sheets |
| **Level 5** (Highest/Modal) | `surfaceContainerHighest` | `#D7E0E0` | `#323434` | Modal dialogs, side sheets |

### Component Elevation Mapping

| Component | Surface Role | Border |
|-----------|--------------|--------|
| **Screen Background** | `surface` | None |
| **Top App Bar** | `surfaceContainerLowest` | None (scroll: tint to `surfaceContainerLow`) |
| **Bottom App Bar** | `surfaceContainer` | Top divider `outlineVariant` |
| **Navigation Bar** | `surfaceContainer` | Top divider `outlineVariant` |
| **Standard Card (List Item)** | `surfaceContainerLow` | None |
| **Subject List Card** | `surfaceContainerLow` | None |
| **Topic Accordion Card** | `surfaceContainer` | Divider `outlineVariant` between items |
| **Option Card (Default)** | `surfaceContainerLow` | `outlineVariant` 1dp stroke |
| **Option Card (Selected)** | `primaryContainer` | `primary` 2dp stroke |
| **Hero Card (Home/Results)** | `primaryContainer` / `secondaryContainer` | None |
| **Modal Bottom Sheet** | `surfaceContainerHighest` | None (top corners 28dp) |
| **Side Sheet** | `surfaceContainerHighest` | Trailing/leading divider `outlineVariant` |
| **Full-Screen Dialog** | `surfaceContainerHighest` | None |
| **Dropdown Menu** | `surfaceContainerHigh` | `outlineVariant` 1dp |
| **Tooltip** | `surfaceContainerHigh` | None |
| **Snackbar** | `surfaceContainerHigh` | None |
| **Search Bar** | `surfaceContainerHigh` | `outlineVariant` 1dp (focus: `primary` 2dp) |
| **Text Field** | `surfaceContainerLow` | `outlineVariant` 1dp (focus: `primary` 2dp) |
| **Chip (Filled Tonal)** | `secondaryContainer` | None |
| **Chip (Outlined)** | `surfaceContainerLow` | `outlineVariant` 1dp |
| **Segmented Button (Selected)** | `secondaryContainer` | None |
| **FAB** | `primaryContainer` | None |

---

## Elevation: State Layer Opacity (M3 Standard)

Instead of shadows, M3 uses **state layers** (semi-transparent overlays) on interactive surfaces:

| State | Opacity (Light) | Opacity (Dark) | Applied To |
|-------|-----------------|----------------|------------|
| **Hover** | 8% (`onSurface` @ 0.08) | 10% (`onSurface` @ 0.10) | Cards, list items |
| **Focus** | 12% (`onSurface` @ 0.12) | 12% (`onSurface` @ 0.12) | Buttons, chips, text fields |
| **Press** | 12% (`onSurface` @ 0.12) | 12% (`onSurface` @ 0.12) | Buttons, chips, FAB |
| **Dragged** | 16% (`onSurface` @ 0.16) | 16% (`onSurface` @ 0.16) | Reorderable items |

> **Compose**: Use `Modifier.hoverable()`, `Modifier.focusable()`, `Modifier.clickable()` with `indication = rememberRipple()` or custom `Indication` for state layers.

---

## Compose Implementation

```kotlin
// Motion.kt
object MedExamMotion {
    // Durations
    val ExtraShort = 50.milliseconds
    val Short = 100.milliseconds
    val Medium = 200.milliseconds
    val Long = 300.milliseconds
    val ExtraLong = 400.milliseconds

    // Easing
    val Emphasized = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val EmphasizedDecelerate = CubicBezierEasing(0.0f, 0.0f, 0.2f, 1.0f)
    val EmphasizedAccelerate = CubicBezierEasing(0.4f, 0.0f, 1.0f, 1.0f)
    val Standard = CubicBezierEasing(0.4f, 0.0f, 0.2f, 1.0f)
    val Linear = LinearEasing

    // Transition specs
    val containerTransform = AnimatedContentTransitionSpec(
        enter = fadeIn(tween(Long, Emphasized)) +
                slideIntoContainer(tween(Long, Emphasized)) +
                scaleIn(tween(Long, Emphasized)),
        exit = fadeOut(tween(Medium, EmphasizedAccelerate)) +
                slideOutOfContainer(tween(Medium, EmphasizedAccelerate)) +
                scaleOut(tween(Medium, EmphasizedAccelerate)),
        sharedElement = ContainerTransform(
            tween(Long, Emphasized)
        )
    )

    val sharedAxisHorizontal = AnimatedContentTransitionSpec(
        enter = slideIntoContainer(AnimatedContentScope.SlideDirection.End, tween(Medium, Emphasized)) +
                fadeIn(tween(Short, Emphasized)),
        exit = slideOutOfContainer(AnimatedContentScope.SlideDirection.Start, tween(Medium, Emphasized)) +
                fadeOut(tween(Short, Emphasized)),
    )

    val fadeThrough = AnimatedContentTransitionSpec(
        enter = fadeIn(tween(Long, Emphasized)),
        exit = fadeOut(tween(Long, Emphasized)),
    )

    val bottomSheet = ModalBottomSheetDefaults.TransitionSpecs(
        enter = tween(Long, EmphasizedDecelerate),
        exit = tween(Medium, EmphasizedAccelerate),
    )

    val sideSheet = SideSheetDefaults.TransitionSpecs(
        enter = tween(Long, EmphasizedDecelerate),
        exit = tween(Medium, EmphasizedAccelerate),
    )
}

// Elevation.kt (Tonal Surface Helpers)
@Composable
fun SurfaceContainerLow(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = MaterialTheme.shapes.large,
        tonalElevation = 0.dp, // No shadow
    ) { content() }
}

@Composable
fun SurfaceContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = MaterialTheme.shapes.large,
        tonalElevation = 0.dp,
    ) { content() }
}

@Composable
fun SurfaceContainerHigh(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = MaterialTheme.shapes.extraLarge,
        tonalElevation = 0.dp,
    ) { content() }
}

@Composable
fun SurfaceContainerHighest(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = MaterialTheme.shapes.extraLarge,
        tonalElevation = 0.dp,
    ) { content() }
}

// Hero Card in Primary Container
@Composable
fun PrimaryHeroCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge),
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        tonalElevation = 0.dp,
    ) { content() }
}
```