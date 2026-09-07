package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CategoryEntity

@Composable
fun CategoryDeleteDialog(
    category: CategoryEntity,
    otherCategories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onConfirmDelete: (targetCategoryId: Long?) -> Unit
) {
    var moveTasksFirst by remember { mutableStateOf(otherCategories.isNotEmpty()) }
    var selectedTargetId by remember { mutableStateOf(otherCategories.firstOrNull()?.id) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = "Delete \"${category.name}\"?",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Are you sure you want to remove this category? Tasks associated with this category can either be moved to another list or permanently removed.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (otherCategories.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "What should happen to existing tasks?",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Option 1: Move tasks
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { moveTasksFirst = true },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = moveTasksFirst,
                            onClick = { moveTasksFirst = true }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Move tasks to another list", fontSize = 13.sp)
                    }

                    if (moveTasksFirst) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 36.dp, top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            otherCategories.forEach { targetCat ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedTargetId = targetCat.id },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = selectedTargetId == targetCat.id,
                                        onClick = { selectedTargetId = targetCat.id }
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(targetCat.name, fontSize = 13.sp)
                                }
                            }
                        }
                    }

                    // Option 2: Delete all tasks
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { moveTasksFirst = false },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = !moveTasksFirst,
                            onClick = { moveTasksFirst = false }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete all tasks in this list", fontSize = 13.sp, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = if (moveTasksFirst) selectedTargetId else null
                    onConfirmDelete(target)
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("confirm_delete_category_btn")
            ) {
                Text("Delete List")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
