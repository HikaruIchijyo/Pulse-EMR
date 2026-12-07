package com.pulse.emr.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class Repository(private val db: AppDatabase) {
    val patients: Flow<List<Patient>> = db.patients().observeAll()
    fun searchPatients(q: String): Flow<List<Patient>> = if (q.isBlank()) db.patients().observeAll() else db.patients().search(q)
    fun patient(id: Long): Flow<Patient?> = db.patients().observe(id)
    fun recentPatients(limit: Int = 5): Flow<List<Patient>> = db.patients().recent(limit)

    suspend fun savePatient(p: Patient): Long {
        return if (p.id == 0L) {
            val count = db.patients().count() + 1
            val pid = p.patientId.ifBlank { "P-" + count.toString().padStart(4, '0') }
            db.patients().insert(p.copy(patientId = pid, updatedAt = System.currentTimeMillis()))
        } else {
            db.patients().update(p.copy(updatedAt = System.currentTimeMillis()))
            p.id
        }
    }
    suspend fun deletePatient(p: Patient) = db.patients().delete(p)
    suspend fun getPatient(id: Long) = db.patients().get(id)

    fun visitsForPatient(patientId: Long): Flow<List<VisitWithPatient>> = db.visits().observeForPatient(patientId)
    fun allVisits(): Flow<List<VisitWithPatient>> = db.visits().observeAllWithPatient()
    fun followUps(): Flow<List<Visit>> = db.visits().observeFollowUps()
    fun todayVisitCount(): Flow<Int> = db.visits().observeTodayCount()

    suspend fun saveVisit(v: Visit): Long {
        return if (v.id == 0L) {
            val n = db.visits().countForPatient(v.patientIdFk) + 1
            db.visits().insert(v.copy(visitNumber = n))
        } else { db.visits().update(v); v.id }
    }
    suspend fun getVisit(id: Long) = db.visits().get(id)

    suspend fun ensurePrescription(visitId: Long, patientId: Long): Prescription {
        val existing = db.prescriptions().forVisit(visitId)
        if (existing != null) return existing
        val count = db.prescriptions().count() + 1
        val ref = "RX-" + SimpleDateFormat("yyyyMM", Locale.US).format(Date()) + "-" + count.toString().padStart(4, '0')
        val p = Prescription(visitId = visitId, patientIdFk = patientId, refNo = ref)
        val id = db.prescriptions().insert(p)
        return p.copy(id = id)
    }

    suspend fun getPrescriptionForVisit(visitId: Long) = db.prescriptions().forVisit(visitId)
    fun observePrescriptionWithItems(prescriptionId: Long) = db.prescriptions().observeWithItems(prescriptionId)
    fun observePrescriptionForVisit(visitId: Long) = db.prescriptions().observeForVisitWithItems(visitId)
    suspend fun getRxItems(prescriptionId: Long) = db.rx().forPrescription(prescriptionId)
    suspend fun saveRxItem(item: RxItem): Long = if (item.id == 0L) db.rx().insert(item) else { db.rx().update(item); item.id }
    suspend fun deleteRxItem(item: RxItem) = db.rx().delete(item)
    suspend fun updatePrescription(p: Prescription) = db.prescriptions().update(p)

    fun medicines(): Flow<List<MedicineTemplate>> = db.medicines().observeAll()
    suspend fun saveMedicine(m: MedicineTemplate) = db.medicines().insert(m)
    suspend fun deleteMedicine(m: MedicineTemplate) = db.medicines().delete(m)

    suspend fun nextPatientId(): String {
        val n = db.patients().count() + 1
        return "P-" + n.toString().padStart(4, '0')
    }
}
