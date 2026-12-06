package com.example.util

import com.example.data.VehicleRecord
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

enum class RestoreMode(val label: String) {
  MERGE("Merge & Update"),
  REPLACE_ALL("Replace All"),
}

data class BackupRecordEntry(
  val driverName: String,
  val licensePlate: String,
  val registrationDateIso: String,
  val expirationDateIso: String,
  val driverLicenseNumber: String,
  val phoneNumber: String,
  val stationLocation: String,
  val internalRegCode: String,
  val vehicleType: String,
  val imageFileName: String? = null,
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
)

data class BackupArchivePreview(
  val schemaVersion: Int,
  val createdAtIso: String,
  val records: List<BackupRecordEntry>,
  val photoBytesByName: Map<String, ByteArray>,
) {
  val photoCount: Int
    get() =
      records.count {
        !it.imageFileName.isNullOrBlank() && photoBytesByName.containsKey(it.imageFileName)
      }
}

data class RestoreOutcome(
  val mode: RestoreMode,
  val insertedCount: Int,
  val updatedCount: Int,
  val restoredPhotoCount: Int,
)

data class BackupExportResult(
  val recordCount: Int,
  val photoCount: Int,
)

object RegistryBackupManager {

  const val MANIFEST_FILE_NAME = "backup_manifest.json"
  private const val CSV_FILE_NAME = "registry_records.csv"
  private const val IMAGES_ENTRY_PREFIX = "images/"
  private const val BACKUP_SCHEMA_VERSION = 1
  private const val MAX_MANIFEST_BYTES = 10 * 1024 * 1024
  private const val MAX_IMAGE_BYTES = 15 * 1024 * 1024

  fun writeBackupZip(
    records: List<VehicleRecord>,
    outputStream: OutputStream,
    createdAtIso: String = DateUtils.todayIso(),
  ): BackupExportResult {
    val imageEntryByRecordIndex = mutableMapOf<Int, String>()
    val imageFilesToWrite = mutableListOf<Pair<String, File>>()

    records.forEachIndexed { index, record ->
      val path = record.vehicleImagePath
      if (!path.isNullOrBlank()) {
        val file = File(path)
        if (file.exists() && file.length() > 0L) {
          val safePlate =
            record.licensePlateNormalized.ifBlank { "veh" }.replace(Regex("[^A-Za-z0-9]"), "")
          val entryFileName = "veh_${index + 1}_$safePlate.jpg"
          imageEntryByRecordIndex[index] = entryFileName
          imageFilesToWrite.add((IMAGES_ENTRY_PREFIX + entryFileName) to file)
        }
      }
    }

    val manifestJson = buildManifestJson(records, createdAtIso, imageEntryByRecordIndex)
    val csvText = CsvDriverImporter.exportRecordsToCsv(records)

    ZipOutputStream(outputStream.buffered()).use { zip ->
      zip.putNextEntry(ZipEntry(MANIFEST_FILE_NAME))
      zip.write(manifestJson.toByteArray(Charsets.UTF_8))
      zip.closeEntry()

      zip.putNextEntry(ZipEntry(CSV_FILE_NAME))
      zip.write(csvText.toByteArray(Charsets.UTF_8))
      zip.closeEntry()

      for ((entryPath, file) in imageFilesToWrite) {
        zip.putNextEntry(ZipEntry(entryPath))
        file.inputStream().use { input -> input.copyTo(zip) }
        zip.closeEntry()
      }
    }

    return BackupExportResult(
      recordCount = records.size,
      photoCount = imageFilesToWrite.size,
    )
  }

