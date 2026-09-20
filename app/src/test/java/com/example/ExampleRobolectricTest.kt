package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.UserAccountEntity
import com.example.data.model.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context verifies TaskFlow app name`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("TaskFlow", appName)
  }

  @Test
  fun `verify UserAccountEntity model creation`() {
    val account = UserAccountEntity(
        id = 1L,
        name = "Porag Rayhan",
        email = "poragr25@gmail.com",
        password = "password123"
    )
    assertEquals("Porag Rayhan", account.name)
    assertEquals("poragr25@gmail.com", account.email)
    assertEquals("password123", account.password)
    assertTrue(account.createdAtMillis > 0)
  }

  @Test
  fun `verify UserSettings login state defaults`() {
    val defaultSettings = UserSettings()
    assertFalse(defaultSettings.isLoggedIn)
    assertEquals(0L, defaultSettings.loggedInUserId)
    assertEquals("", defaultSettings.userName)
    assertEquals("", defaultSettings.userEmail)

    val loggedInSettings = defaultSettings.copy(
        isLoggedIn = true,
        loggedInUserId = 1L,
        userName = "Alex Rivers",
        userEmail = "alex@example.com"
    )
    assertTrue(loggedInSettings.isLoggedIn)
    assertEquals(1L, loggedInSettings.loggedInUserId)
    assertEquals("Alex Rivers", loggedInSettings.userName)
  }

  @Test
  fun `verify camera photo creation and storage in app internal files`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val (photoFile, uri) = com.example.util.TaskAttachmentHelper.createCameraPhotoFile(context)

    assertTrue(photoFile.name.startsWith("IMG_"))
    assertTrue(photoFile.name.endsWith(".jpg"))
    assertTrue(photoFile.parentFile?.name == "task_attachments")
    assertTrue(uri.toString().contains("fileprovider"))

    // Simulate camera wrote content to file
    photoFile.writeText("sample photo bytes")
    val attachment = com.example.util.TaskAttachmentHelper.createAttachmentFromCapturedPhoto(
        photoFile = photoFile,
        taskId = 42L,
        note = "Whiteboard notes taken via camera"
    )

    org.junit.Assert.assertNotNull(attachment)
    assertEquals(42L, attachment!!.taskId)
    assertEquals("image/jpeg", attachment.mimeType)
    assertTrue(attachment.isImage)
    assertEquals("Whiteboard notes taken via camera", attachment.note)
    assertTrue(attachment.fileSizeBytes > 0)

    // Clean up test file
    photoFile.delete()
  }
}
