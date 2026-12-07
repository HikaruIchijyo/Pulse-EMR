package com.pulse.emr.util

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.pulse.emr.data.DoctorProfile
import com.pulse.emr.data.Patient
import com.pulse.emr.data.Prescription
import com.pulse.emr.data.RxItem
import com.pulse.emr.data.Visit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object QrUtil {
    fun makeQr(content: String, size: Int = 512): Bitmap? = runCatching {
        val hints = mapOf(
            EncodeHintType.MARGIN to 1,
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        for (x in 0 until size) {
            for (y in 0 until size) {
                bmp.setPixel(x, y, if (matrix[x, y]) Color.BLACK else Color.WHITE)
            }
        }
        bmp
    }.getOrNull()

    fun prescriptionText(
        profile: DoctorProfile,
        patient: Patient,
        visit: Visit,
        prescription: Prescription,
        items: List<RxItem>
    ): String {
        val df = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        val sb = StringBuilder()
        sb.appendLine("PULSE EMR PRESCRIPTION")
        sb.appendLine("Ref: ${prescription.refNo}")
        sb.appendLine("Date: ${df.format(Date(visit.visitDate))}")
        if (profile.doctorName.isNotBlank()) sb.appendLine("Doctor: ${profile.doctorName}${if (profile.qualification.isNotBlank()) " (${profile.qualification})" else ""}")
        if (profile.clinicName.isNotBlank()) sb.appendLine("Clinic: ${profile.clinicName}")
        if (profile.clinicContact.isNotBlank()) sb.appendLine("Contact: ${profile.clinicContact}")
        sb.appendLine()
        sb.appendLine("Patient: ${patient.name} (${patient.patientId})")
        sb.appendLine("Age/Gender: ${listOf(patient.age, patient.gender).filter { it.isNotBlank() }.joinToString(" / ").ifBlank { "-" }}")
        if (patient.allergies.isNotBlank()) sb.appendLine("Allergies: ${patient.allergies}")
        sb.appendLine()
        if (visit.presentingComplaints.isNotBlank()) sb.appendLine("Complaints: ${visit.presentingComplaints}")
        val vitals = listOfNotNull(
            visit.bp.takeIf { it.isNotBlank() }?.let { "BP $it" },
            visit.pulse.takeIf { it.isNotBlank() }?.let { "Pulse $it" },
            visit.temperature.takeIf { it.isNotBlank() }?.let { "Temp $it" },
            visit.spo2.takeIf { it.isNotBlank() }?.let { "SpO2 $it" }
        ).joinToString(", ")
        if (vitals.isNotBlank()) sb.appendLine("Vitals: $vitals")
        if (visit.findings.isNotBlank()) {
            sb.appendLine("Examination:")
            visit.findings.lines().filter { it.isNotBlank() }.forEach { sb.appendLine("- ${it.trim()}") }
        }
        if (visit.provisionalDiagnosis.isNotBlank()) sb.appendLine("Diagnosis: ${visit.provisionalDiagnosis}")
        if (visit.investigations.isNotBlank()) sb.appendLine("Investigations: ${visit.investigations}")
        if (visit.clinicalScores.isNotBlank()) {
            sb.appendLine("Clinical scores:")
            visit.clinicalScores.lines().filter { it.isNotBlank() }.forEach { sb.appendLine("- ${it.trim()}") }
        }
        sb.appendLine()
        sb.appendLine("Medicines:")
        if (items.isEmpty()) sb.appendLine("- None")
        items.forEachIndexed { i, rx ->
            sb.appendLine("${i + 1}. ${rxLine(rx)}")
        }
        if (visit.advice.isNotBlank()) sb.appendLine("Advice: ${visit.advice}")
        visit.followUpDate?.let { sb.appendLine("Follow-up: ${SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(it))}") }
        sb.appendLine()
        sb.appendLine("(Offline record from Pulse EMR)")
        return sb.toString().trim()
    }

    fun rxLine(rx: RxItem): String {
        val isInjection = rx.route.equals("IV", true) || rx.route.equals("IM", true) || rx.route.equals("SC", true) || rx.dosageForm.equals("Inj", true) || rx.dosageForm.equals("Infusion", true)
        val main = buildString {
            append(rx.dosageForm)
            if (rx.name.isNotBlank()) append(" ").append(rx.name)
            if (rx.strength.isNotBlank()) append(" ").append(rx.strength)
            if (isInjection && rx.fluid.isNotBlank()) append(" in ").append(rx.fluid)
            else if (rx.dose.isNotBlank()) append(" - ").append(rx.dose)
        }.trim()
        val meta = listOfNotNull(
            rx.route.takeIf { it.isNotBlank() },
            rx.frequency.takeIf { it.isNotBlank() },
            rx.duration.takeIf { it.isNotBlank() }
        ).joinToString(" | ")
        val inst = rx.instruction.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
        return if (meta.isBlank()) main + inst else "$main [$meta]$inst"
    }
}
