package com.example

import com.example.data.ChatMessage
import com.example.data.CoachMessageEntity
import com.example.data.MessageSender
import com.example.data.StudyCoachService
import com.example.data.UserSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoachChatPersistenceTest {

  @Test
  fun resolveAccountKey_prioritizesFirebaseUid_andIsolatesAccounts() {
    val junaidSession = UserSession(
      username = "Junaid",
      email = "junaidallied6@gmail.com",
      userId = "CH-G-10000",
    )
    val aliceSession = UserSession(
      username = "Alice",
      email = "alice@example.com",
      userId = "CH-G-20001",
    )

    assertEquals("uid_junaid_1", StudyCoachService.resolveAccountKey(junaidSession, firebaseUidOverride = "uid_junaid_1"))
    assertEquals("uid_alice_2", StudyCoachService.resolveAccountKey(aliceSession, firebaseUidOverride = "uid_alice_2"))
    assertEquals("session_ch-g-10000", StudyCoachService.resolveAccountKey(junaidSession, firebaseUidOverride = ""))
    assertEquals("guest_local", StudyCoachService.resolveAccountKey(null, firebaseUidOverride = null))
  }

  @Test
  fun coachMessageEntity_roundTripPreservesDataAndHandlesUnknownSender() {
    val msg = ChatMessage(
      id = "msg-uuid-123",
      sender = MessageSender.USER,
      text = "Explain Jetpack Compose WindowInsets",
      timestamp = 1_765_000_000_000L,
    )
    val entity = CoachMessageEntity.fromChatMessage(
      message = msg,
      accountKey = "uid_alice_2",
      isSyncedToCloud = false,
    )

    assertEquals("uid_alice_2", entity.accountKey)
    assertEquals("USER", entity.sender)
    assertFalse(entity.isSyncedToCloud)

    val restored = entity.toChatMessage()
    assertEquals(msg, restored)

    val unknownSenderEntity = entity.copy(sender = "UNKNOWN_LEGACY", isSyncedToCloud = true)
    assertTrue(unknownSenderEntity.isSyncedToCloud)
    assertEquals(MessageSender.COACH, unknownSenderEntity.toChatMessage().sender)
  }
}