  fun readBackupZip(inputStream: InputStream): BackupArchivePreview {
    var manifestText: String? = null
    val photoBytesByName = mutableMapOf<String, ByteArray>()

    ZipInputStream(inputStream.buffered()).use { zip ->
      var entry = zip.nextEntry
      while (entry != null) {
        val rawName = entry.name
        if (!entry.isDirectory && isSafeZipEntryName(rawName)) {
          when {
            rawName == MANIFEST_FILE_NAME -> {
              manifestText = readBoundedBytes(zip, MAX_MANIFEST_BYTES).toString(Charsets.UTF_8)
            }
            rawName.startsWith(IMAGES_ENTRY_PREFIX) -> {
              val fileName = rawName.removePrefix(IMAGES_ENTRY_PREFIX)
              if (fileName.isNotEmpty() && !fileName.contains('/')) {
                photoBytesByName[fileName] = readBoundedBytes(zip, MAX_IMAGE_BYTES)
              }
            }
          }
        }
        zip.closeEntry()
        entry = zip.nextEntry
      }
    }

    val resolvedManifest =
      manifestText
        ?: throw IllegalArgumentException("Invalid backup archive: missing $MANIFEST_FILE_NAME")

    return parseManifestJson(resolvedManifest, photoBytesByName)
  }

  fun materializeRestoredImages(
    filesDir: File,
    preview: BackupArchivePreview,
  ): Map<String, String> {
    val imagesDir = File(filesDir, "vehicle_images").apply { mkdirs() }
    val restoredPaths = mutableMapOf<String, String>()
    for ((entryName, bytes) in preview.photoBytesByName) {
      if (bytes.isEmpty()) continue
      val destFile = File(imagesDir, "veh_${UUID.randomUUID()}.jpg")
      FileOutputStream(destFile).use { out ->
        out.write(bytes)
        out.flush()
      }
      restoredPaths[entryName] = destFile.absolutePath
    }
    return restoredPaths
  }

  internal fun buildManifestJson(
    records: List<VehicleRecord>,
    createdAtIso: String,
    imageEntryByRecordIndex: Map<Int, String>,
  ): String {
    val sb = StringBuilder()
    sb.append("{\n")
    sb.append("  \"schemaVersion\": ").append(BACKUP_SCHEMA_VERSION).append(",\n")
    sb.append("  \"createdAtIso\": ").append(jsonString(createdAtIso)).append(",\n")
    sb.append("  \"recordCount\": ").append(records.size).append(",\n")
    sb.append("  \"records\": [\n")
    records.forEachIndexed { index, record ->
      val img = imageEntryByRecordIndex[index]
      sb.append("    {\n")
      sb.append("      \"driverName\": ").append(jsonString(record.driverName)).append(",\n")
      sb.append("      \"licensePlate\": ").append(jsonString(record.licensePlate)).append(",\n")
      sb.append("      \"registrationDateIso\": ").append(jsonString(record.registrationDateIso)).append(",\n")
      sb.append("      \"expirationDateIso\": ").append(jsonString(record.expirationDateIso)).append(",\n")
      sb.append("      \"driverLicenseNumber\": ").append(jsonString(record.driverLicenseNumber)).append(",\n")
      sb.append("      \"phoneNumber\": ").append(jsonString(record.phoneNumber)).append(",\n")
      sb.append("      \"stationLocation\": ").append(jsonString(record.stationLocation)).append(",\n")
      sb.append("      \"internalRegCode\": ").append(jsonString(record.internalRegCode)).append(",\n")
      sb.append("      \"vehicleType\": ").append(jsonString(record.vehicleType)).append(",\n")
      sb.append("      \"imageFileName\": ").append(if (img != null) jsonString(img) else "null").append(",\n")
      sb.append("      \"createdAtMillis\": ").append(record.createdAtMillis).append(",\n")
      sb.append("      \"updatedAtMillis\": ").append(record.updatedAtMillis).append("\n")
      sb.append("    }")
      if (index < records.lastIndex) sb.append(",")
      sb.append("\n")
    }
    sb.append("  ]\n")
    sb.append("}\n")
    return sb.toString()
  }

