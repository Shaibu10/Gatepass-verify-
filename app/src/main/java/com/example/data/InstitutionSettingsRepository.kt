package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.institutionSettingsDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "gatepass_institution_settings")

enum class StickerPhysicalSize(
  val title: String,
  val widthMm: Float,
  val heightMm: Float,
  val columnsOnA4: Int,
  val rowsOnA4: Int,
) {
  MOTORBIKE_COMPACT(
    title = "Motorbike / Compact",
    widthMm = 70f,
    heightMm = 75f,
    columnsOnA4 = 2,
    rowsOnA4 = 3,
  ),
  CAR_WINDSHIELD(
    title = "Car Windshield",
    widthMm = 85f,
    heightMm = 90f,
    columnsOnA4 = 2,
    rowsOnA4 = 2,
  ),
  LARGE_FLEET(
    title = "Large Fleet Pass",
    widthMm = 100f,
    heightMm = 106f,
    columnsOnA4 = 1,
    rowsOnA4 = 2,
  ),
  ;

  val passesPerPage: Int
    get() = columnsOnA4 * rowsOnA4

  val aspectRatio: Float
    get() = widthMm / heightMm

  val widthPoints: Float
    get() = mmToPostScriptPoints(widthMm)

  val heightPoints: Float
    get() = mmToPostScriptPoints(heightMm)

  val dimensionsLabel: String
    get() {
      val widthIn = widthMm / 25.4f
      val heightIn = heightMm / 25.4f
      return String.format(
        Locale.US,
        "%.0f × %.0f mm (%.2f\" × %.2f\")",
        widthMm,
        heightMm,
        widthIn,
        heightIn,
      )
    }

  val sheetSummaryLabel: String
    get() = "$title • ${widthMm.toInt()}×${heightMm.toInt()} mm ($passesPerPage/page)"

  companion object {
    private const val POINTS_PER_INCH = 72f
    private const val MM_PER_INCH = 25.4f

    fun mmToPostScriptPoints(mm: Float): Float = mm * (POINTS_PER_INCH / MM_PER_INCH)

    fun fromKey(raw: String?): StickerPhysicalSize =
      entries.firstOrNull { it.name == raw } ?: MOTORBIKE_COMPACT
  }
}

data class InstitutionSettings(
  val institutionName: String = DEFAULT_INSTITUTION_NAME,
  val campusSubtitle: String = DEFAULT_CAMPUS_SUBTITLE,
  val customLogoPath: String? = null,
  val stickerSize: StickerPhysicalSize = StickerPhysicalSize.MOTORBIKE_COMPACT,
) {
  fun resolvedTitle(fallbackStation: String = ""): String =
    institutionName.trim().ifBlank { fallbackStation.trim().ifBlank { DEFAULT_INSTITUTION_NAME } }

  fun resolvedSubtitleLines(): List<String> =
    campusSubtitle
      .lines()
      .map { it.trim() }
      .filter { it.isNotEmpty() }

  companion object {
    const val DEFAULT_INSTITUTION_NAME = "UMaT"
    const val DEFAULT_CAMPUS_SUBTITLE = "ESSIKADO CAMPUS\n(SEKONDI TAKORADI)"
  }
}

class InstitutionSettingsRepository(private val context: Context) {

  private object Keys {
    val INSTITUTION_NAME = stringPreferencesKey("institution_name")
    val CAMPUS_SUBTITLE = stringPreferencesKey("campus_subtitle")
    val CUSTOM_LOGO_PATH = stringPreferencesKey("custom_logo_path")
    val STICKER_SIZE = stringPreferencesKey("sticker_size")
  }

  val settingsFlow: Flow<InstitutionSettings> =
    context.institutionSettingsDataStore.data.map { prefs ->
      InstitutionSettings(
        institutionName =
          prefs[Keys.INSTITUTION_NAME] ?: InstitutionSettings.DEFAULT_INSTITUTION_NAME,
        campusSubtitle =
          prefs[Keys.CAMPUS_SUBTITLE] ?: InstitutionSettings.DEFAULT_CAMPUS_SUBTITLE,
        customLogoPath = prefs[Keys.CUSTOM_LOGO_PATH]?.takeIf { it.isNotBlank() },
        stickerSize = StickerPhysicalSize.fromKey(prefs[Keys.STICKER_SIZE]),
      )
    }

  suspend fun saveSettings(
    institutionName: String,
    campusSubtitle: String,
    customLogoPath: String?,
    stickerSize: StickerPhysicalSize,
  ) {
    context.institutionSettingsDataStore.edit { prefs ->
      prefs[Keys.INSTITUTION_NAME] = institutionName.trim()
      prefs[Keys.CAMPUS_SUBTITLE] = campusSubtitle.trim()
      if (customLogoPath.isNullOrBlank()) {
        prefs.remove(Keys.CUSTOM_LOGO_PATH)
      } else {
        prefs[Keys.CUSTOM_LOGO_PATH] = customLogoPath
      }
      prefs[Keys.STICKER_SIZE] = stickerSize.name
    }
  }
}
