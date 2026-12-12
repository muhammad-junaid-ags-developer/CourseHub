package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "courses")
data class CourseEntity(
  @PrimaryKey
  val id: String,
  val title: String,
  val category: String,
  val subtitle: String,
  val description: String,
  val instructor: String,
  val duration: String,
  val level: String,
  val price: String,
  val originalPrice: String = "",
  val rating: Double,
  val reviewCount: Int,
  val enrolledStudents: String,
  val colorHex: Long,
  val drawableName: String,
  val accessUrl: String = "",
  val summary: String = "",
  val objectives: String = "",
  val whatYouWillLearn: String = "",
  val imageUrls: String = "",
  val createdAt: Long = System.currentTimeMillis(),
  val isActive: Boolean = true,
) {
  fun calculateDiscountPercentage(): Int? {
    if (originalPrice.isBlank() || originalPrice.equals(price, ignoreCase = true)) return null
    val original = extractNumber(originalPrice)
    val current = extractNumber(price)
    if (original <= 0.0 || current <= 0.0 || original <= current) return null
    val percent = kotlin.math.round(((original - current) / original) * 100.0).toInt()
    return if (percent in 1..99) percent else null
  }

  private fun extractNumber(str: String): Double {
    val clean = str.replace(Regex("[^0-9.]"), "")
    return clean.toDoubleOrNull() ?: 0.0
  }
}
