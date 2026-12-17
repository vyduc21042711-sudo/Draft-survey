package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SurveyRepository
import com.example.data.local.AppLanguage
import com.example.data.local.AppThemeMode
import com.example.data.local.ThemePreferenceStore
import com.example.model.AirDraftSavedRun
import com.example.model.AirDraftVesselHeights
import com.example.model.AverageTableRecord
import com.example.model.BunkerVoyagePlan
import com.example.model.DraftSurvey
import com.example.model.MaxLoadCalculation
import com.example.model.SampleVesselPresets
import com.example.model.SeasonalLoadLineDrafts
import com.example.model.SurveyFolder
import com.example.model.TrimmingProject
import com.example.model.VentilationLogRecord
import com.example.model.Vessel
import com.example.ui.directory.DirectoryModule
import com.example.ui.i18n.str
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

enum class MainTab {
  SURVEYS,
  MAX_LOAD,
  LOAD_LINE,
  UNITS,
  VESSELS
}

sealed interface AppScreen {
  data object Home : AppScreen
  data class DirectoryModuleView(val module: DirectoryModule) : AppScreen
  data class VesselEditor(val vessel: Vessel?) : AppScreen
  data class SurveyWorkspace(val survey: DraftSurvey, val vessel: Vessel) : AppScreen
  data class SurveyReport(val surveyId: String) : AppScreen
  data class MaxLoadWorkspace(val calculation: MaxLoadCalculation, val vessel: Vessel) : AppScreen
  data class TrimmingWorkspace(val project: TrimmingProject? = null) : AppScreen
}

