package com.pulse.emr.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pulse.emr.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class PulseViewModel(private val repo: Repository, private val settings: SettingsStore) : ViewModel() {
    val settingsState = settings.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())
    val patients = repo.patients.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val recentPatients = repo.recentPatients().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allVisits = repo.allVisits().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val followUps = repo.followUps().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val todayCount = repo.todayVisitCount().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val medicines = repo.medicines().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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

    fun setTheme(mode: ThemeMode) = viewModelScope.launch { settings.setTheme(mode) }
    fun setAccent(accent: Accent) = viewModelScope.launch { settings.setAccent(accent) }
    fun setLetterhead(l: Letterhead) = viewModelScope.launch { settings.setLetterhead(l) }
    fun saveProfile(p: DoctorProfile) = viewModelScope.launch { settings.saveProfile(p) }

    fun setFilledNav(enabled: Boolean) = viewModelScope.launch { settings.setFilledNav(enabled) }

    companion object {
        fun factory(repo: Repository, settings: SettingsStore) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = PulseViewModel(repo, settings) as T
        }
    }
}
