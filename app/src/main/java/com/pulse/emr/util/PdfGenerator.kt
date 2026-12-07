package com.pulse.emr.util

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import com.pulse.emr.data.*
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

object PdfGenerator {
    // A4 at 72dpi
    private const val W = 595
    private const val H = 842
    private const val M = 36f

    fun generate(
        context: Context,
        profile: DoctorProfile,
        letterhead: Letterhead,
        patient: Patient,
        visit: Visit,
        prescription: Prescription,
        items: List<RxItem>
    ): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(W, H, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas

        val ink = Color.parseColor("#111827")
        val muted = Color.parseColor("#4B5563")
        val line = Color.parseColor("#D1D5DB")
        val accent = when (letterhead) {
            Letterhead.PHC -> Color.parseColor("#0F766E")
            Letterhead.Minimal -> Color.parseColor("#111827")
            Letterhead.ModernCard -> Color.parseColor("#0D9488")
            Letterhead.Classic -> Color.parseColor("#7C2D12")
            Letterhead.Compact -> Color.parseColor("#334155")
        }

        fun tp(size: Float, color: Int = ink, bold: Boolean = false, align: Paint.Align = Paint.Align.LEFT): Paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size; this.color = color; textAlign = align
                typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
            }

        val dfDate = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val dfTime = SimpleDateFormat("hh:mm a", Locale.getDefault())

        var y = M

        // Header (show only fields that have data)
        val doctorLines = listOfNotNull(
            profile.doctorName.takeIf { it.isNotBlank() },
            profile.qualification.takeIf { it.isNotBlank() },
            profile.specialization.takeIf { it.isNotBlank() },
            profile.pmdc.takeIf { it.isNotBlank() }?.let { "PM&DC: $it" }
        )
        val clinicLines = listOfNotNull(
            profile.clinicName.takeIf { it.isNotBlank() },
            profile.clinicAddress.takeIf { it.isNotBlank() },
            profile.clinicContact.takeIf { it.isNotBlank() }
        )
        if (letterhead == Letterhead.ModernCard) {
            val hPaint = Paint().apply { color = accent }
            val headerH = maxOf(72f, 28f + maxOf(clinicLines.size, doctorLines.size) * 16f)
            c.drawRect(0f, 0f, W.toFloat(), headerH, hPaint)
            var ly = 28f
            clinicLines.forEachIndexed { i, line ->
                val style = if (i == 0) tp(18f, Color.WHITE, true) else tp(9f, Color.parseColor("#EAF7F5"))
                c.drawText(line, M, ly, style)
                ly += if (i == 0) 20f else 14f
            }
            var ry = 28f
            doctorLines.forEachIndexed { i, line ->
                val style = if (i == 0) tp(13f, Color.WHITE, true, Paint.Align.RIGHT) else tp(9f, Color.parseColor("#EAF7F5"), false, Paint.Align.RIGHT)
                c.drawText(line, W - M, ry, style)
                ry += if (i == 0) 18f else 14f
            }
            y = headerH + 14f
        } else {
            var ly = y + 14f
            clinicLines.forEachIndexed { i, line ->
                val style = if (i == 0) tp(18f, accent, true) else tp(9f, muted)
                c.drawText(line, M, ly, style)
                ly += if (i == 0) 18f else 14f
            }
            var ry = y + 12f
            doctorLines.forEachIndexed { i, line ->
                val style = if (i == 0) tp(13f, ink, true, Paint.Align.RIGHT) else tp(9f, muted, false, Paint.Align.RIGHT)
                c.drawText(line, W - M, ry, style)
                ry += if (i == 0) 18f else 14f
            }
            y = maxOf(ly, ry) + 6f
        }

        // Registration line (left) + QR on the right with Ref. No. below it (no wasted space)
        val regParts = listOfNotNull(
            profile.pmdc.takeIf { it.isNotBlank() }?.let { "PM&DC Reg. No. $it" },
            profile.phcReg.takeIf { it.isNotBlank() }?.let { "PHC Reg. No. $it" },
            profile.phcRl.takeIf { it.isNotBlank() }?.let { "PHC RL No. $it" }
        )
        val qrSize = 56f
        val qrLeft = W - M - qrSize
        val qrTop = y - 2f
        val qrBmp = QrUtil.makeQr(QrUtil.prescriptionText(profile, patient, visit, prescription, items), 256)
        if (qrBmp != null) {
            c.drawBitmap(Bitmap.createScaledBitmap(qrBmp, qrSize.toInt(), qrSize.toInt(), false), qrLeft, qrTop, null)
        } else {
            c.drawRect(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize, Paint().apply { style = Paint.Style.STROKE; color = line })
            c.drawText("QR", qrLeft + qrSize / 2, qrTop + 30f, tp(9f, muted, false, Paint.Align.CENTER))
        }
        // Ref. No. below QR
        c.drawText("Ref. No. ${prescription.refNo}", qrLeft + qrSize / 2, qrTop + qrSize + 10f, tp(7.5f, muted, false, Paint.Align.CENTER))

