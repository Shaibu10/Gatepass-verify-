package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.InstitutionSettings
import com.example.data.VehicleRecord
import com.example.ui.RegistryFilterState
import com.example.ui.RegistryStats
import com.example.ui.StatusFilter
import com.example.ui.components.StatusBadgePill
import com.example.ui.components.VehicleImageThumbnail
import com.example.ui.theme.LocalGateStatusColors
import com.example.util.DateUtils
import com.example.util.PassStatus

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminDashboardScreen(
  isUnlocked: Boolean,
  authError: String?,
  records: List<VehicleRecord>,
  stats: RegistryStats,
  filterState: RegistryFilterState,
  availableVehicleTypes: List<String>,
  selectedRecordIds: Set<Long>,
  onUnlock: (String) -> Boolean,
  onClearAuthError: () -> Unit,
  onLock: () -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onStatusFilterChange: (StatusFilter) -> Unit,
  onVehicleTypeFilterChange: (String?) -> Unit,
  onExpirationDateChange: (String?) -> Unit,
  onClearFilters: () -> Unit,
  onToggleRecordSelection: (Long) -> Unit,
  onSelectAllFiltered: () -> Unit,
  onClearSelection: () -> Unit,
  onPrintFilteredPasses: () -> Unit,
  onPrintSelectedPasses: () -> Unit,
  onCreateDriver: () -> Unit,
  onEditDriver: (VehicleRecord) -> Unit,
  onRenewDriver: (VehicleRecord) -> Unit,
  onDeleteDriver: (VehicleRecord) -> Unit,
  onViewPass: (VehicleRecord) -> Unit,
  onViewImage: (VehicleRecord) -> Unit,
  onImportCsv: () -> Unit,
  onExportCsv: () -> Unit,
  onExportTablePdf: () -> Unit,
  onCreateBackupZip: () -> Unit,
  onRestoreBackupZip: () -> Unit,
  isBackupBusy: Boolean,
  institutionSettings: InstitutionSettings = InstitutionSettings(),
  onOpenSettings: () -> Unit = {},
  onPurgeExpired: () -> Unit,
  contentPadding: PaddingValues,
  modifier: Modifier = Modifier,
) {
  if (!isUnlocked) {
    AdminLockGate(
      authError = authError,
      onUnlock = onUnlock,
      onClearAuthError = onClearAuthError,
      contentPadding = contentPadding,
      modifier = modifier,
    )
    return
  }

  var pendingDeleteRecord by remember { mutableStateOf<VehicleRecord?>(null) }
  var showPurgeConfirm by remember { mutableStateOf(false) }
  var showExpDatePicker by remember { mutableStateOf(false) }
  var selectionMode by rememberSaveable { mutableStateOf(false) }
  val isSelecting = selectionMode || selectedRecordIds.isNotEmpty()

  pendingDeleteRecord?.let { target ->
    AlertDialog(
      onDismissRequest = { pendingDeleteRecord = null },
      icon = {
        Icon(
          imageVector = Icons.Filled.Delete,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.error,
        )
      },
      title = { Text("Delete Vehicle Record?", fontWeight = FontWeight.Bold) },
      text = {
        Text(
          "Permanently remove ${target.licensePlate} (${target.driverName}) from the offline SQLite database?"
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteDriver(target)
            pendingDeleteRecord = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("admin_confirm_delete_button"),
        ) {
          Text("Delete")
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDeleteRecord = null }) {
          Text("Cancel")
        }
      },
    )
  }

  if (showPurgeConfirm) {
    AlertDialog(
      onDismissRequest = { showPurgeConfirm = false },
      icon = {
        Icon(
          imageVector = Icons.Filled.DeleteSweep,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.error,
        )
      },
      title = { Text("Purge Expired Passes?", fontWeight = FontWeight.Bold) },
      text = {
        Text(
          "Delete all ${stats.expired} expired registration record(s) from the local SQLite database? This cannot be undone."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onPurgeExpired()
            showPurgeConfirm = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("admin_confirm_purge_button"),
        ) {
          Text("Purge ${stats.expired}")
        }
      },
      dismissButton = {
        TextButton(onClick = { showPurgeConfirm = false }) {
          Text("Cancel")
        }
      },
    )
  }

  if (showExpDatePicker) {
    val initialMillis =
      filterState.expirationDateFilterIso?.let { DateUtils.isoToEpochMillisUtc(it) }
        ?: DateUtils.isoToEpochMillisUtc(DateUtils.todayPlusOneYearIso())
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
      onDismissRequest = { showExpDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { millis ->
              onExpirationDateChange(DateUtils.epochMillisToIsoUtc(millis))
            }
            showExpDatePicker = false
          },
        ) {
          Text("Apply")
        }
      },
      dismissButton = {
        TextButton(onClick = { showExpDatePicker = false }) { Text("Cancel") }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }

  val statusColors = LocalGateStatusColors.current

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = modifier.fillMaxSize().padding(contentPadding),
  ) {
    LazyColumn(
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 96.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier.widthIn(max = 760.dp).fillMaxSize().testTag("admin_dashboard_list"),
    ) {
      // Admin Session Status Header
      item {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = MaterialTheme.shapes.large,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
          modifier = Modifier.fillMaxWidth().testTag("admin_unlocked_banner"),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f),
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier =
                  Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
              ) {
                Icon(
                  imageVector = Icons.Filled.AdminPanelSettings,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(22.dp),
                )
              }
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = "Admin Command Center",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                  text = "Full offline SQLite CRUD enabled",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                )
              }
            }
            OutlinedButton(
              onClick = onLock,
              modifier = Modifier.testTag("admin_lock_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(5.dp))
              Text("Lock")
            }
          }
        }
      }

      // Overview Stat Cards
      item {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          AdminStatTile(
            label = "Total",
            count = stats.total,
            selected = filterState.statusFilter == StatusFilter.ALL,
            bg = MaterialTheme.colorScheme.surfaceContainerHigh,
            fg = MaterialTheme.colorScheme.onSurface,
            onClick = { onStatusFilterChange(StatusFilter.ALL) },
            modifier = Modifier.weight(1f),
          )
          AdminStatTile(
            label = "Valid",
            count = stats.valid,
            selected = filterState.statusFilter == StatusFilter.VALID,
            bg = statusColors.validBg,
            fg = statusColors.validFg,
            onClick = { onStatusFilterChange(StatusFilter.VALID) },
            modifier = Modifier.weight(1f),
          )
          AdminStatTile(
            label = "Expiring",
            count = stats.expiringSoon,
            selected = filterState.statusFilter == StatusFilter.EXPIRING_SOON,
            bg = statusColors.expiringBg,
            fg = statusColors.expiringFg,
            onClick = { onStatusFilterChange(StatusFilter.EXPIRING_SOON) },
            modifier = Modifier.weight(1f),
          )
          AdminStatTile(
            label = "Expired",
            count = stats.expired,
            selected = filterState.statusFilter == StatusFilter.EXPIRED,
            bg = statusColors.expiredBg,
            fg = statusColors.expiredFg,
            onClick = { onStatusFilterChange(StatusFilter.EXPIRED) },
            modifier = Modifier.weight(1f),
          )
        }
      }

      // Admin CRUD Operations Toolbar
      item {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Button(
            onClick = onCreateDriver,
            modifier = Modifier.testTag("admin_create_button"),
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Register Driver")
          }
          OutlinedButton(
            onClick = onImportCsv,
            modifier = Modifier.testTag("admin_import_csv_button"),
          ) {
            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Bulk CSV Import")
          }
          OutlinedButton(
            onClick = onExportCsv,
            enabled = stats.total > 0,
            modifier = Modifier.testTag("admin_export_csv_button"),
          ) {
            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Export CSV")
          }
          OutlinedButton(
            onClick = onExportTablePdf,
            enabled = stats.total > 0,
            modifier = Modifier.testTag("admin_export_pdf_button"),
          ) {
            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Export PDF Table")
          }
          OutlinedButton(
            onClick = onPrintFilteredPasses,
            enabled = records.isNotEmpty(),
            modifier = Modifier.testTag("admin_print_filtered_button"),
          ) {
            Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Print Filtered (${records.size})")
          }
          FilterChip(
            selected = isSelecting,
            onClick = {
              if (isSelecting) {
                selectionMode = false
                onClearSelection()
              } else {
                selectionMode = true
              }
            },
            label = {
              Text(
                if (selectedRecordIds.isNotEmpty()) "Selected (${selectedRecordIds.size})"
                else "Select to Print"
              )
            },
            leadingIcon = {
              Icon(Icons.Filled.CheckBox, contentDescription = null, modifier = Modifier.size(16.dp))
            },
            modifier = Modifier.testTag("admin_toggle_select_button"),
          )
          if (stats.expired > 0) {
            OutlinedButton(
              onClick = { showPurgeConfirm = true },
              colors =
                ButtonDefaults.outlinedButtonColors(
                  contentColor = MaterialTheme.colorScheme.error,
                ),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
              modifier = Modifier.testTag("admin_purge_expired_button"),
            ) {
              Icon(
                Icons.Filled.DeleteSweep,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Purge Expired (${stats.expired})")
            }
          }
        }
      }

      // Offline Full Backup & Restoration (.zip with SQLite records + Vehicle Images)
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = MaterialTheme.shapes.medium,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth().testTag("admin_backup_restore_card"),
        ) {
          Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(12.dp),
          ) {
            Column {
              Text(
                text = "Offline Backup & Restoration",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Archives all ${stats.total} record(s) & ${stats.withPhoto} vehicle photo(s) into a portable .zip",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (isBackupBusy) {
              LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Button(
                onClick = onCreateBackupZip,
                enabled = !isBackupBusy && stats.total > 0,
                modifier = Modifier.testTag("admin_create_backup_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Backup,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Full Backup (.zip)")
              }
              OutlinedButton(
                onClick = onRestoreBackupZip,
                enabled = !isBackupBusy,
                modifier = Modifier.testTag("admin_restore_backup_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Restore,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Restore Backup")
              }
            }
          }
        }
      }

      // Institution & Vehicle Sticker Settings
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = MaterialTheme.shapes.medium,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth().testTag("admin_sticker_settings_card"),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(12.dp),
          ) {
            Column(
              verticalArrangement = Arrangement.spacedBy(2.dp),
              modifier = Modifier.weight(1f).padding(end = 10.dp),
            ) {
              Text(
                text = "Institution & Sticker Settings",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text =
                  "${institutionSettings.resolvedTitle()} • ${institutionSettings.stickerSize.title} (${institutionSettings.stickerSize.widthMm.toInt()}×${institutionSettings.stickerSize.heightMm.toInt()} mm)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
            OutlinedButton(
              onClick = onOpenSettings,
              modifier = Modifier.testTag("admin_open_settings_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Configure")
            }
          }
        }
      }

      // Search & Expiration Date Filter
      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = filterState.searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = {
              Text(
                text = "Search by plate, driver name, license no., or code",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
              if (filterState.searchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearchQueryChange("") }) {
                  Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                }
              }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("admin_search_input"),
          )

          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          ) {
            if (filterState.expirationDateFilterIso == null) {
              FilterChip(
                selected = false,
                onClick = { showExpDatePicker = true },
                label = { Text("Filter Exp. Date") },
                leadingIcon = {
                  Icon(
                    Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                },
              )
            } else {
              InputChip(
                selected = true,
                onClick = { showExpDatePicker = true },
                label = {
                  Text("Exp: ${DateUtils.formatDisplayDate(filterState.expirationDateFilterIso)}")
                },
                trailingIcon = {
                  IconButton(
                    onClick = { onExpirationDateChange(null) },
                    modifier = Modifier.size(22.dp),
                  ) {
                    Icon(
                      Icons.Filled.Close,
                      contentDescription = "Clear expiration filter",
                      modifier = Modifier.size(15.dp),
                    )
                  }
                },
              )
            }

            if (availableVehicleTypes.isNotEmpty()) {
              FilterChip(
                selected = filterState.vehicleTypeFilter == null,
                onClick = { onVehicleTypeFilterChange(null) },
                label = { Text("All Types") },
              )
              availableVehicleTypes.forEach { type ->
                FilterChip(
                  selected = filterState.vehicleTypeFilter.equals(type, ignoreCase = true),
                  onClick = {
                    val next =
                      if (filterState.vehicleTypeFilter.equals(type, ignoreCase = true)) null
                      else type
                    onVehicleTypeFilterChange(next)
                  },
                  label = { Text(type) },
                )
              }
            }

            if (filterState.searchQuery.isNotBlank() ||
              filterState.expirationDateFilterIso != null ||
              filterState.statusFilter != StatusFilter.ALL ||
              !filterState.vehicleTypeFilter.isNullOrBlank()
            ) {
              TextButton(onClick = onClearFilters) {
                Text("Reset Filters")
              }
            }
          }
        }
      }

      if (isSelecting && records.isNotEmpty()) {
        item {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth().testTag("admin_bulk_print_bar"),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "${selectedRecordIds.size} pass(es) selected for printing",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                  text = "Use checkboxes below to pick passes to print and issue out",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                )
              }
              Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                TextButton(
                  onClick = onSelectAllFiltered,
                  modifier = Modifier.testTag("admin_select_all_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.DoneAll,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("All (${records.size})")
                }
                if (selectedRecordIds.isNotEmpty()) {
                  TextButton(
                    onClick = onClearSelection,
                    modifier = Modifier.testTag("admin_clear_selection_button"),
                  ) {
                    Text("Clear")
                  }
                }
                Button(
                  onClick = onPrintSelectedPasses,
                  enabled = selectedRecordIds.isNotEmpty(),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                  modifier = Modifier.testTag("admin_print_selected_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Print,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Print (${selectedRecordIds.size})")
                }
              }
            }
          }
        }
      }

      if (records.isEmpty()) {
        item {
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.padding(24.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.AdminPanelSettings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp),
              )
              Text(
                text =
                  if (stats.total == 0) "Database is empty"
                  else "No records match the current filter",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text =
                  if (stats.total == 0) {
                    "Use Register Driver or Bulk CSV Import above to add vehicle records."
                  } else {
                    "Reset your search or status filter to view all records."
                  },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
            }
          }
        }
      } else {
        items(records, key = { it.id }) { record ->
          val isSelected = record.id in selectedRecordIds
          AdminCrudVehicleCard(
            record = record,
            isSelectionMode = isSelecting,
            isSelected = isSelected,
            onToggleSelect = { onToggleRecordSelection(record.id) },
            onViewPass = { onViewPass(record) },
            onViewImage = { onViewImage(record) },
            onEdit = { onEditDriver(record) },
            onRenew = { onRenewDriver(record) },
            onDelete = { pendingDeleteRecord = record },
          )
        }
      }
    }
  }
}

