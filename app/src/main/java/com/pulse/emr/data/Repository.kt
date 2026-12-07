package com.pulse.emr.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class Repository(private val db: AppDatabase) {
    suspend fun clearAllClinicalData() {
        db.clearAllTables()
    }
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
    fun symptoms(): Flow<List<SymptomTemplate>> = db.symptoms().observeAll()
    fun diagnoses(): Flow<List<DiagnosisTemplate>> = db.diagnoses().observeAll()
    fun customScores(): Flow<List<CustomScore>> = db.customScores().observeAll()

    /** Upserts by name, so the same medicine typed twice never duplicates. */
    suspend fun saveMedicine(m: MedicineTemplate): Long {
        val name = m.name.trim()
        if (name.isBlank()) return m.id
        val existing = if (m.id == 0L) db.medicines().byName(name) else null
        return when {
            m.id != 0L -> { db.medicines().update(m); m.id }
            existing != null -> {
                db.medicines().update(
                    existing.copy(
                        dosageForm = m.dosageForm.ifBlank { existing.dosageForm },
                        generic = m.generic.ifBlank { existing.generic },
                        strength = m.strength.ifBlank { existing.strength },
                        defaultDose = m.defaultDose.ifBlank { existing.defaultDose },
                        defaultRoute = m.defaultRoute.ifBlank { existing.defaultRoute },
                        defaultFrequency = m.defaultFrequency.ifBlank { existing.defaultFrequency },
                        defaultDuration = m.defaultDuration.ifBlank { existing.defaultDuration },
                        defaultInstruction = m.defaultInstruction.ifBlank { existing.defaultInstruction }
                    )
                )
                existing.id
            }
            else -> db.medicines().insert(m.copy(name = name))
        }
    }
    suspend fun deleteMedicine(m: MedicineTemplate) = db.medicines().delete(m)

    suspend fun saveSymptom(name: String, category: String = "General") {
        val n = name.trim()
        if (n.isBlank()) return
        if (db.symptoms().byName(n) == null) db.symptoms().insert(SymptomTemplate(name = n, category = category))
    }
    suspend fun deleteSymptom(s: SymptomTemplate) = db.symptoms().delete(s)

    suspend fun saveDiagnosis(name: String, category: String = "General") {
        val n = name.trim()
        if (n.isBlank()) return
        if (db.diagnoses().byName(n) == null) db.diagnoses().insert(DiagnosisTemplate(name = n, category = category))
    }
    suspend fun deleteDiagnosis(d: DiagnosisTemplate) = db.diagnoses().delete(d)

    suspend fun saveCustomScore(s: CustomScore) {
        val existing = db.customScores().byKey(s.key)
        if (existing != null && s.id == 0L) db.customScores().update(s.copy(id = existing.id, createdAt = existing.createdAt))
        else db.customScores().insert(s)
    }
    suspend fun deleteCustomScore(s: CustomScore) = db.customScores().delete(s)

    /**
     * Seeds starter libraries. On a fresh/empty database inserts everything.
     * On existing databases adds only missing starter entries (matched by name/key)
     * so new bundled medicines/symptoms appear after app updates without
     * overwriting or duplicating user-customized entries.
     */
    suspend fun seedStarterData() {
        if (db.medicines().count() == 0) {
            db.medicines().insertAll(SeedData.medicines)
        } else {
            val existing = db.medicines().all().map { it.name.trim().lowercase() }.toHashSet()
            SeedData.medicines.filter { it.name.trim().lowercase() !in existing }
                .forEach { db.medicines().insert(it) }
        }
        if (db.symptoms().count() == 0) {
            db.symptoms().insertAll(SeedData.symptoms)
        } else {
            val existing = db.symptoms().all().map { it.name.trim().lowercase() }.toHashSet()
            SeedData.symptoms.filter { it.name.trim().lowercase() !in existing }
                .forEach { db.symptoms().insert(it) }
        }
        if (db.diagnoses().count() == 0) {
            db.diagnoses().insertAll(SeedData.diagnoses)
        } else {
            val existing = db.diagnoses().all().map { it.name.trim().lowercase() }.toHashSet()
            SeedData.diagnoses.filter { it.name.trim().lowercase() !in existing }
                .forEach { db.diagnoses().insert(it) }
        }
    }

    suspend fun nextPatientId(): String {
        val n = db.patients().count() + 1
        return "P-" + n.toString().padStart(4, '0')
    }

    data class MergeResult(
        val patientsAdded: Int = 0,
        val visitsAdded: Int = 0,
        val prescriptionsAdded: Int = 0,
        val rxAdded: Int = 0,
        val medicinesAdded: Int = 0,
        val symptomsAdded: Int = 0,
        val diagnosesAdded: Int = 0,
        val customScoresAdded: Int = 0
    )

    /**
     * Merge records from a backup SQLite DB into the current DB. Existing rows are kept.
     * Matching is conservative (by natural keys) to avoid duplicates.
     */
    suspend fun mergeFromBackupDb(src: android.database.sqlite.SQLiteDatabase): MergeResult {
        fun android.database.Cursor.str(col:String): String = getString(getColumnIndexOrThrow(col)) ?: ""
        fun android.database.Cursor.l(col:String): Long = getLong(getColumnIndexOrThrow(col))
        fun android.database.Cursor.lNull(col:String): Long? = if (isNull(getColumnIndexOrThrow(col))) null else getLong(getColumnIndexOrThrow(col))
        fun android.database.Cursor.i(col:String): Int = getInt(getColumnIndexOrThrow(col))
        var pa=0; var va=0; var pra=0; var ra=0; var ma=0; var sa=0; var da=0; var ca=0

        fun hasTable(t: String): Boolean = src.rawQuery(
            "SELECT name FROM sqlite_master WHERE type='table' AND name = ?", arrayOf(t)
        ).use { it.moveToFirst() }
        fun hasColumn(t: String, col: String): Boolean = src.rawQuery("PRAGMA table_info($t)", null).use { c ->
            val nameIdx = c.getColumnIndexOrThrow("name")
            var found = false
            while (c.moveToNext()) if (c.getString(nameIdx) == col) found = true
            found
        }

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

        if (hasTable("medicine_templates")) {
            val genericCol = hasColumn("medicine_templates", "generic")
            src.rawQuery("SELECT * FROM medicine_templates", null).use { c ->
                while (c.moveToNext()) {
                    val name = c.str("name").trim()
                    if (name.isBlank()) continue
                    val generic = if (genericCol) c.str("generic") else ""
                    val existing = db.medicines().byName(name)
                    if (existing != null) {
                        if (existing.generic.isBlank() && generic.isNotBlank()) {
                            db.medicines().update(existing.copy(generic = generic))
                        }
                        continue
                    }
                    db.medicines().insert(MedicineTemplate(
                        dosageForm = c.str("dosageForm").ifBlank { "Tab" },
                        name = name,
                        generic = generic,
                        strength = c.str("strength"),
                        defaultDose = c.str("defaultDose"),
                        defaultRoute = c.str("defaultRoute").ifBlank { "oral" },
                        defaultFrequency = c.str("defaultFrequency"),
                        defaultDuration = c.str("defaultDuration"),
                        defaultInstruction = c.str("defaultInstruction")
                    ))
                    ma++
                }
            }
        }

        if (hasTable("symptom_templates")) {
            src.rawQuery("SELECT * FROM symptom_templates", null).use { c ->
                while (c.moveToNext()) {
                    val name = c.str("name").trim()
                    if (name.isBlank() || db.symptoms().byName(name) != null) continue
                    db.symptoms().insert(SymptomTemplate(
                        name = name,
                        category = c.str("category").ifBlank { "General" },
                        builtIn = c.i("builtIn") != 0,
                        createdAt = c.l("createdAt")
                    ))
                    sa++
                }
            }
        }

        if (hasTable("diagnosis_templates")) {
            src.rawQuery("SELECT * FROM diagnosis_templates", null).use { c ->
                while (c.moveToNext()) {
                    val name = c.str("name").trim()
                    if (name.isBlank() || db.diagnoses().byName(name) != null) continue
                    db.diagnoses().insert(DiagnosisTemplate(
                        name = name,
                        category = c.str("category").ifBlank { "General" },
                        builtIn = c.i("builtIn") != 0,
                        createdAt = c.l("createdAt")
                    ))
                    da++
                }
            }
        }

        if (hasTable("custom_scores")) {
            src.rawQuery("SELECT * FROM custom_scores", null).use { c ->
                while (c.moveToNext()) {
                    val key = c.str("key").trim()
                    if (key.isBlank() || db.customScores().byKey(key) != null) continue
                    db.customScores().insert(CustomScore(
                        key = key,
                        title = c.str("title"),
                        subtitle = c.str("subtitle"),
                        criteriaJson = c.str("criteriaJson"),
                        bandsJson = c.str("bandsJson"),
                        createdAt = c.l("createdAt")
                    ))
                    ca++
                }
            }
        }
        return MergeResult(pa,va,pra,ra,ma,sa,da,ca)
    }

    private fun dbQueryLong(sql: String, args: Array<String>): Long? {
        val c = db.openHelper.readableDatabase.query(sql, args)
        c.use { return if (it.moveToFirst()) it.getLong(0) else null }
    }
}
