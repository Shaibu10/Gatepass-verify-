package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [VehicleRecord::class],
  version = 2,
  exportSchema = false,
)
abstract class GatePassDatabase : RoomDatabase() {
  abstract fun vehicleDao(): VehicleDao

  companion object {
    @Volatile
    private var INSTANCE: GatePassDatabase? = null

    val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE vehicle_records ADD COLUMN vehicleImagePath TEXT")
        }
      }

    fun getInstance(context: Context): GatePassDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          GatePassDatabase::class.java,
          "gatepass_verify.db",
        )
          .addMigrations(MIGRATION_1_2)
          .build()
          .also { INSTANCE = it }
      }
    }
  }
}
