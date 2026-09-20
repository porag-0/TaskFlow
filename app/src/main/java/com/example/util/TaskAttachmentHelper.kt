package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.model.TaskAttachmentEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID

object TaskAttachmentHelper {

    private const val ATTACHMENTS_DIR = "task_attachments"

    fun getAttachmentsDirectory(context: Context): File {
        val dir = File(context.filesDir, ATTACHMENTS_DIR)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    /**
     * Creates a target File in the app internal storage and returns it with a content Uri
     * ready for ActivityResultContracts.TakePicture().
     */
    fun createCameraPhotoFile(context: Context): Pair<File, Uri> {
        val dir = getAttachmentsDirectory(context)
        val timeStamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.getDefault()).format(java.util.Date())
        val photoFile = File(dir, "IMG_${timeStamp}_${UUID.randomUUID().toString().take(6)}.jpg")
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile
        )
        return Pair(photoFile, contentUri)
    }

    /**
     * Verifies that the captured camera file exists and is not empty, then constructs a TaskAttachmentEntity.
     */
    fun createAttachmentFromCapturedPhoto(
        photoFile: File,
        taskId: Long = 0L,
        note: String = ""
    ): TaskAttachmentEntity? {
        return if (photoFile.exists() && photoFile.length() > 0) {
            TaskAttachmentEntity(
                taskId = taskId,
                filePath = photoFile.absolutePath,
                fileName = photoFile.name,
                mimeType = "image/jpeg",
                fileSizeBytes = photoFile.length(),
                note = note,
                createdAtMillis = System.currentTimeMillis()
            )
        } else {
            // Clean up 0-byte file if capture was canceled or failed
            if (photoFile.exists() && photoFile.length() == 0L) {
                photoFile.delete()
            }
            null
        }
    }

    /**
     * Copies a picked content Uri into app internal files storage and returns a TaskAttachmentEntity.
     */
    suspend fun saveAttachmentFromUri(
        context: Context,
        uri: Uri,
        taskId: Long = 0,
        initialNote: String = ""
    ): TaskAttachmentEntity? = withContext(Dispatchers.IO) {
        try {
            val contentResolver = context.contentResolver
            var fileName = "attachment_${System.currentTimeMillis()}"
            var fileSize = 0L

            // Try to resolve display name & size from ContentResolver
            try {
                contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (cursor.moveToFirst()) {
                        if (nameIndex != -1) {
                            val name = cursor.getString(nameIndex)
                            if (!name.isNullOrBlank()) fileName = name
                        }
                        if (sizeIndex != -1) {
                            fileSize = cursor.getLong(sizeIndex)
                        }
                    }
                }
            } catch (e: Exception) {
                // Ignore query error, fall back to default
            }

            var mimeType = contentResolver.getType(uri) ?: ""
            if (mimeType.isBlank()) {
                val extension = MimeTypeMap.getFileExtensionFromUrl(fileName)
                if (!extension.isNullOrBlank()) {
                    mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension.lowercase()) ?: ""
                }
            }
            if (mimeType.isBlank()) {
                mimeType = "application/octet-stream"
            }

            // Ensure unique local destination filename
            val extension = if (fileName.contains(".")) {
                "." + fileName.substringAfterLast(".")
            } else {
                val extFromMime = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
                if (!extFromMime.isNullOrBlank()) ".$extFromMime" else ""
            }

            val sanitizedBase = fileName.substringBeforeLast(".").replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            val targetFileName = "att_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}_$sanitizedBase$extension"
            val targetFile = File(getAttachmentsDirectory(context), targetFileName)

            contentResolver.openInputStream(uri)?.use { inputStream: InputStream ->
                FileOutputStream(targetFile).use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
            }

            if (targetFile.exists()) {
                val actualSize = targetFile.length()
                TaskAttachmentEntity(
                    taskId = taskId,
                    filePath = targetFile.absolutePath,
                    fileName = fileName,
                    mimeType = mimeType,
                    fileSizeBytes = if (actualSize > 0) actualSize else fileSize,
                    note = initialNote,
                    createdAtMillis = System.currentTimeMillis()
                )
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Deletes the physical file on disk when an attachment is removed.
     */
    fun deletePhysicalFile(filePath: String) {
        try {
            val file = File(filePath)
            if (file.exists()) {
                file.delete()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Open or view file in an external application using FileProvider.
     */
    fun openAttachment(context: Context, attachment: TaskAttachmentEntity) {
        try {
            val file = File(attachment.filePath)
            if (!file.exists()) {
                Toast.makeText(context, "Attachment file not found on device", Toast.LENGTH_SHORT).show()
                return
            }

            val contentUri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, attachment.mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
            } else {
                // Fallback to chooser
                val chooser = Intent.createChooser(intent, "Open ${attachment.fileName}").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Cannot open file: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Share attachment via system share sheet.
     */
    fun shareAttachment(context: Context, attachment: TaskAttachmentEntity) {
        try {
            val file = File(attachment.filePath)
            if (!file.exists()) {
                Toast.makeText(context, "File does not exist", Toast.LENGTH_SHORT).show()
                return
            }

            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = attachment.mimeType.ifBlank { "*/*" }
                putExtra(Intent.EXTRA_STREAM, contentUri)
                if (attachment.note.isNotBlank()) {
                    putExtra(Intent.EXTRA_TEXT, "${attachment.fileName}\nNote: ${attachment.note}")
                } else {
                    putExtra(Intent.EXTRA_TEXT, attachment.fileName)
                }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            context.startActivity(
                Intent.createChooser(shareIntent, "Share ${attachment.fileName}").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        } catch (e: Exception) {
            Toast.makeText(context, "Cannot share file: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }
}
