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

    data class MergeResult(val patientsAdded:Int=0, val visitsAdded:Int=0, val prescriptionsAdded:Int=0, val rxAdded:Int=0)

    /**
     * Merge records from a backup SQLite DB into the current DB. Existing rows are kept.
     * Matching is conservative (by natural keys) to avoid duplicates.
     */
    suspend fun mergeFromBackupDb(src: android.database.sqlite.SQLiteDatabase): MergeResult {
        fun android.database.Cursor.str(col:String): String = getString(getColumnIndexOrThrow(col)) ?: ""
        fun android.database.Cursor.l(col:String): Long = getLong(getColumnIndexOrThrow(col))
        fun android.database.Cursor.lNull(col:String): Long? = if (isNull(getColumnIndexOrThrow(col))) null else getLong(getColumnIndexOrThrow(col))
        fun android.database.Cursor.i(col:String): Int = getInt(getColumnIndexOrThrow(col))
        var pa=0; var va=0; var pra=0; var ra=0

        val patientMap = mutableMapOf<Long, Long>() // oldId -> newId
        src.rawQuery("SELECT * FROM patients", null).use { c ->
            while (c.moveToNext()) {
                val oldId = c.l("id")
                val pid = c.str("patientId"); val name=c.str("name"); val phone=c.str("phone"); val dobAge=c.str("age")
                val match = dbQueryLong("SELECT id FROM patients WHERE patientId = ? LIMIT 1", arrayOf(pid))
                    ?: dbQueryLong("SELECT id FROM patients WHERE name = ? AND phone = ? AND age = ? LIMIT 1", arrayOf(name, phone, dobAge))
                if (match != null) { patientMap[oldId] = match; continue }
                val newId = db.patients().insert(Patient(
                    patientId = pid.ifBlank { nextPatientId() }, name=name, fatherName=c.str("fatherName"), age=dobAge,
                    gender=c.str("gender"), phone=phone, address=c.str("address"), bloodGroup=c.str("bloodGroup"),
                    allergies=c.str("allergies"), conditions=c.str("conditions"), notes=c.str("notes"),
                    createdAt=c.l("createdAt"), updatedAt=c.l("updatedAt")
                ))
                patientMap[oldId]=newId; pa++
            }
        }

        val visitMap = mutableMapOf<Long, Long>()
        src.rawQuery("SELECT * FROM visits", null).use { c ->
            while (c.moveToNext()) {
                val oldId = c.l("id"); val oldPatient = c.l("patientIdFk")
                val newPatient = patientMap[oldPatient] ?: continue
                val visitDate = c.l("visitDate"); val visitNum=c.i("visitNumber")
                val match = dbQueryLong("SELECT id FROM visits WHERE patientIdFk = ? AND visitDate = ? AND visitNumber = ? LIMIT 1", arrayOf(newPatient.toString(), visitDate.toString(), visitNum.toString()))
                if (match != null) { visitMap[oldId]=match; continue }
                val newId = db.visits().insert(Visit(
                    patientIdFk=newPatient, visitNumber=visitNum, visitDate=visitDate, bp=c.str("bp"), pulse=c.str("pulse"),
                    temperature=c.str("temperature"), rr=c.str("rr"), weight=c.str("weight"), spo2=c.str("spo2"),
                    presentingComplaints=c.str("presentingComplaints"), history=c.str("history"), findings=c.str("findings"),
                    provisionalDiagnosis=c.str("provisionalDiagnosis"), investigations=c.str("investigations"),
                    treatmentPlan=c.str("treatmentPlan"), advice=c.str("advice"), clinicalScores=c.str("clinicalScores"),
                    followUpDate=c.lNull("followUpDate"), followUpStatus=c.str("followUpStatus").ifBlank { "none" }
                ))
                visitMap[oldId]=newId; va++
            }
        }

        val presMap = mutableMapOf<Long, Long>()
        src.rawQuery("SELECT * FROM prescriptions", null).use { c ->
            while (c.moveToNext()) {
                val oldId=c.l("id"); val oldVisit=c.l("visitId"); val oldPatient=c.l("patientIdFk")
                val newVisit = visitMap[oldVisit] ?: continue
                val newPatient = patientMap[oldPatient] ?: continue
                val ref=c.str("refNo")
                val match = dbQueryLong("SELECT id FROM prescriptions WHERE refNo = ? LIMIT 1", arrayOf(ref))
                    ?: dbQueryLong("SELECT id FROM prescriptions WHERE visitId = ? LIMIT 1", arrayOf(newVisit.toString()))
                if (match != null) { presMap[oldId]=match; continue }
                val newId = db.prescriptions().insert(Prescription(
                    visitId=newVisit, patientIdFk=newPatient, refNo=ref.ifBlank { "RX-MERGED-$oldId" }, createdAt=c.l("createdAt"), refill=c.str("refill").ifBlank{"0"}, notes=c.str("notes")
                ))
                presMap[oldId]=newId; pra++
            }
        }

        src.rawQuery("SELECT * FROM rx_items", null).use { c ->
            while (c.moveToNext()) {
                val oldPres=c.l("prescriptionId")
                val newPres = presMap[oldPres] ?: continue
                val name=c.str("name"); val dose=c.str("dose"); val freq=c.str("frequency"); val dur=c.str("duration"); val route=c.str("route")
                val exists = dbQueryLong("SELECT id FROM rx_items WHERE prescriptionId=? AND name=? AND dose=? AND frequency=? AND duration=? AND route=? LIMIT 1",
                    arrayOf(newPres.toString(), name, dose, freq, dur, route)) != null
                if (exists) continue
                db.rx().insert(RxItem(
                    prescriptionId=newPres, dosageForm=c.str("dosageForm"), name=name, strength=c.str("strength"), dose=dose, route=route,
                    frequency=freq, duration=dur, instruction=c.str("instruction"), fluid = runCatching { c.str("fluid") }.getOrDefault("")
                ))
                ra++
            }
        }
        return MergeResult(pa,va,pra,ra)
    }

    private fun dbQueryLong(sql: String, args: Array<String>): Long? {
        val c = db.openHelper.readableDatabase.query(sql, args)
        c.use { return if (it.moveToFirst()) it.getLong(0) else null }
    }
}
