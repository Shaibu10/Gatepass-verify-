package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.InstitutionSettings
import com.example.data.StickerPhysicalSize
import com.example.data.VehicleRecord
import com.example.ui.components.PassStickerCard
import com.example.util.PassPrintManager

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrintPassesDialog(
  records: List<VehicleRecord>,
  institutionSettings: InstitutionSettings,
  isBusy: Boolean,
  onPrintNow: (List<VehicleRecord>, StickerPhysicalSize) -> Unit,
  onSavePdf: (List<VehicleRecord>, StickerPhysicalSize) -> Unit,
  onDismiss: () -> Unit,
) {
  var selectedSize by remember(institutionSettings.stickerSize) {
    mutableStateOf(institutionSettings.stickerSize)
  }
  val pageCount = PassPrintManager.calculatePageCount(records.size, selectedSize)
  val previewSettings =
    remember(institutionSettings, selectedSize) {
      institutionSettings.copy(stickerSize = selectedSize)
    }

  AlertDialog(
    onDismissRequest = { if (!isBusy) onDismiss() },
    icon = {
      Icon(
        imageVector = Icons.Filled.Print,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
      )
    },
    title = {
      Text(
        text = "Print Vehicle Stickers (1:1 Scale)",
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.heightIn(max = 470.dp).verticalScroll(rememberScrollState()),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = MaterialTheme.shapes.medium,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(12.dp),
          ) {
            Text(
              text = "${records.size} Vehicle Sticker${if (records.size == 1) "" else "s"} Ready",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
              text =
                "Physical Size: ${selectedSize.dimensionsLabel} • $pageCount A4 page${if (pageCount == 1) "" else "s"}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
            )
          }
        }

        if (isBusy) {
          LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        Text(
          text = "Real Sticker Dimensions",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          StickerPhysicalSize.entries.forEach { sizeOption ->
            FilterChip(
              selected = selectedSize == sizeOption,
              onClick = { selectedSize = sizeOption },
              label = { Text(sizeOption.sheetSummaryLabel) },
              modifier = Modifier.testTag("print_size_${sizeOption.name.lowercase()}"),
            )
          }
        }

        Text(
          text = "Sticker Preview (${institutionSettings.resolvedTitle()})",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )

        records.take(3).forEach { record ->
          PassStickerCard(
            record = record,
            institutionSettings = previewSettings,
          )
        }

        if (records.size > 3) {
          Text(
            text = "+ ${records.size - 3} more vehicle sticker(s) included in this print batch",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    },
    confirmButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = { onSavePdf(records, selectedSize) },
          enabled = !isBusy && records.isNotEmpty(),
          modifier = Modifier.testTag("save_passes_pdf_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.PictureAsPdf,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Save PDF")
        }
        Button(
          onClick = { onPrintNow(records, selectedSize) },
          enabled = !isBusy && records.isNotEmpty(),
          modifier = Modifier.testTag("confirm_print_passes_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Print,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Print")
        }
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        enabled = !isBusy,
      ) {
        Text("Cancel")
      }
    },
  )
}