class DraftSurveyViewModel(
  private val repository: SurveyRepository,
  private val themeStore: ThemePreferenceStore,
) : ViewModel() {

  init {
    viewModelScope.launch {
      repository.syncVesselFoldersAndAutoClassify()
    }
  }

  val themeMode: StateFlow<AppThemeMode> = themeStore.themeMode
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = AppThemeMode.SYSTEM
    )

  val language: StateFlow<AppLanguage> = themeStore.language
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = AppLanguage.VIETNAMESE
    )

  val directoryModulesOrder: StateFlow<List<DirectoryModule>> = themeStore.directoryOrderNames
    .map { names -> DirectoryModule.resolveOrder(names) }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = DirectoryModule.entries
    )

  val vesselsState: StateFlow<UiState<List<Vessel>>> = repository.observeVessels()
    .map<List<Vessel>, UiState<List<Vessel>>> { UiState.Success(it) }
    .catch { error ->
      if (error is CancellationException) throw error
      Log.w(TAG, "Error observing vessels", error)
      emit(UiState.Error(error.localizedMessage ?: str(language.value, "Không thể tải danh sách tàu", "Unable to load vessel list")))
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = UiState.Loading
    )

  val surveysState: StateFlow<UiState<List<DraftSurvey>>> = repository.observeSurveys()
    .map<List<DraftSurvey>, UiState<List<DraftSurvey>>> { UiState.Success(it) }
    .catch { error ->
      if (error is CancellationException) throw error
      Log.w(TAG, "Error observing surveys", error)
      emit(UiState.Error(error.localizedMessage ?: str(language.value, "Không thể tải hồ sơ giám định", "Unable to load draft surveys")))
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = UiState.Loading
    )

  val maxLoadState: StateFlow<UiState<List<MaxLoadCalculation>>> = repository.observeMaxLoadCalculations()
    .map<List<MaxLoadCalculation>, UiState<List<MaxLoadCalculation>>> { UiState.Success(it) }
    .catch { error ->
      if (error is CancellationException) throw error
      Log.w(TAG, "Error observing max load calculations", error)
      emit(UiState.Error(error.localizedMessage ?: str(language.value, "Không thể tải bảng tính Max Loadable", "Unable to load Max Loadable calculations")))
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = UiState.Loading
    )

  val foldersState: StateFlow<List<SurveyFolder>> = repository.observeFolders()
    .catch { error ->
      if (error is CancellationException) throw error
      Log.w(TAG, "Error observing folders", error)
      emit(emptyList())
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = emptyList()
    )

  val trimmingProjectsState: StateFlow<List<TrimmingProject>> = repository.observeTrimmingProjects()
    .catch { error ->
      if (error is CancellationException) throw error
      Log.w(TAG, "Error observing trimming projects", error)
      emit(emptyList())
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = emptyList()
    )

  val ventilationLogsState: StateFlow<List<VentilationLogRecord>> = repository.observeVentilationLogs()
    .catch { error ->
      if (error is CancellationException) throw error
      Log.w(TAG, "Error observing ventilation logs", error)
      emit(emptyList())
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = emptyList()
    )

  val averageTablesState: StateFlow<List<AverageTableRecord>> = repository.observeAverageTables()
    .catch { error ->
      if (error is CancellationException) throw error
      Log.w(TAG, "Error observing average tables", error)
      emit(emptyList())
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = emptyList()
    )

  val bunkerVoyagesState: StateFlow<List<BunkerVoyagePlan>> = repository.observeBunkerVoyages()
    .catch { error ->
      if (error is CancellationException) throw error
      Log.w(TAG, "Error observing bunker voyages", error)
      emit(emptyList())
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = emptyList()
    )

  val airDraftRunsState: StateFlow<List<AirDraftSavedRun>> = repository.observeAirDraftRuns()
    .catch { error ->
      if (error is CancellationException) throw error
      Log.w(TAG, "Error observing air draft runs", error)
      emit(emptyList())
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = emptyList()
    )

  val airDraftVesselHeightsState: StateFlow<Map<String, AirDraftVesselHeights>> = repository.observeAirDraftVesselHeights()
    .catch { error ->
      if (error is CancellationException) throw error
      Log.w(TAG, "Error observing air draft heights", error)
      emit(emptyMap())
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = emptyMap()
    )

  private val _selectedTab = MutableStateFlow(MainTab.SURVEYS)
  val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

  private val _screenStack = MutableStateFlow<List<AppScreen>>(listOf(AppScreen.Home))
  val screenStack: StateFlow<List<AppScreen>> = _screenStack.asStateFlow()

  private val _isSaving = MutableStateFlow(false)
  val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

  private val _bannerMessage = MutableStateFlow<String?>(null)
  val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

  fun setThemeMode(mode: AppThemeMode) {
    viewModelScope.launch {
      themeStore.setThemeMode(mode)
    }
  }

  fun setLanguage(lang: AppLanguage) {
    viewModelScope.launch {
      themeStore.setLanguage(lang)
    }
  }

  fun updateDirectoryModulesOrder(ordered: List<DirectoryModule>) {
    viewModelScope.launch {
      val resolved = DirectoryModule.resolveOrder(ordered.map { it.name })
      themeStore.setDirectoryOrderNames(resolved.map { it.name })
    }
  }

  fun resetDirectoryModulesOrder() {
    viewModelScope.launch {
      themeStore.resetDirectoryOrderNames()
    }
  }

  fun selectTab(tab: MainTab) {
    _selectedTab.value = tab
  }

  fun navigateTo(screen: AppScreen) {
    _screenStack.value = _screenStack.value + screen
  }

  fun navigateBack() {
    val stack = _screenStack.value
    if (stack.size > 1) {
      _screenStack.value = stack.dropLast(1)
    }
  }

  fun popToHome() {
    _screenStack.value = listOf(AppScreen.Home)
  }

  fun openDirectoryModule(module: DirectoryModule) {
    val target = when (module) {
      DirectoryModule.TRIM -> AppScreen.TrimmingWorkspace(null)
      else -> AppScreen.DirectoryModuleView(module)
    }
    _screenStack.value = listOf(AppScreen.Home, target)
  }

  fun switchDirectoryModuleFromDrawer(module: DirectoryModule?) {
    if (module == null) {
      _screenStack.value = listOf(AppScreen.Home)
    } else {
      openDirectoryModule(module)
    }
  }

  fun showMessage(msg: String) {
    _bannerMessage.value = msg
  }

  fun clearBanner() {
    _bannerMessage.value = null
  }

  fun saveVessel(vessel: Vessel, onSaved: (String) -> Unit = {}) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.saveVessel(vessel)
      _isSaving.value = false
      result.onSuccess { id ->
        _bannerMessage.value = str(language.value, "Đã lưu thông số tàu ${vessel.name}", "Saved vessel particulars: ${vessel.name}")
        onSaved(id)
      }.onFailure { err ->
        _bannerMessage.value = str(language.value, "Lỗi lưu tàu: ${err.localizedMessage ?: "Không xác định"}", "Save failed: ${err.localizedMessage ?: "Unknown"}")
      }
    }
  }

  fun importVessels(vessels: List<Vessel>, onComplete: (Int) -> Unit = {}) {
    if (vessels.isEmpty()) return
    viewModelScope.launch {
      _isSaving.value = true
      var savedCount = 0
      var lastError: Throwable? = null
      for (vessel in vessels) {
        val result = repository.saveVessel(vessel.copy(id = ""))
        result.onSuccess { savedCount++ }.onFailure { lastError = it }
      }
      _isSaving.value = false
      if (savedCount > 0) {
        _bannerMessage.value = if (savedCount == 1) {
          val importedName = vessels.first().name
          str(
            language.value,
            "Đã nhập Ship Data tàu \"$importedName\" từ file",
            "Imported Ship Data for \"$importedName\""
          )
        } else {
          str(
            language.value,
            "Đã nhập $savedCount hồ sơ tàu (Ship Data) từ file",
            "Imported $savedCount vessel Ship Data profiles from file"
          )
        }
      } else {
        _bannerMessage.value = str(
          language.value,
          "Lỗi nhập Ship Data: ${lastError?.localizedMessage ?: "Không hợp lệ"}",
          "Ship Data import failed: ${lastError?.localizedMessage ?: "Invalid file"}"
        )
      }
      onComplete(savedCount)
    }
  }

  fun createPresetSupramaxVessel() {
    val preset = Vessel(
      name = "MV PACIFIC HORIZON",
      imoNumber = "9482103",
      callSign = "3WXY",
      flag = "Vietnam",
      lbp = 182.5,
      lightShip = 8450.0,
      dwt = 56800.0,
      stdDensity = 1.025,
      fwdMarkDist = 1.80,
      midMarkDist = 0.00,
      aftMarkDist = 2.40,
      seasonalDrafts = SeasonalLoadLineDrafts(
        tropicalFresh = 12.70,
        fresh = 12.45,
        tropical = 12.45,
        summer = 12.20,
        winter = 11.95,
        wna = 11.90
      ),
      hydrostaticRows = SampleVesselPresets.supramaxHydrostaticRows(),
      cargoHolds = SampleVesselPresets.supramaxCargoHolds(),
    )
    saveVessel(preset)
  }

  fun createPresetMpFortuneVessel(onCreated: (Vessel) -> Unit = {}) {
    val preset = Vessel(
      name = "M.V. MP FORTUNE",
      imoNumber = "9510248",
      callSign = "3WMP",
      flag = "Panama",
      lbp = 171.5,
      lightShip = 6443.0,
      dwt = 34500.0,
      stdDensity = 1.025,
      fwdMarkDist = 1.40,
      midMarkDist = 0.00,
      aftMarkDist = 2.10,
      seasonalDrafts = SeasonalLoadLineDrafts(
        tropicalFresh = 10.36,
        fresh = 10.15,
        tropical = 10.15,
        summer = 9.94,
        winter = 9.73,
        wna = 9.68
      ),
      hydrostaticRows = SampleVesselPresets.mpFortuneHydrostaticRows(),
      cargoHolds = SampleVesselPresets.mpFortuneCargoHolds(),
    )
    saveVessel(preset) { newId ->
      onCreated(preset.copy(id = newId))
    }
  }

  fun deleteVessel(vesselId: String) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.deleteVessel(vesselId)
      _isSaving.value = false
      result.onSuccess {
        _bannerMessage.value = str(language.value, "Đã xóa hồ sơ tàu", "Deleted vessel profile")
      }.onFailure { err ->
        _bannerMessage.value = str(language.value, "Không thể xóa tàu: ${err.localizedMessage ?: "Lỗi"}", "Unable to delete vessel: ${err.localizedMessage ?: "Error"}")
      }
    }
  }

  fun saveSurvey(survey: DraftSurvey, onSaved: (String) -> Unit = {}) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.saveSurvey(survey)
      _isSaving.value = false
      result.onSuccess { id ->
        _bannerMessage.value = str(language.value, "Đã lưu file \"${survey.displayTitle}\"", "Saved \"${survey.displayTitle}\"")
        onSaved(id)
      }.onFailure { err ->
        _bannerMessage.value = str(language.value, "Lỗi lưu hồ sơ: ${err.localizedMessage ?: "Không xác định"}", "Save failed: ${err.localizedMessage ?: "Unknown"}")
      }
    }
  }

  fun deleteSurvey(surveyId: String) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.deleteSurvey(surveyId)
      _isSaving.value = false
      result.onSuccess {
        _bannerMessage.value = str(language.value, "Đã xóa hồ sơ giám định", "Deleted draft survey")
      }.onFailure { err ->
        _bannerMessage.value = str(language.value, "Không thể xóa hồ sơ: ${err.localizedMessage ?: "Lỗi"}", "Unable to delete survey: ${err.localizedMessage ?: "Error"}")
      }
    }
  }

  fun saveMaxLoadCalculation(calc: MaxLoadCalculation, onSaved: (String) -> Unit = {}) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.saveMaxLoadCalculation(calc)
      _isSaving.value = false
      result.onSuccess { id ->
        _bannerMessage.value = str(language.value, "Đã lưu file \"${calc.displayFileName}\"", "Saved \"${calc.displayFileName}\"")
        onSaved(id)
      }.onFailure { err ->
        _bannerMessage.value = str(language.value, "Lỗi lưu bảng tính: ${err.localizedMessage ?: "Không xác định"}", "Save failed: ${err.localizedMessage ?: "Unknown"}")
      }
    }
  }

  fun deleteMaxLoadCalculation(id: String) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.deleteMaxLoadCalculation(id)
      _isSaving.value = false
      result.onSuccess {
        _bannerMessage.value = str(language.value, "Đã xóa bảng tính Max Loadable", "Deleted Max Loadable file")
      }.onFailure { err ->
        _bannerMessage.value = str(language.value, "Không thể xóa: ${err.localizedMessage ?: "Lỗi"}", "Unable to delete: ${err.localizedMessage ?: "Error"}")
      }
    }
  }

  fun saveFolder(folder: SurveyFolder, onSaved: (String) -> Unit = {}) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.saveFolder(folder)
      _isSaving.value = false
      result.onSuccess { id ->
        _bannerMessage.value = str(language.value, "Đã lưu thư mục \"${folder.name.trim()}\"", "Saved folder \"${folder.name.trim()}\"")
        onSaved(id)
      }.onFailure { err ->
        _bannerMessage.value = str(language.value, "Lỗi thư mục: ${err.localizedMessage ?: "Lỗi"}", "Folder error: ${err.localizedMessage ?: "Error"}")
      }
    }
  }

  fun deleteFolder(folderId: String) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.deleteFolder(folderId)
      _isSaving.value = false
      result.onSuccess {
        _bannerMessage.value = str(language.value, "Đã xóa thư mục con (các hồ sơ giữ nguyên)", "Deleted folder (survey files kept)")
      }.onFailure { err ->
        _bannerMessage.value = str(language.value, "Không thể xóa thư mục: ${err.localizedMessage ?: "Lỗi"}", "Unable to delete folder: ${err.localizedMessage ?: "Error"}")
      }
    }
  }

  fun saveTrimmingProject(project: TrimmingProject, onSaved: (String) -> Unit = {}) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.saveTrimmingProject(project)
      _isSaving.value = false
      result.onSuccess { id ->
        _bannerMessage.value = str(language.value, "Đã lưu dự án Trimming \"${project.displayTitle}\"", "Saved Trimming project \"${project.displayTitle}\"")
        onSaved(id)
      }.onFailure { err ->
        _bannerMessage.value = str(language.value, "Lỗi lưu Trimming: ${err.localizedMessage ?: "Lỗi"}", "Trimming save failed: ${err.localizedMessage ?: "Error"}")
      }
    }
  }

  fun deleteTrimmingProject(id: String) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.deleteTrimmingProject(id)
      _isSaving.value = false
      result.onSuccess {
        _bannerMessage.value = str(language.value, "Đã xóa dự án Trimming", "Deleted Trimming project")
      }.onFailure { err ->
        _bannerMessage.value = str(language.value, "Không thể xóa: ${err.localizedMessage ?: "Lỗi"}", "Unable to delete: ${err.localizedMessage ?: "Error"}")
      }
    }
  }

  fun saveVentilationLog(record: VentilationLogRecord, onSaved: (String) -> Unit = {}) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.saveVentilationLog(record)
      _isSaving.value = false
      result.onSuccess { id ->
        _bannerMessage.value = str(
          language.value,
          "Đã lưu bảng thông gió (${record.holdEntries.size} hầm)",
          "Saved ventilation log (${record.holdEntries.size} holds)"
        )
        onSaved(id)
      }.onFailure { err ->
        _bannerMessage.value = str(
          language.value,
          "Lỗi lưu nhật ký: ${err.localizedMessage ?: "Lỗi"}",
          "Failed to save log: ${err.localizedMessage ?: "Error"}"
        )
      }
    }
  }

  fun deleteVentilationLog(id: String) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.deleteVentilationLog(id)
      _isSaving.value = false
      result.onSuccess {
        _bannerMessage.value = str(language.value, "Đã xóa bản ghi thông gió", "Deleted ventilation record")
      }.onFailure { err ->
        _bannerMessage.value = str(
          language.value,
          "Không thể xóa: ${err.localizedMessage ?: "Lỗi"}",
          "Unable to delete: ${err.localizedMessage ?: "Error"}"
        )
      }
    }
  }

  fun saveAverageTable(record: AverageTableRecord, onSaved: (String) -> Unit = {}) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.saveAverageTable(record)
      _isSaving.value = false
      result.onSuccess { id ->
        val label = record.title.ifBlank { trStatic(language.value, "Bảng trung bình", "Average Table") }
        _bannerMessage.value = str(language.value, "Đã lưu \"$label\"", "Saved \"$label\"")
        onSaved(id)
      }.onFailure { err ->
        _bannerMessage.value = str(
          language.value,
          "Lỗi lưu bảng: ${err.localizedMessage ?: "Lỗi"}",
          "Save failed: ${err.localizedMessage ?: "Error"}"
        )
      }
    }
  }

  fun deleteAverageTable(id: String) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.deleteAverageTable(id)
      _isSaving.value = false
      result.onSuccess {
        _bannerMessage.value = str(language.value, "Đã xóa bảng trung bình", "Deleted average table")
      }.onFailure { err ->
        _bannerMessage.value = str(
          language.value,
          "Không thể xóa: ${err.localizedMessage ?: "Lỗi"}",
          "Unable to delete: ${err.localizedMessage ?: "Error"}"
        )
      }
    }
  }

  fun saveBunkerVoyage(plan: BunkerVoyagePlan, onSaved: (String) -> Unit = {}) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.saveBunkerVoyage(plan)
      _isSaving.value = false
      result.onSuccess { id ->
        val label = plan.title.ifBlank { trStatic(language.value, "Bảng tính Bunker", "Bunker Voyage") }
        _bannerMessage.value = str(language.value, "Đã lưu \"$label\"", "Saved \"$label\"")
        onSaved(id)
      }.onFailure { err ->
        _bannerMessage.value = str(
          language.value,
          "Lỗi lưu Bunker: ${err.localizedMessage ?: "Lỗi"}",
          "Save failed: ${err.localizedMessage ?: "Error"}"
        )
      }
    }
  }

  fun deleteBunkerVoyage(id: String) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.deleteBunkerVoyage(id)
      _isSaving.value = false
      result.onSuccess {
        _bannerMessage.value = str(language.value, "Đã xóa chuyến đi Bunker", "Deleted bunker voyage")
      }.onFailure { err ->
        _bannerMessage.value = str(
          language.value,
          "Không thể xóa: ${err.localizedMessage ?: "Lỗi"}",
          "Unable to delete: ${err.localizedMessage ?: "Error"}"
        )
      }
    }
  }

  fun saveAirDraftRun(run: AirDraftSavedRun, onSaved: (String) -> Unit = {}) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.saveAirDraftRun(run)
      _isSaving.value = false
      result.onSuccess { id ->
        val label = run.runLabel.ifBlank { trStatic(language.value, "Lần tính Air Draft", "Air Draft Run") }
        _bannerMessage.value = str(language.value, "Đã lưu \"$label\"", "Saved \"$label\"")
        onSaved(id)
      }.onFailure { err ->
        _bannerMessage.value = str(
          language.value,
          "Lỗi lưu Air Draft: ${err.localizedMessage ?: "Lỗi"}",
          "Save failed: ${err.localizedMessage ?: "Error"}"
        )
      }
    }
  }

  fun deleteAirDraftRun(id: String) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.deleteAirDraftRun(id)
      _isSaving.value = false
      result.onSuccess {
        _bannerMessage.value = str(language.value, "Đã xóa lần tính Air Draft", "Deleted Air Draft run")
      }.onFailure { err ->
        _bannerMessage.value = str(
          language.value,
          "Không thể xóa: ${err.localizedMessage ?: "Lỗi"}",
          "Unable to delete: ${err.localizedMessage ?: "Error"}"
        )
      }
    }
  }

  fun saveAirDraftVesselHeights(config: AirDraftVesselHeights) {
    viewModelScope.launch {
      repository.saveAirDraftVesselHeights(config)
    }
  }

  private fun trStatic(lang: AppLanguage, vi: String, en: String): String =
    str(lang, vi, en)

  private companion object {
    const val TAG = "DraftSurveyVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