@Composable
private fun AdminLockGate(
  authError: String?,
  onUnlock: (String) -> Boolean,
  onClearAuthError: () -> Unit,
  contentPadding: PaddingValues,
  modifier: Modifier = Modifier,
) {
  var accessCode by rememberSaveable { mutableStateOf("") }
  var showPassword by rememberSaveable { mutableStateOf(false) }
  val keyboardController = LocalSoftwareKeyboardController.current

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
    modifier =
      modifier
        .fillMaxSize()
        .padding(contentPadding)
        .verticalScroll(rememberScrollState())
        .padding(20.dp),
  ) {
    Card(
      shape = MaterialTheme.shapes.extraLarge,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
      border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
      elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
      modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth().testTag("admin_lock_card"),
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.padding(24.dp),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier
              .size(64.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primaryContainer),
        ) {
          Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = "Admin locked",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(32.dp),
          )
        }

        Text(
          text = "Admin Dashboard",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          textAlign = TextAlign.Center,
        )

        Text(
          text =
            "Enter the administrator access code to create, edit, renew, bulk import, or delete vehicle records.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )

        OutlinedTextField(
          value = accessCode,
          onValueChange = {
            accessCode = it
            if (authError != null) onClearAuthError()
          },
          label = { Text("Access Code") },
          placeholder = { Text("Enter admin access code") },
          leadingIcon = {
            Icon(imageVector = Icons.Filled.Key, contentDescription = null)
          },
          trailingIcon = {
            IconButton(
              onClick = { showPassword = !showPassword },
              modifier = Modifier.testTag("toggle_access_code_visibility"),
            ) {
              Icon(
                imageVector =
                  if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                contentDescription = if (showPassword) "Hide code" else "Show code",
              )
            }
          },
          visualTransformation =
            if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
          isError = authError != null,
          supportingText =
            if (authError != null) {
              { Text(authError) }
            } else null,
          singleLine = true,
          keyboardOptions =
            KeyboardOptions(
              keyboardType = KeyboardType.Password,
              imeAction = ImeAction.Done,
            ),
          keyboardActions =
            KeyboardActions(
              onDone = {
                keyboardController?.hide()
                onUnlock(accessCode)
              }
            ),
          modifier = Modifier.fillMaxWidth().testTag("admin_access_code_input"),
        )

        Button(
          onClick = {
            keyboardController?.hide()
            onUnlock(accessCode)
          },
          enabled = accessCode.isNotBlank(),
          modifier =
            Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("unlock_admin_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.LockOpen,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Unlock Admin Dashboard", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
private fun AdminStatTile(
  label: String,
  count: Int,
  selected: Boolean,
  bg: Color,
  fg: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    color = bg,
    shape = MaterialTheme.shapes.medium,
    border =
      BorderStroke(
        width = if (selected) 2.dp else 1.dp,
        color = if (selected) fg else fg.copy(alpha = 0.25f),
      ),
    modifier = modifier,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
    ) {
      Text(
        text = count.toString(),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = fg,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = fg,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminCrudVehicleCard(
  record: VehicleRecord,
  isSelectionMode: Boolean,
  isSelected: Boolean,
  onToggleSelect: () -> Unit,
  onViewPass: () -> Unit,
  onViewImage: () -> Unit,
  onEdit: () -> Unit,
  onRenew: () -> Unit,
  onDelete: () -> Unit,
) {
  val status = record.status()
  val statusColors = LocalGateStatusColors.current
  val accentColor =
    when (status) {
      PassStatus.VALID -> statusColors.validAccent
      PassStatus.EXPIRING_SOON -> statusColors.expiringAccent
      PassStatus.EXPIRED -> statusColors.expiredAccent
    }

  Card(
    shape = MaterialTheme.shapes.medium,
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
          else if (status == PassStatus.EXPIRED) statusColors.expiredBg.copy(alpha = 0.35f)
          else MaterialTheme.colorScheme.surfaceContainerLow,
      ),
    border =
      BorderStroke(
        width = if (isSelected || status == PassStatus.EXPIRED) 2.dp else 1.dp,
        color =
          if (isSelected) MaterialTheme.colorScheme.primary
          else if (status == PassStatus.EXPIRED) accentColor.copy(alpha = 0.7f)
          else MaterialTheme.colorScheme.outlineVariant,
      ),
    modifier = Modifier.fillMaxWidth().testTag("admin_vehicle_card_${record.id}"),
  ) {
    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
      Box(
        modifier =
          Modifier
            .width(6.dp)
            .fillMaxHeight()
            .background(accentColor),
      )

      if (isSelectionMode) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier.fillMaxHeight().padding(start = 6.dp),
        ) {
          Checkbox(
            checked = isSelected,
            onCheckedChange = { onToggleSelect() },
            modifier = Modifier.testTag("admin_select_checkbox_${record.id}"),
          )
        }
      }

      Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.weight(1f).padding(14.dp),
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.Top,
          modifier = Modifier.fillMaxWidth(),
        ) {
          VehicleImageThumbnail(
            imagePath = record.vehicleImagePath,
            vehicleType = record.vehicleType,
            contentDescription = "Vehicle photo for ${record.licensePlate}",
            onClick = if (!record.vehicleImagePath.isNullOrBlank()) onViewImage else onEdit,
            modifier = Modifier.size(66.dp),
          )

          Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.weight(1f),
          ) {
            Row(
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Surface(
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(6.dp),
              ) {
                Text(
                  text = record.licensePlate,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
              StatusBadgePill(status = status)
            }

            Row(
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = record.driverName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = record.vehicleType,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              Icons.Filled.Badge,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = record.driverLicenseNumber,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              Icons.Filled.Phone,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = record.phoneNumber,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              Icons.Filled.LocationOn,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = record.stationLocation,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Text(
            text = "Exp: ${DateUtils.formatDisplayDate(record.expirationDateIso)}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color =
              if (status == PassStatus.EXPIRED) statusColors.expiredAccent
              else MaterialTheme.colorScheme.onSurface,
          )
        }

        Text(
          text = "Code: ${record.internalRegCode} • Reg: ${DateUtils.formatDisplayDate(record.registrationDateIso)}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Explicit CRUD Action Controls
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          OutlinedButton(
            onClick = onViewPass,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.testTag("admin_pass_${record.id}"),
          ) {
            Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Pass")
          }
          OutlinedButton(
            onClick = onEdit,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.testTag("admin_edit_${record.id}"),
          ) {
            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Edit")
          }
          Button(
            onClick = onRenew,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.testTag("admin_renew_${record.id}"),
          ) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Renew +1Y")
          }
          OutlinedButton(
            onClick = onDelete,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            colors =
              ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.error,
              ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
            modifier = Modifier.testTag("admin_delete_${record.id}"),
          ) {
            Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Delete")
          }
        }
      }
    }
  }
}
