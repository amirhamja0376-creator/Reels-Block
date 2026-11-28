package com.example.service

import android.view.accessibility.AccessibilityNodeInfo
import com.example.data.model.EducationalContentCatalog

sealed interface ContentClassification {
    data class EducationalAllowed(val categoryId: String, val categoryTitle: String) : ContentClassification
    data class Restricted(val reasonTitle: String) : ContentClassification
}

/**
 * Classifies short-form video screens using locally readable accessibility text
 * (visible captions, hashtags, titles, and content descriptions).
 *
 * Platforms do not provide private category APIs to third-party apps; when no
 * readable educational metadata is present or entertainment signals appear,
 * Study Mode conservatively restricts the feed to protect focus.
 */
object EducationalContentClassifier {

    fun collectVisibleText(root: AccessibilityNodeInfo?, maxNodes: Int = 120): String {
        if (root == null) return ""
        val builder = StringBuilder()
        val stack = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        stack.addLast(root to 0)
        var visited = 0

        while (stack.isNotEmpty() && visited < maxNodes) {
            val (node, depth) = stack.removeLast()
            visited++

            val text = node.text?.toString()?.trim()
            if (!text.isNullOrEmpty() && text.length <= 240) {
                builder.append(' ').append(text)
            }
            val desc = node.contentDescription?.toString()?.trim()
            if (!desc.isNullOrEmpty() && desc.length <= 240) {
                builder.append(' ').append(desc)
            }

            if (depth < 12) {
                for (i in 0 until node.childCount) {
                    val child = node.getChild(i) ?: continue
                    stack.addLast(child to (depth + 1))
                }
            }
        }
        return builder.toString()
    }

    fun classifyText(
        rawVisibleText: String,
        studyModeEnabled: Boolean,
        enabledEducationalCategoryIds: Set<String>
    ): ContentClassification {
        if (!studyModeEnabled) {
            return ContentClassification.Restricted("Short-Form Video Protection")
        }

        val normalized = rawVisibleText.lowercase()
        if (normalized.isBlank()) {
            return ContentClassification.Restricted("Unverified Short-Form Feed")
        }

        // First check explicit distracting/entertainment signals
        val blockedMatch = EducationalContentCatalog.blockedCategories.firstOrNull { cat ->
            cat.keywords.any { kw -> containsWordOrTag(normalized, kw) }
        }
        if (blockedMatch != null) {
            return ContentClassification.Restricted(blockedMatch.title)
        }

        // Check user-selected allowed educational categories
        val allowedMatch = EducationalContentCatalog.allowedCategories
            .filter { it.id in enabledEducationalCategoryIds }
            .firstOrNull { cat ->
                cat.keywords.any { kw -> containsWordOrTag(normalized, kw) }
            }

        return if (allowedMatch != null) {
            ContentClassification.EducationalAllowed(
                categoryId = allowedMatch.id,
                categoryTitle = allowedMatch.title
            )
        } else {
            ContentClassification.Restricted("Entertainment / Non-Study Content")
        }
    }

    private fun containsWordOrTag(haystack: String, keyword: String): Boolean {
        val kw = keyword.lowercase()
        if (kw.contains(' ')) {
            return haystack.contains(kw)
        }
        val index = haystack.indexOf(kw)
        if (index < 0) return false
        val beforeOk = index == 0 || !haystack[index - 1].isLetterOrDigit()
        val afterIdx = index + kw.length
        val afterOk = afterIdx >= haystack.length || !haystack[afterIdx].isLetterOrDigit()
        return (beforeOk && afterOk) || haystack.contains("#$kw")
    }
}
