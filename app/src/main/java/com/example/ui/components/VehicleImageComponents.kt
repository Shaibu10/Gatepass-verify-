package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.NoPhotography
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.VehicleRecord
import com.example.util.DateUtils
import java.io.File

fun vehicleTypeIcon(vehicleType: String): ImageVector {
  val normalized = vehicleType.trim().lowercase()
  return when {
    normalized.contains("moto") || normalized.contains("bike") -> Icons.Filled.TwoWheeler
    normalized.contains("bus") -> Icons.Filled.DirectionsBus
    normalized.contains("truck") || normalized.contains("pickup") || normalized.contains("van") ->
      Icons.Filled.LocalShipping
    else -> Icons.Filled.DirectionsCar
  }
}

@Composable
fun VehicleImageThumbnail(
  imagePath: String?,
  vehicleType: String,
  contentDescription: String,
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
) {
  val context = LocalContext.current
  val imageFile = remember(imagePath) {
    imagePath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
  }

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHighest,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier =
      modifier
        .clip(RoundedCornerShape(12.dp))
        .then(
          if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ),
  ) {
    if (imageFile != null) {
      Box(modifier = Modifier.fillMaxSize()) {
        AsyncImage(
          model =
            ImageRequest.Builder(context)
              .data(imageFile)
              .crossfade(true)
              .build(),
          contentDescription = contentDescription,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        if (onClick != null) {
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier
                .align(Alignment.BottomEnd)
                .padding(4.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.58f)),
          ) {
            Icon(
              imageVector = Icons.Filled.ZoomIn,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(13.dp),
            )
          }
        }
      }
    } else {
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier
            .fillMaxSize()
            .background(
              Brush.linearGradient(
                listOf(
                  MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                  MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                )
              )
            ),
      ) {
        Icon(
          imageVector = vehicleTypeIcon(vehicleType),
          contentDescription = contentDescription,
          tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
          modifier = Modifier.size(28.dp),
        )
      }
    }
  }
}

@Composable
fun VehiclePhotoBanner(
  record: VehicleRecord,
  isAdminUnlocked: Boolean,
  onViewFullImage: (VehicleRecord) -> Unit,
  onAddPhotoClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val imageFile =
    remember(record.vehicleImagePath) {
      record.vehicleImagePath
        ?.takeIf { it.isNotBlank() }
        ?.let { File(it) }
        ?.takeIf { it.exists() && it.length() > 0L }
    }

  if (imageFile != null) {
    Surface(
      shape = MaterialTheme.shapes.medium,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier =
        modifier
          .fillMaxWidth()
          .height(185.dp)
          .clip(MaterialTheme.shapes.medium)
          .clickable { onViewFullImage(record) }
          .testTag("vehicle_photo_banner"),
    ) {
      Box(modifier = Modifier.fillMaxSize()) {
        AsyncImage(
          model =
            ImageRequest.Builder(context)
              .data(imageFile)
              .crossfade(true)
              .build(),
          contentDescription = "Registered photo of ${record.licensePlate}",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .align(Alignment.BottomCenter)
              .background(
                Brush.verticalGradient(
                  listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                )
              )
              .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.PhotoCamera,
                contentDescription = null,
                tint = Color(0xFFF5C344),
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Registered Vehicle Photo",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
              )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.ZoomIn,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(15.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "Tap to enlarge",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.9f),
              )
            }
          }
        }
      }
    }
  } else {
    Surface(
      color = MaterialTheme.colorScheme.surfaceContainer,
      shape = MaterialTheme.shapes.medium,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier = modifier.fillMaxWidth().testTag("vehicle_photo_missing_banner"),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Filled.NoPhotography,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "No vehicle photo attached yet",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (isAdminUnlocked && onAddPhotoClick != null) {
          TextButton(
            onClick = onAddPhotoClick,
            modifier = Modifier.testTag("banner_add_photo_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.AddAPhoto,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("Add Photo")
          }
        }
      }
    }
  }
}

@Composable
fun VehicleImageViewerDialog(
  record: VehicleRecord,
  onDismiss: () -> Unit,
  onOpenDetails: (() -> Unit)? = null,
) {
  val context = LocalContext.current
  val imageFile =
    remember(record.vehicleImagePath) {
      record.vehicleImagePath
        ?.takeIf { it.isNotBlank() }
        ?.let { File(it) }
        ?.takeIf { it.exists() && it.length() > 0L }
    }

  var scale by remember { mutableFloatStateOf(1f) }
  var offset by remember { mutableStateOf(Offset.Zero) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      color = Color(0xFF0A100D),
      shape = MaterialTheme.shapes.large,
      modifier =
        Modifier
          .padding(16.dp)
          .widthIn(max = 680.dp)
          .fillMaxWidth()
          .testTag("vehicle_image_viewer_dialog"),
    ) {
      Column {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier =
            Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Surface(
                color = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                shape = RoundedCornerShape(6.dp),
              ) {
                Text(
                  text = record.licensePlate,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
              StatusBadgePill(status = record.status())
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "${record.driverName} • ${record.vehicleType}",
              style = MaterialTheme.typography.bodyMedium,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("close_image_viewer_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Close vehicle photo",
              tint = Color.White,
            )
          }
        }

        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier
              .fillMaxWidth()
              .height(380.dp)
              .background(Color.Black)
              .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                  val newScale = (scale * zoom).coerceIn(1f, 4f)
                  scale = newScale
                  offset =
                    if (newScale > 1f) {
                      Offset(offset.x + pan.x, offset.y + pan.y)
                    } else {
                      Offset.Zero
                    }
                }
              }
              .pointerInput(Unit) {
                detectTapGestures(
                  onDoubleTap = {
                    scale = if (scale > 1.2f) 1f else 2.2f
                    if (scale == 1f) offset = Offset.Zero
                  }
                )
              },
        ) {
          if (imageFile != null) {
            AsyncImage(
              model =
                ImageRequest.Builder(context)
                  .data(imageFile)
                  .crossfade(true)
                  .build(),
              contentDescription = "Full photo of ${record.licensePlate}",
              contentScale = ContentScale.Fit,
              modifier =
                Modifier
                  .fillMaxSize()
                  .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y,
                  ),
            )
          } else {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = vehicleTypeIcon(record.vehicleType),
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.size(64.dp),
              )
              Text(
                text = "No vehicle photo uploaded",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.7f),
              )
            }
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier =
            Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
          Text(
            text =
              "${record.internalRegCode} • Exp ${DateUtils.formatDisplayDate(record.expirationDateIso)}",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.8f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          if (onOpenDetails != null) {
            TextButton(onClick = onOpenDetails) {
              Text("Pass Details", color = Color(0xFFF5C344))
            }
          }
        }
      }
    }
  }
}
