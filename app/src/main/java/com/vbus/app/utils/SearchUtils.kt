package com.vbus.app.utils

import kotlin.math.min

object SearchUtils {

    /**
     * Calculates the Levenshtein distance between two strings.
     * The lower the distance, the more similar the strings are.
     */
    fun levenshteinDistance(s1: String, s2: String): Int {
        val dp = Array(s1.length + 1) { IntArray(s2.length + 1) }

        for (i in 0..s1.length) dp[i][0] = i
        for (j in 0..s2.length) dp[0][j] = j

        for (i in 1..s1.length) {
            for (j in 1..s2.length) {
                val cost = if (s1[i - 1].lowercaseChar() == s2[j - 1].lowercaseChar()) 0 else 1
                dp[i][j] = minOf(
                    dp[i - 1][j] + 1,
                    dp[i][j - 1] + 1,
                    dp[i - 1][j - 1] + cost
                )
            }
        }
        return dp[s1.length][s2.length]
    }

    /**
     * Returns true if the query is a "fuzzy" match for the target.
     * @param threshold Maximum allowed distance relative to the target length.
     */
    fun isFuzzyMatch(query: String, target: String, threshold: Double = 0.4): Boolean {
        if (query.isEmpty()) return true
        if (target.lowercase().contains(query.lowercase())) return true
        
        val distance = levenshteinDistance(query, target)
        val normalizedDistance = distance.toDouble() / target.length.coerceAtLeast(1)
        
        return normalizedDistance <= threshold
    }
}
