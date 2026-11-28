#!/usr/bin/env kotlin

/**
 * Script to parse MARROW HTML exports and generate JSON question files
 *
 * Usage: kotlin parse_pyqs.kts [html_dir] [output_dir] [media_dir]
 *
 * Default paths:
 *   html_dir: /root/MedExam
 *   output_dir: /root/MedPrepApp/app/src/main/assets
 *   media_dir: /root/MedPrepApp/app/src/main/assets
 */

import com.medexam.app.data.parser.PyqHtmlParser
import com.medexam.app.data.parser.PyqJsonExporter
import com.medexam.app.data.parser.ParseAndExportMain
import java.io.File

@file:DependsOn("org.jetbrains.kotlin:kotlin-stdlib:2.0.0")
@file:DependsOn("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.3")
@file:DependsOn("androidx.room:room-runtime:2.6.1")
@file:DependsOn("androidx.room:room-ktx:2.6.1")

fun main(args: Array<String>) {
    val htmlDir = if (args.isNotEmpty()) File(args[0]) else File("/root/MedExam")
    val outputDir = if (args.size > 1) File(args[1]) else File("/root/MedPrepApp/app/src/main/assets")
    val mediaDir = if (args.size > 2) File(args[2]) else File("/root/MedPrepApp/app/src/main/assets")

    println("=== MedExam PYQ HTML to JSON Converter ===")
    println("HTML Source: ${htmlDir.absolutePath}")
    println("JSON Output: ${outputDir.absolutePath}")
    println("Media Output: ${mediaDir.absolutePath}")
    println()

    if (!htmlDir.exists()) {
        println("ERROR: HTML directory does not exist: ${htmlDir.absolutePath}")
        System.exit(1)
    }

    ParseAndExportMain.main(arrayOf(htmlDir.absolutePath, outputDir.absolutePath, mediaDir.absolutePath))
}