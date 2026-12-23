package com.example.engine

import java.util.Locale
import kotlin.math.ceil

data class TextStats(
    val words: Int,
    val characters: Int,
    val charactersNoSpaces: Int,
    val lines: Int,
    val sentences: Int,
    val readingTimeSeconds: Int,
)

enum class TextCaseMode(val label: String) {
    UPPERCASE("UPPERCASE"),
    LOWERCASE("lowercase"),
    TITLE_CASE("Title Case"),
    SENTENCE_CASE("Sentence case"),
    TOGGLE_CASE("tOGGLE cASE"),
}

object TextUtilityEngine {

    private val WORD_REGEX = Regex("\\S+")
    private val SENTENCE_SPLIT_REGEX = Regex("[.!?]+(?:\\s+|$)")

    fun analyze(text: String): TextStats {
        if (text.isEmpty()) {
            return TextStats(
                words = 0,
                characters = 0,
                charactersNoSpaces = 0,
                lines = 0,
                sentences = 0,
                readingTimeSeconds = 0,
            )
        }
        val words = WORD_REGEX.findAll(text).count()
        val characters = text.length
        val charactersNoSpaces = text.count { !it.isWhitespace() }
        val lines = text.lines().count { it.isNotEmpty() }.coerceAtLeast(if (charactersNoSpaces > 0) 1 else 0)
        val sentences = if (words == 0) {
            0
        } else {
            val splits = text.trim()
                .split(SENTENCE_SPLIT_REGEX)
                .count { it.isNotBlank() }
            splits.coerceAtLeast(1)
        }
        // ~200 words per minute average reading speed
        val readingTimeSeconds = if (words == 0) 0 else ceil((words / 200.0) * 60.0).toInt().coerceAtLeast(1)
        return TextStats(
            words = words,
            characters = characters,
            charactersNoSpaces = charactersNoSpaces,
            lines = lines,
            sentences = sentences,
            readingTimeSeconds = readingTimeSeconds,
        )
    }

    fun convertCase(text: String, mode: TextCaseMode, locale: Locale = Locale.getDefault()): String {
        if (text.isEmpty()) return text
        return when (mode) {
            TextCaseMode.UPPERCASE -> text.uppercase(locale)
            TextCaseMode.LOWERCASE -> text.lowercase(locale)
            TextCaseMode.TITLE_CASE -> toTitleCase(text, locale)
            TextCaseMode.SENTENCE_CASE -> toSentenceCase(text, locale)
            TextCaseMode.TOGGLE_CASE -> toToggleCase(text, locale)
        }
    }

    fun toTitleCase(text: String, locale: Locale = Locale.getDefault()): String {
        val sb = StringBuilder(text.length)
        var capitalizeNext = true
        for (ch in text) {
            if (ch.isLetterOrDigit()) {
                sb.append(
                    if (capitalizeNext) {
                        ch.toString().uppercase(locale)
                    } else {
                        ch.toString().lowercase(locale)
                    },
                )
                capitalizeNext = false
            } else {
                sb.append(ch)
                capitalizeNext = ch.isWhitespace() || ch == '-' || ch == '/' || ch == '(' || ch == '"'
            }
        }
        return sb.toString()
    }

    fun toSentenceCase(text: String, locale: Locale = Locale.getDefault()): String {
        val sb = StringBuilder(text.length)
        var capitalizeNext = true
        for (ch in text) {
            if (ch.isLetter()) {
                sb.append(
                    if (capitalizeNext) {
                        ch.toString().uppercase(locale)
                    } else {
                        ch.toString().lowercase(locale)
                    },
                )
                capitalizeNext = false
            } else {
                sb.append(ch)
                if (ch == '.' || ch == '!' || ch == '?' || ch == '\n') {
                    capitalizeNext = true
                }
            }
        }
        return sb.toString()
    }

    fun toToggleCase(text: String, locale: Locale = Locale.getDefault()): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            sb.append(
                when {
                    ch.isUpperCase() -> ch.toString().lowercase(locale)
                    ch.isLowerCase() -> ch.toString().uppercase(locale)
                    else -> ch.toString()
                },
            )
        }
        return sb.toString()
    }

    fun cleanWhitespace(text: String): String =
        text.lines()
            .joinToString("\n") { line ->
                line.trim().replace(Regex("[ \\t\\x0B\\f\\r]+"), " ")
            }
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()

    fun removeBlankLines(text: String): String =
        text.lines()
            .filter { it.isNotBlank() }
            .joinToString("\n") { it.trim() }
}
