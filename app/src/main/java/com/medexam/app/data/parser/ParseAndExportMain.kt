package com.medexam.app.data.parser

import java.io.File

/**
 * Main entry point to parse HTML files and export to JSON structure
 * Run this as a standalone Kotlin script or via Gradle
 */
fun main(args: Array<String>) {
    val htmlDir = if (args.isNotEmpty()) File(args[0]) else File("/root/MedExam")
    val outputDir = if (args.size > 1) File(args[1]) else File("/root/MedPrepApp/app/src/main/assets")
    val mediaDir = if (args.size > 2) File(args[2]) else File("/root/MedPrepApp/app/src/main/assets")

    println("=== MedExam PYQ HTML to JSON Converter ===")
    println("HTML Source: ${htmlDir.absolutePath}")
    println("JSON Output: ${outputDir.absolutePath}")
    println("Media Output: ${mediaDir.absolutePath}")
    println()

    val parser = PyqHtmlParser()
    val exporter = PyqJsonExporter(outputDir, mediaDir)

    val allFolderTrees = mutableListOf<FolderTree>()

    // Parse each HTML file
    val htmlFiles = listOf(
        "MARROW_FMGE_PYQs.html",
        "Marrow PYQs.html",
        "Marrow PYQs (1).html"
    )

    for (htmlFile in htmlFiles) {
        val file = File(htmlDir, htmlFile)
        if (file.exists()) {
            println("Parsing: $htmlFile")
            val content = file.readText()
            try {
                val folderTree = parser.parseFolderTree(content)
                allFolderTrees.add(folderTree)
                println("  Found ${folderTree.folders.size} subject folders")
                var totalTests = 0
                var totalQuestions = 0
                for (folder in folderTree.folders) {
                    totalTests += folder.tests.size
                    for (test in folder.tests) {
                        totalQuestions += test.num_questions
                    }
                }
                println("  Total tests: $totalTests, Total questions: $totalQuestions")
            } catch (e: Exception) {
                println("  ERROR: ${e.message}")
                e.printStackTrace()
            }
        } else {
            println("File not found: $htmlFile")
        }
    }

    if (allFolderTrees.isNotEmpty()) {
        println()
        println("Exporting to JSON structure...")
        exporter.exportAll(allFolderTrees)
    } else {
        println("No data parsed. Check HTML files.")
    }
}