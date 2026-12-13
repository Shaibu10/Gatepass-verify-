package com.example.ui.components

import android.graphics.RectF
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.InstitutionSettings
import com.example.data.VehicleRecord
import com.example.util.DateUtils
import com.example.util.InstitutionCrestRenderer
import com.example.util.PassStatus
import com.example.util.QrBitmapGenerator
import java.io.File

private val StickerYellow = Color(0xFFF3E242)
private val StickerBorderYellow = Color(0xFFEFDF41)
private val StickerForestGreen = Color(0xFF2A6D3C)
private val StickerDarkOlive = Color(0xFF3E3510)
private val StickerDarkInk = Color(0xFF1D221D)

@Composable
fun PassStickerCard(
  record: VehicleRecord,
  institutionSettings: InstitutionSettings = InstitutionSettings(),
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val status = record.status()
  val qrText = remember(record.licensePlate, record.driverName, record.internalRegCode) {
    record.stickerQrPayload()
  }
  val qrBitmap = remember(qrText) { QrBitmapGenerator.generateQrBitmap(qrText, 420) }

  val customLogoFile =
    remember(institutionSettings.customLogoPath) {
      institutionSettings.customLogoPath
        ?.takeIf { it.isNotBlank() }
        ?.let { File(it) }
        ?.takeIf { it.exists() && it.length() > 0L }
    }

  val institutionTitle =
    remember(institutionSettings.institutionName, record.stationLocation) {
      institutionSettings.resolvedTitle(record.stationLocation)
    }
  val subtitleLines =
    remember(institutionSettings.campusSubtitle) {
      institutionSettings.resolvedSubtitleLines()
    }

  BoxWithConstraints(
    contentAlignment = Alignment.Center,
    modifier = modifier.fillMaxWidth(),
  ) {
    val cardWidthDp = maxWidth.value.coerceAtMost(320f)
    val scale = (cardWidthDp / 280f).coerceIn(0.65f, 1.20f)

    Surface(
      color = Color.White,
      shape = RoundedCornerShape((12f * scale).dp),
      border = BorderStroke((3f * scale).dp, StickerBorderYellow),
      shadowElevation = 3.dp,
      modifier =
        Modifier
          .widthIn(max = 320.dp)
          .fillMaxWidth()
          .aspectRatio(institutionSettings.stickerSize.aspectRatio),
    ) {
      Column(
        modifier = Modifier.fillMaxSize(),
      ) {
        // 1. Top Header: Left Institutional Crest + Right Bold Stacked Institution Name
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier =
            Modifier
              .fillMaxWidth()
              .weight(0.43f)
              .padding(
                start = (10f * scale).dp,
                end = (10f * scale).dp,
                top = (8f * scale).dp,
                bottom = (4f * scale).dp,
              ),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier
                .fillMaxHeight()
                .weight(0.37f)
                .padding((2f * scale).dp),
          ) {
            if (customLogoFile != null) {
              AsyncImage(
                model =
                  ImageRequest.Builder(context)
                    .data(customLogoFile)
                    .crossfade(true)
                    .build(),
                contentDescription = "Institution crest for $institutionTitle",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp)),
              )
            } else {
              Canvas(modifier = Modifier.fillMaxSize()) {
                InstitutionCrestRenderer.drawDefaultCrest(
                  canvas = drawContext.canvas.nativeCanvas,
                  bounds = RectF(0f, 0f, size.width, size.height),
                )
              }
            }
          }

          Spacer(modifier = Modifier.width((6f * scale).dp))

          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.weight(0.63f).fillMaxHeight(),
          ) {
            Text(
              text = institutionTitle,
              color = StickerForestGreen,
              fontSize = (22f * scale).sp,
              lineHeight = (23f * scale).sp,
              fontWeight = FontWeight.ExtraBold,
              textAlign = TextAlign.Center,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            if (subtitleLines.isNotEmpty()) {
              Text(
                text = subtitleLines.joinToString("\n"),
                color = StickerForestGreen,
                fontSize = (13.2f * scale).sp,
                lineHeight = (14.5f * scale).sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        // 2. Middle Core: Left Square QR Code + Right Solid Forest-Green Plate Bar
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier =
            Modifier
              .fillMaxWidth()
              .weight(0.30f)
              .padding(horizontal = (10f * scale).dp, vertical = (4f * scale).dp),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.weight(0.37f).fillMaxHeight(),
          ) {
            if (qrBitmap != null) {
              Image(
                bitmap = qrBitmap.asImageBitmap(),
                contentDescription = "Vehicle verification QR code for ${record.licensePlate}",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding((2f * scale).dp),
              )
            }
          }

          Spacer(modifier = Modifier.width((8f * scale).dp))

          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier
                .weight(0.63f)
                .fillMaxHeight(0.64f)
                .background(StickerForestGreen)
                .padding(horizontal = (8f * scale).dp),
          ) {
            Text(
              text = record.licensePlate,
              color = Color.White,
              fontSize = (17.5f * scale).sp,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        // 3. Bottom Yellow Band: Vehicle Pass Label + # Year Box + Outlined Exp Date Boxes
        Column(
          verticalArrangement = Arrangement.SpaceBetween,
          modifier =
            Modifier
              .fillMaxWidth()
              .weight(0.27f)
              .background(StickerYellow)
              .padding(
                start = (10f * scale).dp,
                end = (10f * scale).dp,
                top = (4f * scale).dp,
                bottom = (6f * scale).dp,
              ),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth().weight(0.58f),
          ) {
            Text(
              text = "${record.vehicleType} Pass",
              color = StickerDarkOlive,
              fontFamily = FontFamily.Serif,
              fontSize = (16.5f * scale).sp,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Spacer(modifier = Modifier.height((3f * scale).dp))

          // Outlined Exp Date + Formatted Date boxes
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((4f * scale).dp),
            modifier = Modifier.fillMaxWidth().weight(0.42f),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier
                  .fillMaxHeight()
                  .border(1.dp, StickerDarkInk.copy(alpha = 0.75f))
                  .padding(horizontal = (6f * scale).dp),
            ) {
              Text(
                text = "Exp Date",
                color = StickerDarkInk,
                fontSize = (10.5f * scale).sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
              )
            }

            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier
                  .weight(1f)
                  .fillMaxHeight()
                  .background(
                    if (status == PassStatus.EXPIRED) Color(0xFFBA1A1A) else Color.Transparent
                  )
                  .border(
                    1.dp,
                    if (status == PassStatus.EXPIRED) Color(0xFFBA1A1A)
                    else StickerDarkInk.copy(alpha = 0.75f),
                  )
                  .padding(horizontal = (6f * scale).dp),
            ) {
              Text(
                text = DateUtils.formatDisplayDate(record.expirationDateIso),
                color = if (status == PassStatus.EXPIRED) Color.White else StickerDarkInk,
                fontSize = (11f * scale).sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
              )
            }
          }
        }
      }
    }
  }
}
