package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.VehicleRecord
import com.example.ui.DateFilterMode
import com.example.ui.PhotoFilter
import com.example.ui.RegistryFilterState
import com.example.ui.RegistryStats
import com.example.ui.SearchFieldFilter
import com.example.ui.SortOrder
import com.example.ui.StatusFilter
import com.example.ui.components.StatusBadgePill
import com.example.ui.components.VehicleImageThumbnail
import com.example.ui.theme.LocalGateStatusColors
import com.example.util.DateUtils
import com.example.util.PassStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistryScreen(
  records: List<VehicleRecord>,
  stats: RegistryStats,
  filterState: RegistryFilterState,
  availableVehicleTypes: List<String>,
  selectedRecordIds: Set<Long>,
  onSearchQueryChange: (String) -> Unit,
  onSearchFieldChange: (SearchFieldFilter) -> Unit,
  onStatusFilterChange: (StatusFilter) -> Unit,
  onPhotoFilterChange: (PhotoFilter) -> Unit,
  onVehicleTypeFilterChange: (String?) -> Unit,
  onExpirationDateChange: (String?) -> Unit,
  onDateFilterModeChange: (DateFilterMode) -> Unit,
  onSortOrderChange: (SortOrder) -> Unit,
  onClearFilters: () -> Unit,
  onToggleRecordSelection: (Long) -> Unit,
  onSelectAllFiltered: () -> Unit,
  onClearSelection: () -> Unit,
  onPrintFilteredPasses: () -> Unit,
  onPrintSelectedPasses: () -> Unit,
  onExportTablePdf: () -> Unit,
  onRecordClick: (VehicleRecord) -> Unit,
  onViewImageClick: (VehicleRecord) -> Unit,
  onOpenAdminClick: () -> Unit,
  contentPadding: PaddingValues,
  modifier: Modifier = Modifier,
) {
  var showExpDatePicker by remember { mutableStateOf(false) }
  var showSortMenu by remember { mutableStateOf(false) }
  var showGalleryGrid by rememberSaveable { mutableStateOf(false) }
  var selectionMode by rememberSaveable { mutableStateOf(false) }
  val isSelecting = selectionMode || selectedRecordIds.isNotEmpty()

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
          modifier = Modifier.testTag("exp_filter_confirm"),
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

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = modifier.fillMaxSize().padding(contentPadding),
  ) {
    Column(
      modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
    ) {
      // Search & Filter Header
      Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
      ) {

        // Search input
        OutlinedTextField(
          value = filterState.searchQuery,
          onValueChange = onSearchQueryChange,
          placeholder = {
            Text(
              when (filterState.searchField) {
                SearchFieldFilter.ALL -> "Search license no., plate, driver, or code"
                SearchFieldFilter.LICENSE_NUMBER -> "Filter by driver license number..."
                SearchFieldFilter.PLATE -> "Filter by vehicle license plate..."
                SearchFieldFilter.DRIVER_NAME -> "Filter by driver name..."
              },
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          leadingIcon = {
            Icon(imageVector = Icons.Filled.Search, contentDescription = null)
          },
          trailingIcon = {
            if (filterState.searchQuery.isNotEmpty()) {
              IconButton(onClick = { onSearchQueryChange("") }) {
                Icon(imageVector = Icons.Filled.Clear, contentDescription = "Clear search")
              }
            }
          },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("registry_search_input"),
        )

        // View Mode (List vs Vehicle Photo Gallery) + Search Scope Pills
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        ) {
          FilterChip(
            selected = !showGalleryGrid,
            onClick = { showGalleryGrid = false },
            label = { Text("List") },
            leadingIcon = {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ViewList,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            modifier = Modifier.testTag("registry_mode_list"),
          )
          FilterChip(
            selected = showGalleryGrid,
            onClick = { showGalleryGrid = true },
            label = { Text("Vehicle Gallery (${stats.withPhoto}/${stats.total})") },
            leadingIcon = {
              Icon(
                imageVector = Icons.Filled.GridView,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            modifier = Modifier.testTag("registry_mode_gallery"),
          )
          SearchFieldFilter.entries.forEach { field ->
            FilterChip(
              selected = filterState.searchField == field,
              onClick = { onSearchFieldChange(field) },
              label = { Text(field.label) },
              modifier = Modifier.testTag("search_scope_${field.name.lowercase()}"),
            )
          }
        }

        // Expiration Date Filter + Photo Filter + Sort Row
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        ) {
          FilterChip(
            selected = filterState.photoFilter == PhotoFilter.WITH_PHOTO,
            onClick = {
              val next =
                if (filterState.photoFilter == PhotoFilter.WITH_PHOTO) PhotoFilter.ALL
                else PhotoFilter.WITH_PHOTO
              onPhotoFilterChange(next)
            },
            label = { Text("Has Photo (${stats.withPhoto})") },
            leadingIcon = {
              Icon(
                imageVector = Icons.Filled.PhotoCamera,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            modifier = Modifier.testTag("filter_with_photo_chip"),
          )

          if (filterState.expirationDateFilterIso == null) {
            OutlinedButton(
              onClick = { showExpDatePicker = true },
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              modifier = Modifier.testTag("filter_expiration_date_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.CalendarMonth,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Filter Expiration Date")
            }
          } else {
            InputChip(
              selected = true,
              onClick = { showExpDatePicker = true },
              label = {
                Text(
                  "${filterState.dateFilterMode.label}: ${DateUtils.formatDisplayDate(filterState.expirationDateFilterIso)}"
                )
              },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Filled.CalendarMonth,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              },
              trailingIcon = {
                IconButton(
                  onClick = { onExpirationDateChange(null) },
                  modifier = Modifier.size(24.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Clear expiration filter",
                    modifier = Modifier.size(16.dp),
                  )
                }
              },
              modifier = Modifier.testTag("active_expiration_filter_chip"),
            )

            FilterChip(
              selected = filterState.dateFilterMode == DateFilterMode.ON_OR_BEFORE,
              onClick = {
                val next =
                  if (filterState.dateFilterMode == DateFilterMode.EXACT_DATE) {
                    DateFilterMode.ON_OR_BEFORE
                  } else {
                    DateFilterMode.EXACT_DATE
                  }
                onDateFilterModeChange(next)
              },
              label = {
                Text(
                  if (filterState.dateFilterMode == DateFilterMode.EXACT_DATE) {
                    "Switch to On/Before"
                  } else {
                    "On or Before"
                  }
                )
              },
            )
          }

          Box {
            OutlinedButton(
              onClick = { showSortMenu = true },
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              modifier = Modifier.testTag("sort_order_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.Sort,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(filterState.sortOrder.label)
            }
            DropdownMenu(
              expanded = showSortMenu,
              onDismissRequest = { showSortMenu = false },
            ) {
              SortOrder.entries.forEach { order ->
                DropdownMenuItem(
                  text = { Text(order.label) },
                  onClick = {
                    onSortOrderChange(order)
                    showSortMenu = false
                  },
                )
              }
            }
          }
        }

        // Status filter chips
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        ) {
          StatusFilter.entries.forEach { status ->
            val count =
              when (status) {
                StatusFilter.ALL -> stats.total
                StatusFilter.VALID -> stats.valid
                StatusFilter.EXPIRING_SOON -> stats.expiringSoon
                StatusFilter.EXPIRED -> stats.expired
              }
            FilterChip(
              selected = filterState.statusFilter == status,
              onClick = { onStatusFilterChange(status) },
              label = { Text("${status.label} ($count)") },
              modifier = Modifier.testTag("status_filter_${status.name.lowercase()}"),
            )
          }
        }

        // Vehicle Type Filter + Pass Printing Actions Row
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        ) {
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
                if (selectedRecordIds.isNotEmpty()) "Select (${selectedRecordIds.size})"
                else "Select Passes"
              )
            },
            leadingIcon = {
              Icon(
                imageVector = Icons.Filled.CheckBox,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            modifier = Modifier.testTag("registry_toggle_select_button"),
          )

          Button(
            onClick = onPrintFilteredPasses,
            enabled = records.isNotEmpty(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier.testTag("registry_print_filtered_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Print,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Print Filtered (${records.size})")
          }

          OutlinedButton(
            onClick = onExportTablePdf,
            enabled = stats.total > 0,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier.testTag("registry_export_table_pdf_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.PictureAsPdf,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Export All PDF")
          }

          if (availableVehicleTypes.isNotEmpty()) {
            FilterChip(
              selected = filterState.vehicleTypeFilter == null,
              onClick = { onVehicleTypeFilterChange(null) },
              label = { Text("All Types") },
              modifier = Modifier.testTag("vehicle_type_filter_all"),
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
                modifier = Modifier.testTag("vehicle_type_filter_${type.lowercase()}"),
              )
            }
          }
        }

        if (isSelecting && records.isNotEmpty()) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth().testTag("registry_bulk_print_bar"),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "${selectedRecordIds.size} pass(es) selected",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                  text = "Tap vehicles below to select passes for printing",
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
                  modifier = Modifier.testTag("registry_select_all_button"),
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
                    modifier = Modifier.testTag("registry_clear_selection_button"),
                  ) {
                    Text("Clear")
                  }
                }
                Button(
                  onClick = onPrintSelectedPasses,
                  enabled = selectedRecordIds.isNotEmpty(),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                  modifier = Modifier.testTag("registry_print_selected_button"),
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

      // Records List, Vehicle Photo Gallery, or Empty State
      if (records.isEmpty()) {
        val hasActiveFilters =
          filterState.searchQuery.isNotBlank() ||
            filterState.expirationDateFilterIso != null ||
            filterState.statusFilter != StatusFilter.ALL ||
            filterState.photoFilter != PhotoFilter.ALL ||
            !filterState.vehicleTypeFilter.isNullOrBlank()

        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier.fillMaxSize().padding(24.dp),
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.DirectionsCar,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(48.dp),
            )
            Text(
              text =
                if (hasActiveFilters) "No matching vehicles found"
                else "No vehicles registered yet",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text =
                if (hasActiveFilters) {
                  "Try clearing your license number, photo, or expiration date filters."
                } else {
                  "Open the Admin Dashboard to register drivers with vehicle photos or bulk import a CSV spreadsheet."
                },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            if (hasActiveFilters) {
              OutlinedButton(
                onClick = onClearFilters,
                modifier = Modifier.testTag("clear_all_filters_button"),
              ) {
                Text("Clear All Filters")
              }
            } else {
              Button(
                onClick = onOpenAdminClick,
                modifier = Modifier.testTag("empty_open_admin_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.AdminPanelSettings,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Open Admin Dashboard")
              }
            }
          }
        }
      } else if (showGalleryGrid) {
        LazyVerticalGrid(
          columns = GridCells.Adaptive(minSize = 158.dp),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxSize().testTag("registry_gallery_grid"),
        ) {
          gridItems(records, key = { it.id }) { record ->
            val selected = record.id in selectedRecordIds
            VehicleGalleryCard(
              record = record,
              isSelectionMode = isSelecting,
              isSelected = selected,
              onToggleSelect = { onToggleRecordSelection(record.id) },
              onImageClick = {
                if (isSelecting) onToggleRecordSelection(record.id) else onViewImageClick(record)
              },
              onDetailsClick = { onRecordClick(record) },
            )
          }
        }
      } else {
        LazyColumn(
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxSize().testTag("registry_list"),
        ) {
          items(records, key = { it.id }) { record ->
            val selected = record.id in selectedRecordIds
            VehicleRegistryItemCard(
              record = record,
              isSelectionMode = isSelecting,
              isSelected = selected,
              onToggleSelect = { onToggleRecordSelection(record.id) },
              onClick = {
                if (isSelecting) onToggleRecordSelection(record.id) else onRecordClick(record)
              },
              onImageClick = {
                if (isSelecting) onToggleRecordSelection(record.id) else onViewImageClick(record)
              },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun VehicleGalleryCard(
  record: VehicleRecord,
  isSelectionMode: Boolean,
  isSelected: Boolean,
  onToggleSelect: () -> Unit,
  onImageClick: () -> Unit,
  onDetailsClick: () -> Unit,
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
    onClick = onImageClick,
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
    modifier = Modifier.fillMaxWidth().testTag("vehicle_gallery_card_${record.id}"),
  ) {
    Column {
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(138.dp)
            .padding(8.dp),
      ) {
        VehicleImageThumbnail(
          imagePath = record.vehicleImagePath,
          vehicleType = record.vehicleType,
          contentDescription = "Photo of ${record.licensePlate}",
          onClick = onImageClick,
          modifier = Modifier.fillMaxSize(),
        )

        Surface(
          color = accentColor,
          shape = RoundedCornerShape(50),
          modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
        ) {
          Text(
            text =
              when (status) {
                PassStatus.VALID -> "APPROVED"
                PassStatus.EXPIRING_SOON -> "EXPIRING"
                PassStatus.EXPIRED -> "EXPIRED"
              },
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
          )
        }

        if (isSelectionMode) {
          Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
          ) {
            Checkbox(
              checked = isSelected,
              onCheckedChange = { onToggleSelect() },
              modifier = Modifier.size(32.dp),
            )
          }
        }
      }

      Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Surface(
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(6.dp),
          ) {
            Text(
              text = record.licensePlate,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
          IconButton(
            onClick = onDetailsClick,
            modifier = Modifier.size(32.dp).testTag("gallery_pass_${record.id}"),
          ) {
            Icon(
              imageVector = Icons.Filled.QrCode2,
              contentDescription = "View pass for ${record.licensePlate}",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
          }
        }

        Text(
          text = record.driverName,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${record.vehicleType} • Exp ${DateUtils.formatDisplayDate(record.expirationDateIso)}",
          style = MaterialTheme.typography.labelSmall,
          color =
            if (status == PassStatus.EXPIRED) statusColors.expiredAccent
            else MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun VehicleRegistryItemCard(
  record: VehicleRecord,
  isSelectionMode: Boolean,
  isSelected: Boolean,
  onToggleSelect: () -> Unit,
  onClick: () -> Unit,
  onImageClick: () -> Unit,
) {
  val status = record.status()
  val statusColors = LocalGateStatusColors.current
  val accentColor =
    when (status) {
      PassStatus.VALID -> statusColors.validAccent
      PassStatus.EXPIRING_SOON -> statusColors.expiringAccent
      PassStatus.EXPIRED -> statusColors.expiredAccent
    }
  val containerColor =
    if (isSelected) {
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    } else if (status == PassStatus.EXPIRED) {
      statusColors.expiredBg.copy(alpha = 0.45f)
    } else {
      MaterialTheme.colorScheme.surfaceContainerLow
    }

  Card(
    onClick = onClick,
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = containerColor),
    border =
      BorderStroke(
        width = if (isSelected || status == PassStatus.EXPIRED) 2.dp else 1.dp,
        color =
          if (isSelected) MaterialTheme.colorScheme.primary
          else if (status == PassStatus.EXPIRED) accentColor.copy(alpha = 0.7f)
          else MaterialTheme.colorScheme.outlineVariant,
      ),
    modifier = Modifier.fillMaxWidth().testTag("vehicle_card_${record.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
    ) {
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
            modifier = Modifier.testTag("select_vehicle_checkbox_${record.id}"),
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
            onClick = if (!record.vehicleImagePath.isNullOrBlank()) onImageClick else null,
            modifier = Modifier.size(68.dp),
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
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Filled.Badge,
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
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Filled.LocationOn,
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
        }

        Row(
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = record.internalRegCode,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "Exp: ${DateUtils.formatDisplayDate(record.expirationDateIso)}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color =
              if (status == PassStatus.EXPIRED) statusColors.expiredAccent
              else MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }
  }
}
