package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.model.AirDraftHatchResult
import com.example.model.AirDraftSavedRun
import com.example.model.AirDraftVesselHeights
import com.example.model.AverageRowEntry
import com.example.model.AverageTableRecord
import com.example.model.BunkerLeg
import com.example.model.BunkerLegType
import com.example.model.BunkerLoadCondition
import com.example.model.BunkerVoyagePlan
import com.example.model.CargoHoldSpec
import com.example.model.DraftMarkOption
import com.example.model.DraftMarkRules
import com.example.model.DraftMarkStep
import com.example.model.DraftStageData
import com.example.model.DraftSurvey
import com.example.model.HoldAllocationMode
import com.example.model.HoldCompareBasis
import com.example.model.HydrostaticRow
import com.example.model.LoadLineSeason
import com.example.model.MaxLoadCalculation
import com.example.model.MaxLoadDraftMode
import com.example.model.SeasonalLoadLineDrafts
import com.example.model.SurveyFolder
import com.example.model.TrimmingMethod
import com.example.model.TrimmingProject
import com.example.model.HoldTrimSpec
import com.example.model.LongitudinalSignMode
import com.example.model.SavedHoldVentEntry
import com.example.model.VentilationLogRecord
import com.example.model.Vessel
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "survey_folders")
data class SurveyFolderEntity(
  @PrimaryKey val id: String,
  val name: String,
  val createdAtMillis: Long,
  val updatedAtMillis: Long,
)

@Entity(tableName = "vessels")
data class VesselEntity(
  @PrimaryKey val id: String,
  val name: String,
  val imoNumber: String,
  val callSign: String,
  val flag: String,
  val lbp: Double,
  val breadth: Double,
  val lightShip: Double,
  val dwt: Double,
  val stdDensity: Double,
  val fwdMarkDist: Double,
  val midMarkDist: Double,
  val aftMarkDist: Double,
  val markDistanceRulesJson: String,
  val draftMarkOptionsJson: String = "[]",
  val activeMarkOptionIndex: Int = 0,
  val seasonalDraftsJson: String,
  val hydrostaticRowsJson: String,
  val cargoHoldsJson: String,
  val createdAtMillis: Long,
  val updatedAtMillis: Long,
)

@Entity(tableName = "surveys")
data class DraftSurveyEntity(
  @PrimaryKey val id: String,
  val vesselId: String,
  val vesselName: String,
  val imoNumber: String,
  val folderId: String,
  val fileName: String,
  val surveyNumber: String,
  val portName: String,
  val cargoName: String,
  val surveyType: String,
  val meanMode: String,
  val blQuantity: Double,
  val surveyorName: String,
  val chiefOfficerName: String,
  val notes: String,
  val status: String,
  val initialStageJson: String,
  val intermediateStageJson: String,
  val hasIntermediateStage: Boolean,
  val finalStageJson: String,
  val hasFinalStage: Boolean,
  val useManualConstant: Boolean,
  val manualConstant: Double,
  val cargoWeight: Double,
  val shipConstant: Double,
  val createdAtMillis: Long,
  val updatedAtMillis: Long,
)

@Entity(tableName = "max_load_calculations")
data class MaxLoadCalculationEntity(
  @PrimaryKey val id: String,
  val vesselId: String,
  val fileName: String,
  val vesselName: String,
  val voyageNo: String,
  val loadingPort: String,
  val dischargingPort: String,
  val cargoName: String,
  val stowageFactor: Double,
  val loadPortZone: String,
  val disportZone: String,
  val limitingPoint: Double,
  val waterDensity: Double,
  val maxLimitDraft: Double,
  val draftMode: String,
  val selectedSeason: String,
  val seasonalDraftsJson: String,
  val sagAllowance: Double,
  val lightShip: Double,
  val ballast: Double,
  val freshWater: Double,
  val fuelOil: Double,
  val dieselOil: Double,
  val constant: Double,
  val hoggingSaggingMt: Double,
  val otherOrConsumption: Double,
  val postConsumption: Double,
  val cargoDeclaredToLoad: Double,
  val chartererNomination: Double,
  val molooPercent: Double,
  val preparedBy: String,
  val notedBy: String,
  val maxLoadableResult: Double,
  val useBaleVolume: Boolean,
  val compareBasis: String,
  val allocationMode: String,
  val manualHoldWeightsJson: String,
  val excludedHoldNosJson: String,
  val createdAtMillis: Long,
  val updatedAtMillis: Long,
)

@Dao
interface VesselDao {
  @Query("SELECT * FROM vessels ORDER BY updatedAtMillis DESC")
  fun observeAll(): Flow<List<VesselEntity>>

  @Query("SELECT * FROM vessels ORDER BY updatedAtMillis DESC")
  suspend fun getAll(): List<VesselEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: VesselEntity)

  @Query("DELETE FROM vessels WHERE id = :id")
  suspend fun deleteById(id: String)
}

@Dao
interface DraftSurveyDao {
  @Query("SELECT * FROM surveys ORDER BY updatedAtMillis DESC")
  fun observeAll(): Flow<List<DraftSurveyEntity>>

  @Query("SELECT * FROM surveys ORDER BY updatedAtMillis DESC")
  suspend fun getAll(): List<DraftSurveyEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: DraftSurveyEntity)

  @Query("DELETE FROM surveys WHERE id = :id")
  suspend fun deleteById(id: String)
}

@Dao
interface MaxLoadDao {
  @Query("SELECT * FROM max_load_calculations ORDER BY updatedAtMillis DESC")
  fun observeAll(): Flow<List<MaxLoadCalculationEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: MaxLoadCalculationEntity)

  @Query("DELETE FROM max_load_calculations WHERE id = :id")
  suspend fun deleteById(id: String)
}

@Dao
interface SurveyFolderDao {
  @Query("SELECT * FROM survey_folders ORDER BY name COLLATE NOCASE ASC")
  fun observeAll(): Flow<List<SurveyFolderEntity>>

  @Query("SELECT * FROM survey_folders ORDER BY name COLLATE NOCASE ASC")
  suspend fun getAll(): List<SurveyFolderEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: SurveyFolderEntity)

  @Query("DELETE FROM survey_folders WHERE id = :id")
  suspend fun deleteById(id: String)

  @Query("UPDATE surveys SET folderId = '' WHERE folderId = :folderId")
  suspend fun clearFolderFromSurveys(folderId: String)
}

@Entity(tableName = "trimming_projects")
data class TrimmingProjectEntity(
  @PrimaryKey val id: String,
  val projectName: String,
  val vesselId: String,
  val vesselName: String,
  val method: String,
  val lcfSignMode: String,
  val lcgSignMode: String,
  val lbp: Double,
  val initialFwdDraft: Double,
  val initialAftDraft: Double,
  val tpc: Double,
  val lcfInput: Double,
  val mtc: Double,
  val targetTrimMeters: Double,
  val holdsJson: String,
  val extraPayloadJson: String = "{}",
  val notes: String,
  val createdAtMillis: Long,
  val updatedAtMillis: Long,
)

@Dao
interface TrimmingProjectDao {
  @Query("SELECT * FROM trimming_projects ORDER BY updatedAtMillis DESC")
  fun observeAll(): Flow<List<TrimmingProjectEntity>>

  @Query("SELECT * FROM trimming_projects ORDER BY updatedAtMillis DESC")
  suspend fun getAll(): List<TrimmingProjectEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: TrimmingProjectEntity)

  @Query("DELETE FROM trimming_projects WHERE id = :id")
  suspend fun deleteById(id: String)
}

@Entity(tableName = "ventilation_logs")
data class VentilationLogEntity(
  @PrimaryKey val id: String,
  val logTimeText: String,
  val vesselName: String,
  val cargoName: String,
  val holdCount: Int,
  val psychrometerType: String,
  val outsideDryC: Double,
  val outsideWetC: Double,
  val outsideDewPointC: Double,
  val outsideRhPct: Double,
  val holdsJson: String,
  val notes: String,
  val createdAtMillis: Long,
  val updatedAtMillis: Long,
)

