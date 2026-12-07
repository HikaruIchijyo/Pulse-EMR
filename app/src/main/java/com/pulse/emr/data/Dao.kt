package com.pulse.emr.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PatientDao {
    @Query("SELECT * FROM patients ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<Patient>>

    @Query("SELECT * FROM patients WHERE name LIKE '%' || :q || '%' OR phone LIKE '%' || :q || '%' OR patientId LIKE '%' || :q || '%' ORDER BY updatedAt DESC")
    fun search(q: String): Flow<List<Patient>>

    @Query("SELECT * FROM patients WHERE id = :id")
    fun observe(id: Long): Flow<Patient?>

    @Query("SELECT * FROM patients WHERE id = :id")
    suspend fun get(id: Long): Patient?

    @Insert suspend fun insert(p: Patient): Long
    @Update suspend fun update(p: Patient)
    @Delete suspend fun delete(p: Patient)

    @Query("SELECT COUNT(*) FROM patients")
    suspend fun count(): Int

    @Query("SELECT * FROM patients ORDER BY updatedAt DESC LIMIT :limit")
    fun recent(limit: Int): Flow<List<Patient>>
}

@Dao
interface VisitDao {
    @Transaction
    @Query("SELECT * FROM visits ORDER BY visitDate DESC")
    fun observeAllWithPatient(): Flow<List<VisitWithPatient>>

    @Transaction
    @Query("SELECT * FROM visits WHERE patientIdFk = :patientId ORDER BY visitDate DESC")
    fun observeForPatient(patientId: Long): Flow<List<VisitWithPatient>>

    @Query("SELECT * FROM visits WHERE id = :id")
    suspend fun get(id: Long): Visit?

    @Query("SELECT COUNT(*) FROM visits WHERE patientIdFk = :patientId")
    suspend fun countForPatient(patientId: Long): Int

    @Insert suspend fun insert(v: Visit): Long
    @Update suspend fun update(v: Visit)
    @Delete suspend fun delete(v: Visit)

    @Query("SELECT * FROM visits WHERE followUpDate IS NOT NULL AND followUpStatus != 'done' ORDER BY followUpDate ASC")
    fun observeFollowUps(): Flow<List<Visit>>

    @Query("SELECT COUNT(*) FROM visits WHERE date(visitDate/1000,'unixepoch','localtime') = date('now','localtime')")
    fun observeTodayCount(): Flow<Int>
}

@Dao
interface PrescriptionDao {
    @Insert suspend fun insert(p: Prescription): Long
    @Update suspend fun update(p: Prescription)
    @Query("SELECT * FROM prescriptions WHERE visitId = :visitId LIMIT 1")
    suspend fun forVisit(visitId: Long): Prescription?

    @Query("SELECT * FROM prescriptions WHERE id = :id")
    suspend fun get(id: Long): Prescription?

    @Transaction
    @Query("SELECT * FROM prescriptions WHERE id = :id")
    fun observeWithItems(id: Long): Flow<PrescriptionWithItems?>

    @Transaction
    @Query("SELECT * FROM prescriptions WHERE visitId = :visitId LIMIT 1")
    fun observeForVisitWithItems(visitId: Long): Flow<PrescriptionWithItems?>

    @Query("SELECT COUNT(*) FROM prescriptions")
    suspend fun count(): Int
}

@Dao
interface RxDao {
    @Insert suspend fun insert(item: RxItem): Long
    @Insert suspend fun insertAll(items: List<RxItem>)
    @Update suspend fun update(item: RxItem)
    @Delete suspend fun delete(item: RxItem)
    @Query("DELETE FROM rx_items WHERE prescriptionId = :prescriptionId")
    suspend fun deleteForPrescription(prescriptionId: Long)
    @Query("SELECT * FROM rx_items WHERE prescriptionId = :prescriptionId")
    suspend fun forPrescription(prescriptionId: Long): List<RxItem>
}

@Dao
interface MedicineDao {
    @Query("SELECT * FROM medicine_templates ORDER BY name ASC")
    fun observeAll(): Flow<List<MedicineTemplate>>

    @Query("SELECT * FROM medicine_templates")
    suspend fun all(): List<MedicineTemplate>

    @Query("SELECT * FROM medicine_templates WHERE name = :name LIMIT 1")
    suspend fun byName(name: String): MedicineTemplate?

    @Query("SELECT COUNT(*) FROM medicine_templates")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(m: MedicineTemplate): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<MedicineTemplate>)

    @Update suspend fun update(m: MedicineTemplate)
    @Delete suspend fun delete(m: MedicineTemplate)
}

@Dao
interface SymptomDao {
    @Query("SELECT * FROM symptom_templates ORDER BY name ASC")
    fun observeAll(): Flow<List<SymptomTemplate>>

    @Query("SELECT * FROM symptom_templates")
    suspend fun all(): List<SymptomTemplate>

    @Query("SELECT * FROM symptom_templates WHERE name = :name LIMIT 1")
    suspend fun byName(name: String): SymptomTemplate?

    @Query("SELECT COUNT(*) FROM symptom_templates")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(s: SymptomTemplate): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(list: List<SymptomTemplate>)

    @Delete suspend fun delete(s: SymptomTemplate)
}

@Dao
interface DiagnosisDao {
    @Query("SELECT * FROM diagnosis_templates ORDER BY name ASC")
    fun observeAll(): Flow<List<DiagnosisTemplate>>

    @Query("SELECT * FROM diagnosis_templates")
    suspend fun all(): List<DiagnosisTemplate>

    @Query("SELECT * FROM diagnosis_templates WHERE name = :name LIMIT 1")
    suspend fun byName(name: String): DiagnosisTemplate?

    @Query("SELECT COUNT(*) FROM diagnosis_templates")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(d: DiagnosisTemplate): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(list: List<DiagnosisTemplate>)

    @Delete suspend fun delete(d: DiagnosisTemplate)
}

@Dao
interface CustomScoreDao {
    @Query("SELECT * FROM custom_scores ORDER BY title ASC")
    fun observeAll(): Flow<List<CustomScore>>

    @Query("SELECT * FROM custom_scores")
    suspend fun all(): List<CustomScore>

    @Query("SELECT * FROM custom_scores WHERE key = :key LIMIT 1")
    suspend fun byKey(key: String): CustomScore?

    @Query("SELECT COUNT(*) FROM custom_scores")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(s: CustomScore): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<CustomScore>)

    @Update suspend fun update(s: CustomScore)

    @Delete suspend fun delete(s: CustomScore)
}
