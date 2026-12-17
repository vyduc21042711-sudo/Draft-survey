package com.example.data

import com.example.data.local.AirDraftRunDao
import com.example.data.local.AirDraftVesselConfigDao
import com.example.data.local.AverageTableDao
import com.example.data.local.BunkerVoyageDao
import com.example.data.local.DraftSurveyDao
import com.example.data.local.LocalEntityMapper.toDomain
import com.example.data.local.LocalEntityMapper.toEntity
import com.example.data.local.MaxLoadDao
import com.example.data.local.SurveyFolderDao
import com.example.data.local.TrimmingProjectDao
import com.example.data.local.VentilationLogDao
import com.example.data.local.VesselDao
import com.example.model.AirDraftSavedRun
import com.example.model.AirDraftVesselHeights
import com.example.model.AverageTableRecord
import com.example.model.BunkerVoyagePlan
import com.example.model.DraftSurvey
import com.example.model.MaxLoadCalculation
import com.example.model.SurveyFolder
import com.example.model.TrimmingProject
import com.example.model.VentilationLogRecord
import com.example.model.Vessel
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

class SurveyRepository(
  private val vesselDao: VesselDao,
  private val surveyDao: DraftSurveyDao,
  private val maxLoadDao: MaxLoadDao,
  private val folderDao: SurveyFolderDao? = null,
  private val trimmingProjectDao: TrimmingProjectDao? = null,
  private val ventilationLogDao: VentilationLogDao? = null,
  private val averageTableDao: AverageTableDao? = null,
  private val bunkerVoyageDao: BunkerVoyageDao? = null,
  private val airDraftRunDao: AirDraftRunDao? = null,
  private val airDraftVesselConfigDao: AirDraftVesselConfigDao? = null
) {
  fun observeVessels(): Flow<List<Vessel>> =
    vesselDao.observeAll().map { entities -> entities.map { it.toDomain() } }

  fun observeSurveys(): Flow<List<DraftSurvey>> =
    surveyDao.observeAll().map { entities -> entities.map { it.toDomain() } }

  fun observeFolders(): Flow<List<SurveyFolder>> =
    folderDao?.observeAll()?.map { entities -> entities.map { it.toDomain() } } ?: flowOf(emptyList())

  fun observeMaxLoadCalculations(): Flow<List<MaxLoadCalculation>> =
    maxLoadDao.observeAll().map { entities -> entities.map { it.toDomain() } }

  fun observeTrimmingProjects(): Flow<List<TrimmingProject>> =
    trimmingProjectDao?.observeAll()?.map { entities -> entities.map { it.toDomain() } } ?: flowOf(emptyList())

  fun observeVentilationLogs(): Flow<List<VentilationLogRecord>> =
    ventilationLogDao?.observeAll()?.map { entities -> entities.map { it.toDomain() } } ?: flowOf(emptyList())

  fun observeAverageTables(): Flow<List<AverageTableRecord>> =
    averageTableDao?.observeAll()?.map { entities -> entities.map { it.toDomain() } } ?: flowOf(emptyList())

  fun observeBunkerVoyages(): Flow<List<BunkerVoyagePlan>> =
    bunkerVoyageDao?.observeAll()?.map { entities -> entities.map { it.toDomain() } } ?: flowOf(emptyList())

  fun observeAirDraftRuns(): Flow<List<AirDraftSavedRun>> =
    airDraftRunDao?.observeAll()?.map { entities -> entities.map { it.toDomain() } } ?: flowOf(emptyList())

  fun observeAirDraftVesselHeights(): Flow<Map<String, AirDraftVesselHeights>> =
    airDraftVesselConfigDao?.observeAll()?.map { entities ->
      entities.associate { entity -> entity.vesselId to entity.toDomain() }
    } ?: flowOf(emptyMap())

  suspend fun saveVessel(vessel: Vessel): Result<String> {
    return try {
      val trimmedName = vessel.name.trim().take(80)
      require(trimmedName.isNotEmpty()) { "Tên tàu không được để trống" }
      require(vessel.lbp > 0.0 && vessel.lbp <= 600.0) { "Chiều dài LBP phải trong khoảng (0, 600] m" }
      require(vessel.lightShip in 0.0..500000.0) { "Lightship không hợp lệ" }
      require(vessel.dwt in 0.0..500000.0) { "DWT không hợp lệ" }
      require(vessel.stdDensity in 0.95..1.1) { "Tỷ trọng chuẩn phải từ 0.95 đến 1.10" }
      require(vessel.hydrostaticRows.size <= 20000) { "Bảng thủy tĩnh tối đa 20,000 dòng" }

      val now = System.currentTimeMillis()
      val isCreate = vessel.id.isBlank()
      val id = if (isCreate) UUID.randomUUID().toString() else vessel.id
      val created = if (isCreate) now else vessel.createdAtMillis
      vesselDao.upsert(vessel.toEntity(resolvedId = id, createdMillis = created, updatedMillis = now))
      ensureVesselAutoFolder(vesselId = id, vesselName = trimmedName, now = now)
      Result.success(id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun deleteVessel(vesselId: String): Result<Unit> {
    return try {
      require(vesselId.isNotBlank()) { "Vessel ID must not be blank" }
      vesselDao.deleteById(vesselId)
      folderDao?.deleteById(SurveyFolder.vesselFolderId(vesselId))
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun saveSurvey(survey: DraftSurvey): Result<String> {
    return try {
      require(survey.vesselId.isNotBlank()) { "Phải chọn tàu cho hồ sơ giám định" }
      val trimmedVesselName = survey.vesselName.trim().take(80)
      require(trimmedVesselName.isNotEmpty()) { "Tên tàu không được để trống" }
      require(survey.initialStage.waterDensity in 0.95..1.1) { "Tỷ trọng nước Initial phải từ 0.95 đến 1.10" }
      require(survey.finalStage.waterDensity in 0.95..1.1) { "Tỷ trọng nước Final phải từ 0.95 đến 1.10" }

      val now = System.currentTimeMillis()
      val isCreate = survey.id.isBlank()
      val id = if (isCreate) UUID.randomUUID().toString() else survey.id
      val created = if (isCreate) now else survey.createdAtMillis
      val autoFolderId = SurveyFolder.vesselFolderId(survey.vesselId)
      if (autoFolderId.isNotBlank()) {
        ensureVesselAutoFolder(vesselId = survey.vesselId, vesselName = trimmedVesselName, now = now)
      }
      val resolvedSurvey = if (survey.folderId.isBlank() && autoFolderId.isNotBlank()) {
        survey.copy(folderId = autoFolderId)
      } else {
        survey
      }
      surveyDao.upsert(resolvedSurvey.toEntity(resolvedId = id, createdMillis = created, updatedMillis = now))
      Result.success(id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun deleteSurvey(surveyId: String): Result<Unit> {
    return try {
      require(surveyId.isNotBlank()) { "Survey ID must not be blank" }
      surveyDao.deleteById(surveyId)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun saveMaxLoadCalculation(calc: MaxLoadCalculation): Result<String> {
    return try {
      require(calc.vesselId.isNotBlank()) { "Phải chọn tàu cho bảng tính Max Loadable" }
      require(calc.waterDensity in 0.95..1.1) { "Tỷ trọng nước phải trong khoảng 0.95 – 1.10" }
      val now = System.currentTimeMillis()
      val isCreate = calc.id.isBlank()
      val id = if (isCreate) UUID.randomUUID().toString() else calc.id
      val created = if (isCreate) now else calc.createdAtMillis
      maxLoadDao.upsert(calc.toEntity(resolvedId = id, createdMillis = created, updatedMillis = now))
      Result.success(id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun deleteMaxLoadCalculation(id: String): Result<Unit> {
    return try {
      require(id.isNotBlank()) { "MaxLoad ID must not be blank" }
      maxLoadDao.deleteById(id)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun saveTrimmingProject(project: TrimmingProject): Result<String> {
    return try {
      val dao = requireNotNull(trimmingProjectDao) { "TrimmingProject DAO unavailable" }
      val trimmedName = project.displayTitle.trim().take(100)
      require(trimmedName.isNotEmpty()) { "Tên dự án Trimming không được để trống" }
      require(project.lbp > 10.0 && project.lbp <= 600.0) { "Chiều dài LBP phải trong khoảng (10, 600] m" }
      require(project.holds.size >= 2) { "Cần tối thiểu 2 hầm hàng" }

      val now = System.currentTimeMillis()
      val isCreate = project.id.isBlank()
      val id = if (isCreate) UUID.randomUUID().toString() else project.id
      val created = if (isCreate) now else project.createdAtMillis
      dao.upsert(project.copy(projectName = trimmedName).toEntity(resolvedId = id, createdMillis = created, updatedMillis = now))
      Result.success(id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun deleteTrimmingProject(id: String): Result<Unit> {
    return try {
      val dao = requireNotNull(trimmingProjectDao) { "TrimmingProject DAO unavailable" }
      require(id.isNotBlank()) { "Trimming project ID must not be blank" }
      dao.deleteById(id)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun saveVentilationLog(record: VentilationLogRecord): Result<String> {
    return try {
      val dao = requireNotNull(ventilationLogDao) { "VentilationLog DAO unavailable" }
      require(record.holdEntries.isNotEmpty()) { "Cần ít nhất 1 hầm hợp lệ để lưu nhật ký" }
      val now = System.currentTimeMillis()
      val isCreate = record.id.isBlank()
      val id = if (isCreate) UUID.randomUUID().toString() else record.id
      val created = if (isCreate) now else record.createdAtMillis
      dao.upsert(record.toEntity(resolvedId = id, createdMillis = created, updatedMillis = now))
      Result.success(id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun deleteVentilationLog(id: String): Result<Unit> {
    return try {
      val dao = requireNotNull(ventilationLogDao) { "VentilationLog DAO unavailable" }
      require(id.isNotBlank()) { "VentilationLog ID must not be blank" }
      dao.deleteById(id)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun saveAverageTable(record: AverageTableRecord): Result<String> {
    return try {
      val dao = requireNotNull(averageTableDao) { "AverageTable DAO unavailable" }
      require(record.rows.isNotEmpty()) { "Bảng tính phải có ít nhất 1 dòng" }
      val now = System.currentTimeMillis()
      val isCreate = record.id.isBlank()
      val id = if (isCreate) UUID.randomUUID().toString() else record.id
      val created = if (isCreate) now else record.createdAtMillis
      dao.upsert(record.toEntity(resolvedId = id, createdMillis = created, updatedMillis = now))
      Result.success(id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun deleteAverageTable(id: String): Result<Unit> {
    return try {
      val dao = requireNotNull(averageTableDao) { "AverageTable DAO unavailable" }
      require(id.isNotBlank()) { "AverageTable ID must not be blank" }
      dao.deleteById(id)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun saveBunkerVoyage(plan: BunkerVoyagePlan): Result<String> {
    return try {
      val dao = requireNotNull(bunkerVoyageDao) { "BunkerVoyage DAO unavailable" }
      require(plan.legs.isNotEmpty()) { "Cần ít nhất 1 chặng để lưu" }
      val now = System.currentTimeMillis()
      val isCreate = plan.id.isBlank()
      val id = if (isCreate) UUID.randomUUID().toString() else plan.id
      val created = if (isCreate) now else plan.createdAtMillis
      dao.upsert(plan.toEntity(resolvedId = id, createdMillis = created, updatedMillis = now))
      Result.success(id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun deleteBunkerVoyage(id: String): Result<Unit> {
    return try {
      val dao = requireNotNull(bunkerVoyageDao) { "BunkerVoyage DAO unavailable" }
      require(id.isNotBlank()) { "BunkerVoyage ID must not be blank" }
      dao.deleteById(id)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun saveAirDraftRun(run: AirDraftSavedRun): Result<String> {
    return try {
      val dao = requireNotNull(airDraftRunDao) { "AirDraftRun DAO unavailable" }
      require(run.hatches.isNotEmpty()) { "Cần ít nhất 1 hầm hàng để lưu" }
      val now = System.currentTimeMillis()
      val isCreate = run.id.isBlank()
      val id = if (isCreate) UUID.randomUUID().toString() else run.id
      val created = if (isCreate) now else run.createdAtMillis
      dao.upsert(run.toEntity(resolvedId = id, createdMillis = created, updatedMillis = now))
      Result.success(id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun deleteAirDraftRun(id: String): Result<Unit> {
    return try {
      val dao = requireNotNull(airDraftRunDao) { "AirDraftRun DAO unavailable" }
      require(id.isNotBlank()) { "AirDraftRun ID must not be blank" }
      dao.deleteById(id)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun saveAirDraftVesselHeights(config: AirDraftVesselHeights): Result<Unit> {
    return try {
      val dao = requireNotNull(airDraftVesselConfigDao) { "AirDraftVesselConfig DAO unavailable" }
      require(config.vesselId.isNotBlank()) { "Vessel ID must not be blank" }
      val now = System.currentTimeMillis()
      dao.upsert(config.toEntity(updatedMillis = now))
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun saveFolder(folder: SurveyFolder): Result<String> {
    return try {
      val dao = requireNotNull(folderDao) { "Folder DAO unavailable" }
      val trimmed = folder.name.trim().take(60)
      require(trimmed.isNotEmpty()) { "Tên thư mục không được để trống" }
      val now = System.currentTimeMillis()
      val isCreate = folder.id.isBlank()
      val id = if (isCreate) UUID.randomUUID().toString() else folder.id
      val created = if (isCreate) now else folder.createdAtMillis
      dao.upsert(folder.copy(name = trimmed).toEntity(resolvedId = id, createdMillis = created, updatedMillis = now))
      Result.success(id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun deleteFolder(folderId: String): Result<Unit> {
    return try {
      val dao = requireNotNull(folderDao) { "Folder DAO unavailable" }
      require(folderId.isNotBlank()) { "Folder ID must not be blank" }
      val surveysInFolder = surveyDao.getAll().filter { it.folderId == folderId }
      val now = System.currentTimeMillis()
      surveysInFolder.forEach { entity ->
        val fallbackFolderId = SurveyFolder.vesselFolderId(entity.vesselId)
        if (fallbackFolderId.isNotBlank() && fallbackFolderId != folderId) {
          ensureVesselAutoFolder(vesselId = entity.vesselId, vesselName = entity.vesselName, now = now)
        }
        surveyDao.upsert(entity.copy(folderId = fallbackFolderId))
      }
      dao.deleteById(folderId)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun syncVesselFoldersAndAutoClassify() {
    val dao = folderDao ?: return
    try {
      val now = System.currentTimeMillis()
      val vessels = vesselDao.getAll()
      val existingFolders = dao.getAll().associateBy { it.id }

      // 1. Ensure an auto-folder exists (and stays renamed in sync) for every vessel
      val vesselAutoFolderIds = mutableSetOf<String>()
      vessels.forEach { vessel ->
        val autoId = SurveyFolder.vesselFolderId(vessel.id)
        if (autoId.isNotBlank()) {
          vesselAutoFolderIds += autoId
          val existing = existingFolders[autoId]
          val targetName = vessel.name.trim().take(60).ifBlank { "Vessel" }
          if (existing == null || existing.name != targetName) {
            dao.upsert(
              com.example.data.local.SurveyFolderEntity(
                id = autoId,
                name = targetName,
                createdAtMillis = existing?.createdAtMillis ?: now,
                updatedAtMillis = now
              )
            )
          }
        }
      }

      val validFolderIds = existingFolders.keys + vesselAutoFolderIds
      val surveys = surveyDao.getAll()
      surveys.forEach { survey ->
        if (survey.vesselId.isNotBlank() && (survey.folderId.isBlank() || survey.folderId !in validFolderIds)) {
          val targetFolderId = SurveyFolder.vesselFolderId(survey.vesselId)
          if (targetFolderId.isNotBlank()) {
            ensureVesselAutoFolder(vesselId = survey.vesselId, vesselName = survey.vesselName, now = now)
            surveyDao.upsert(survey.copy(folderId = targetFolderId))
          }
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      // Best-effort auto classification should never crash startup
    }
  }

  private suspend fun ensureVesselAutoFolder(vesselId: String, vesselName: String, now: Long) {
    val dao = folderDao ?: return
    val autoId = SurveyFolder.vesselFolderId(vesselId)
    if (autoId.isBlank()) return
    val targetName = vesselName.trim().take(60).ifBlank { "Vessel" }
    val existing = dao.getAll().firstOrNull { it.id == autoId }
    if (existing == null || existing.name != targetName) {
      dao.upsert(
        com.example.data.local.SurveyFolderEntity(
          id = autoId,
          name = targetName,
          createdAtMillis = existing?.createdAtMillis ?: now,
          updatedAtMillis = now
        )
      )
    }
  }
}