@Dao
interface VentilationLogDao {
  @Query("SELECT * FROM ventilation_logs ORDER BY updatedAtMillis DESC")
  fun observeAll(): Flow<List<VentilationLogEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: VentilationLogEntity)

  @Query("DELETE FROM ventilation_logs WHERE id = :id")
  suspend fun deleteById(id: String)
}

@Entity(tableName = "average_tables")
data class AverageTableEntity(
  @PrimaryKey val id: String,
  val title: String,
  val notes: String,
  val rowsJson: String,
  val overallAverage: Double?,
  val createdAtMillis: Long,
  val updatedAtMillis: Long,
)

@Dao
interface AverageTableDao {
  @Query("SELECT * FROM average_tables ORDER BY updatedAtMillis DESC")
  fun observeAll(): Flow<List<AverageTableEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: AverageTableEntity)

  @Query("DELETE FROM average_tables WHERE id = :id")
  suspend fun deleteById(id: String)
}

@Entity(tableName = "bunker_voyages")
data class BunkerVoyageEntity(
  @PrimaryKey val id: String,
  val title: String,
  val foGrade: String,
  val doGrade: String,
  val seaFoPerDay: Double,
  val portFoPerDay: Double,
  val seaDoPerDay: Double,
  val portDoPerDay: Double,
  val startRobFoMt: Double,
  val startRobDoMt: Double,
  val startTimeMillis: Long,
  val notes: String,
  val legsJson: String,
  val createdAtMillis: Long,
  val updatedAtMillis: Long,
)

@Dao
interface BunkerVoyageDao {
  @Query("SELECT * FROM bunker_voyages ORDER BY updatedAtMillis DESC")
  fun observeAll(): Flow<List<BunkerVoyageEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: BunkerVoyageEntity)

  @Query("DELETE FROM bunker_voyages WHERE id = :id")
  suspend fun deleteById(id: String)
}

@Entity(tableName = "air_draft_runs")
data class AirDraftRunEntity(
  @PrimaryKey val id: String,
  val vesselId: String,
  val vesselName: String,
  val runLabel: String,
  val stageTag: String,
  val lbp: Double,
  val fwdDraftM: Double,
  val aftDraftM: Double,
  val trimMeters: Double,
  val highestHoldNo: Int?,
  val highestHatchName: String,
  val highestAirDraftM: Double?,
  val hatchesJson: String,
  val notes: String,
  val createdAtMillis: Long,
  val updatedAtMillis: Long,
)

@Dao
interface AirDraftRunDao {
  @Query("SELECT * FROM air_draft_runs ORDER BY createdAtMillis DESC")
  fun observeAll(): Flow<List<AirDraftRunEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: AirDraftRunEntity)

  @Query("DELETE FROM air_draft_runs WHERE id = :id")
  suspend fun deleteById(id: String)
}

@Entity(tableName = "air_draft_vessel_configs")
data class AirDraftVesselConfigEntity(
  @PrimaryKey val vesselId: String,
  val heightsJson: String,
  val customHoldsJson: String,
  val updatedAtMillis: Long,
)

@Dao
interface AirDraftVesselConfigDao {
  @Query("SELECT * FROM air_draft_vessel_configs")
  fun observeAll(): Flow<List<AirDraftVesselConfigEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: AirDraftVesselConfigEntity)
}

@Database(
  entities = [
    VesselEntity::class,
    DraftSurveyEntity::class,
    MaxLoadCalculationEntity::class,
    SurveyFolderEntity::class,
    TrimmingProjectEntity::class,
    VentilationLogEntity::class,
    AverageTableEntity::class,
    BunkerVoyageEntity::class,
    AirDraftRunEntity::class,
    AirDraftVesselConfigEntity::class
  ],
  version = 17,
  exportSchema = false
)
abstract class DraftSurveyDatabase : RoomDatabase() {
  abstract fun vesselDao(): VesselDao
  abstract fun draftSurveyDao(): DraftSurveyDao
  abstract fun maxLoadDao(): MaxLoadDao
  abstract fun surveyFolderDao(): SurveyFolderDao
  abstract fun trimmingProjectDao(): TrimmingProjectDao
  abstract fun ventilationLogDao(): VentilationLogDao
  abstract fun averageTableDao(): AverageTableDao
  abstract fun bunkerVoyageDao(): BunkerVoyageDao
  abstract fun airDraftRunDao(): AirDraftRunDao
  abstract fun airDraftVesselConfigDao(): AirDraftVesselConfigDao

  companion object {
    @Volatile
    private var INSTANCE: DraftSurveyDatabase? = null

    private val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `max_load_calculations` (
            `id` TEXT NOT NULL,
            `vesselId` TEXT NOT NULL,
            `vesselName` TEXT NOT NULL,
            `voyageNo` TEXT NOT NULL,
            `loadingPort` TEXT NOT NULL,
            `dischargingPort` TEXT NOT NULL,
            `cargoName` TEXT NOT NULL,
            `stowageFactor` REAL NOT NULL,
            `loadPortZone` TEXT NOT NULL,
            `disportZone` TEXT NOT NULL,
            `limitingPoint` REAL NOT NULL,
            `waterDensity` REAL NOT NULL,
            `maxLimitDraft` REAL NOT NULL,
            `sagAllowance` REAL NOT NULL,
            `lightShip` REAL NOT NULL,
            `ballast` REAL NOT NULL,
            `freshWater` REAL NOT NULL,
            `fuelOil` REAL NOT NULL,
            `dieselOil` REAL NOT NULL,
            `constant` REAL NOT NULL,
            `hoggingSaggingMt` REAL NOT NULL,
            `otherOrConsumption` REAL NOT NULL,
            `postConsumption` REAL NOT NULL,
            `cargoDeclaredToLoad` REAL NOT NULL,
            `chartererNomination` REAL NOT NULL,
            `molooPercent` REAL NOT NULL,
            `preparedBy` TEXT NOT NULL,
            `notedBy` TEXT NOT NULL,
            `maxLoadableResult` REAL NOT NULL,
            `createdAtMillis` INTEGER NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
      }
    }

