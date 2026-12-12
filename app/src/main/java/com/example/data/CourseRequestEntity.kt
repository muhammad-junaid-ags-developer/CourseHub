package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "course_requests")
data class CourseRequestEntity(
  @PrimaryKey
  val id: String,
  val username: String,
  val userId: String = "",
  val userEmail: String = "",
  val requestedTitle: String,
  val details: String,
  val preferredLevel: String = "All Levels",
  val status: String = "Under Review",
  val createdAt: Long = System.currentTimeMillis(),
  val adminNotes: String = "",
)
