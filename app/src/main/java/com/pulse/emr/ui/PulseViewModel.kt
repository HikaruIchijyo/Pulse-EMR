package com.pulse.emr.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pulse.emr.data.*
import com.pulse.emr.util.BackupManager
import com.pulse.emr.work.BackupScheduler
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PulseViewModel(
    private val repo: Repository,
    private val settings: SettingsStore,
    private val appContext: Context
) : ViewModel() {
    private val _settingsLoaded = MutableStateFlow(false)
    val settingsLoaded = _settingsLoaded.asStateFlow()
    val settingsState = settings.settings.onEach { _settingsLoaded.value = true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())
    val patients = repo.patients.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val recentPatients = repo.recentPatients().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allVisits = repo.allVisits().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val followUps = repo.followUps().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val todayCount = repo.todayVisitCount().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val medicines = repo.medicines().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val symptoms = repo.symptoms().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val diagnoses = repo.diagnoses().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val customScores = repo.customScores().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val driveAccessToken = settingsState.map { it.driveAccessToken }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")
    val driveEmail = settingsState.map { it.driveEmail }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    private val _query = MutableStateFlow("")
    val query = _query.asStateFlow()
    val searchResults = _query.flatMapLatest { repo.searchPatients(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setQuery(q: String) { _query.value = q }

    fun patient(id: Long) = repo.patient(id)
    fun visitsForPatient(id: Long) = repo.visitsForPatient(id)
    fun prescriptionForVisit(visitId: Long) = repo.observePrescriptionForVisit(visitId)

    fun savePatient(p: Patient, onDone: (Long) -> Unit = {}) = viewModelScope.launch { onDone(repo.savePatient(p)) }
    fun deletePatient(p: Patient) = viewModelScope.launch { repo.deletePatient(p) }

    fun saveVisit(v: Visit, onDone: (Long) -> Unit = {}) = viewModelScope.launch { onDone(repo.saveVisit(v)) }
    suspend fun getVisit(id: Long) = repo.getVisit(id)
    suspend fun getPatient(id: Long) = repo.getPatient(id)

    fun ensurePrescription(visitId: Long, patientId: Long, onDone: (Prescription) -> Unit = {}) = viewModelScope.launch {
        onDone(repo.ensurePrescription(visitId, patientId))
    }
    fun observePrescription(prescriptionId: Long) = repo.observePrescriptionWithItems(prescriptionId)

    fun saveRxItem(item: RxItem) = viewModelScope.launch { repo.saveRxItem(item) }
    fun deleteRxItem(item: RxItem) = viewModelScope.launch { repo.deleteRxItem(item) }
    fun updatePrescription(p: Prescription) = viewModelScope.launch { repo.updatePrescription(p) }

    fun saveMedicine(m: MedicineTemplate) = viewModelScope.launch { repo.saveMedicine(m) }
    fun deleteMedicine(m: MedicineTemplate) = viewModelScope.launch { repo.deleteMedicine(m) }

    fun saveSymptom(name: String, category: String = "General") = viewModelScope.launch {
        repo.saveSymptom(name, category)
    }
    fun deleteSymptom(s: SymptomTemplate) = viewModelScope.launch { repo.deleteSymptom(s) }

    fun saveDiagnosis(name: String, category: String = "General") = viewModelScope.launch {
        repo.saveDiagnosis(name, category)
    }
    fun deleteDiagnosis(d: DiagnosisTemplate) = viewModelScope.launch { repo.deleteDiagnosis(d) }

    fun saveCustomScore(score: CustomScore, onDone: (Boolean) -> Unit = {}) = viewModelScope.launch {
        runCatching { repo.saveCustomScore(score) }
            .onSuccess { onDone(true) }
            .onFailure { onDone(false) }
    }
    fun deleteCustomScore(score: CustomScore) = viewModelScope.launch { repo.deleteCustomScore(score) }

    fun setTheme(mode: ThemeMode) = viewModelScope.launch { settings.setTheme(mode) }
    fun setAccent(accent: Accent) = viewModelScope.launch { settings.setAccent(accent) }
    fun setLetterhead(l: Letterhead) = viewModelScope.launch { settings.setLetterhead(l) }
    fun saveProfile(p: DoctorProfile) = viewModelScope.launch { settings.saveProfile(p) }
    fun setFilledNav(enabled: Boolean) = viewModelScope.launch { settings.setFilledNav(enabled) }
    fun setUiStyle(style: UiStyle) = viewModelScope.launch { settings.setUiStyle(style) }
    fun setGlassCards(enabled: Boolean) = viewModelScope.launch { settings.setGlassCards(enabled) }

    // ---- Backup ----

    fun setBackupFolder(uri: Uri, name: String) = viewModelScope.launch {
        settings.setBackupFolder(uri.toString(), name)
        rescheduleBackup()
    }

    fun setAutoBackup(enabled: Boolean) = viewModelScope.launch {
        settings.setAutoBackup(enabled)
        rescheduleBackup()
    }

    fun setBackupFrequency(freq: BackupFrequency) = viewModelScope.launch {
        settings.setBackupFrequency(freq)
        rescheduleBackup()
    }
    fun setBackupEncrypted(enabled: Boolean) = viewModelScope.launch { settings.setBackupEncrypted(enabled) }
    fun setBackupKeepCount(count: Int) = viewModelScope.launch { settings.setBackupKeepCount(count) }
    fun setAppLockEnabled(enabled: Boolean) = viewModelScope.launch { settings.setAppLockEnabled(enabled) }
    fun setScoreEnabled(key: String, enabled: Boolean) = viewModelScope.launch { settings.setScoreEnabled(key, enabled) }
    fun setBackupDefaultAction(action: BackupAction) = viewModelScope.launch { settings.setBackupDefaultAction(action) }
    fun setOnboardingDone(enabled: Boolean) = viewModelScope.launch { settings.setOnboardingDone(enabled) }
    fun setDriveAccessToken(token: String) = viewModelScope.launch { settings.setDriveAccessToken(token) }
    fun setDriveEmail(email: String) = viewModelScope.launch { settings.setDriveEmail(email) }
    fun completeOnboarding(profile: DoctorProfile) = viewModelScope.launch {
        settings.saveProfile(profile)
        settings.setOnboardingDone(true)
    }
    fun refreshBackupInfo() = viewModelScope.launch {
        val s = settings.settings.first()
        val uri = runCatching { Uri.parse(s.backupFolderUri) }.getOrNull() ?: return@launch
        val info = BackupManager.getBackupInfo(appContext, uri)
        settings.setBackupCount(info.count)
        if (info.lastModified > 0L) settings.setLastBackup(info.lastModified)
    }

    private suspend fun rescheduleBackup() {
        val s = settings.settings.first()
        BackupScheduler.apply(appContext, s.autoBackup, s.backupFrequency)
    }

    fun backupNow(onResult: (BackupManager.Result) -> Unit) = viewModelScope.launch {
        val s = settings.settings.first()
        if (s.backupFolderUri.isBlank()) {
            onResult(BackupManager.Result(false, "Choose a backup folder first."))
            return@launch
        }
        val uri = runCatching { Uri.parse(s.backupFolderUri) }.getOrNull()
        if (uri == null) {
            onResult(BackupManager.Result(false, "Backup folder is invalid. Pick it again."))
            return@launch
        }
        onResult(BackupManager.backupNow(appContext, uri, settings, BackupManager.BackupSource.MANUAL))
    }

    fun restoreBackup(uri: Uri, onResult: (BackupManager.Result) -> Unit) = viewModelScope.launch {
        val r = BackupManager.restore(appContext, uri)
        if (r.ok) settings.setLastRestore(System.currentTimeMillis())
        onResult(r)
    }

    fun mergeBackup(uri: Uri, onResult: (BackupManager.Result) -> Unit) = viewModelScope.launch {
        val r = BackupManager.mergeIntoCurrent(appContext, uri, repo)
        if (r.ok) settings.setLastRestore(System.currentTimeMillis())
        onResult(r)
    }

    fun deleteAllData(onDone: (BackupManager.Result) -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            repo.clearAllClinicalData()
            // Clear generated PDF cache only; do NOT touch backups (SAF/Drive/local backup folders).
            appContext.cacheDir.listFiles()?.forEach { runCatching { it.deleteRecursively() } }
            BackupManager.Result(true, "All app data deleted. Backups were not touched.")
        }.onSuccess { withContext(Dispatchers.Main) { onDone(it) } }
         .onFailure { withContext(Dispatchers.Main) { onDone(BackupManager.Result(false, "Delete failed: ${it.message}")) } }
    }

    fun syncWithFolder(onDone: (BackupManager.Result) -> Unit) = viewModelScope.launch {
        val s = settings.settings.first()
        if (s.backupFolderUri.isBlank()) {
            onDone(BackupManager.Result(false, "Choose a backup folder first (you can pick Google Drive)."))
            return@launch
        }
        val uri = runCatching { Uri.parse(s.backupFolderUri) }.getOrNull()
        if (uri == null) {
            onDone(BackupManager.Result(false, "Backup folder is invalid. Pick it again."))
            return@launch
        }
        onDone(BackupManager.syncWithFolder(appContext, uri, settings, repo))
    }

    private suspend fun freshDriveToken(fallback: String? = null): String? {
        val refreshed = withContext(Dispatchers.IO) {
            val acct = com.google.android.gms.auth.api.signin.GoogleSignIn.getLastSignedInAccount(appContext)
            if (acct?.account != null) {
                runCatching {
                    com.google.android.gms.auth.GoogleAuthUtil.getToken(
                        appContext, acct.account!!, "oauth2:https://www.googleapis.com/auth/drive.file"
                    )
                }.getOrNull()
            } else null
        }
        val token = (refreshed ?: fallback ?: settings.settings.first().driveAccessToken).trim()
        if (token.isNotBlank()) settings.setDriveAccessToken(token)
        return token.takeIf { it.isNotBlank() }
    }

    fun syncToDrive(tokenOverride: String? = null, onResult: (BackupManager.Result) -> Unit) = viewModelScope.launch {
        val token = freshDriveToken(tokenOverride)
        if (token == null) { onResult(BackupManager.Result(false, "Sign in with Google first.")); return@launch }
        val r = BackupManager.syncToDrive(appContext, token, settings)
        if (!r.ok && r.message.contains("401")) {
            val retry = freshDriveToken(null)
            if (retry != null && retry != token) { val rr = BackupManager.syncToDrive(appContext, retry, settings); if (rr.ok) settings.setLastDriveSync(System.currentTimeMillis()); onResult(rr); return@launch }
        }
        if (r.ok) settings.setLastDriveSync(System.currentTimeMillis())
        onResult(r)
    }

    fun syncFromDrive(tokenOverride: String? = null, onResult: (BackupManager.Result) -> Unit) = viewModelScope.launch {
        val token = freshDriveToken(tokenOverride)
        if (token == null) { onResult(BackupManager.Result(false, "Sign in with Google first.")); return@launch }
        val r = BackupManager.syncFromDrive(appContext, token, repo)
        if (!r.ok && r.message.contains("401")) {
            val retry = freshDriveToken(null)
            if (retry != null && retry != token) { val rr = BackupManager.syncFromDrive(appContext, retry, repo); if (rr.ok) settings.setLastDriveSync(System.currentTimeMillis()); onResult(rr); return@launch }
        }
        if (r.ok) settings.setLastDriveSync(System.currentTimeMillis())
        onResult(r)
    }

    fun syncNow(tokenOverride: String? = null, onResult: (BackupManager.Result) -> Unit) = viewModelScope.launch {
        val token = freshDriveToken(tokenOverride)
        if (token == null) { onResult(BackupManager.Result(false, "Sign in with Google first (Backup & Google Drive sync).")); return@launch }
        val r = BackupManager.syncNow(appContext, token, settings, repo)
        if (!r.ok && r.message.contains("401")) {
            val retry = freshDriveToken(null)
            if (retry != null && retry != token) { val rr = BackupManager.syncNow(appContext, retry, settings, repo); if (rr.ok) settings.setLastDriveSync(System.currentTimeMillis()); onResult(rr); return@launch }
        }
        if (r.ok) settings.setLastDriveSync(System.currentTimeMillis())
        onResult(r)
    }

    companion object {
        fun factory(repo: Repository, settings: SettingsStore, context: Context) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                PulseViewModel(repo, settings, context.applicationContext) as T
        }
    }
}
