package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "coach_messages",
  indices = [Index(value = ["accountKey", "timestamp"])],
)
data class CoachMessageEntity(
  @PrimaryKey val id: String,
  val accountKey: String,
  val sender: String,
  val text: String,
  val timestamp: Long,
  val isSyncedToCloud: Boolean = false,
) {
  fun toChatMessage(): ChatMessage {
    val parsedSender = MessageSender.entries.firstOrNull {
      it.name.equals(sender, ignoreCase = true)
    } ?: MessageSender.COACH
    return ChatMessage(
      id = id,
      sender = parsedSender,
      text = text,
      timestamp = timestamp,
    )
  }

  companion object {
    fun fromChatMessage(
      message: ChatMessage,
      accountKey: String,
      isSyncedToCloud: Boolean = false,
    ): CoachMessageEntity = CoachMessageEntity(
      id = message.id,
      accountKey = accountKey,
      sender = message.sender.name,
      text = message.text,
      timestamp = message.timestamp,
      isSyncedToCloud = isSyncedToCloud,
    )
  }
}
