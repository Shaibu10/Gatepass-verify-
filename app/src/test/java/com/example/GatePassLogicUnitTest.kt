package com.example

import com.example.data.InstitutionSettings
import com.example.data.StickerPhysicalSize
import com.example.data.VehicleRecord
import com.example.util.AdminAuth
import com.example.util.CsvDriverImporter
import com.example.util.DateUtils
import com.example.util.PassPrintManager
import com.example.util.PassStatus
import com.example.util.QrStickerParser
import com.example.util.RegistryBackupManager
import com.example.util.RegistryPdfExporter
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GatePassLogicUnitTest {

  @Test
  fun `parse sticker QR text without closing parenthesis`() {
    val raw = "GR 9206-19(shaibu Sulemana,UMAT-SRID-2026"
    val parsed = QrStickerParser.parse(raw)
    assertTrue(parsed.isStructuredSticker)
    assertEquals("GR 9206-19", parsed.licensePlate)
    assertEquals("shaibu Sulemana", parsed.driverName)
    assertEquals("UMAT-SRID-2026", parsed.internalRegCode)
  }

  @Test
  fun `parse sticker QR text with closing parenthesis`() {
    val raw = "GR 9206-19(Shaibu Sulemana,UMAT-SRID-2026)"
    val parsed = QrStickerParser.parse(raw)
    assertTrue(parsed.isStructuredSticker)
    assertEquals("GR 9206-19", parsed.licensePlate)
    assertEquals("Shaibu Sulemana", parsed.driverName)
    assertEquals("UMAT-SRID-2026", parsed.internalRegCode)
  }

  @Test
  fun `expiration date is exactly one year from registration date`() {
    assertEquals("2027-11-15", DateUtils.addOneYearIso("2026-11-15"))
    assertEquals("2025-02-28", DateUtils.addOneYearIso("2024-02-29"))
  }

  @Test
  fun `pass status detects valid, expiring soon, and expired red alert`() {
    val ref = "2026-11-25"
    assertEquals(PassStatus.VALID, DateUtils.evaluatePassStatus("2027-11-25", ref))
    assertEquals(PassStatus.EXPIRING_SOON, DateUtils.evaluatePassStatus("2026-12-10", ref))
    assertEquals(PassStatus.EXPIRED, DateUtils.evaluatePassStatus("2026-11-24", ref))
  }

  @Test
  fun `csv importer parses sample rows and computes 1 year expiration when omitted`() {
    val parsed = CsvDriverImporter.parseCsvText(CsvDriverImporter.SAMPLE_CSV_CONTENT)
    assertEquals(2, parsed.validRows.size)
    assertTrue(parsed.errors.isEmpty())
    assertEquals("2027-11-15", parsed.validRows[0].expirationDateIso)
    assertEquals("2027-03-10", parsed.validRows[1].expirationDateIso)
  }

  @Test
  fun `admin auth accepts exact access code with trimming and rejects invalid codes`() {
    assertTrue(AdminAuth.verifyAccessCode("Developer shai"))
    assertTrue(AdminAuth.verifyAccessCode("  Developer shai  "))
    assertFalse(AdminAuth.verifyAccessCode("developer shai"))
    assertFalse(AdminAuth.verifyAccessCode("wrong code"))
    assertFalse(AdminAuth.verifyAccessCode(""))
  }

  @Test
  fun `csv export escapes special characters and round-trips through importer`() {
    val records =
      listOf(
        VehicleRecord(
          id = 1L,
          driverName = "Shaibu, \"Shai\" Sulemana",
          licensePlate = "GR 9206-19",
          licensePlateNormalized = "GR920619",
          registrationDateIso = "2026-11-15",
          expirationDateIso = "2027-11-15",
          driverLicenseNumber = "DL-GH-884210",
          driverLicenseNormalized = "DLGH884210",
          phoneNumber = "+233244001122",
          stationLocation = "UMaT, Essikado Campus",
          internalRegCode = "UMAT-SRID-2026",
          vehicleType = "Motorbike",
          vehicleImagePath = "/data/user/0/com.example/files/vehicle_images/veh_1.jpg",
        )
      )

    val csv = CsvDriverImporter.exportRecordsToCsv(records)
    val reparsed = CsvDriverImporter.parseCsvText(csv)

    assertEquals(1, reparsed.validRows.size)
    assertTrue(reparsed.errors.isEmpty())
    val row = reparsed.validRows.first()
    assertEquals("Shaibu, \"Shai\" Sulemana", row.driverName)
    assertEquals("GR 9206-19", row.licensePlate)
    assertEquals("UMaT, Essikado Campus", row.stationLocation)
    assertEquals("UMAT-SRID-2026", row.internalRegCode)
    assertEquals("2027-11-15", row.expirationDateIso)
    assertEquals("/data/user/0/com.example/files/vehicle_images/veh_1.jpg", row.vehicleImagePath)
  }

  @Test
  fun `backup zip export and restore round-trip preserves records and vehicle images`() {
    val tempRoot = Files.createTempDirectory("gatepass_backup_test").toFile()
    try {
      val sourcePhotoFile = File(tempRoot, "source_photo.jpg")
      val expectedPhotoBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 1, 2, 3, 4)
      sourcePhotoFile.writeBytes(expectedPhotoBytes)

      val records =
        listOf(
          VehicleRecord(
            id = 10L,
            driverName = "Shaibu \"Shai\"\nSulemana",
            licensePlate = "GR 9206-19",
            licensePlateNormalized = "GR920619",
            registrationDateIso = "2026-11-15",
            expirationDateIso = "2027-11-15",
            driverLicenseNumber = "DL-GH-884210",
            driverLicenseNormalized = "DLGH884210",
            phoneNumber = "+233244001122",
            stationLocation = "UMaT Essikado\\Gate 1",
            internalRegCode = "UMAT-SRID-2026",
            vehicleType = "SUV",
            vehicleImagePath = sourcePhotoFile.absolutePath,
            createdAtMillis = 1700000001000L,
            updatedAtMillis = 1700000002000L,
          ),
          VehicleRecord(
            id = 11L,
            driverName = "Ama Mensah",
            licensePlate = "AS 4412-22",
            licensePlateNormalized = "AS441222",
            registrationDateIso = "2026-01-10",
            expirationDateIso = "2027-01-10",
            driverLicenseNumber = "DL-GH-551200",
            driverLicenseNormalized = "DLGH551200",
            phoneNumber = "+233201234567",
            stationLocation = "North Gate",
            internalRegCode = "NG-2026-02",
            vehicleType = "Sedan",
            vehicleImagePath = null,
            createdAtMillis = 1700000003000L,
            updatedAtMillis = 1700000004000L,
          ),
        )

      val zipBuffer = ByteArrayOutputStream()
      val exportResult =
        RegistryBackupManager.writeBackupZip(
          records = records,
          outputStream = zipBuffer,
          createdAtIso = "2026-12-06",
        )

      assertEquals(2, exportResult.recordCount)
      assertEquals(1, exportResult.photoCount)

      val preview = RegistryBackupManager.readBackupZip(ByteArrayInputStream(zipBuffer.toByteArray()))
      assertEquals("2026-12-06", preview.createdAtIso)
      assertEquals(2, preview.records.size)
      assertEquals(1, preview.photoCount)

      val first = preview.records[0]
      assertEquals("Shaibu \"Shai\"\nSulemana", first.driverName)
      assertEquals("GR 9206-19", first.licensePlate)
      assertEquals("UMaT Essikado\\Gate 1", first.stationLocation)
      assertEquals(1700000001000L, first.createdAtMillis)
      assertNotNull(first.imageFileName)

      val second = preview.records[1]
      assertEquals("Ama Mensah", second.driverName)
      assertNull(second.imageFileName)

      val restoreFilesDir = File(tempRoot, "restored_app_files").apply { mkdirs() }
      val materialized = RegistryBackupManager.materializeRestoredImages(restoreFilesDir, preview)
      val restoredPath = materialized[first.imageFileName]
      assertNotNull(restoredPath)
      val restoredFile = File(restoredPath!!)
      assertTrue(restoredFile.exists())
      assertArrayEquals(expectedPhotoBytes, restoredFile.readBytes())
    } finally {
      tempRoot.deleteRecursively()
    }
  }

  @Test(expected = IllegalArgumentException::class)
  fun `backup reader rejects zip missing manifest`() {
    val zipBuffer = ByteArrayOutputStream()
    ZipOutputStream(zipBuffer).use { zip ->
      zip.putNextEntry(ZipEntry("registry_records.csv"))
      zip.write("header\n".toByteArray())
      zip.closeEntry()
    }
    RegistryBackupManager.readBackupZip(ByteArrayInputStream(zipBuffer.toByteArray()))
  }

  @Test
  fun `backup reader ignores unsafe zip slip image entries`() {
    val zipBuffer = ByteArrayOutputStream()
    ZipOutputStream(zipBuffer).use { zip ->
      zip.putNextEntry(ZipEntry(RegistryBackupManager.MANIFEST_FILE_NAME))
      zip.write(
        """{"schemaVersion":1,"createdAtIso":"2026-12-06","records":[]}"""
          .toByteArray(Charsets.UTF_8)
      )
      zip.closeEntry()

      zip.putNextEntry(ZipEntry("images/../evil.jpg"))
      zip.write(byteArrayOf(1, 2, 3))
      zip.closeEntry()
    }

    val preview = RegistryBackupManager.readBackupZip(ByteArrayInputStream(zipBuffer.toByteArray()))
    assertTrue(preview.photoBytesByName.isEmpty())
    assertEquals(0, preview.photoCount)
  }

  @Test
  fun `pass print page count matches physical sticker size capacity`() {
    assertEquals(0, PassPrintManager.calculatePageCount(0, StickerPhysicalSize.MOTORBIKE_COMPACT))
    assertEquals(1, PassPrintManager.calculatePageCount(1, StickerPhysicalSize.MOTORBIKE_COMPACT))
    assertEquals(1, PassPrintManager.calculatePageCount(6, StickerPhysicalSize.MOTORBIKE_COMPACT))
    assertEquals(2, PassPrintManager.calculatePageCount(7, StickerPhysicalSize.MOTORBIKE_COMPACT))
    assertEquals(2, PassPrintManager.calculatePageCount(5, StickerPhysicalSize.CAR_WINDSHIELD))
    assertEquals(2, PassPrintManager.calculatePageCount(3, StickerPhysicalSize.LARGE_FLEET))
  }

  @Test
  fun `physical sticker dimensions convert accurately to PostScript points and fit A4 at 1 to 1 scale`() {
    assertEquals(198.425f, StickerPhysicalSize.MOTORBIKE_COMPACT.widthPoints, 0.05f)
    assertEquals(212.598f, StickerPhysicalSize.MOTORBIKE_COMPACT.heightPoints, 0.05f)

    StickerPhysicalSize.entries.forEach { stickerSize ->
      val rects =
        PassPrintManager.calculatePhysicalGridRects(
          pageWidth = PassPrintManager.A4_WIDTH_PT.toFloat(),
          pageHeight = PassPrintManager.A4_HEIGHT_PT.toFloat(),
          stickerSize = stickerSize,
        )
      assertEquals(stickerSize.passesPerPage, rects.size)
      rects.forEach { rect ->
        assertTrue(rect.left >= 0f)
        assertTrue(rect.top >= 0f)
        assertTrue(rect.right <= PassPrintManager.A4_WIDTH_PT.toFloat())
        assertTrue(rect.bottom <= PassPrintManager.A4_HEIGHT_PT.toFloat())
        assertEquals(stickerSize.widthPoints, rect.width, 0.05f)
        assertEquals(stickerSize.heightPoints, rect.height, 0.05f)
      }
      for (i in rects.indices) {
        for (j in i + 1 until rects.size) {
          val a = rects[i]
          val b = rects[j]
          val overlaps = a.left < b.right && b.left < a.right && a.top < b.bottom && b.top < a.bottom
          assertFalse("Cells $i and $j overlapped in size $stickerSize", overlaps)
        }
      }
    }
  }

  @Test
  fun `institution settings resolves dynamic title fallback and multi-line campus subtitle`() {
    val custom =
      InstitutionSettings(
        institutionName = "  KNUST  ",
        campusSubtitle = " OBUASI CAMPUS \n\n (ASHANTI) ",
      )
    assertEquals("KNUST", custom.resolvedTitle("Fallback Station"))
    assertEquals(listOf("OBUASI CAMPUS", "(ASHANTI)"), custom.resolvedSubtitleLines())

    val blankName = InstitutionSettings(institutionName = "   ", campusSubtitle = "")
    assertEquals("Essikado Gate", blankName.resolvedTitle("Essikado Gate"))
    assertEquals(InstitutionSettings.DEFAULT_INSTITUTION_NAME, blankName.resolvedTitle("  "))
    assertTrue(blankName.resolvedSubtitleLines().isEmpty())
  }

  @Test
  fun `pdf exporter groups vehicles by type and sorts each group by date`() {
    val sampleRecords =
      listOf(
        VehicleRecord(
          id = 1L,
          driverName = "Kwame Late",
          licensePlate = "GR 200-22",
          licensePlateNormalized = "GR20022",
          registrationDateIso = "2026-12-01",
          expirationDateIso = "2027-12-01",
          driverLicenseNumber = "DL-1",
          driverLicenseNormalized = "DL1",
          phoneNumber = "0240000001",
          stationLocation = "Main Gate",
          internalRegCode = "UMAT-1",
          vehicleType = "Sedan",
          vehicleImagePath = "/tmp/ignored.jpg",
        ),
        VehicleRecord(
          id = 2L,
          driverName = "Ama Bike",
          licensePlate = "GR 100-22",
          licensePlateNormalized = "GR10022",
          registrationDateIso = "2026-08-15",
          expirationDateIso = "2027-08-15",
          driverLicenseNumber = "DL-2",
          driverLicenseNormalized = "DL2",
          phoneNumber = "0240000002",
          stationLocation = "South Gate",
          internalRegCode = "UMAT-2",
          vehicleType = "Motorbike",
        ),
        VehicleRecord(
          id = 3L,
          driverName = "Kofi Early",
          licensePlate = "AS 300-22",
          licensePlateNormalized = "AS30022",
          registrationDateIso = "2026-03-10",
          expirationDateIso = "2027-03-10",
          driverLicenseNumber = "DL-3",
          driverLicenseNormalized = "DL3",
          phoneNumber = "0240000003",
          stationLocation = "Main Gate",
          internalRegCode = "UMAT-3",
          vehicleType = "Sedan",
        ),
        VehicleRecord(
          id = 4L,
          driverName = "Yaw Early Bike",
          licensePlate = "WR 050-21",
          licensePlateNormalized = "WR05021",
          registrationDateIso = "2026-01-05",
          expirationDateIso = "2027-01-05",
          driverLicenseNumber = "DL-4",
          driverLicenseNormalized = "DL4",
          phoneNumber = "0240000004",
          stationLocation = "Main Gate",
          internalRegCode = "UMAT-4",
          vehicleType = "Motorbike",
        ),
      )

    val groups = RegistryPdfExporter.groupAndSortRecords(sampleRecords)
    assertEquals(2, groups.size)
    assertEquals("Motorbike", groups[0].vehicleType)
    assertEquals(listOf("2026-01-05", "2026-08-15"), groups[0].records.map { it.registrationDateIso })
    assertEquals("Sedan", groups[1].vehicleType)
    assertEquals(listOf("2026-03-10", "2026-12-01"), groups[1].records.map { it.registrationDateIso })

    assertTrue(RegistryPdfExporter.groupAndSortRecords(emptyList()).isEmpty())
  }
}

