package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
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
import com.example.ui.theme.LocalGateStatusColors
import com.example.util.BackupArchivePreview
import com.example.util.DateUtils
import com.example.util.RestoreMode
import com.example.util.RestoreOutcome

@Composable
fun RestoreBackupPreviewDialog(
  preview: BackupArchivePreview,
  onConfirmRestore: (RestoreMode) -> Unit,
  onDismiss: () -> Unit,
) {
  var selectedMode by remember { mutableStateOf(RestoreMode.MERGE) }

  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Filled.Restore,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
      )
    },
    title = {
      Text(text = "Restore Offline Backup", fontWeight = FontWeight.Bold)
    },
    text = {
      Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = MaterialTheme.shapes.small,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(12.dp),
          ) {
            Text(
              text = "Backup Snapshot (${DateUtils.formatDisplayDate(preview.createdAtIso)})",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
              text = "${preview.records.size} vehicle record(s) • ${preview.photoCount} vehicle photo(s)",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }

        Text(
          text = "Select Restore Mode",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )

        RestoreModeOptionCard(
          selected = selectedMode == RestoreMode.MERGE,
          title = "Merge & Update",
          subtitle = "Keep existing records, update matching passes, and add missing vehicles & photos.",
          isDestructive = false,
          onClick = { selectedMode = RestoreMode.MERGE },
          modifier = Modifier.testTag("restore_mode_merge"),
        )

        RestoreModeOptionCard(
          selected = selectedMode == RestoreMode.REPLACE_ALL,
          title = "Replace Entire Database",
          subtitle = "Delete all current local records & photos, then restore only this backup.",
          isDestructive = true,
          onClick = { selectedMode = RestoreMode.REPLACE_ALL },
          modifier = Modifier.testTag("restore_mode_replace"),
        )

        if (selectedMode == RestoreMode.REPLACE_ALL) {
          Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(10.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "All current records not in this backup file will be permanently erased.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
            }
          }
        }

        if (preview.records.isNotEmpty()) {
          Text(
            text = "Preview",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          preview.records.take(4).forEach { entry ->
            Surface(
              color = MaterialTheme.colorScheme.surfaceContainer,
              shape = MaterialTheme.shapes.small,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(10.dp),
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${entry.licensePlate} — ${entry.driverName}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "${entry.vehicleType} • Exp ${DateUtils.formatDisplayDate(entry.expirationDateIso)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (!entry.imageFileName.isNullOrBlank() &&
                  preview.photoBytesByName.containsKey(entry.imageFileName)
                ) {
                  Icon(
                    imageVector = Icons.Filled.PhotoCamera,
                    contentDescription = "Includes vehicle photo",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }
          if (preview.records.size > 4) {
            Text(
              text = "+ ${preview.records.size - 4} more vehicle(s)",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirmRestore(selectedMode) },
        enabled = preview.records.isNotEmpty() || selectedMode == RestoreMode.REPLACE_ALL,
        colors =
          if (selectedMode == RestoreMode.REPLACE_ALL) {
            ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
          } else {
            ButtonDefaults.buttonColors()
          },
        modifier = Modifier.testTag("confirm_backup_restore_button"),
      ) {
        Text(
          if (selectedMode == RestoreMode.REPLACE_ALL) "Replace & Restore" else "Restore Backup"
        )
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
private fun RestoreModeOptionCard(
  selected: Boolean,
  title: String,
  subtitle: String,
  isDestructive: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val borderColor =
    when {
      selected && isDestructive -> MaterialTheme.colorScheme.error
      selected -> MaterialTheme.colorScheme.primary
      else -> MaterialTheme.colorScheme.outlineVariant
    }

  Surface(
    onClick = onClick,
    color =
      if (selected) MaterialTheme.colorScheme.surfaceContainerHigh
      else MaterialTheme.colorScheme.surfaceContainerLow,
    shape = MaterialTheme.shapes.small,
    border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      verticalAlignment = Alignment.Top,
      modifier = Modifier.padding(10.dp),
    ) {
      RadioButton(
        selected = selected,
        onClick = onClick,
      )
      Spacer(modifier = Modifier.width(6.dp))
      Column {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color =
            if (isDestructive && selected) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun RestoreOutcomeDialog(
  outcome: RestoreOutcome,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Filled.CheckCircle,
        contentDescription = null,
        tint = LocalGateStatusColors.current.validAccent,
      )
    },
    title = { Text("Restore Complete", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Mode: ${outcome.mode.label}")
        Text("Records added: ${outcome.insertedCount}")
        Text("Records updated: ${outcome.updatedCount}")
        Text("Vehicle photos restored: ${outcome.restoredPhotoCount}")
      }
    },
    confirmButton = {
      Button(onClick = onDismiss) { Text("Done") }
    },
  )
}
