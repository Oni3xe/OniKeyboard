package com.oni3xe.cybrkeyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PrivacySourceTest {
    @Test fun manifestAsksForNothingAndDisablesBackup() {
        val text = File("src/main/AndroidManifest.xml").readText()
        assertTrue(text.contains("""android:allowBackup="false""""))
        assertTrue(text.contains("android.permission.BIND_INPUT_METHOD"))
        assertTrue(text.contains("@xml/method"))
        val perms = Regex("""<uses-permission\b[^>]*>""").findAll(text).map { it.value }.toList()
        assertEquals(listOf("INTERNET", "ACCESS_NETWORK_STATE").size, perms.size)
        assertTrue(perms.all { it.contains("""tools:node="remove"""") })
        assertTrue(text.contains("android.permission.INTERNET"))
        assertTrue(!text.contains("android.permission.VIBRATE"))
    }

    @Test fun sourcesDoNotRecordWhatWasTyped() {
        val root = File("src/main")
        assertTrue(root.isDirectory)
        val banned = listOf(
            "android.util.Log",
            "Log.d",
            "Log.e",
            "Log.i",
            "Log.v",
            "Log.w",
            "Log.wtf",
            "println(",
            "Timber",
            "Firebase",
            "Crashlytics",
            "Sentry",
            "http://",
            "https://",
            "getExtractedText",
            "setPrimaryClip",
        )
        val hits = root.walkTopDown()
            .filter { it.isFile && it.extension in setOf("kt", "xml") }
            .flatMap { file ->
                // XML namespace URIs are not endpoints. Kotlin sources are checked for both.
                val needles = if (file.extension == "xml") banned.filterNot { it.startsWith("http") } else banned
                file.readLines().mapIndexedNotNull { index, line ->
                    val hit = needles.firstOrNull { needle -> line.contains(needle) } ?: return@mapIndexedNotNull null
                    "${file.path}:${index + 1}: $hit"
                }
            }
            .toList()
        assertEquals(emptyList<String>(), hits)
    }
}
