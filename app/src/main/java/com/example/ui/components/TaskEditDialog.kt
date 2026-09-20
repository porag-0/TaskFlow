package com.example.ui.components

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import com.example.data.model.CategoryEntity
import com.example.data.model.SubtaskEntity
import com.example.data.model.TaskAttachmentEntity
import com.example.data.model.TaskEntity
import com.example.data.model.TaskWithDetails
import com.example.ui.theme.PriorityHigh
import com.example.ui.theme.PriorityLow
import com.example.ui.theme.PriorityMedium
import com.example.util.TaskAttachmentHelper
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TaskEditDialog(
    initialTask: TaskWithDetails?,
    categories: List<CategoryEntity>,
    defaultCategoryId: Long?,
    onDismiss: () -> Unit,
    onSave: (TaskEntity, List<SubtaskEntity>, List<TaskAttachmentEntity>) -> Unit,
    onDelete: ((TaskEntity) -> Unit)? = null
) {
    val context = LocalContext.current
    val isEditing = initialTask != null

    var title by remember { mutableStateOf(initialTask?.task?.title ?: "") }
    var description by remember { mutableStateOf(initialTask?.task?.description ?: "") }

    val initialCatId = initialTask?.task?.categoryId
        ?: defaultCategoryId
        ?: categories.firstOrNull()?.id
        ?: 1L
    var selectedCategoryId by remember { mutableStateOf(initialCatId) }

    var priority by remember { mutableStateOf(initialTask?.task?.priority ?: "MEDIUM") }
    var status by remember { mutableStateOf(initialTask?.task?.status ?: "NOT_STARTED") }
    var dueDateMillis by remember { mutableStateOf(initialTask?.task?.dueDateMillis) }
    var dueTimeMinutes by remember { mutableStateOf(initialTask?.task?.dueTimeMinutes) }
    var reminderOffsetMinutes by remember { mutableStateOf(initialTask?.task?.reminderOffsetMinutes) }
    var recurrenceType by remember { mutableStateOf(initialTask?.task?.recurrenceType ?: "NONE") }
    var tagsText by remember { mutableStateOf(initialTask?.task?.tags ?: "") }
    var courseName by remember { mutableStateOf(initialTask?.task?.courseName ?: "") }
    var topicName by remember { mutableStateOf(initialTask?.task?.topicName ?: "") }
    var attachmentNote by remember { mutableStateOf(initialTask?.task?.attachmentNote ?: "") }

    val subtasks = remember {
        mutableStateListOf<SubtaskEntity>().apply {
            initialTask?.subtasks?.let { addAll(it) }
        }
    }
    var newSubtaskText by remember { mutableStateOf("") }

    val attachments = remember {
        mutableStateListOf<TaskAttachmentEntity>().apply {
            initialTask?.attachments?.let { addAll(it) }
        }
    }
    val coroutineScope = rememberCoroutineScope()
    var isAttaching by remember { mutableStateOf(false) }
    var viewingAttachment by remember { mutableStateOf<TaskAttachmentEntity?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            isAttaching = true
            coroutineScope.launch {
                uris.forEach { uri ->
                    val entity = TaskAttachmentHelper.saveAttachmentFromUri(
                        context = context,
                        uri = uri,
                        taskId = initialTask?.task?.id ?: 0L
                    )
                    if (entity != null) {
                        attachments.add(entity)
                    }
                }
                isAttaching = false
            }
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (!uris.isNullOrEmpty()) {
            isAttaching = true
            coroutineScope.launch {
                uris.forEach { uri ->
                    val entity = TaskAttachmentHelper.saveAttachmentFromUri(
                        context = context,
                        uri = uri,
                        taskId = initialTask?.task?.id ?: 0L
                    )
                    if (entity != null) {
                        attachments.add(entity)
                    }
                }
                isAttaching = false
            }
        }
    }

    var pendingCameraPhotoFile by remember { mutableStateOf<File?>(null) }

    val cameraPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        isAttaching = true
        coroutineScope.launch {
            val photoFile = pendingCameraPhotoFile
            if (success && photoFile != null) {
                val entity = TaskAttachmentHelper.createAttachmentFromCapturedPhoto(
                    photoFile = photoFile,
                    taskId = initialTask?.task?.id ?: 0L
                )
                if (entity != null) {
                    attachments.add(entity)
                    Toast.makeText(context, "Photo captured and stored", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Photo could not be saved", Toast.LENGTH_SHORT).show()
                }
            } else {
                // Cancelled or failed capture: delete empty file
                photoFile?.let {
                    if (it.exists() && it.length() == 0L) {
                        it.delete()
                    }
                }
            }
            pendingCameraPhotoFile = null
            isAttaching = false
        }
    }

    val launchCamera = {
        try {
            val (file, uri) = TaskAttachmentHelper.createCameraPhotoFile(context)
            pendingCameraPhotoFile = file
            cameraPhotoLauncher.launch(uri)
        } catch (e: Exception) {
            Toast.makeText(context, "Cannot open camera: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            launchCamera()
        } else {
            Toast.makeText(
                context,
                "Camera permission is required to take photos for tasks",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val onTakeCameraPhoto = {
        val permissionCheck = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
        if (permissionCheck == PackageManager.PERMISSION_GRANTED) {
            launchCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var titleError by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .clip(RoundedCornerShape(24.dp))
                .testTag("task_edit_dialog"),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isEditing) "Edit Task" else "Create New Task",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                // Scrollable Content
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Task Title
                    item {
                        OutlinedTextField(
                            value = title,
                            onValueChange = {
                                title = it
                                if (it.isNotBlank()) titleError = false
                            },
                            label = { Text("Task Title *") },
                            placeholder = { Text("e.g. Study for Midterm Exam") },
                            isError = titleError,
                            supportingText = if (titleError) {
                                { Text("Title is required") }
                            } else null,
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("task_title_input")
                        )
                    }

                    // Category Selector
                    item {
                        Text(
                            text = "Category (List)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            categories.forEach { cat ->
                                val isSelected = selectedCategoryId == cat.id
                                val catColor = CategoryIconHelper.parseColor(cat.colorHex)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedCategoryId = cat.id },
                                    label = { Text(cat.name) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = CategoryIconHelper.getIcon(cat.iconName),
                                            contentDescription = null,
                                            tint = if (isSelected) catColor else catColor.copy(alpha = 0.7f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = catColor.copy(alpha = 0.18f),
                                        selectedLabelColor = catColor
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = isSelected,
                                        borderColor = if (isSelected) catColor else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.testTag("category_chip_${cat.id}")
                                )
                            }
                        }
                    }

                    // University Course & Topic Details (Shown for University category or when existing)
                    val selectedCategory = categories.find { it.id == selectedCategoryId }
                    val isUniversityCategory = selectedCategory?.name?.contains("University", ignoreCase = true) == true
                        || selectedCategory?.iconName == "school"
                        || courseName.isNotBlank()
                        || topicName.isNotBlank()

                    if (isUniversityCategory) {
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("university_details_card"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.School,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "University Course & Topic",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    OutlinedTextField(
                                        value = courseName,
                                        onValueChange = { courseName = it },
                                        label = { Text("Course Name / Code") },
                                        placeholder = { Text("e.g. CSE 301 - Algorithms, MATH 204") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("task_course_input")
                                    )

                                    OutlinedTextField(
                                        value = topicName,
                                        onValueChange = { topicName = it },
                                        label = { Text("Topic / Chapter Name") },
                                        placeholder = { Text("e.g. Dynamic Programming, Midterm Prep") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("task_topic_input")
                                    )
                                }
                            }
                        }
                    }

                    // Priority & Status
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Priority Selector
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Priority",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf("LOW" to PriorityLow, "MEDIUM" to PriorityMedium, "HIGH" to PriorityHigh).forEach { (p, col) ->
                                        val isSel = priority == p
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isSel) col.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                            border = BorderStroke(1.dp, if (isSel) col else Color.Transparent),
                                            modifier = Modifier
                                                .clickable { priority = p }
                                                .testTag("priority_btn_$p")
                                        ) {
                                            Text(
                                                text = p.take(3),
                                                color = if (isSel) col else MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontSize = 12.sp,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Status Selector
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Status",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf(
                                        "NOT_STARTED" to "Pending",
                                        "IN_PROGRESS" to "In Prog",
                                        "COMPLETED" to "Done"
                                    ).forEach { (st, label) ->
                                        val isSel = status == st
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                            border = BorderStroke(1.dp, if (isSel) MaterialTheme.colorScheme.primary else Color.Transparent),
                                            modifier = Modifier
                                                .clickable { status = st }
                                                .testTag("status_btn_$st")
                                        ) {
                                            Text(
                                                text = label,
                                                color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontSize = 11.sp,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Due Date & Time
                    item {
                        Text(
                            text = "Due Date & Time",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Date Picker Button
                            OutlinedButton(
                                onClick = {
                                    val cal = Calendar.getInstance()
                                    if (dueDateMillis != null) cal.timeInMillis = dueDateMillis!!
                                    DatePickerDialog(
                                        context,
                                        { _, y, m, d ->
                                            cal.set(y, m, d)
                                            dueDateMillis = cal.timeInMillis
                                        },
                                        cal.get(Calendar.YEAR),
                                        cal.get(Calendar.MONTH),
                                        cal.get(Calendar.DAY_OF_MONTH)
                                    ).show()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("due_date_picker_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (dueDateMillis != null) {
                                        SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(dueDateMillis!!))
                                    } else "Set Date",
                                    fontSize = 12.sp
                                )
                            }

                            // Time Picker Button
                            OutlinedButton(
                                onClick = {
                                    val currentH = (dueTimeMinutes ?: (12 * 60)) / 60
                                    val currentM = (dueTimeMinutes ?: 0) % 60
                                    TimePickerDialog(
                                        context,
                                        { _, h, m ->
                                            dueTimeMinutes = h * 60 + m
                                        },
                                        currentH,
                                        currentM,
                                        false
                                    ).show()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("due_time_picker_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccessTime,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (dueTimeMinutes != null) {
                                        val h = dueTimeMinutes!! / 60
                                        val m = dueTimeMinutes!! % 60
                                        val amPm = if (h >= 12) "PM" else "AM"
                                        val dispH = if (h % 12 == 0) 12 else h % 12
                                        String.format(Locale.getDefault(), "%d:%02d %s", dispH, m, amPm)
                                    } else "Set Time",
                                    fontSize = 12.sp
                                )
                            }
                        }

                        // Quick date presets
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(
                                onClick = {
                                    val cal = Calendar.getInstance()
                                    dueDateMillis = cal.timeInMillis
                                    if (dueTimeMinutes == null) dueTimeMinutes = 17 * 60 // 5 PM
                                }
                            ) {
                                Text("Today", fontSize = 12.sp)
                            }
                            TextButton(
                                onClick = {
                                    val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
                                    dueDateMillis = cal.timeInMillis
                                    if (dueTimeMinutes == null) dueTimeMinutes = 10 * 60 // 10 AM
                                }
                            ) {
                                Text("Tomorrow", fontSize = 12.sp)
                            }
                            if (dueDateMillis != null) {
                                TextButton(
                                    onClick = {
                                        dueDateMillis = null
                                        dueTimeMinutes = null
                                        reminderOffsetMinutes = null
                                    }
                                ) {
                                    Text("Clear", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    // Notification & Reminder Offsets
                    item {
                        Text(
                            text = "Reminder Notification",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                null to "No alert",
                                0 to "At due time",
                                10 to "10m before",
                                30 to "30m before",
                                60 to "1h before",
                                1440 to "1d before"
                            ).forEach { (offset, label) ->
                                val isSel = reminderOffsetMinutes == offset
                                FilterChip(
                                    selected = isSel,
                                    onClick = { reminderOffsetMinutes = offset },
                                    label = { Text(label, fontSize = 12.sp) },
                                    leadingIcon = if (offset != null) {
                                        {
                                            Icon(
                                                imageVector = Icons.Default.Notifications,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    } else null,
                                    modifier = Modifier.testTag("reminder_chip_${offset ?: "none"}")
                                )
                            }
                        }
                    }

                    // Recurring Rule
                    item {
                        Text(
                            text = "Recurrence",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("NONE" to "None", "DAILY" to "Daily", "WEEKLY" to "Weekly", "MONTHLY" to "Monthly").forEach { (rec, label) ->
                                val isSel = recurrenceType == rec
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    border = BorderStroke(1.dp, if (isSel) MaterialTheme.colorScheme.primary else Color.Transparent),
                                    modifier = Modifier.clickable { recurrenceType = rec }
                                ) {
                                    Text(
                                        text = label,
                                        color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Description / Notes
                    item {
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Notes / Description") },
                            placeholder = { Text("Add extra details or checklist notes...") },
                            maxLines = 4,
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("task_desc_input")
                        )
                    }

                    // Subtasks / Checklist
                    item {
                        Text(
                            text = "Subtasks / Checklist (${subtasks.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        // New Subtask Input
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newSubtaskText,
                                onValueChange = { newSubtaskText = it },
                                placeholder = { Text("Add a step or subtask...") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("new_subtask_input")
                            )
                            Button(
                                onClick = {
                                    if (newSubtaskText.isNotBlank()) {
                                        subtasks.add(
                                            SubtaskEntity(
                                                taskId = initialTask?.task?.id ?: 0L,
                                                title = newSubtaskText.trim(),
                                                isDone = false,
                                                sortOrder = subtasks.size
                                            )
                                        )
                                        newSubtaskText = ""
                                    }
                                },
                                modifier = Modifier.testTag("add_subtask_btn")
                            ) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = "Add subtask")
                            }
                        }
                    }

                    // Subtasks List Items
                    itemsIndexed(subtasks) { index, subtask ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (subtask.isDone) MaterialTheme.colorScheme.primary else Color.Transparent
                                            )
                                            .clickable {
                                                subtasks[index] = subtask.copy(isDone = !subtask.isDone)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (subtask.isDone) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = subtask.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (subtask.isDone) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                IconButton(
                                    onClick = { subtasks.removeAt(index) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete subtask",
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Tags
                    item {
                        OutlinedTextField(
                            value = tagsText,
                            onValueChange = { tagsText = it },
                            label = { Text("Tags / Labels") },
                            placeholder = { Text("e.g. exam, project, urgent (comma separated)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("task_tags_input")
                        )
                    }

                    // Pictures & Attachments as Notes Section
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.AddPhotoAlternate,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Pictures & Attachments",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (attachments.isNotEmpty()) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "${attachments.size}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "Take photos with your camera, pick from gallery, or attach files with notes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // Attachment Action Buttons (Camera, Gallery, Files)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onTakeCameraPhoto,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("take_photo_button"),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoCamera,
                                        contentDescription = "Take photo with camera",
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Camera", maxLines = 1, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }

                                OutlinedButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("add_pictures_button"),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AddPhotoAlternate,
                                        contentDescription = "Add photos from gallery",
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Photos", maxLines = 1, fontSize = 12.sp)
                                }

                                OutlinedButton(
                                    onClick = {
                                        documentPickerLauncher.launch(arrayOf("*/*"))
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("add_files_button"),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FolderOpen,
                                        contentDescription = "Attach files",
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Files", maxLines = 1, fontSize = 12.sp)
                                }
                            }

                            if (isAttaching) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Saving attachment...", style = MaterialTheme.typography.bodySmall)
                                }
                            }

                            // Render attached items with inline note editor
                            attachments.forEachIndexed { index, att ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("attachment_item_$index"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surface
                                    ),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            // Thumbnail or File Icon
                                            if (att.isImage) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(54.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                                        .clickable { viewingAttachment = att },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    SubcomposeAsyncImage(
                                                        model = File(att.filePath),
                                                        contentDescription = att.fileName,
                                                        modifier = Modifier.fillMaxSize(),
                                                        contentScale = ContentScale.Crop,
                                                        loading = {
                                                            CircularProgressIndicator(modifier = Modifier.size(18.dp))
                                                        }
                                                    )
                                                }
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .size(54.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(
                                                            if (att.isPdf) Color(0xFFFEE2E2) else MaterialTheme.colorScheme.primaryContainer
                                                        )
                                                        .clickable { viewingAttachment = att },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Description,
                                                        contentDescription = null,
                                                        tint = if (att.isPdf) Color(0xFFDC2626) else MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.size(28.dp)
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.width(10.dp))

                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = att.fileName,
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (att.formattedSize.isNotBlank()) {
                                                    Text(
                                                        text = att.formattedSize,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                TextButton(
                                                    onClick = { viewingAttachment = att }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Visibility,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = if (att.isImage) "View Photo" else "Open File",
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                }
                                            }

                                            IconButton(
                                                onClick = {
                                                    TaskAttachmentHelper.deletePhysicalFile(att.filePath)
                                                    attachments.removeAt(index)
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Remove attachment",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(6.dp))

                                        // Note input for this specific picture/attachment
                                        OutlinedTextField(
                                            value = att.note,
                                            onValueChange = { newNote ->
                                                attachments[index] = att.copy(note = newNote)
                                            },
                                            placeholder = {
                                                Text(
                                                    text = if (att.isImage) "Note for this photo (e.g. key formula, slide #)..." else "Note for this file...",
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.EditNote,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            singleLine = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("attachment_note_input_$index")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // External Web Link / Cloud URL
                    item {
                        OutlinedTextField(
                            value = attachmentNote,
                            onValueChange = { attachmentNote = it },
                            label = { Text("Web Link / Cloud Drive URL") },
                            placeholder = { Text("e.g. drive.google.com/link or presentation.pdf") },
                            leadingIcon = {
                                Icon(imageVector = Icons.Default.AttachFile, contentDescription = null)
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("task_attachment_input")
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isEditing && onDelete != null) {
                        TextButton(
                            onClick = {
                                initialTask?.task?.let { onDelete(it) }
                                onDismiss()
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.testTag("delete_task_btn")
                        ) {
                            Icon(imageVector = Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Delete")
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onDismiss) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                if (title.isBlank()) {
                                    titleError = true
                                    return@Button
                                }
                                val taskToSave = (initialTask?.task ?: TaskEntity(
                                    categoryId = selectedCategoryId,
                                    title = title.trim()
                                )).copy(
                                    categoryId = selectedCategoryId,
                                    title = title.trim(),
                                    description = description.trim(),
                                    dueDateMillis = dueDateMillis,
                                    dueTimeMinutes = dueTimeMinutes,
                                    priority = priority,
                                    status = status,
                                    reminderOffsetMinutes = reminderOffsetMinutes,
                                    recurrenceType = recurrenceType,
                                    tags = tagsText.trim(),
                                    courseName = courseName.trim(),
                                    topicName = topicName.trim(),
                                    attachmentNote = attachmentNote.trim(),
                                    updatedAtMillis = System.currentTimeMillis()
                                )
                                onSave(taskToSave, subtasks, attachments.toList())
                            },
                            modifier = Modifier.testTag("save_task_btn")
                        ) {
                            Text(if (isEditing) "Save Changes" else "Create Task")
                        }
                    }
                }
            }
        }

        // Full Screen Viewer Dialog
        val currentViewing = viewingAttachment
        if (currentViewing != null) {
            AttachmentViewerDialog(
                attachment = currentViewing,
                onDismiss = { viewingAttachment = null },
                onDelete = {
                    TaskAttachmentHelper.deletePhysicalFile(currentViewing.filePath)
                    attachments.removeAll { it.filePath == currentViewing.filePath }
                    viewingAttachment = null
                },
                onUpdateNote = { newNote ->
                    val idx = attachments.indexOfFirst { it.filePath == currentViewing.filePath }
                    if (idx != -1) {
                        val updated = attachments[idx].copy(note = newNote)
                        attachments[idx] = updated
                        viewingAttachment = updated
                    }
                }
            )
        }
    }
}