        if (regParts.isNotEmpty()) {
            c.drawText(regParts.joinToString("   "), M, y + 8f, tp(8.5f, muted))
        }

        val leftBottom = y + if (regParts.isNotEmpty()) 22f else 8f
        val qrBottom = qrTop + qrSize + 16f
        y = maxOf(leftBottom, qrBottom)
        c.drawLine(M, y, W - M, y, Paint().apply { color = line; strokeWidth = 1f })
        y += 16f

        // Patient block
        fun labelValue(label: String, value: String, x: Float, yy: Float, lw: Float = 78f) {
            c.drawText(label, x, yy, tp(8.5f, muted, true))
            c.drawText(value.ifBlank { "-" }, x + lw, yy, tp(9.5f, ink))
        }
        val col2 = W / 2f + 10f
        labelValue("Patient Name", patient.name, M, y)
        labelValue("S/o, D/o, W/o", patient.fatherName, col2, y, 72f)
        y += 16f
        labelValue("Visit No.", visit.visitNumber.toString(), M, y)
        labelValue("Time / Date", "${dfTime.format(Date(visit.visitDate))}   ${dfDate.format(Date(visit.visitDate))}", col2, y, 72f)
        y += 16f
        labelValue("Address", patient.address, M, y)
        labelValue("Contact No.", patient.phone, col2, y, 72f)
        y += 12f
        c.drawLine(M, y, W - M, y, Paint().apply { color = line; strokeWidth = 1f })
        y += 16f

        // Vitals row
        val vW = (W - 2 * M) / 4f
        fun vital(label: String, value: String, i: Int) {
            val x = M + i * vW
            c.drawText(label, x, y, tp(8f, muted, true))
            c.drawText(value.ifBlank { "-" }, x, y + 13f, tp(10f, ink))
        }
        vital("B.P", visit.bp, 0); vital("Pulse", visit.pulse, 1); vital("Temp", visit.temperature, 2); vital("RR", visit.rr, 3)
        y += 30f
        vital("Age", patient.age, 0); vital("Gender", patient.gender, 1); vital("Weight (kg)", visit.weight, 2); vital("SpO2", visit.spo2, 3)
        y += 28f
        labelValue("Provisional Diagnosis", visit.provisionalDiagnosis, M, y, 110f)
        y += 12f
        c.drawLine(M, y, W - M, y, Paint().apply { color = line; strokeWidth = 1f })
        y += 18f

        fun block(title: String, body: String, maxLines: Int = 4) {
            if (body.isBlank()) return
            c.drawText(title, M, y, tp(9.5f, accent, true))
            y += 13f
            val lines = wrapText(body, W - 2 * M, tp(9f))
            for (ln in lines.take(maxLines)) { c.drawText(ln, M, y, tp(9f, ink)); y += 12f }
            y += 4f
        }
        block("Allergies", patient.allergies)
        block("Presenting Complaints", visit.presentingComplaints)
        block("History", visit.history)
        // Examination line by line (General = ..., CVS = ...)
        if (visit.findings.isNotBlank()) {
            c.drawText("Examination", M, y, tp(9.5f, accent, true))
            y += 13f
            val examLines = visit.findings.lines().map { it.trim() }.filter { it.isNotBlank() }
            for (ln in examLines.take(10)) {
                val wrapped = wrapText(ln, W - 2 * M - 8f, tp(9f))
                wrapped.forEachIndexed { wi, wln ->
                    c.drawText((if (wi == 0) "• " else "  ") + wln, M, y, tp(9f, ink))
                    y += 12f
                }
            }
            y += 4f
        }
        // Clinical scores (part of examination): criteria lines only, no score name/total/interpretation
        if (visit.clinicalScores.isNotBlank()) {
            c.drawText("Clinical scores", M, y, tp(9.5f, accent, true))
            y += 13f
            for (ln in visit.clinicalScores.lines().map { it.trim() }) {
                if (ln.isBlank()) { y += 4f; continue }
                val wrapped = wrapText(ln, W - 2 * M - 8f, tp(9f))
                wrapped.forEachIndexed { wi, wln ->
                    c.drawText((if (wi == 0) "• " else "  ") + wln, M, y, tp(9f, ink))
                    y += 12f
                }
            }
            y += 4f
        }
        // Investigations (separate section)
        block("Investigations", visit.investigations)

