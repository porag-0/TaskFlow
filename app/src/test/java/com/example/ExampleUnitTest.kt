package com.example

import com.example.data.model.TaskEntity
import com.example.data.model.UserSettings
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun testTaskEntityAcademicFields() {
    val task = TaskEntity(
      categoryId = 1,
      title = "Operating Systems Lab 3",
      courseName = "CSE 310 - OS",
      topicName = "Process Scheduling & Deadlocks"
    )
    assertEquals("CSE 310 - OS", task.courseName)
    assertEquals("Process Scheduling & Deadlocks", task.topicName)
    assertFalse(task.isCompleted)
  }

  @Test
  fun testUserSettingsThemeMode() {
    val settings = UserSettings(themeMode = "DARK")
    assertEquals("DARK", settings.themeMode)

    val lightSettings = settings.copy(themeMode = "LIGHT")
    assertEquals("LIGHT", lightSettings.themeMode)
  }
}
