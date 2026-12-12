package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.CloudSyncService
import com.example.data.UserEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UserAuthPersistenceTest {

  private lateinit var db: AppDatabase

  @Before
  fun setup() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun testPermanentAccountsContainNoPasswordAdminStubs() {
    assertEquals(emptyList<UserEntity>(), CloudSyncService.PERMANENT_ACCOUNTS)
  }

  @Test
  fun testLegacyPasswordStubRemovedAndOnlyGoogleMasterOwnerRemainsAdmin() = runBlocking {
    val dao = db.courseDao()

    dao.insertUser(
      UserEntity(
        username = "junaid",
        passwordHash = "junaid123",
        userId = "CH-72941",
        email = UserEntity.MASTER_OWNER_ADMIN_EMAIL,
        isAdmin = true,
      )
    )
    dao.insertUser(
      UserEntity(
        username = "OtherAdmin",
        passwordHash = "pw",
        userId = "CH-44444",
        email = "other.admin@example.com",
        isAdmin = true,
      )
    )
    dao.insertUser(
      UserEntity(
        username = "Junaid Allied",
        passwordHash = UserEntity.GOOGLE_AUTH_PASSWORD_TOKEN,
        userId = "CH-G-10001",
        email = UserEntity.MASTER_OWNER_ADMIN_EMAIL,
        isAdmin = true,
      )
    )

    CloudSyncService.syncAllUsersFromCloud(dao)

    assertNull("Legacy password 'junaid' stub must be removed", dao.getUserByUsername("junaid"))
    assertEquals(false, dao.getUserByUsername("OtherAdmin")?.isAdmin)
    val master = dao.getUserByUsername("Junaid Allied")
    assertNotNull("Google Master Owner must survive sync", master)
    assertTrue("Google Master Owner must remain admin", master?.isMasterOwnerAdmin() == true)
  }

  @Test
  fun testNewUserRegistrationAndRetrieval() = runBlocking {
    val dao = db.courseDao()
    val testUser = UserEntity(
      username = "TestDeviceUser",
      passwordHash = "pass456",
      userId = "CH-99999",
      email = "test@coursehub.edu",
      isAdmin = false
    )

    dao.insertUser(testUser)
    val fetched = dao.getUserByUsername("testdeviceuser")
    assertNotNull("Username query should be case-insensitive", fetched)
    assertEquals("pass456", fetched?.passwordHash)
  }

  @Test
  fun testGetUserByEmailIsCaseInsensitive() = runBlocking {
    val dao = db.courseDao()
    dao.insertUser(
      UserEntity(
        username = "SomeStudent",
        passwordHash = "pw",
        userId = "CH-88888",
        email = "Student@CourseHub.EDU",
      )
    )

    assertNotNull(dao.getUserByEmail("student@coursehub.edu"))
    assertNotNull(dao.getUserByEmail("STUDENT@COURSEHUB.EDU"))
    assertEquals("SomeStudent", dao.getUserByEmail("student@coursehub.edu")?.username)
    assertNull("Unknown email must not match", dao.getUserByEmail("nobody@nowhere.com"))
  }

  @Test
  fun testSignInResolvesLocalOnlyUserByEmailWithoutCloud() = runBlocking {
    val dao = db.courseDao()
    dao.insertUser(
      UserEntity(
        username = "LocalOnlyUser",
        passwordHash = "pw",
        userId = "CH-77777",
        email = "local.only@example.com",
      )
    )

    val resolved = CloudSyncService.findUserOnCloud("local.only@example.com", dao)
    assertNotNull("Local user must resolve by email", resolved)
    assertEquals("LocalOnlyUser", resolved?.username)
  }
}