  internal fun parseManifestJson(
    manifestJson: String,
    photoBytesByName: Map<String, ByteArray>,
  ): BackupArchivePreview {
    val root =
      SimpleJsonParser(manifestJson).parseValue() as? Map<*, *>
        ?: throw IllegalArgumentException("Invalid backup manifest format")

    val schemaVersion = (root["schemaVersion"] as? Number)?.toInt() ?: BACKUP_SCHEMA_VERSION
    val createdAtIso = (root["createdAtIso"] as? String)?.takeIf { it.isNotBlank() } ?: DateUtils.todayIso()
    val rawRecords = root["records"] as? List<*> ?: emptyList<Any?>()

    val entries = mutableListOf<BackupRecordEntry>()
    for (rawItem in rawRecords) {
      val item = rawItem as? Map<*, *> ?: continue
      val driverName = (item["driverName"] as? String)?.trim().orEmpty()
      val licensePlate = (item["licensePlate"] as? String)?.trim().orEmpty()
      if (driverName.isEmpty() || licensePlate.isEmpty()) continue

      val regIso =
        DateUtils.parseFlexibleDateToIso((item["registrationDateIso"] as? String).orEmpty())
          ?: DateUtils.todayIso()
      val expIso =
        DateUtils.parseFlexibleDateToIso((item["expirationDateIso"] as? String).orEmpty())
          ?: DateUtils.addOneYearIso(regIso)
      val station = (item["stationLocation"] as? String)?.trim().orEmpty().ifBlank { "Main Gate Station" }
      val code =
        (item["internalRegCode"] as? String)?.trim().orEmpty().ifBlank {
          DateUtils.generateInternalRegCode(station, regIso)
        }
      val imageFileName = (item["imageFileName"] as? String)?.trim()?.ifBlank { null }

      entries.add(
        BackupRecordEntry(
          driverName = driverName,
          licensePlate = licensePlate,
          registrationDateIso = regIso,
          expirationDateIso = expIso,
          driverLicenseNumber = (item["driverLicenseNumber"] as? String)?.trim().orEmpty().ifBlank { "N/A" },
          phoneNumber = (item["phoneNumber"] as? String)?.trim().orEmpty().ifBlank { "N/A" },
          stationLocation = station,
          internalRegCode = code,
          vehicleType = (item["vehicleType"] as? String)?.trim().orEmpty().ifBlank { "Sedan" },
          imageFileName = imageFileName,
          createdAtMillis = (item["createdAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis(),
          updatedAtMillis = (item["updatedAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis(),
        )
      )
    }

    return BackupArchivePreview(
      schemaVersion = schemaVersion,
      createdAtIso = createdAtIso,
      records = entries,
      photoBytesByName = photoBytesByName,
    )
  }

  private fun jsonString(value: String): String {
    val sb = StringBuilder(value.length + 8)
    sb.append('"')
    for (ch in value) {
      when (ch) {
        '"' -> sb.append("\\\"")
        '\\' -> sb.append("\\\\")
        '\b' -> sb.append("\\b")
        '\u000C' -> sb.append("\\f")
        '\n' -> sb.append("\\n")
        '\r' -> sb.append("\\r")
        '\t' -> sb.append("\\t")
        else -> {
          if (ch.code < 0x20) {
            sb.append(String.format(java.util.Locale.US, "\\u%04x", ch.code))
          } else {
            sb.append(ch)
          }
        }
      }
    }
    sb.append('"')
    return sb.toString()
  }

  private fun isSafeZipEntryName(name: String): Boolean {
    if (name.isBlank() || name.startsWith("/") || name.contains("\\") || name.contains("..")) {
      return false
    }
    return true
  }

  private fun readBoundedBytes(
    inputStream: InputStream,
    maxBytes: Int,
  ): ByteArray {
    val buffer = ByteArray(8192)
    val output = ByteArrayOutputStream()
    var total = 0
    while (true) {
      val read = inputStream.read(buffer)
      if (read <= 0) break
      total += read
      if (total > maxBytes) {
        throw IllegalArgumentException("Backup entry exceeds maximum allowed size")
      }
      output.write(buffer, 0, read)
    }
    return output.toByteArray()
  }

  private class SimpleJsonParser(private val src: String) {
    private var pos = 0

    fun parseValue(): Any? {
      skipWhitespace()
      if (pos >= src.length) throw IllegalArgumentException("Unexpected end of JSON")
      return when (src[pos]) {
        '{' -> parseObject()
        '[' -> parseArray()
        '"' -> parseString()
        't' -> parseLiteral("true", true)
        'f' -> parseLiteral("false", false)
        'n' -> parseLiteral("null", null)
        '-', in '0'..'9' -> parseNumber()
        else -> throw IllegalArgumentException("Unexpected token '${src[pos]}' at index $pos")
      }
    }

    private fun parseObject(): Map<String, Any?> {
      pos++ // '{'
      val map = LinkedHashMap<String, Any?>()
      skipWhitespace()
      if (pos < src.length && src[pos] == '}') {
        pos++
        return map
      }
      while (pos < src.length) {
        skipWhitespace()
        if (pos >= src.length || src[pos] != '"') {
          throw IllegalArgumentException("Expected JSON key at $pos")
        }
        val key = parseString()
        skipWhitespace()
        if (pos >= src.length || src[pos] != ':') {
          throw IllegalArgumentException("Expected ':' at $pos")
        }
        pos++
        map[key] = parseValue()
        skipWhitespace()
        if (pos >= src.length) throw IllegalArgumentException("Unterminated JSON object")
        when (src[pos]) {
          ',' -> pos++
          '}' -> {
            pos++
            return map
          }
          else -> throw IllegalArgumentException("Expected ',' or '}' at $pos")
        }
      }
      throw IllegalArgumentException("Unterminated JSON object")
    }

    private fun parseArray(): List<Any?> {
      pos++ // '['
      val list = mutableListOf<Any?>()
      skipWhitespace()
      if (pos < src.length && src[pos] == ']') {
        pos++
        return list
      }
      while (pos < src.length) {
        list.add(parseValue())
        skipWhitespace()
        if (pos >= src.length) throw IllegalArgumentException("Unterminated JSON array")
        when (src[pos]) {
          ',' -> pos++
          ']' -> {
            pos++
            return list
          }
          else -> throw IllegalArgumentException("Expected ',' or ']' at $pos")
        }
      }
      throw IllegalArgumentException("Unterminated JSON array")
    }

    private fun parseString(): String {
      pos++ // '"'
      val sb = StringBuilder()
      while (pos < src.length) {
        val ch = src[pos++]
        when (ch) {
          '"' -> return sb.toString()
          '\\' -> {
            if (pos >= src.length) throw IllegalArgumentException("Unterminated escape sequence")
            when (val esc = src[pos++]) {
              '"', '\\', '/' -> sb.append(esc)
              'b' -> sb.append('\b')
              'f' -> sb.append('\u000C')
              'n' -> sb.append('\n')
              'r' -> sb.append('\r')
              't' -> sb.append('\t')
              'u' -> {
                if (pos + 4 > src.length) throw IllegalArgumentException("Invalid unicode escape")
                val hex = src.substring(pos, pos + 4)
                sb.append(hex.toInt(16).toChar())
                pos += 4
              }
              else -> throw IllegalArgumentException("Invalid escape '\\$esc'")
            }
          }
          else -> sb.append(ch)
        }
      }
      throw IllegalArgumentException("Unterminated JSON string")
    }

    private fun parseNumber(): Number {
      val start = pos
      while (pos < src.length) {
        val c = src[pos]
        if (c in '0'..'9' || c == '-' || c == '+' || c == '.' || c == 'e' || c == 'E') {
          pos++
        } else {
          break
        }
      }
      val raw = src.substring(start, pos)
      return if (raw.contains('.') || raw.contains('e') || raw.contains('E')) {
        raw.toDouble()
      } else {
        raw.toLong()
      }
    }

    private fun parseLiteral(literal: String, value: Any?): Any? {
      if (!src.startsWith(literal, pos)) {
        throw IllegalArgumentException("Expected '$literal' at $pos")
      }
      pos += literal.length
      return value
    }

    private fun skipWhitespace() {
      while (pos < src.length && src[pos].isWhitespace()) {
        pos++
      }
    }
  }
}