    private val MIGRATION_2_3 = object : Migration(2, 3) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `vessels` ADD COLUMN `cargoHoldsJson` TEXT NOT NULL DEFAULT '[]'")
        db.execSQL("ALTER TABLE `max_load_calculations` ADD COLUMN `useBaleVolume` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `max_load_calculations` ADD COLUMN `compareBasis` TEXT NOT NULL DEFAULT 'MAX_LOADABLE'")
        db.execSQL("ALTER TABLE `max_load_calculations` ADD COLUMN `excludedHoldNosJson` TEXT NOT NULL DEFAULT '[]'")
      }
    }

    private val MIGRATION_3_4 = object : Migration(3, 4) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `max_load_calculations` ADD COLUMN `allocationMode` TEXT NOT NULL DEFAULT 'PROPORTIONAL'")
        db.execSQL("ALTER TABLE `max_load_calculations` ADD COLUMN `manualHoldWeightsJson` TEXT NOT NULL DEFAULT '{}'")
      }
    }

    private val MIGRATION_4_5 = object : Migration(4, 5) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `max_load_calculations` ADD COLUMN `fileName` TEXT NOT NULL DEFAULT ''")
      }
    }

    private val MIGRATION_5_6 = object : Migration(5, 6) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `surveys` ADD COLUMN `useManualConstant` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `surveys` ADD COLUMN `manualConstant` REAL NOT NULL DEFAULT 0.0")
      }
    }

    private val MIGRATION_6_7 = object : Migration(6, 7) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `surveys` ADD COLUMN `intermediateStageJson` TEXT NOT NULL DEFAULT '{}'")
        db.execSQL("ALTER TABLE `surveys` ADD COLUMN `hasIntermediateStage` INTEGER NOT NULL DEFAULT 0")
      }
    }

    private val MIGRATION_7_8 = object : Migration(7, 8) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `vessels` ADD COLUMN `markDistanceRulesJson` TEXT NOT NULL DEFAULT '{}'")
        db.execSQL("ALTER TABLE `surveys` ADD COLUMN `folderId` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `surveys` ADD COLUMN `fileName` TEXT NOT NULL DEFAULT ''")
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `survey_folders` (
            `id` TEXT NOT NULL,
            `name` TEXT NOT NULL,
            `createdAtMillis` INTEGER NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
      }
    }

    private val MIGRATION_8_9 = object : Migration(8, 9) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `vessels` ADD COLUMN `breadth` REAL NOT NULL DEFAULT 0.0")
      }
    }

    private val MIGRATION_9_10 = object : Migration(9, 10) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `vessels` ADD COLUMN `seasonalDraftsJson` TEXT NOT NULL DEFAULT '{}'")
        db.execSQL("ALTER TABLE `max_load_calculations` ADD COLUMN `draftMode` TEXT NOT NULL DEFAULT 'CUSTOM'")
        db.execSQL("ALTER TABLE `max_load_calculations` ADD COLUMN `selectedSeason` TEXT NOT NULL DEFAULT 'SUMMER'")
        db.execSQL("ALTER TABLE `max_load_calculations` ADD COLUMN `seasonalDraftsJson` TEXT NOT NULL DEFAULT '{}'")
      }
    }

    private val MIGRATION_10_11 = object : Migration(10, 11) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `trimming_projects` (
            `id` TEXT NOT NULL,
            `projectName` TEXT NOT NULL,
            `vesselId` TEXT NOT NULL,
            `vesselName` TEXT NOT NULL,
            `method` TEXT NOT NULL,
            `lcfSignMode` TEXT NOT NULL,
            `lcgSignMode` TEXT NOT NULL,
            `lbp` REAL NOT NULL,
            `initialFwdDraft` REAL NOT NULL,
            `initialAftDraft` REAL NOT NULL,
            `tpc` REAL NOT NULL,
            `lcfInput` REAL NOT NULL,
            `mtc` REAL NOT NULL,
            `targetTrimMeters` REAL NOT NULL,
            `holdsJson` TEXT NOT NULL,
            `notes` TEXT NOT NULL,
            `createdAtMillis` INTEGER NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
      }
    }

    private val MIGRATION_11_12 = object : Migration(11, 12) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `trimming_projects` ADD COLUMN `extraPayloadJson` TEXT NOT NULL DEFAULT '{}'")
      }
    }

    private val MIGRATION_12_13 = object : Migration(12, 13) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `ventilation_logs` (
            `id` TEXT NOT NULL,
            `logTimeText` TEXT NOT NULL,
            `vesselName` TEXT NOT NULL,
            `cargoName` TEXT NOT NULL,
            `holdCount` INTEGER NOT NULL,
            `psychrometerType` TEXT NOT NULL,
            `outsideDryC` REAL NOT NULL,
            `outsideWetC` REAL NOT NULL,
            `outsideDewPointC` REAL NOT NULL,
            `outsideRhPct` REAL NOT NULL,
            `holdsJson` TEXT NOT NULL,
            `notes` TEXT NOT NULL,
            `createdAtMillis` INTEGER NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
      }
    }

    private val MIGRATION_13_14 = object : Migration(13, 14) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `average_tables` (
            `id` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `notes` TEXT NOT NULL,
            `rowsJson` TEXT NOT NULL,
            `overallAverage` REAL,
            `createdAtMillis` INTEGER NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
      }
    }

    private val MIGRATION_14_15 = object : Migration(14, 15) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `vessels` ADD COLUMN `draftMarkOptionsJson` TEXT NOT NULL DEFAULT '[]'")
        db.execSQL("ALTER TABLE `vessels` ADD COLUMN `activeMarkOptionIndex` INTEGER NOT NULL DEFAULT 0")
      }
    }

    private val MIGRATION_15_16 = object : Migration(15, 16) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `bunker_voyages` (
            `id` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `foGrade` TEXT NOT NULL,
            `doGrade` TEXT NOT NULL,
            `seaFoPerDay` REAL NOT NULL,
            `portFoPerDay` REAL NOT NULL,
            `seaDoPerDay` REAL NOT NULL,
            `portDoPerDay` REAL NOT NULL,
            `startRobFoMt` REAL NOT NULL,
            `startRobDoMt` REAL NOT NULL,
            `startTimeMillis` INTEGER NOT NULL,
            `notes` TEXT NOT NULL,
            `legsJson` TEXT NOT NULL,
            `createdAtMillis` INTEGER NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
      }
    }

    private val MIGRATION_16_17 = object : Migration(16, 17) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `air_draft_runs` (
            `id` TEXT NOT NULL,
            `vesselId` TEXT NOT NULL,
            `vesselName` TEXT NOT NULL,
            `runLabel` TEXT NOT NULL,
            `stageTag` TEXT NOT NULL,
            `lbp` REAL NOT NULL,
            `fwdDraftM` REAL NOT NULL,
            `aftDraftM` REAL NOT NULL,
            `trimMeters` REAL NOT NULL,
            `highestHoldNo` INTEGER,
            `highestHatchName` TEXT NOT NULL,
            `highestAirDraftM` REAL,
            `hatchesJson` TEXT NOT NULL,
            `notes` TEXT NOT NULL,
            `createdAtMillis` INTEGER NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `air_draft_vessel_configs` (
            `vesselId` TEXT NOT NULL,
            `heightsJson` TEXT NOT NULL,
            `customHoldsJson` TEXT NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`vesselId`)
          )
          """.trimIndent()
        )
      }
    }

    fun getInstance(context: Context): DraftSurveyDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          DraftSurveyDatabase::class.java,
          "draft_survey_local.db"
        ).addMigrations(
          MIGRATION_1_2,
          MIGRATION_2_3,
          MIGRATION_3_4,
          MIGRATION_4_5,
          MIGRATION_5_6,
          MIGRATION_6_7,
          MIGRATION_7_8,
          MIGRATION_8_9,
          MIGRATION_9_10,
          MIGRATION_10_11,
          MIGRATION_11_12,
          MIGRATION_12_13,
          MIGRATION_13_14,
          MIGRATION_14_15,
          MIGRATION_15_16,
          MIGRATION_16_17
        ).build().also { INSTANCE = it }
      }
    }
  }
}

internal object LocalEntityMapper {
  fun Vessel.toEntity(resolvedId: String, createdMillis: Long, updatedMillis: Long): VesselEntity {
    val rowsArray = JSONArray()
    sortedRows().forEach { row ->
      rowsArray.put(
        JSONObject().apply {
          put("draft", row.draft)
          put("displacement", row.displacement)
          put("tpc", row.tpc)
          put("lcf", row.lcf)
          put("mtc", row.mtc)
        }
      )
    }
    val holdsArray = JSONArray()
    sortedHolds().forEach { hold ->
      holdsArray.put(
        JSONObject().apply {
          put("holdNo", hold.holdNo)
          put("name", hold.name)
          put("grainVolumeM3", hold.grainVolumeM3)
          put("baleVolumeM3", hold.baleVolumeM3)
          put("tanktopAreaM2", hold.tanktopAreaM2)
          put("maxTanktopStrengthMtPerM2", hold.maxTanktopStrengthMtPerM2)
          put("lcgMeters", hold.lcgMeters)
        }
      )
    }
    val markRulesObj = JSONObject().apply {
      fun stepsArray(steps: List<DraftMarkStep>) = JSONArray().apply {
        steps.sortedBy { it.fromDraft }.forEach { step ->
          put(
            JSONObject().apply {
              put("fromDraft", step.fromDraft)
              put("markDist", step.markDist)
              put("strictGreater", step.strictGreater)
            }
          )
        }
      }
      put("fwd", stepsArray(markRules.fwdSteps))
      put("mid", stepsArray(markRules.midSteps))
      put("aft", stepsArray(markRules.aftSteps))
    }
    val optionsArray = JSONArray()
    resolvedDraftMarkOptions().forEach { opt ->
      optionsArray.put(
        JSONObject().apply {
          put("code", opt.code)
          put("label", opt.label)
          put("fwd", opt.fwd)
          put("mid", opt.mid)
          put("aft", opt.aft)
        }
      )
    }
    return VesselEntity(
      id = resolvedId,
      name = name.trim().take(80),
      imoNumber = imoNumber.trim().take(20),
      callSign = callSign.trim().take(20),
      flag = flag.trim().take(40),
      lbp = lbp,
      breadth = breadth,
      lightShip = lightShip,
      dwt = dwt,
      stdDensity = stdDensity,
      fwdMarkDist = fwdMarkDist,
      midMarkDist = midMarkDist,
      aftMarkDist = aftMarkDist,
      markDistanceRulesJson = markRulesObj.toString(),
      draftMarkOptionsJson = optionsArray.toString(),
      activeMarkOptionIndex = resolvedActiveMarkOptionIndex(),
      seasonalDraftsJson = seasonalDrafts.toJsonString(),
      hydrostaticRowsJson = rowsArray.toString(),
      cargoHoldsJson = holdsArray.toString(),
      createdAtMillis = createdMillis,
      updatedAtMillis = updatedMillis
    )
  }

  private fun SeasonalLoadLineDrafts.toJsonString(): String = JSONObject().apply {
    put("tf", tropicalFresh)
    put("f", fresh)
    put("t", tropical)
    put("s", summer)
    put("w", winter)
    put("wna", wna)
  }.toString()

  private fun parseSeasonalDrafts(json: String): SeasonalLoadLineDrafts = runCatching {
    val obj = JSONObject(json)
    SeasonalLoadLineDrafts(
      tropicalFresh = obj.optDouble("tf", 0.0).coerceAtLeast(0.0),
      fresh = obj.optDouble("f", 0.0).coerceAtLeast(0.0),
      tropical = obj.optDouble("t", 0.0).coerceAtLeast(0.0),
      summer = obj.optDouble("s", 0.0).coerceAtLeast(0.0),
      winter = obj.optDouble("w", 0.0).coerceAtLeast(0.0),
      wna = obj.optDouble("wna", 0.0).coerceAtLeast(0.0),
    )
  }.getOrElse { SeasonalLoadLineDrafts() }

  fun VesselEntity.toDomain(): Vessel {
    val rows = mutableListOf<HydrostaticRow>()
    runCatching {
      val arr = JSONArray(hydrostaticRowsJson)
      for (i in 0 until arr.length()) {
        val obj = arr.getJSONObject(i)
        rows += HydrostaticRow(
          draft = obj.optDouble("draft", 0.0),
          displacement = obj.optDouble("displacement", 0.0),
          tpc = obj.optDouble("tpc", 0.0),
          lcf = obj.optDouble("lcf", 0.0),
          mtc = obj.optDouble("mtc", 0.0),
        )
      }
    }
    val holds = mutableListOf<CargoHoldSpec>()
    runCatching {
      val arr = JSONArray(cargoHoldsJson)
      for (i in 0 until arr.length()) {
        val obj = arr.getJSONObject(i)
        val no = obj.optInt("holdNo", i + 1)
        holds += CargoHoldSpec(
          holdNo = no,
          name = obj.optString("name", "Hầm $no (Hold $no)"),
          grainVolumeM3 = obj.optDouble("grainVolumeM3", 0.0),
          baleVolumeM3 = obj.optDouble("baleVolumeM3", 0.0),
          tanktopAreaM2 = obj.optDouble("tanktopAreaM2", 0.0),
          maxTanktopStrengthMtPerM2 = obj.optDouble("maxTanktopStrengthMtPerM2", 20.0),
          lcgMeters = obj.optDouble("lcgMeters", obj.optDouble("lcg", 0.0)),
        )
      }
    }
    fun parseStepList(arr: JSONArray?): List<DraftMarkStep> {
      if (arr == null) return emptyList()
      return buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          add(
            DraftMarkStep(
              fromDraft = obj.optDouble("fromDraft", 0.0),
              markDist = obj.optDouble("markDist", 0.0),
              strictGreater = obj.optBoolean("strictGreater", false)
            )
          )
        }
      }.sortedBy { it.fromDraft }
    }
    val parsedMarkRules = runCatching {
      val obj = JSONObject(markDistanceRulesJson)
      DraftMarkRules(
        fwdSteps = parseStepList(obj.optJSONArray("fwd")),
        midSteps = parseStepList(obj.optJSONArray("mid")),
        aftSteps = parseStepList(obj.optJSONArray("aft")),
      )
    }.getOrElse { DraftMarkRules() }

    val parsedOptions = mutableListOf<DraftMarkOption>()
    runCatching {
      val arr = JSONArray(draftMarkOptionsJson)
      for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        parsedOptions += DraftMarkOption(
          code = obj.optString("code", "OPT-${i + 1}"),
          label = obj.optString("label", ""),
          fwd = obj.optDouble("fwd", 0.0),
          mid = obj.optDouble("mid", 0.0),
          aft = obj.optDouble("aft", 0.0)
        )
      }
    }

    return Vessel(
      id = id,
      name = name,
      imoNumber = imoNumber,
      callSign = callSign,
      flag = flag,
      lbp = lbp,
      breadth = breadth,
      lightShip = lightShip,
      dwt = dwt,
      stdDensity = stdDensity,
      fwdMarkDist = fwdMarkDist,
      midMarkDist = midMarkDist,
      aftMarkDist = aftMarkDist,
      markRules = parsedMarkRules,
      draftMarkOptions = parsedOptions,
      activeMarkOptionIndex = activeMarkOptionIndex.coerceAtLeast(0),
      seasonalDrafts = parseSeasonalDrafts(seasonalDraftsJson),
      hydrostaticRows = rows,
      cargoHolds = holds,
      createdAtMillis = createdAtMillis,
      updatedAtMillis = updatedAtMillis
    )
  }

  private fun DraftStageData.toJsonString(): String = JSONObject().apply {
    put("surveyTimeText", surveyTimeText)
    put("fwdPort", fwdPort)
    put("fwdStbd", fwdStbd)
    put("midPort", midPort)
    put("midStbd", midStbd)
    put("aftPort", aftPort)
    put("aftStbd", aftStbd)
    put("waterDensity", waterDensity)
    put("ballastWater", ballastWater)
    put("fuelOil", fuelOil)
    put("dieselOil", dieselOil)
    put("freshWater", freshWater)
    put("others", others)
    put("useCustomMarkDist", useCustomMarkDist)
    put("customFwdMarkDist", customFwdMarkDist)
    put("customMidMarkDist", customMidMarkDist)
    put("customAftMarkDist", customAftMarkDist)
    put("aftAtRudder", aftAtRudder)
    put("cargoToLoad", cargoToLoad)
  }.toString()

  private fun parseStage(json: String): DraftStageData = runCatching {
    val obj = JSONObject(json)
    DraftStageData(
      surveyTimeText = obj.optString("surveyTimeText", ""),
      fwdPort = obj.optDouble("fwdPort", 0.0),
      fwdStbd = obj.optDouble("fwdStbd", 0.0),
      midPort = obj.optDouble("midPort", 0.0),
      midStbd = obj.optDouble("midStbd", 0.0),
      aftPort = obj.optDouble("aftPort", 0.0),
      aftStbd = obj.optDouble("aftStbd", 0.0),
      waterDensity = obj.optDouble("waterDensity", 1.025),
      ballastWater = obj.optDouble("ballastWater", 0.0),
      fuelOil = obj.optDouble("fuelOil", 0.0),
      dieselOil = obj.optDouble("dieselOil", 0.0),
      freshWater = obj.optDouble("freshWater", 0.0),
      others = obj.optDouble("others", 0.0),
      useCustomMarkDist = obj.optBoolean("useCustomMarkDist", false),
      customFwdMarkDist = obj.optDouble("customFwdMarkDist", 0.0),
      customMidMarkDist = obj.optDouble("customMidMarkDist", 0.0),
      customAftMarkDist = obj.optDouble("customAftMarkDist", 0.0),
      aftAtRudder = obj.optBoolean("aftAtRudder", false),
      cargoToLoad = obj.optDouble("cargoToLoad", 0.0),
    )
  }.getOrElse { DraftStageData() }

  fun DraftSurvey.toEntity(resolvedId: String, createdMillis: Long, updatedMillis: Long): DraftSurveyEntity =
    DraftSurveyEntity(
      id = resolvedId,
      vesselId = vesselId,
      vesselName = vesselName.trim().take(80),
      imoNumber = imoNumber.trim().take(20),
      folderId = folderId.trim(),
      fileName = fileName.trim().take(100),
      surveyNumber = surveyNumber.trim().take(40),
      portName = portName.trim().take(80),
      cargoName = cargoName.trim().take(80),
      surveyType = surveyTypeEnum.code,
      meanMode = meanModeEnum.code,
      blQuantity = blQuantity,
      surveyorName = surveyorName.trim().take(60),
      chiefOfficerName = chiefOfficerName.trim().take(60),
      notes = notes.trim().take(1000),
      status = statusEnum.code,
      initialStageJson = initialStage.toJsonString(),
      intermediateStageJson = intermediateStage.toJsonString(),
      hasIntermediateStage = hasIntermediateStage,
      finalStageJson = finalStage.toJsonString(),
      hasFinalStage = hasFinalStage,
      useManualConstant = useManualConstant,
      manualConstant = manualConstant,
      cargoWeight = cargoWeight,
      shipConstant = shipConstant,
      createdAtMillis = createdMillis,
      updatedAtMillis = updatedMillis
    )

  fun DraftSurveyEntity.toDomain(): DraftSurvey {
    val wasLegacyInter = surveyType == "INTERMEDIATE"
    return DraftSurvey(
      id = id,
      vesselId = vesselId,
      vesselName = vesselName,
      imoNumber = imoNumber,
      folderId = folderId,
      fileName = fileName,
      surveyNumber = surveyNumber,
      portName = portName,
      cargoName = cargoName,
      surveyType = if (wasLegacyInter) com.example.model.SurveyType.LOADING.code else surveyType,
      meanMode = meanMode,
      blQuantity = blQuantity,
      surveyorName = surveyorName,
      chiefOfficerName = chiefOfficerName,
      notes = notes,
      status = status,
      initialStage = parseStage(initialStageJson),
      intermediateStage = if (wasLegacyInter && !hasIntermediateStage) parseStage(initialStageJson) else parseStage(intermediateStageJson),
      hasIntermediateStage = hasIntermediateStage || wasLegacyInter,
      finalStage = parseStage(finalStageJson),
      hasFinalStage = hasFinalStage,
      useManualConstant = useManualConstant,
      manualConstant = manualConstant,
      cargoWeight = cargoWeight,
      shipConstant = shipConstant,
      createdAtMillis = createdAtMillis,
      updatedAtMillis = updatedAtMillis
    )
  }

  fun SurveyFolder.toEntity(resolvedId: String, createdMillis: Long, updatedMillis: Long): SurveyFolderEntity =
    SurveyFolderEntity(
      id = resolvedId,
      name = name.trim().take(60),
      createdAtMillis = createdMillis,
      updatedAtMillis = updatedMillis
    )

  fun SurveyFolderEntity.toDomain(): SurveyFolder =
    SurveyFolder(
      id = id,
      name = name,
      createdAtMillis = createdAtMillis,
      updatedAtMillis = updatedAtMillis
    )

  fun MaxLoadCalculation.toEntity(resolvedId: String, createdMillis: Long, updatedMillis: Long): MaxLoadCalculationEntity =
    MaxLoadCalculationEntity(
      id = resolvedId,
      vesselId = vesselId,
      fileName = fileName.trim().take(100),
      vesselName = vesselName.trim().take(80),
      voyageNo = voyageNo.trim().take(40),
      loadingPort = loadingPort.trim().take(80),
      dischargingPort = dischargingPort.trim().take(80),
      cargoName = cargoName.trim().take(80),
      stowageFactor = stowageFactor,
      loadPortZone = loadPortZone.trim().take(40),
      disportZone = disportZone.trim().take(40),
      limitingPoint = limitingPoint,
      waterDensity = waterDensity,
      maxLimitDraft = maxLimitDraft,
      draftMode = draftModeEnum.code,
      selectedSeason = selectedSeasonEnum.code,
      seasonalDraftsJson = seasonalDrafts.toJsonString(),
      sagAllowance = sagAllowance,
      lightShip = lightShip,
      ballast = ballast,
      freshWater = freshWater,
      fuelOil = fuelOil,
      dieselOil = dieselOil,
      constant = constant,
      hoggingSaggingMt = hoggingSaggingMt,
      otherOrConsumption = otherOrConsumption,
      postConsumption = postConsumption,
      cargoDeclaredToLoad = cargoDeclaredToLoad,
      chartererNomination = chartererNomination,
      molooPercent = molooPercent,
      preparedBy = preparedBy.trim().take(60),
      notedBy = notedBy.trim().take(60),
      maxLoadableResult = maxLoadableResult,
      useBaleVolume = useBaleVolume,
      compareBasis = compareBasisEnum.code,
      allocationMode = allocationModeEnum.code,
      manualHoldWeightsJson = JSONObject().apply {
        manualHoldWeights.forEach { (holdNo, mt) -> put(holdNo.toString(), mt) }
      }.toString(),
      excludedHoldNosJson = JSONArray(excludedHoldNos).toString(),
      createdAtMillis = createdMillis,
      updatedAtMillis = updatedMillis
    )

  fun MaxLoadCalculationEntity.toDomain(): MaxLoadCalculation {
    val excluded = mutableListOf<Int>()
    runCatching {
      val arr = JSONArray(excludedHoldNosJson)
      for (i in 0 until arr.length()) {
        excluded += arr.optInt(i)
      }
    }
    val manualWeights = mutableMapOf<Int, Double>()
    runCatching {
      val obj = JSONObject(manualHoldWeightsJson)
      val keys = obj.keys()
      while (keys.hasNext()) {
        val k = keys.next()
        val holdNo = k.toIntOrNull() ?: continue
        manualWeights[holdNo] = obj.optDouble(k, 0.0).coerceAtLeast(0.0)
      }
    }
    return MaxLoadCalculation(
      id = id,
      vesselId = vesselId,
      fileName = fileName,
      vesselName = vesselName,
      voyageNo = voyageNo,
      loadingPort = loadingPort,
      dischargingPort = dischargingPort,
      cargoName = cargoName,
      stowageFactor = stowageFactor,
      loadPortZone = loadPortZone,
      disportZone = disportZone,
      limitingPoint = limitingPoint,
      waterDensity = waterDensity,
      maxLimitDraft = maxLimitDraft,
      draftMode = MaxLoadDraftMode.fromRaw(draftMode).code,
      selectedSeason = (LoadLineSeason.fromRaw(selectedSeason) ?: LoadLineSeason.SUMMER).code,
      seasonalDrafts = parseSeasonalDrafts(seasonalDraftsJson),
      sagAllowance = sagAllowance,
      lightShip = lightShip,
      ballast = ballast,
      freshWater = freshWater,
      fuelOil = fuelOil,
      dieselOil = dieselOil,
      constant = constant,
      hoggingSaggingMt = hoggingSaggingMt,
      otherOrConsumption = otherOrConsumption,
      postConsumption = postConsumption,
      cargoDeclaredToLoad = cargoDeclaredToLoad,
      chartererNomination = chartererNomination,
      molooPercent = molooPercent,
      preparedBy = preparedBy,
      notedBy = notedBy,
      maxLoadableResult = maxLoadableResult,
      useBaleVolume = useBaleVolume,
      compareBasis = HoldCompareBasis.fromRaw(compareBasis).code,
      allocationMode = HoldAllocationMode.fromRaw(allocationMode).code,
      manualHoldWeights = manualWeights,
      excludedHoldNos = excluded,
      createdAtMillis = createdAtMillis,
      updatedAtMillis = updatedAtMillis
    )
  }

  fun TrimmingProject.toEntity(resolvedId: String, createdMillis: Long, updatedMillis: Long): TrimmingProjectEntity {
    val arr = JSONArray()
    holds.sortedBy { it.holdNo }.forEach { h ->
      arr.put(
        JSONObject().apply {
          put("holdNo", h.holdNo)
          put("name", h.name)
          put("lcgInput", h.lcgInput)
          put("fwdEffectPer100MtCm", h.fwdEffectPer100MtCm)
          put("aftEffectPer100MtCm", h.aftEffectPer100MtCm)
          put("plannedCargoMt", h.plannedCargoMt)
          put("maxCapacityMt", h.maxCapacityMt)
        }
      )
    }
    return TrimmingProjectEntity(
      id = resolvedId,
      projectName = projectName.trim().take(100),
      vesselId = vesselId,
      vesselName = vesselName.trim().take(80),
      method = methodEnum.code,
      lcfSignMode = lcfSignModeEnum.code,
      lcgSignMode = lcgSignModeEnum.code,
      lbp = lbp,
      initialFwdDraft = initialFwdDraft,
      initialAftDraft = initialAftDraft,
      tpc = tpc,
      lcfInput = lcfInput,
      mtc = mtc,
      targetTrimMeters = targetTrimMeters,
      holdsJson = arr.toString(),
      extraPayloadJson = com.example.domain.TrimmingProjectCodec.toExtraPayloadJson(this),
      notes = notes.trim().take(1000),
      createdAtMillis = createdMillis,
      updatedAtMillis = updatedMillis
    )
  }

  fun TrimmingProjectEntity.toDomain(): TrimmingProject {
    val parsedHolds = mutableListOf<HoldTrimSpec>()
    runCatching {
      val arr = JSONArray(holdsJson)
      for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val no = obj.optInt("holdNo", i + 1)
        parsedHolds += HoldTrimSpec(
          holdNo = no,
          name = obj.optString("name", "CH $no"),
          lcgInput = obj.optDouble("lcgInput", 0.0),
          fwdEffectPer100MtCm = obj.optDouble("fwdEffectPer100MtCm", 0.0),
          aftEffectPer100MtCm = obj.optDouble("aftEffectPer100MtCm", 0.0),
          plannedCargoMt = obj.optDouble("plannedCargoMt", 0.0),
          maxCapacityMt = obj.optDouble("maxCapacityMt", 0.0)
        )
      }
    }
    val base = TrimmingProject(
      id = id,
      projectName = projectName,
      vesselId = vesselId,
      vesselName = vesselName,
      method = TrimmingMethod.fromRaw(method).code,
      lcfSignMode = LongitudinalSignMode.fromRaw(lcfSignMode).code,
      lcgSignMode = LongitudinalSignMode.fromRaw(lcgSignMode).code,
      lbp = lbp,
      initialFwdDraft = initialFwdDraft,
      initialAftDraft = initialAftDraft,
      tpc = tpc,
      lcfInput = lcfInput,
      mtc = mtc,
      targetTrimMeters = targetTrimMeters,
      holds = if (parsedHolds.isNotEmpty()) parsedHolds.sortedBy { it.holdNo } else TrimmingProject.defaultThreeHoldSpecs(),
      notes = notes,
      createdAtMillis = createdAtMillis,
      updatedAtMillis = updatedAtMillis
    )
    return com.example.domain.TrimmingProjectCodec.mergeExtraPayload(base, extraPayloadJson)
  }

  fun VentilationLogRecord.toEntity(resolvedId: String, createdMillis: Long, updatedMillis: Long): VentilationLogEntity {
    val arr = JSONArray()
    holdEntries.sortedBy { it.holdNo }.forEach { entry ->
      arr.put(
        JSONObject().apply {
          put("holdNo", entry.holdNo)
          put("dryBulbC", entry.dryBulbC)
          put("wetBulbC", entry.wetBulbC)
          if (entry.cargoTempC != null) put("cargoTempC", entry.cargoTempC)
          put("dewPointC", entry.dewPointC)
          put("relativeHumidityPct", entry.relativeHumidityPct)
          put("dewPointDiffC", entry.dewPointDiffC)
          put("threeDegreeDiffC", entry.threeDegreeDiffC)
          put("methodCode", entry.methodCode)
          put("cargoSweatRisk", entry.cargoSweatRisk)
          put("shipSweatRisk", entry.shipSweatRisk)
        }
      )
    }
    return VentilationLogEntity(
      id = resolvedId,
      logTimeText = logTimeText.trim().take(60),
      vesselName = vesselName.trim().take(80),
      cargoName = cargoName.trim().take(80),
      holdCount = holdCount.coerceIn(5, 9),
      psychrometerType = psychrometerType,
      outsideDryC = outsideDryC,
      outsideWetC = outsideWetC,
      outsideDewPointC = outsideDewPointC,
      outsideRhPct = outsideRhPct,
      holdsJson = arr.toString(),
      notes = notes.trim().take(500),
      createdAtMillis = createdMillis,
      updatedAtMillis = updatedMillis
    )
  }

  fun VentilationLogEntity.toDomain(): VentilationLogRecord {
    val parsedEntries = mutableListOf<SavedHoldVentEntry>()
    runCatching {
      val arr = JSONArray(holdsJson)
      for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        parsedEntries += SavedHoldVentEntry(
          holdNo = obj.optInt("holdNo", i + 1),
          dryBulbC = obj.optDouble("dryBulbC", 0.0),
          wetBulbC = obj.optDouble("wetBulbC", 0.0),
          cargoTempC = if (obj.has("cargoTempC") && !obj.isNull("cargoTempC")) obj.optDouble("cargoTempC") else null,
          dewPointC = obj.optDouble("dewPointC", 0.0),
          relativeHumidityPct = obj.optDouble("relativeHumidityPct", 0.0),
          dewPointDiffC = obj.optDouble("dewPointDiffC", 0.0),
          threeDegreeDiffC = obj.optDouble("threeDegreeDiffC", 0.0),
          methodCode = obj.optString("methodCode", "KEEP_SEALED"),
          cargoSweatRisk = obj.optBoolean("cargoSweatRisk", false),
          shipSweatRisk = obj.optBoolean("shipSweatRisk", false),
        )
      }
    }
    return VentilationLogRecord(
      id = id,
      logTimeText = logTimeText,
      vesselName = vesselName,
      cargoName = cargoName,
      holdCount = holdCount,
      psychrometerType = psychrometerType,
      outsideDryC = outsideDryC,
      outsideWetC = outsideWetC,
      outsideDewPointC = outsideDewPointC,
      outsideRhPct = outsideRhPct,
      holdEntries = parsedEntries.sortedBy { it.holdNo },
      notes = notes,
      createdAtMillis = createdAtMillis,
      updatedAtMillis = updatedAtMillis
    )
  }

  fun AverageTableRecord.toEntity(resolvedId: String, createdMillis: Long, updatedMillis: Long): AverageTableEntity {
    val arr = JSONArray()
    rows.sortedBy { it.stt }.forEach { r ->
      arr.put(
        JSONObject().apply {
          put("stt", r.stt)
          if (r.maxVal != null) put("maxVal", r.maxVal)
          if (r.minVal != null) put("minVal", r.minVal)
        }
      )
    }
    return AverageTableEntity(
      id = resolvedId,
      title = title.trim().take(100),
      notes = notes.trim().take(1000),
      rowsJson = arr.toString(),
      overallAverage = overallAverage,
      createdAtMillis = createdMillis,
      updatedAtMillis = updatedMillis
    )
  }

  fun AverageTableEntity.toDomain(): AverageTableRecord {
    val parsedRows = mutableListOf<AverageRowEntry>()
    runCatching {
      val arr = JSONArray(rowsJson)
      for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        parsedRows += AverageRowEntry(
          stt = obj.optInt("stt", i + 1),
          maxVal = if (obj.has("maxVal") && !obj.isNull("maxVal")) obj.optDouble("maxVal") else null,
          minVal = if (obj.has("minVal") && !obj.isNull("minVal")) obj.optDouble("minVal") else null,
        )
      }
    }
    return AverageTableRecord(
      id = id,
      title = title,
      notes = notes,
      rows = if (parsedRows.isNotEmpty()) parsedRows.sortedBy { it.stt } else AverageTableRecord.defaultTenEmptyRows(),
      overallAverage = overallAverage,
      createdAtMillis = createdAtMillis,
      updatedAtMillis = updatedAtMillis
    )
  }

  fun BunkerVoyagePlan.toEntity(resolvedId: String, createdMillis: Long, updatedMillis: Long): BunkerVoyageEntity {
    val arr = JSONArray()
    legs.forEach { leg ->
      arr.put(
        JSONObject().apply {
          put("id", leg.id)
          put("portOrPoint", leg.portOrPoint)
          put("nonEcaNm", leg.nonEcaNm)
          put("ecaNm", leg.ecaNm)
          if (leg.loadCondition != null) put("loadCondition", leg.loadCondition.code)
          put("avgSpeedKn", leg.avgSpeedKn)
          if (leg.seaFoPerDay != null) put("seaFoPerDay", leg.seaFoPerDay)
          if (leg.seaDoPerDay != null) put("seaDoPerDay", leg.seaDoPerDay)
          if (leg.seaFwPerDay != null) put("seaFwPerDay", leg.seaFwPerDay)
          put("hoursInPort", leg.hoursInPort)
          if (leg.portFoPerDay != null) put("portFoPerDay", leg.portFoPerDay)
          if (leg.portDoPerDay != null) put("portDoPerDay", leg.portDoPerDay)
          if (leg.portFwPerDay != null) put("portFwPerDay", leg.portFwPerDay)
          put("supplyFoMt", leg.supplyFoMt)
          put("supplyDoMt", leg.supplyDoMt)
          put("supplyFwMt", leg.supplyFwMt)
          if (leg.fwArrMt != null) put("fwArrMt", leg.fwArrMt)
          if (leg.fwDepMt != null) put("fwDepMt", leg.fwDepMt)
        }
      )
    }
    val payload = JSONObject().apply {
      put("seaFwPerDay", seaFwPerDay)
      put("portFwPerDay", portFwPerDay)
      put("defaultFwPerDay", defaultFwPerDay)
      put("ballastSpeedKn", ballastSpeedKn)
      put("ballastSeaFoPerDay", ballastSeaFoPerDay)
      put("ballastSeaDoPerDay", ballastSeaDoPerDay)
      put("ladenSpeedKn", ladenSpeedKn)
      put("ladenSeaFoPerDay", ladenSeaFoPerDay)
      put("ladenSeaDoPerDay", ladenSeaDoPerDay)
      put("startFwMt", startFwMt)
      put("legs", arr)
    }
    return BunkerVoyageEntity(
      id = resolvedId,
      title = title.trim().take(100),
      foGrade = foGrade.ifBlank { "VLSFO" },
      doGrade = doGrade.ifBlank { "LSMGO" },
      seaFoPerDay = seaFoPerDay,
      portFoPerDay = portFoPerDay,
      seaDoPerDay = seaDoPerDay,
      portDoPerDay = portDoPerDay,
      startRobFoMt = startRobFoMt,
      startRobDoMt = startRobDoMt,
      startTimeMillis = startTimeMillis,
      notes = notes.trim().take(1000),
      legsJson = payload.toString(),
      createdAtMillis = createdMillis,
      updatedAtMillis = updatedMillis
    )
  }

  fun BunkerVoyageEntity.toDomain(): BunkerVoyagePlan {
    val parsedLegs = mutableListOf<BunkerLeg>()
    var parsedSeaFwPerDay = 4.0
    var parsedPortFwPerDay = 6.0
    var parsedDefaultFwPerDay = 4.0
    var parsedBallastSpeedKn = 12.0
    var parsedBallastSeaFo = seaFoPerDay
    var parsedBallastSeaDo = seaDoPerDay
    var parsedLadenSpeedKn = 11.5
    var parsedLadenSeaFo = seaFoPerDay
    var parsedLadenSeaDo = seaDoPerDay
    var parsedStartFwMt = 0.0
    runCatching {
      val trimmed = legsJson.trim()
      val arr = if (trimmed.startsWith("{")) {
        val wrapper = JSONObject(trimmed)
        parsedDefaultFwPerDay = wrapper.optDouble("defaultFwPerDay", 4.0)
        parsedSeaFwPerDay = if (wrapper.has("seaFwPerDay")) wrapper.optDouble("seaFwPerDay", 4.0) else parsedDefaultFwPerDay
        parsedPortFwPerDay = if (wrapper.has("portFwPerDay")) wrapper.optDouble("portFwPerDay", 6.0) else parsedDefaultFwPerDay
        parsedBallastSpeedKn = wrapper.optDouble("ballastSpeedKn", 12.0)
        parsedBallastSeaFo = if (wrapper.has("ballastSeaFoPerDay")) wrapper.optDouble("ballastSeaFoPerDay", seaFoPerDay) else seaFoPerDay
        parsedBallastSeaDo = if (wrapper.has("ballastSeaDoPerDay")) wrapper.optDouble("ballastSeaDoPerDay", seaDoPerDay) else seaDoPerDay
        parsedLadenSpeedKn = wrapper.optDouble("ladenSpeedKn", 11.5)
        parsedLadenSeaFo = if (wrapper.has("ladenSeaFoPerDay")) wrapper.optDouble("ladenSeaFoPerDay", seaFoPerDay) else seaFoPerDay
        parsedLadenSeaDo = if (wrapper.has("ladenSeaDoPerDay")) wrapper.optDouble("ladenSeaDoPerDay", seaDoPerDay) else seaDoPerDay
        parsedStartFwMt = wrapper.optDouble("startFwMt", 0.0)
        wrapper.optJSONArray("legs") ?: JSONArray()
      } else {
        JSONArray(trimmed)
      }
      for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        parsedLegs += BunkerLeg(
          id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
          portOrPoint = obj.optString("portOrPoint", ""),
          nonEcaNm = obj.optDouble("nonEcaNm", obj.optDouble("distanceNm", 0.0)),
          ecaNm = obj.optDouble("ecaNm", 0.0),
          loadCondition = BunkerLoadCondition.fromRaw(obj.optString("loadCondition", "")),
          avgSpeedKn = obj.optDouble("avgSpeedKn", obj.optDouble("speedKn", 0.0)),
          seaFoPerDay = if (obj.has("seaFoPerDay") && !obj.isNull("seaFoPerDay")) obj.optDouble("seaFoPerDay") else null,
          seaDoPerDay = if (obj.has("seaDoPerDay") && !obj.isNull("seaDoPerDay")) obj.optDouble("seaDoPerDay") else null,
          seaFwPerDay = if (obj.has("seaFwPerDay") && !obj.isNull("seaFwPerDay")) obj.optDouble("seaFwPerDay") else null,
          hoursInPort = obj.optDouble("hoursInPort", obj.optDouble("stayDays", 0.0) * 24.0),
          portFoPerDay = if (obj.has("portFoPerDay") && !obj.isNull("portFoPerDay")) obj.optDouble("portFoPerDay") else null,
          portDoPerDay = if (obj.has("portDoPerDay") && !obj.isNull("portDoPerDay")) obj.optDouble("portDoPerDay") else null,
          portFwPerDay = if (obj.has("portFwPerDay") && !obj.isNull("portFwPerDay")) obj.optDouble("portFwPerDay") else null,
          supplyFoMt = obj.optDouble("supplyFoMt", obj.optDouble("recvFoMt", 0.0)),
          supplyDoMt = obj.optDouble("supplyDoMt", obj.optDouble("recvDoMt", 0.0)),
          supplyFwMt = obj.optDouble("supplyFwMt", 0.0),
          fwArrMt = if (obj.has("fwArrMt") && !obj.isNull("fwArrMt")) obj.optDouble("fwArrMt") else null,
          fwDepMt = if (obj.has("fwDepMt") && !obj.isNull("fwDepMt")) obj.optDouble("fwDepMt") else null
        )
      }
    }
    return BunkerVoyagePlan(
      id = id,
      title = title,
      foGrade = foGrade.ifBlank { "VLSFO" },
      doGrade = doGrade.ifBlank { "LSMGO" },
      seaFoPerDay = seaFoPerDay,
      portFoPerDay = portFoPerDay,
      seaDoPerDay = seaDoPerDay,
      portDoPerDay = portDoPerDay,
      seaFwPerDay = parsedSeaFwPerDay,
      portFwPerDay = parsedPortFwPerDay,
      defaultFwPerDay = parsedDefaultFwPerDay,
      ballastSpeedKn = parsedBallastSpeedKn,
      ballastSeaFoPerDay = parsedBallastSeaFo,
      ballastSeaDoPerDay = parsedBallastSeaDo,
      ladenSpeedKn = parsedLadenSpeedKn,
      ladenSeaFoPerDay = parsedLadenSeaFo,
      ladenSeaDoPerDay = parsedLadenSeaDo,
      startRobFoMt = startRobFoMt,
      startRobDoMt = startRobDoMt,
      startFwMt = parsedStartFwMt,
      startTimeMillis = startTimeMillis,
      notes = notes,
      legs = parsedLegs.ifEmpty { BunkerVoyagePlan.defaultSheetLegs() },
      createdAtMillis = createdAtMillis,
      updatedAtMillis = updatedAtMillis
    )
  }

  fun AirDraftSavedRun.toEntity(resolvedId: String, createdMillis: Long, updatedMillis: Long): AirDraftRunEntity {
    val arr = JSONArray()
    hatches.sortedBy { it.holdNo }.forEach { h ->
      arr.put(
        JSONObject().apply {
          put("holdNo", h.holdNo)
          put("name", h.name)
          put("lcgMeters", h.lcgMeters)
          put("fromFpMeters", h.fromFpMeters)
          if (h.draftAtHatchM != null) put("draftAtHatchM", h.draftAtHatchM)
          if (h.keelToHatchHeightM != null) put("keelToHatchHeightM", h.keelToHatchHeightM)
          if (h.airDraftM != null) put("airDraftM", h.airDraftM)
          put("isHighestPoint", h.isHighestPoint)
        }
      )
    }
    return AirDraftRunEntity(
      id = resolvedId,
      vesselId = vesselId,
      vesselName = vesselName.trim().take(80),
      runLabel = runLabel.trim().take(100),
      stageTag = stageTag.trim().take(30),
      lbp = lbp,
      fwdDraftM = fwdDraftM,
      aftDraftM = aftDraftM,
      trimMeters = trimMeters,
      highestHoldNo = highestHoldNo,
      highestHatchName = highestHatchName.trim().take(60),
      highestAirDraftM = highestAirDraftM,
      hatchesJson = arr.toString(),
      notes = notes.trim().take(500),
      createdAtMillis = createdMillis,
      updatedAtMillis = updatedMillis
    )
  }

  fun AirDraftRunEntity.toDomain(): AirDraftSavedRun {
    val parsedHatches = mutableListOf<AirDraftHatchResult>()
    runCatching {
      val arr = JSONArray(hatchesJson)
      for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        parsedHatches += AirDraftHatchResult(
          holdNo = obj.optInt("holdNo", i + 1),
          name = obj.optString("name", "Hatch ${i + 1}"),
          lcgMeters = obj.optDouble("lcgMeters", 0.0),
          fromFpMeters = obj.optDouble("fromFpMeters", 0.0),
          draftAtHatchM = if (obj.has("draftAtHatchM") && !obj.isNull("draftAtHatchM")) obj.optDouble("draftAtHatchM") else null,
          keelToHatchHeightM = if (obj.has("keelToHatchHeightM") && !obj.isNull("keelToHatchHeightM")) obj.optDouble("keelToHatchHeightM") else null,
          airDraftM = if (obj.has("airDraftM") && !obj.isNull("airDraftM")) obj.optDouble("airDraftM") else null,
          isHighestPoint = obj.optBoolean("isHighestPoint", false)
        )
      }
    }
    return AirDraftSavedRun(
      id = id,
      vesselId = vesselId,
      vesselName = vesselName,
      runLabel = runLabel,
      stageTag = stageTag,
      lbp = lbp,
      fwdDraftM = fwdDraftM,
      aftDraftM = aftDraftM,
      trimMeters = trimMeters,
      highestHoldNo = highestHoldNo,
      highestHatchName = highestHatchName,
      highestAirDraftM = highestAirDraftM,
      hatches = parsedHatches.sortedBy { it.holdNo },
      notes = notes,
      createdAtMillis = createdAtMillis,
      updatedAtMillis = updatedAtMillis
    )
  }

  fun AirDraftVesselHeights.toEntity(updatedMillis: Long): AirDraftVesselConfigEntity {
    val heightsObj = JSONObject().apply {
      heightsByHoldNo.forEach { (holdNo, hVal) -> put(holdNo.toString(), hVal) }
    }
    val holdsArr = JSONArray().apply {
      customHolds.sortedBy { it.holdNo }.forEach { h ->
        put(
          JSONObject().apply {
            put("holdNo", h.holdNo)
            put("name", h.name)
            put("lcgMeters", h.lcgMeters)
          }
        )
      }
    }
    return AirDraftVesselConfigEntity(
      vesselId = vesselId,
      heightsJson = heightsObj.toString(),
      customHoldsJson = holdsArr.toString(),
      updatedAtMillis = updatedMillis
    )
  }

  fun AirDraftVesselConfigEntity.toDomain(): AirDraftVesselHeights {
    val heights = mutableMapOf<Int, Double>()
    runCatching {
      val obj = JSONObject(heightsJson)
      val keys = obj.keys()
      while (keys.hasNext()) {
        val k = keys.next()
        val holdNo = k.toIntOrNull() ?: continue
        val v = obj.optDouble(k, 0.0)
        if (v > 0.0) heights[holdNo] = v
      }
    }
    val custom = mutableListOf<CargoHoldSpec>()
    runCatching {
      val arr = JSONArray(customHoldsJson)
      for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val no = obj.optInt("holdNo", i + 1)
        custom += CargoHoldSpec(
          holdNo = no,
          name = obj.optString("name", "Hatch $no"),
          lcgMeters = obj.optDouble("lcgMeters", 0.0)
        )
      }
    }
    return AirDraftVesselHeights(
      vesselId = vesselId,
      heightsByHoldNo = heights,
      customHolds = custom.sortedBy { it.holdNo },
      updatedAtMillis = updatedAtMillis
    )
  }
}
