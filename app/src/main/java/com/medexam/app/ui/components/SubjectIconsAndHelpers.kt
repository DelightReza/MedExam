package com.medexam.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.graphics.vector.ImageVector
import java.util.Locale

fun subjectIconFor(iconKey: String): ImageVector = when (iconKey) {
    "accessibility" -> Icons.Rounded.Accessibility
    "monitor_heart" -> Icons.Rounded.MonitorHeart
    "science" -> Icons.Rounded.Science
    "biotech" -> Icons.Rounded.Biotech
    "medication" -> Icons.Rounded.Medication
    "coronavirus" -> Icons.Rounded.Coronavirus
    "gavel" -> Icons.Rounded.Gavel
    "public" -> Icons.Rounded.Public
    "hearing" -> Icons.Rounded.Hearing
    "visibility" -> Icons.Rounded.Visibility
    "medical_services" -> Icons.Rounded.MedicalServices
    "healing" -> Icons.Rounded.Healing
    "pregnant_woman" -> Icons.Rounded.PregnantWoman
    "child_care" -> Icons.Rounded.ChildCare
    "accessibility_new" -> Icons.Rounded.AccessibilityNew
    "spa" -> Icons.Rounded.Spa
    "psychology" -> Icons.Rounded.Psychology
    "radiology" -> Icons.Rounded.DocumentScanner
    "air" -> Icons.Rounded.Air
    else -> Icons.Rounded.LocalHospital
}

fun formatTimerMmSs(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

fun formatScoreNumber(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }
}
