package com.example.util

import com.example.data.CourseEntity
import com.example.ui.POPULAR_FIELDS

/**
 * Matches and ranks catalog courses against a user's selected interests and primary grind track.
 * Resolves UI labels (e.g. "Mobile App Development") to category keys ("Mobile Development")
 * and domain keywords so recommendations always surface accurately.
 */
object CourseRecommendationHelper {

  private val CATEGORY_KEYWORDS: Map<String, List<String>> = mapOf(
    "ai & machine learning" to listOf("artificial intelligence", "ai", "ml", "machine learning", "deep learning", "llm", "neural", "python", "data"),
    "artificial intelligence" to listOf("artificial intelligence", "ai", "ml", "machine learning", "deep learning", "llm"),
    "mobile app development" to listOf("mobile development", "mobile", "android", "kotlin", "compose", "ios", "swift", "flutter", "app dev"),
    "mobile development" to listOf("mobile development", "mobile", "android", "kotlin", "compose", "ios", "flutter"),
    "full-stack web dev" to listOf("web development", "web", "full-stack", "fullstack", "frontend", "backend", "react", "javascript", "typescript", "html", "css", "node", "software"),
    "web development" to listOf("web development", "web", "full-stack", "frontend", "backend", "react", "javascript", "software"),
    "ui/ux & design" to listOf("design & ux", "ui/ux", "ui", "ux", "design", "figma", "product design", "prototyping"),
    "design & ux" to listOf("design & ux", "ui/ux", "ui", "ux", "design", "figma"),
    "cloud & devops" to listOf("cloud & devops", "cloud", "devops", "aws", "azure", "gcp", "docker", "kubernetes", "ci/cd"),
    "cybersecurity & hacking" to listOf("cybersecurity", "security", "hacking", "ethical hacking", "network security", "pentest"),
    "cybersecurity" to listOf("cybersecurity", "security", "hacking", "network"),
    "data science & analytics" to listOf("data science", "data", "analytics", "sql", "python", "pandas", "statistics", "bi"),
    "data science" to listOf("data science", "data", "analytics", "python", "sql"),
    "game dev & 3d engines" to listOf("game development", "game", "unity", "unreal", "3d", "blender", "c#"),
    "game development" to listOf("game development", "game", "unity", "unreal", "3d"),
    "blockchain & web3" to listOf("blockchain", "web3", "solidity", "smart contract", "crypto", "defi"),
    "blockchain" to listOf("blockchain", "web3", "solidity", "crypto"),
  )

  private val STOP_WORDS = setOf(
    "and", "or", "the", "for", "with", "dev", "app", "other", "custom",
  )

  fun expandTerms(rawSelection: String): List<String> {
    val clean = rawSelection.trim()
    if (clean.isBlank()) return emptyList()
    val lower = clean.lowercase()

    val terms = linkedSetOf(lower)

    POPULAR_FIELDS.firstOrNull {
      it.label.equals(clean, ignoreCase = true) || it.categoryKey.equals(clean, ignoreCase = true)
    }?.let { field ->
      terms.add(field.label.lowercase())
      terms.add(field.categoryKey.lowercase())
    }

    CATEGORY_KEYWORDS[lower]?.let { synonyms ->
      terms.addAll(synonyms)
    }

    // Tokenize custom or compound inputs into meaningful keywords
    lower.split(Regex("[^a-z0-9+#]+"))
      .map { it.trim() }
      .filter { it.length >= 2 && it !in STOP_WORDS }
      .forEach { terms.add(it) }

    return terms.toList()
  }

  fun scoreCourse(
    course: CourseEntity,
    interests: List<String>,
    grindField: String,
  ): Int {
    if (grindField.isBlank() && interests.isEmpty()) return 0

    val category = course.category.lowercase()
    val title = course.title.lowercase()
    val subtitle = course.subtitle.lowercase()
    val description = course.description.lowercase()
    val summary = course.summary.lowercase()
    val whatYouWillLearn = course.whatYouWillLearn.lowercase()

    fun matchesField(term: String, weightMultiplier: Int): Int {
      var points = 0
      if (category.containsWholeOrPhrase(term)) points += 5 * weightMultiplier
      if (title.containsWholeOrPhrase(term)) points += 4 * weightMultiplier
      if (subtitle.containsWholeOrPhrase(term)) points += 2 * weightMultiplier
      if (description.containsWholeOrPhrase(term) ||
        summary.containsWholeOrPhrase(term) ||
        whatYouWillLearn.containsWholeOrPhrase(term)
      ) {
        points += 1 * weightMultiplier
      }
      return points
    }

    var totalScore = 0
    if (grindField.isNotBlank()) {
      for (term in expandTerms(grindField)) {
        totalScore += matchesField(term, weightMultiplier = 2)
      }
    }
    for (interest in interests) {
      if (interest.isBlank()) continue
      for (term in expandTerms(interest)) {
        totalScore += matchesField(term, weightMultiplier = 1)
      }
    }
    return totalScore
  }

  fun recommendCourses(
    courses: List<CourseEntity>,
    interests: List<String>,
    grindField: String,
  ): List<CourseEntity> {
    if (grindField.isBlank() && interests.isEmpty()) return emptyList()
    return courses
      .mapNotNull { course ->
        val score = scoreCourse(course, interests, grindField)
        if (score > 0) course to score else null
      }
      .sortedByDescending { it.second }
      .map { it.first }
  }

  private fun String.containsWholeOrPhrase(term: String): Boolean {
    if (term.isBlank()) return false
    // Short tokens (<= 3 chars like "ai", "ml", "ui", "ux", "3d") require word boundaries
    // so "ai" does not accidentally match "training" or "maintain".
    return if (term.length <= 3 && term.all { it.isLetterOrDigit() }) {
      Regex("\\b${Regex.escape(term)}\\b").containsMatchIn(this)
    } else {
      this.contains(term)
    }
  }
}