        // Rx (single list)
        y += 4f
        c.drawText("Rx", M, y, tp(22f, accent, true))
        y += 18f
        if (items.isEmpty()) {
            c.drawText("—", M + 10f, y, tp(10f, muted))
            y += 16f
        } else {
            items.forEachIndexed { idx, rx ->
                val isInjection = rx.route.equals("IV", true) || rx.route.equals("IM", true) || rx.route.equals("SC", true) || rx.dosageForm.equals("Inj", true) || rx.dosageForm.equals("Infusion", true)
                val main = buildString {
                    append("${idx + 1}. ${rx.dosageForm} ${rx.name}".trim())
                    if (rx.strength.isNotBlank()) append(" ").append(rx.strength)
                    if (isInjection && rx.fluid.isNotBlank()) append(" in ").append(rx.fluid)
                    else if (rx.dose.isNotBlank()) append(" — ").append(rx.dose)
                }.trim()
                c.drawText(main, M + 10f, y, tp(10.2f, ink, true))
                y += 14f
                val sub = listOf(rx.route, rx.frequency, rx.duration).filter { it.isNotBlank() }.joinToString(" · ")
                if (sub.isNotBlank()) { c.drawText(sub, M + 22f, y, tp(9.2f, muted)); y += 13f }
                if (rx.instruction.isNotBlank()) { c.drawText("Note: ${rx.instruction}", M + 22f, y, tp(9f, muted)); y += 13f }
                y += 3f
                if (y > H - 150f) return@forEachIndexed
            }
        }

        // Footer
        val footY = H - M - 70f
        c.drawLine(M, footY, W - M, footY, Paint().apply { color = line })
        c.drawRect(M, footY + 10f, M + 130f, footY + 60f, Paint().apply { style = Paint.Style.STROKE; color = line })
        c.drawText("DISPENSING STAMP", M + 65f, footY + 40f, tp(7.5f, muted, false, Paint.Align.CENTER))
        c.drawLine(W - M - 170f, footY + 50f, W - M, footY + 50f, Paint().apply { color = line })
        c.drawText("(Signature & Stamp)", W - M - 85f, footY + 64f, tp(8f, muted, false, Paint.Align.CENTER))
        if (profile.clinicContact.isNotBlank()) {
            c.drawText("Contact: ${profile.clinicContact}", W - M, footY + 78f, tp(8.5f, muted, false, Paint.Align.RIGHT))
        }
        if (profile.clinicTimings.isNotBlank()) {
            c.drawText("Clinic days & timings: ${profile.clinicTimings}", W - M, footY + 92f, tp(8f, muted, false, Paint.Align.RIGHT))
        }

        doc.finishPage(page)
        val dir = File(context.cacheDir, "prescriptions").apply { mkdirs() }
        val file = File(dir, "prescription_${prescription.refNo}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    private fun wrapText(text: String, maxWidth: Float, paint: Paint): List<String> {
        val words = text.replace("\n", " ").split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        var current = ""
        for (w in words) {
            val test = if (current.isEmpty()) w else "$current $w"
            if (paint.measureText(test) > maxWidth && current.isNotEmpty()) { lines.add(current); current = w } else current = test
        }
        if (current.isNotEmpty()) lines.add(current)
        return lines
    }

    class PrintAdapter(private val file: File) : PrintDocumentAdapter() {
        override fun onLayout(oldAttributes: PrintAttributes?, newAttributes: PrintAttributes, cancellationSignal: CancellationSignal?, callback: LayoutResultCallback, extras: Bundle?) {
            if (cancellationSignal?.isCanceled == true) { callback.onLayoutCancelled(); return }
            val info = PrintDocumentInfo.Builder(file.name)
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(1)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(pages: Array<out PageRange>, destination: ParcelFileDescriptor, cancellationSignal: CancellationSignal?, callback: WriteResultCallback) {
            try {
                file.inputStream().use { input -> FileOutputStream(destination.fileDescriptor).use { output -> input.copyTo(output) } }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback.onWriteFailed(e.message)
            }
        }
    }
}
