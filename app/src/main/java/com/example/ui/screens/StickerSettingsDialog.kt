package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.InstitutionSettings
import com.example.data.StickerPhysicalSize
import com.example.data.VehicleRecord
import com.example.ui.components.PassStickerCard
import com.example.util.DateUtils
import com.example.util.VehicleImageStorage
import kotlinx.coroutines.launch

@Composable
fun StickerSettingsDialog(
  currentSettings: InstitutionSettings,
  onSave: (
    institutionName: String,
    campusSubtitle: String,
    customLogoPath: String?,
    stickerSize: StickerPhysicalSize,
  ) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var institutionName by remember(currentSettings) { mutableStateOf(currentSettings.institutionName) }
  var campusSubtitle by remember(currentSettings) { mutableStateOf(currentSettings.campusSubtitle) }
  var customLogoPath by remember(currentSettings) { mutableStateOf(currentSettings.customLogoPath) }
  var stickerSize by remember(currentSettings) { mutableStateOf(currentSettings.stickerSize) }
  var isSavingLogo by remember { mutableStateOf(false) }
  var logoError by remember { mutableStateOf<String?>(null) }
  val sessionUploadedLogos = remember { mutableStateListOf<String>() }

  val handleCancel: () -> Unit = {
    sessionUploadedLogos
      .filter { it != currentSettings.customLogoPath }
      .forEach { VehicleImageStorage.deleteInstitutionLogo(it) }
    onDismiss()
  }

  val logoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        isSavingLogo = true
        logoError = null
        scope.launch {
          val savedPath = VehicleImageStorage.saveInstitutionLogoFromUri(context, uri)
          isSavingLogo = false
          if (savedPath != null) {
            sessionUploadedLogos.add(savedPath)
            customLogoPath = savedPath
          } else {
            logoError = "Unable to load selected logo image."
          }
        }
      }
    }

  val previewSettings =
    InstitutionSettings(
      institutionName = institutionName,
      campusSubtitle = campusSubtitle,
      customLogoPath = customLogoPath,
      stickerSize = stickerSize,
    )
  val sampleRecord = remember {
    val today = DateUtils.todayIso()
    VehicleRecord(
      id = 0L,
      driverName = "Preview Driver",
      licensePlate = "GR 9206-19",
      licensePlateNormalized = "GR920619",
      registrationDateIso = today,
      expirationDateIso = DateUtils.addOneYearIso(today),
      driverLicenseNumber = "DL-SAMPLE",
      driverLicenseNormalized = "DLSAMPLE",
      phoneNumber = "0240000000",
      stationLocation = "Main Gate",
      internalRegCode = "SAMPLE-2026",
      vehicleType = "Motorbike",
    )
  }

  AlertDialog(
    onDismissRequest = handleCancel,
    icon = {
      Icon(
        imageVector = Icons.Filled.Settings,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
      )
    },
    title = {
      Text(
        text = "Institution & Sticker Settings",
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.heightIn(max = 500.dp).verticalScroll(rememberScrollState()),
      ) {
        Text(
          text = "Customize the institution header, crest, and true physical vehicle sticker print size.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
          value = institutionName,
          onValueChange = { institutionName = it },
          label = { Text("Institution Name *") },
          placeholder = { Text("e.g. UMaT") },
          leadingIcon = { Icon(Icons.Filled.AccountBalance, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("settings_institution_name_input"),
        )

        OutlinedTextField(
          value = campusSubtitle,
          onValueChange = { campusSubtitle = it },
          label = { Text("Campus / Location Lines (Optional)") },
          placeholder = { Text("e.g. ESSIKADO CAMPUS\n(SEKONDI TAKORADI)") },
          leadingIcon = { Icon(Icons.Filled.LocationCity, contentDescription = null) },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth().testTag("settings_campus_subtitle_input"),
        )

        // Crest / Logo Picker
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth(),
        ) {
          OutlinedButton(
            onClick = {
              logoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
            enabled = !isSavingLogo,
            modifier = Modifier.weight(1f).testTag("settings_pick_logo_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Image,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (customLogoPath != null) "Change Crest" else "Custom Crest")
          }

          if (customLogoPath != null) {
            TextButton(
              onClick = { customLogoPath = null },
              modifier = Modifier.testTag("settings_reset_logo_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.RestartAlt,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text("Default Crest")
            }
          }
        }

        if (logoError != null) {
          Text(
            text = logoError.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }

        // Physical Sticker Size Picker (1:1 real-world mm dimensions when printed)
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Filled.Straighten,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Real Vehicle Sticker Size (1:1 Print Scale)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          StickerPhysicalSize.entries.forEach { sizeOption ->
            val selected = stickerSize == sizeOption
            Surface(
              color =
                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                else MaterialTheme.colorScheme.surfaceContainer,
              shape = MaterialTheme.shapes.small,
              border =
                BorderStroke(
                  width = if (selected) 1.5.dp else 1.dp,
                  color =
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant,
                ),
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clickable { stickerSize = sizeOption }
                  .testTag("settings_size_${sizeOption.name.lowercase()}"),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
              ) {
                RadioButton(
                  selected = selected,
                  onClick = { stickerSize = sizeOption },
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = sizeOption.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "${sizeOption.dimensionsLabel} • ${sizeOption.passesPerPage} per A4 sheet",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }

        Text(
          text = "Live Sticker Preview",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
        PassStickerCard(
          record = sampleRecord,
          institutionSettings = previewSettings,
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val resolvedName =
            institutionName.trim().ifBlank { InstitutionSettings.DEFAULT_INSTITUTION_NAME }
          sessionUploadedLogos
            .filter { it != customLogoPath && it != currentSettings.customLogoPath }
            .forEach { VehicleImageStorage.deleteInstitutionLogo(it) }
          if (currentSettings.customLogoPath != null &&
            currentSettings.customLogoPath != customLogoPath
          ) {
            VehicleImageStorage.deleteInstitutionLogo(currentSettings.customLogoPath)
          }
          onSave(resolvedName, campusSubtitle, customLogoPath, stickerSize)
        },
        enabled = !isSavingLogo,
        modifier = Modifier.testTag("save_sticker_settings_button"),
      ) {
        Text("Save Settings")
      }
    },
    dismissButton = {
      TextButton(onClick = handleCancel) {
        Text("Cancel")
      }
    },
  )
}
