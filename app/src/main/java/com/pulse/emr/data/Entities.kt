package com.pulse.emr.data

import androidx.room.*

@Entity(tableName = "patients")
data class Patient(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val patientId: String, // human readable e.g. P-0001
    val name: String,
    val fatherName: String = "", // S/o D/o W/o
    val age: String = "",
    val gender: String = "",
    val phone: String = "",
    val address: String = "",
    val bloodGroup: String = "",
    val allergies: String = "",
    val conditions: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "visits",
    foreignKeys = [ForeignKey(entity = Patient::class, parentColumns = ["id"], childColumns = ["patientIdFk"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("patientIdFk")]
)
data class Visit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val patientIdFk: Long,
    val visitNumber: Int = 1,
    val visitDate: Long = System.currentTimeMillis(),
    val bp: String = "",
    val pulse: String = "",
    val temperature: String = "",
    val rr: String = "",
    val weight: String = "",
    val spo2: String = "",
    val presentingComplaints: String = "",
    val history: String = "",
    val findings: String = "",
    val provisionalDiagnosis: String = "",
    val investigations: String = "",
    val treatmentPlan: String = "",
    val advice: String = "",
    val clinicalScores: String = "",
    val followUpDate: Long? = null,
    val followUpStatus: String = "none" // none, upcoming, due, overdue, done
)

@Entity(
    tableName = "prescriptions",
    foreignKeys = [ForeignKey(entity = Visit::class, parentColumns = ["id"], childColumns = ["visitId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("visitId"), Index("patientIdFk")]
)
data class Prescription(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val visitId: Long,
    val patientIdFk: Long,
    val refNo: String,
    val createdAt: Long = System.currentTimeMillis(),
    val refill: String = "0",
    val notes: String = ""
)

@Entity(
    tableName = "rx_items",
    foreignKeys = [ForeignKey(entity = Prescription::class, parentColumns = ["id"], childColumns = ["prescriptionId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("prescriptionId")]
)
data class RxItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val prescriptionId: Long,
    val dosageForm: String = "Tab",
    val name: String = "",
    val strength: String = "",
    val dose: String = "",
    val route: String = "oral",
    val frequency: String = "",
    val duration: String = "",
    val instruction: String = "",
    val fluid: String = "" // for IV/injectable: e.g. 100ml Normal saline
)

@Entity(tableName = "medicine_templates")
data class MedicineTemplate(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dosageForm: String = "Tab",
    val name: String = "",
    val strength: String = "",
    val defaultDose: String = "",
    val defaultRoute: String = "oral",
    val defaultFrequency: String = "",
    val defaultDuration: String = "",
    val defaultInstruction: String = "",
    /** Generic / formula name, so a locally known brand also works internationally. */
    val generic: String = ""
)

@Entity(
    tableName = "symptom_templates",
    indices = [Index(value = ["name"], unique = true)]
)
data class SymptomTemplate(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String = "General",
    val builtIn: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "diagnosis_templates",
    indices = [Index(value = ["name"], unique = true)]
)
data class DiagnosisTemplate(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String = "General",
    val builtIn: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * A score defined by pasted AI-generated JSON. [criteriaJson] is a JSON array of
 * {"label","points"} and [bandsJson] an optional array of {"min","max","label"}.
 */
@Entity(
    tableName = "custom_scores",
    indices = [Index(value = ["key"], unique = true)]
)
data class CustomScore(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val key: String,
    val title: String,
    val subtitle: String = "",
    val criteriaJson: String,
    val bandsJson: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class VisitWithPatient(
    @Embedded val visit: Visit,
    @Relation(parentColumn = "patientIdFk", entityColumn = "id")
    val patient: Patient
)

data class PrescriptionWithItems(
    @Embedded val prescription: Prescription,
    @Relation(parentColumn = "id", entityColumn = "prescriptionId")
    val items: List<RxItem>
)
