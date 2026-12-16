package com.example.library

import java.text.Normalizer
import java.util.Locale

object SearchHelper {

    private val diacriticsRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val whitespaceRegex = Regex("\\s+")

    fun normalize(input: String): String {
        if (input.isBlank()) return ""
        val decomposed = Normalizer.normalize(input.trim(), Normalizer.Form.NFD)
        return diacriticsRegex.replace(decomposed, "")
            .lowercase(Locale.ROOT)
            .replace(whitespaceRegex, " ")
            .trim()
    }

    /**
     * Case- and diacritic-insensitive search matching all query words in order
     * (either as substrings in order or word prefixes in order).
     */
    fun matchesInOrder(candidateTitle: String, rawQuery: String): Boolean {
        val normQuery = normalize(rawQuery)
        if (normQuery.isEmpty()) return true
        val normCandidate = normalize(candidateTitle)
        if (normCandidate.contains(normQuery)) return true

        val queryTokens = normQuery.split(' ').filter { it.isNotEmpty() }
        var searchFrom = 0
        for (token in queryTokens) {
            val foundAt = normCandidate.indexOf(token, startIndex = searchFrom)
            if (foundAt < 0) return false
            searchFrom = foundAt + token.length
        }
        return true
    }
}
