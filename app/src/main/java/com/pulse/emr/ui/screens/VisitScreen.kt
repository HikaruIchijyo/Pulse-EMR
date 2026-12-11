package com.pulse.emr.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.emr.data.DiagnosisTemplate
import com.pulse.emr.data.MedicineTemplate
import com.pulse.emr.data.Patient
import com.pulse.emr.data.RxItem
import com.pulse.emr.data.SymptomTemplate
import com.pulse.emr.data.Visit
import com.pulse.emr.ui.PulseViewModel
import com.pulse.emr.ui.components.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

private data class HTemplate(val name: String, val fields: List<String>)
private val HISTORY_TEMPLATES = listOf(
    HTemplate("None", emptyList()),
    HTemplate("SOCRATES", listOf("Site","Onset","Character","Radiation","Associations","Time course","Exacerbating/Relieving","Severity")),
    HTemplate("OLDCARTS", listOf("Onset","Location","Duration","Character","Aggravating factors","Relieving factors","Timing","Severity")),
    HTemplate("ODPARA", listOf("Onset","Duration","Progression","Aggravating factors","Relieving factors","Associated symptoms")),
    HTemplate("Free text", emptyList())
)
private val EXAM_SYSTEMS = listOf(
    "General" to "conscious, oriented, no pallor/jaundice/cyanosis/clubbing/edema",
    "CVS" to "S1 S2 audible, no murmurs",
    "Abdomen" to "soft, non-tender, no organomegaly, bowel sounds present",
    "Chest/Resp" to "bilateral equal air entry, no added sounds",
    "CNS" to "GCS 15/15, pupils equal reactive, no focal deficit",
    "Musculoskeletal" to "full range of motion, no swelling/tenderness/deformity",
    "ENT" to "throat clear, tympanic membranes intact, no discharge",
    "Skin" to "no rash/lesion, normal turgor",
    "Eyes" to "pupils equal reactive, conjunctiva clear",
    "GU" to "no dysuria/frequency, normal exam"
)
private val DEFAULT_EXAM = listOf("General","CVS","Abdomen","Chest/Resp")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisitScreen(vm: PulseViewModel, patientIdArg: Long, visitIdArg: Long, onBack: () -> Unit, onOpenPrescription: (Long) -> Unit) {
    val scope = rememberCoroutineScope()
    var loaded by remember { mutableStateOf(false) }
    var visitId by remember { mutableStateOf(visitIdArg) }
    var patient by remember { mutableStateOf<Patient?>(null) }

    var complaints by remember { mutableStateOf(TextFieldValue("")) }
    var selectedTemplate by remember { mutableStateOf("None") }
    var historyValues by remember { mutableStateOf(mapOf<String,String>()) }
    var historyFree by remember { mutableStateOf("") }
    var examValues by remember { mutableStateOf(mapOf<String,String>()) }
    var shownExam by remember { mutableStateOf(DEFAULT_EXAM.toSet()) }
    var showAddExam by remember { mutableStateOf(false) }
    var rxItems by remember { mutableStateOf(listOf<RxItem>()) }
    var addRxType by remember { mutableStateOf<String?>(null) }
    var editRx by remember { mutableStateOf<RxItem?>(null) }
    var pendingRxType by remember { mutableStateOf<String?>(null) }
    var diagnosis by remember { mutableStateOf(TextFieldValue("")) }
    var investigations by remember { mutableStateOf("") }
    var treatment by remember { mutableStateOf("") }
    var advice by remember { mutableStateOf("") }
    var clinicalScores by remember { mutableStateOf("") }
    var showScorePicker by remember { mutableStateOf(false) }
    var bp by remember { mutableStateOf("") }
    var pulse by remember { mutableStateOf("") }
    var temp by remember { mutableStateOf("") }
    var rr by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("") }
    var spo2 by remember { mutableStateOf("") }
    var followUp by remember { mutableStateOf("") }
    var visitDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var visitNumber by remember { mutableStateOf(1) }
    var patientIdFk by remember { mutableStateOf(patientIdArg) }

    val patients by vm.patients.collectAsState()
    val settings by vm.settingsState.collectAsState()
    val medicines by vm.medicines.collectAsState()
    val symptoms by vm.symptoms.collectAsState()
    val diagnoses by vm.diagnoses.collectAsState()
    val customScores by vm.customScores.collectAsState()
    var showInvestigations by remember { mutableStateOf(false) }
    var showPatientPicker by remember { mutableStateOf(false) }
    var templateMenu by remember { mutableStateOf(false) }

    LaunchedEffect(visitIdArg, patientIdArg) {
        if (loaded) return@LaunchedEffect
        if (visitIdArg != 0L) {
            val v = vm.getVisit(visitIdArg)
            if (v != null) {
                visitId = v.id; patientIdFk = v.patientIdFk; visitDate = v.visitDate; visitNumber = v.visitNumber
                complaints = TextFieldValue(v.presentingComplaints, TextRange(v.presentingComplaints.length))
                selectedTemplate = detectTemplate(v.history)
                val parsed = parseHistoryToBlocks(v.history)
                historyValues = parsed.first
                historyFree = parsed.second
                examValues = parseExamToBlocks(v.findings)
                shownExam = (DEFAULT_EXAM + examValues.keys).toSet()
                diagnosis = TextFieldValue(v.provisionalDiagnosis, TextRange(v.provisionalDiagnosis.length)); investigations = v.investigations
                treatment = v.treatmentPlan; advice = v.advice; clinicalScores = v.clinicalScores
                bp = v.bp; pulse = v.pulse; temp = v.temperature; rr = v.rr; weight = v.weight; spo2 = v.spo2
                followUp = v.followUpDate?.let { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(it)) } ?: ""
                patient = vm.getPatient(v.patientIdFk)
                vm.ensurePrescription(v.id, v.patientIdFk) { pres ->
                    // observe via flow in UI; prescription id will be loaded by collector
                }
            }
        } else if (patientIdArg != 0L) {
            patient = vm.getPatient(patientIdArg)
            patientIdFk = patientIdArg
        }
        loaded = true
    }

    val presFlow = remember(visitId) { vm.prescriptionForVisit(visitId) }
    val presWithItems by presFlow.collectAsState(initial = null)
    val pres = presWithItems?.prescription
    val rxItemsDb = presWithItems?.items ?: emptyList()

    LaunchedEffect(pres?.id, pendingRxType) {
        val pType = pendingRxType
        if (pType != null && pres != null) {
            pendingRxType = null
            addRxType = pType
        }
    }

    fun composeHistory(): String {
        val t = HISTORY_TEMPLATES.firstOrNull { it.name == selectedTemplate } ?: HISTORY_TEMPLATES.first()
        if (t.name == "None") return historyFree.trim()
        if (t.fields.isEmpty()) return historyFree.trim()
        val structured = t.fields.mapNotNull { f -> val v = historyValues[f].orEmpty().trim(); if (v.isBlank()) null else "$f: $v" }.joinToString("\n")
        val extra = historyFree.lines().filter { line ->
            val k = line.substringBefore(":").trim()
            line.isNotBlank() && k !in t.fields
        }.joinToString("\n").trim()
        return listOf(structured, extra).filter { it.isNotBlank() }.joinToString("\n")
    }
    fun composeExam(): String {
        return EXAM_SYSTEMS.mapNotNull { (sys, def) ->
            val raw = examValues[sys].orEmpty().trim()
            val value = if (raw.isBlank() && sys in shownExam) def else raw
            if (value.isBlank()) null else "$sys: $value"
        }.joinToString("\n")
    }
    fun norm(v: String, def: String) = v.trim().ifBlank { def }

    fun buildVisit(): Visit {
        val fup = followUp.trim().takeIf { it.isNotEmpty() }?.let {
            runCatching { SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(it)?.time }.getOrNull()
        }
        val status = when {
            fup == null -> "none"
            fup < Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY,0); set(Calendar.MINUTE,0); set(Calendar.SECOND,0); set(Calendar.MILLISECOND,0) }.timeInMillis -> "overdue"
            else -> "upcoming"
        }
        return Visit(
            id = visitId, patientIdFk = patientIdFk, visitNumber = visitNumber, visitDate = visitDate,
            bp = norm(bp, "120/80"), pulse = norm(pulse, "78/min"), temperature = norm(temp, "98.6 F"), rr = norm(rr, "16/min"), weight = norm(weight, "-"), spo2 = norm(spo2, "98%"),
            presentingComplaints = complaints.text.trim(), history = composeHistory(), findings = composeExam(),
            provisionalDiagnosis = diagnosis.text.trim(), investigations = investigations.trim(), treatmentPlan = treatment.trim(), advice = advice.trim(), clinicalScores = clinicalScores.trim(),
            followUpDate = fup, followUpStatus = status
        )
    }

    fun save(andPrescription: Boolean, stay: Boolean = false, after: ((Long) -> Unit)? = null) {
        if (patientIdFk == 0L) { showPatientPicker = true; return }
        complaints.text.split("\n").map { it.trim().trim('-', '•') }.filter { it.isNotBlank() && it.length in 3..60 }
            .take(6).forEach { vm.saveSymptom(it, "General") }
        val v = buildVisit()
        vm.saveVisit(v) { newId ->
            visitId = newId
            vm.ensurePrescription(newId, patientIdFk) {
                if (andPrescription) {
                    onOpenPrescription(newId)
                } else if (stay) {
                    after?.invoke(newId)
                } else {
                    onBack()
                }
            }
        }
    }

    val df = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    val template = HISTORY_TEMPLATES.first { it.name == selectedTemplate }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 120.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenHeader(if (visitId == 0L) "New visit" else "Visit #$visitNumber", patient?.name ?: "Select patient", onBack = onBack) }

        item {
            PulseCard(onClick = { showPatientPicker = true }) {
                Text("Patient", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text(patient?.name ?: "Tap to select patient", fontWeight = FontWeight.Medium, maxLines = 1)
                if (patient != null) Text("${patient!!.patientId} · ${patient!!.age} ${patient!!.gender}".trim(), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }

        item { SectionHeader("Vitals") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallField("BP", bp, { bp = it }, Modifier.weight(1f), "120/80")
                SmallField("Pulse", pulse, { pulse = it }, Modifier.weight(1f), "78")
                SmallField("Temp", temp, { temp = it }, Modifier.weight(1f), "98.6")
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallField("RR", rr, { rr = it }, Modifier.weight(1f), "16")
                SmallField("Weight kg", weight, { weight = it }, Modifier.weight(1f), "kg")
                SmallField("SpO2", spo2, { spo2 = it }, Modifier.weight(1f), "98%")
            }
        }
        item { Text("Empty vitals are saved as normal/default values.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }

        // HISTORY SECTION
        item { SectionHeader("History & complaints") }
        item {
            OutlinedTextField(
                value = complaints,
                onValueChange = { complaints = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Presenting complaint") },
                placeholder = { Text("Chief complaint (default shown)") },
                minLines = 1,
                maxLines = 8,
                shape = RoundedCornerShape(20.dp)
            )
        }
        item { SymptomSuggestionRow(complaints.text, symptoms, onPick = { s ->
            val replaced = replaceCurrentToken(complaints.text, s.name)
            complaints = TextFieldValue(replaced, TextRange(replaced.length))
            vm.saveSymptom(s.name, s.category)
        }) }
        item {
            PulseCard {
                Text("History template", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                ExposedDropdownMenuBox(expanded = templateMenu, onExpandedChange = { templateMenu = !templateMenu }) {
                    OutlinedTextField(
                        value = selectedTemplate, onValueChange = {}, readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(templateMenu) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(), shape = RoundedCornerShape(20.dp), singleLine = true,
                        label = { Text("Template") }
                    )
                    ExposedDropdownMenu(expanded = templateMenu, onDismissRequest = { templateMenu = false }, shape = RoundedCornerShape(20.dp)) {
                        HISTORY_TEMPLATES.forEach { t ->
                            DropdownMenuItem(text = { Text(t.name) }, onClick = { selectedTemplate = t.name; templateMenu = false })
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                when {
                    template.name == "None" -> Text("No history template selected. Presenting complaint will be saved.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    template.fields.isEmpty() -> Field("History (free text)", historyFree, { historyFree = it }, placeholder = "Write history...")
                    else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        template.fields.forEach { field ->
                            SmallField(field, historyValues[field] ?: "", { v -> historyValues = historyValues + (field to v) }, Modifier.fillMaxWidth(), "Enter $field")
                        }
                        Spacer(Modifier.height(4.dp))
                        Field("Additional notes (optional)", historyFree, { historyFree = it }, placeholder = "Any extra history note")
                    }
                }
            }
        }

        // EXAMINATION SECTION
        item { SectionHeader("Examination (system-wise)", "Add system") { showAddExam = true } }
        item {
            PulseCard {
                Text("General, CVS, Abdomen and Chest shown by default. Add other systems as needed. Empty shown fields use normal defaults on save.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EXAM_SYSTEMS.filter { (sys, _) -> sys in shownExam }.forEach { (sys, hint) ->
                        SmallField(sys, examValues[sys] ?: "", { v -> examValues = examValues + (sys to v) }, Modifier.fillMaxWidth(), hint)
                    }
                }
            }
        }
        item { SectionHeader("Clinical scores (examination)", "Add score") { showScorePicker = true } }
        item {
            val scoreBlocks = clinicalScores.split("\n\n").map { it.trim() }.filter { it.isNotBlank() }
            PulseCard {
                Text("Scores are part of examination. Tap “Add score”, tick criteria, then save.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (scoreBlocks.isEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("No scores added.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        scoreBlocks.forEachIndexed { idx, block ->
                            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, contentColor = MaterialTheme.colorScheme.onSurface, border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                                Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.Top) {
                                    Text(block, fontSize = 12.sp, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
                                    IconButton(onClick = {
                                        clinicalScores = scoreBlocks.filterIndexed { i, _ -> i != idx }.joinToString("\n\n")
                                    }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove score", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            OutlinedTextField(
                value = diagnosis,
                onValueChange = { diagnosis = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Provisional diagnosis") },
                minLines = 1,
                maxLines = 6,
                shape = RoundedCornerShape(20.dp)
            )
        }
        item { DiagnosisSuggestionRow(diagnosis.text, diagnoses, onPick = { d ->
            val replaced = replaceCurrentToken(diagnosis.text, d.name)
            diagnosis = TextFieldValue(replaced, TextRange(replaced.length))
            vm.saveDiagnosis(d.name, d.category)
        }) }

        item {
            PulseCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Investigations", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text("Pick from the list or type your own notes below.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { showInvestigations = true }) {
                        Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(4.dp)); Text("Pick")
                    }
                }
                Spacer(Modifier.height(6.dp))
                Field("Investigations", investigations, { investigations = it })
            }
        }

        // TREATMENT PLAN above Plan & Follow-up (single card)
        item { SectionHeader("Treatment plan (medicines)", "Add") {
            if (visitId == 0L || pres == null) { pendingRxType = "Oral"; save(andPrescription = false, stay = true) {} } else addRxType = "Oral"
        } }
        item {
            PulseCard {
                Text("Add medicines in one list. Choose form/route (injection/oral/inhaler etc.) and fields adjust automatically.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (rxItemsDb.isEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("No medicines added.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rxItemsDb.forEach { item ->
                            RxRow(item, onEdit = { editRx = item }, onDelete = { vm.deleteRxItem(item) })
                            if (item != rxItemsDb.last()) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }

        item { SectionHeader("Plan & Follow-up") }
        item { Field("Advice", advice, { advice = it }) }
        item { Field("Follow-up date (YYYY-MM-DD)", followUp, { followUp = it }, placeholder = "2026-12-20") }

        item { Spacer(Modifier.height(6.dp)) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { save(false) }, modifier = Modifier.weight(1f).height(52.dp), shape = androidx.compose.foundation.shape.CircleShape) {
                    Icon(Icons.Rounded.Save, null); Spacer(Modifier.width(6.dp)); Text("Save visit")
                }
                Button(onClick = {
                    save(true)
                }, modifier = Modifier.weight(1f).height(52.dp), shape = androidx.compose.foundation.shape.CircleShape, enabled = patientIdFk != 0L) {
                    Icon(Icons.Rounded.Description, null); Spacer(Modifier.width(6.dp)); Text("Prescription / PDF")
                }
            }
        }
        item { Text("Visit time: ${df.format(Date(visitDate))}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }

    if (showAddExam) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val cs = MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest = { showAddExam = false }, sheetState = sheetState, containerColor = cs.surfaceContainer, contentColor = cs.onSurface) {
            LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 28.dp)) {
                item { Text("Add examination systems", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = cs.onSurface) }
                item { Spacer(Modifier.height(8.dp)) }
                items(EXAM_SYSTEMS.map { it.first }) { sys ->
                    val checked = sys in shownExam
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = checked, onCheckedChange = { c -> shownExam = if (c) shownExam + sys else shownExam - sys })
                        Text(sys)
                    }
                }
                item { Spacer(Modifier.height(8.dp)); Button(onClick = { showAddExam = false }, modifier = Modifier.fillMaxWidth()) { Text("Done") } }
            }
        }
    }

    val rxType = addRxType
    if ((rxType != null || editRx != null) && pres != null) {
        val defaultRoute = when (rxType) { "IV" -> "IV"; "Oral" -> "oral"; "Other" -> "topical"; else -> (editRx?.route ?: "oral") }
        val defaultForm = when (rxType) { "IV" -> "Inj"; "Oral" -> "Tab"; "Other" -> "Cream"; else -> (editRx?.dosageForm ?: "Tab") }
        VisitRxItemSheet(existing = editRx, defaultRoute = defaultRoute, defaultForm = defaultForm, medicines = medicines, onDismiss = { addRxType = null; editRx = null }, onSave = { item ->
            vm.saveRxItem(item.copy(prescriptionId = pres.id))
            if (item.name.isNotBlank()) {
                vm.saveMedicine(
                    MedicineTemplate(
                        dosageForm = item.dosageForm,
                        name = item.name,
                        strength = item.strength,
                        defaultDose = item.dose,
                        defaultRoute = item.route,
                        defaultFrequency = item.frequency,
                        defaultDuration = item.duration,
                        defaultInstruction = item.instruction
                    )
                )
            }
            addRxType = null; editRx = null
        })
    }

    if (showPatientPicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val cs = MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest = { showPatientPicker = false }, sheetState = sheetState, containerColor = cs.surfaceContainer, contentColor = cs.onSurface) {
            LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 28.dp)) {
                item { Text("Select patient", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = cs.onSurface) }
                item { Spacer(Modifier.height(8.dp)) }
                items(patients, key = { it.id }) { p ->
                    ListRow(initials(p.name), p.name, p.patientId, onClick = { patient = p; patientIdFk = p.id; showPatientPicker = false })
                }
                item { Spacer(Modifier.height(8.dp)); OutlinedButton(onClick = { showPatientPicker = false }, modifier = Modifier.fillMaxWidth()) { Text("Close") } }
            }
        }
    }
    if (showScorePicker) {
        ScorePickerDialog(
            defs = ScoreDefs.filter { it.key !in settings.disabledScores } + customScores.map {
                ScoreDef("custom:${it.key}", it.title, it.subtitle.ifBlank { "Custom score" })
            },
            customScores = customScores,
            onDismiss = { showScorePicker = false },
            onApply = { block -> clinicalScores = if (clinicalScores.isBlank()) block else clinicalScores.trimEnd() + "\n\n" + block; showScorePicker = false }
        )
    }
    if (showInvestigations) {
        InvestigationPickerSheet(
            onDismiss = { showInvestigations = false },
            onAdd = { picked ->
                val existing = investigations.lines().map { it.trim() }.filter { it.isNotBlank() }.toMutableList()
                picked.forEach { p -> if (existing.none { it.equals(p, true) }) existing.add(p) }
                investigations = existing.joinToString("\n")
                showInvestigations = false
            }
        )
    }
}

private fun detectTemplate(text: String): String {
    if (text.isBlank()) return "None"
    val keys = text.lines().mapNotNull { line -> val i=line.indexOf(":"); if (i>0) line.substring(0,i).trim() else null }.toSet()
    return when {
        keys.contains("Site") && keys.contains("Radiation") -> "SOCRATES"
        keys.contains("Location") && keys.contains("Timing") -> "OLDCARTS"
        keys.contains("Progression") || (keys.contains("Onset") && keys.contains("Duration") && keys.contains("Associated symptoms")) -> "ODPARA"
        else -> "Free text"
    }
}

private fun parseHistoryToBlocks(text: String): Pair<Map<String,String>, String> {
    if (text.isBlank()) return emptyMap<String,String>() to ""
    val map = mutableMapOf<String,String>()
    val leftovers = mutableListOf<String>()
    val known = HISTORY_TEMPLATES.flatMap { it.fields }.toSet()
    text.lines().forEach { line ->
        val idx = line.indexOf(":")
        if (idx > 0) {
            val k = line.substring(0, idx).trim()
            val v = line.substring(idx + 1).trim()
            if (k in known && v.isNotBlank()) { map[k] = v; return@forEach }
        }
        if (line.isNotBlank()) leftovers.add(line)
    }
    return map to leftovers.joinToString("\n")
}

private fun parseExamToBlocks(text: String): Map<String,String> {
    if (text.isBlank()) return emptyMap()
    val map = mutableMapOf<String,String>()
    val known = EXAM_SYSTEMS.map { it.first }.toSet()
    text.lines().forEach { line ->
        val idx = line.indexOf(":")
        if (idx > 0) {
            val k = line.substring(0, idx).trim()
            val v = line.substring(idx + 1).trim()
            if (k in known && v.isNotBlank()) map[k] = v
        }
    }
    // if nothing parsed but text exists, put into General
    if (map.isEmpty() && text.isNotBlank()) map["General"] = text.trim()
    return map
}


@Composable
private fun RxSectionCard(
    title: String,
    items: List<RxItem>,
    onAdd: () -> Unit,
    onEdit: (RxItem) -> Unit,
    onDelete: (RxItem) -> Unit
) {
    PulseCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontWeight = FontWeight.SemiBold)
            TextButton(onClick = onAdd) { Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(4.dp)); Text("Add") }
        }
        if (items.isEmpty()) {
            Text("No medicines added.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEach { item ->
                    RxRow(item, onEdit = { onEdit(item) }, onDelete = { onDelete(item) })
                    if (item != items.last()) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisitRxItemSheet(existing: RxItem?, defaultRoute: String = "oral", defaultForm: String = "Tab", medicines: List<MedicineTemplate> = emptyList(), onDismiss: () -> Unit, onSave: (RxItem) -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cs = MaterialTheme.colorScheme
    var form by remember { mutableStateOf(existing?.dosageForm ?: defaultForm) }
    var nameValue by remember { mutableStateOf(TextFieldValue(existing?.name ?: "", TextRange((existing?.name ?: "").length))) }
    val name = nameValue.text
    var strength by remember { mutableStateOf(existing?.strength ?: "") }
    var dose by remember { mutableStateOf(existing?.dose ?: "") }
    var route by remember { mutableStateOf(existing?.route ?: defaultRoute) }
    var freq by remember { mutableStateOf(existing?.frequency ?: "") }
    var duration by remember { mutableStateOf(existing?.duration ?: "") }
    var instr by remember { mutableStateOf(existing?.instruction ?: "") }
    var fluid by remember { mutableStateOf(existing?.fluid ?: "") }
    val forms = listOf("Tab", "Cap", "Syp", "Inj", "Infusion", "Drops", "Cream", "Oint", "Inhaler", "Neb")
    var formMenu by remember { mutableStateOf(false) }
    var routeMenu by remember { mutableStateOf(false) }
    var fluidMenu by remember { mutableStateOf(false) }
    val routes = listOf("oral", "IV", "IM", "SC", "topical", "inhale", "nebulized", "sublingual", "PR")
    val fluids = listOf("100ml Normal saline","100ml Ringer lactate","100ml D5W","50ml Normal saline","500ml Normal saline","500ml Ringer lactate")
    fun isInjectionLike(): Boolean = route.equals("IV", true) || route.equals("IM", true) || route.equals("SC", true) || form.equals("Inj", true) || form.equals("Infusion", true)
    LaunchedEffect(form) {
        when (form) {
            "Inj", "Infusion" -> { if (route == "oral") route = "IV" }
            "Inhaler", "Neb" -> { if (route == "oral") route = if (form=="Neb") "nebulized" else "inhale" }
            "Tab","Cap","Syp" -> { if (route in listOf("IV","IM","SC","topical","inhale","nebulized")) route = "oral" }
        }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = cs.surfaceContainer, contentColor = cs.onSurface) {
        LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Text(if (existing == null) "Add medicine" else "Edit medicine", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = cs.onSurface) }
            item { Text("One card for all medicines. Choose type and only relevant fields apply.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExposedDropdownMenuBox(expanded = formMenu, onExpandedChange = { formMenu = !formMenu }, modifier = Modifier.weight(1f)) {
                        OutlinedTextField(value = form, onValueChange = {}, readOnly = true, label = { Text("Type / Form") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(formMenu) }, modifier = Modifier.menuAnchor().fillMaxWidth(), shape = RoundedCornerShape(20.dp), singleLine = true)
                        ExposedDropdownMenu(expanded = formMenu, onDismissRequest = { formMenu = false }, shape = RoundedCornerShape(20.dp)) { forms.forEach { f -> DropdownMenuItem(text = { Text(f) }, onClick = { form = f; formMenu = false }) } }
                    }
                    ExposedDropdownMenuBox(expanded = routeMenu, onExpandedChange = { routeMenu = !routeMenu }, modifier = Modifier.weight(1f)) {
                        OutlinedTextField(value = route, onValueChange = {}, readOnly = true, label = { Text("Route") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(routeMenu) }, modifier = Modifier.menuAnchor().fillMaxWidth(), shape = RoundedCornerShape(20.dp), singleLine = true)
                        ExposedDropdownMenu(expanded = routeMenu, onDismissRequest = { routeMenu = false }, shape = RoundedCornerShape(20.dp)) { routes.forEach { r -> DropdownMenuItem(text = { Text(r) }, onClick = { route = r; routeMenu = false }) } }
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = nameValue,
                    onValueChange = { nameValue = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Medicine name *") },
                    placeholder = { Text(if (isInjectionLike()) "e.g. Paracetamol" else "e.g. Amoxicillin") },
                    minLines = 1,
                    maxLines = 4,
                    shape = RoundedCornerShape(20.dp)
                )
            }
            if (name.isNotBlank()) {
                val q = currentToken(name).lowercase(Locale.getDefault())
                val matches = medicines.filter {
                    val n = it.name.lowercase(Locale.getDefault())
                    val g = it.generic.lowercase(Locale.getDefault())
                    n.contains(q) || (g.isNotBlank() && g.contains(q)) || q.contains(n)
                }.distinctBy { it.name.lowercase(Locale.getDefault()) }.take(5)
                val exact = matches.any { it.name.equals(name.trim(), true) }
                if (q.length >= 2 && matches.isNotEmpty() && !exact) {
                    item {
                        SuggestionMenuCard(
                            title = "Suggestions",
                            items = matches.map { m ->
                                val label = listOf(m.dosageForm, m.name, m.strength).filter { it.isNotBlank() }.joinToString(" ")
                                val sub = m.generic.ifBlank { listOf(m.defaultDose, m.defaultFrequency).filter { it.isNotBlank() }.joinToString(" · ") }
                                SuggestionItem(label = label, supporting = sub) {
                                    form = m.dosageForm
                                    nameValue = TextFieldValue(m.name, TextRange(m.name.length))
                                    strength = m.strength
                                    dose = m.defaultDose
                                    route = m.defaultRoute
                                    freq = m.defaultFrequency
                                    duration = m.defaultDuration
                                    instr = m.defaultInstruction
                                }
                            }
                        )
                    }
                }
            }
            if (isInjectionLike()) {
                item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { SmallField("Strength (amount)", strength, { strength = it }, Modifier.weight(1f), "1g / 500mg"); SmallField("Frequency", freq, { freq = it }, Modifier.weight(1f), "stat / TDS") } }
                item {
                    ExposedDropdownMenuBox(expanded = fluidMenu, onExpandedChange = { fluidMenu = !fluidMenu }) {
                        OutlinedTextField(value = fluid, onValueChange = { fluid = it }, label = { Text("Fluid (optional)") }, placeholder = { Text("100ml Normal saline") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(fluidMenu) }, modifier = Modifier.menuAnchor().fillMaxWidth(), shape = RoundedCornerShape(20.dp), singleLine = true)
                        ExposedDropdownMenu(expanded = fluidMenu, onDismissRequest = { fluidMenu = false }, shape = RoundedCornerShape(20.dp)) { fluids.forEach { f -> DropdownMenuItem(text = { Text(f) }, onClick = { fluid = f; fluidMenu = false }) } }
                    }
                }
                item { SmallField("Duration / timing", duration, { duration = it }, Modifier.fillMaxWidth(), "stat / once / 3 days") }
            } else {
                item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { SmallField("Strength", strength, { strength = it }, Modifier.weight(1f), "500 mg"); SmallField("Dose", dose, { dose = it }, Modifier.weight(1f), "1 tab / 5 ml") } }
                item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { SmallField("Frequency", freq, { freq = it }, Modifier.weight(1f), "BD / TDS"); SmallField("Duration", duration, { duration = it }, Modifier.weight(1f), "5 days") } }
            }
            item { Field("Instructions / caution", instr, { instr = it }, placeholder = "after meals, slow IV, etc.") }
            item {
                val finalDose = if (isInjectionLike()) "" else dose.trim()
                Button(onClick = { onSave((existing ?: RxItem(prescriptionId = 0)).copy(dosageForm = form, name = name.trim(), strength = strength.trim(), dose = finalDose, route = route.trim(), frequency = freq.trim(), duration = duration.trim(), instruction = instr.trim(), fluid = if (isInjectionLike()) fluid.trim() else "")) }, enabled = name.isNotBlank(), modifier = Modifier.fillMaxWidth().height(52.dp), shape = androidx.compose.foundation.shape.CircleShape) { Text("Save medicine") }
            }
        }
    }
}
private data class SuggestionItem(val label: String, val supporting: String = "", val onPick: () -> Unit)

@Composable
private fun SuggestionMenuCard(title: String, items: List<SuggestionItem>) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.widthIn(min = 180.dp, max = 320.dp),
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerHigh,
        contentColor = cs.onSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, cs.outlineVariant)
    ) {
        val list = items.distinctBy { it.label.lowercase(Locale.getDefault()) }
        Column(Modifier.padding(vertical = 2.dp)) {
            Text(title, fontSize = 11.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
            list.forEachIndexed { i, item ->
                Column(
                    Modifier.fillMaxWidth().clickable { item.onPick() }.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(item.label, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, color = cs.onSurface)
                    if (item.supporting.isNotBlank()) Text(item.supporting, fontSize = 11.sp, color = cs.onSurfaceVariant, maxLines = 1)
                }
                if (i != list.lastIndex) HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
            }
        }
    }
}

private fun currentToken(text: String): String {
    val idx = text.lastIndexOfAny(charArrayOf(',', '\n', ';'))
    return (if (idx >= 0) text.substring(idx + 1) else text).trim()
}

private fun replaceCurrentToken(text: String, replacement: String): String {
    val idx = text.lastIndexOfAny(charArrayOf(',', '\n', ';'))
    return if (idx >= 0) text.substring(0, idx + 1) + " " + replacement else replacement
}

@Composable
private fun SymptomSuggestionRow(query: String, symptoms: List<SymptomTemplate>, onPick: (SymptomTemplate) -> Unit) {
    val q = currentToken(query).lowercase(Locale.getDefault())
    if (q.length < 2) return
    val matches = symptoms.filter {
        val n = it.name.lowercase(Locale.getDefault())
        n.startsWith(q) || n.contains(q) || q.contains(n)
    }.distinctBy { it.name.lowercase(Locale.getDefault()) }.take(5)
    val exact = matches.any { it.name.equals(q, true) }
    if (matches.isEmpty() || exact) return
    SuggestionMenuCard(
        title = "Suggestions",
        items = matches.map { s -> SuggestionItem(s.name, s.category) { onPick(s) } }
    )
}

@Composable
private fun DiagnosisSuggestionRow(query: String, diagnoses: List<DiagnosisTemplate>, onPick: (DiagnosisTemplate) -> Unit) {
    val q = currentToken(query).lowercase(Locale.getDefault())
    if (q.length < 2) return
    val matches = diagnoses.filter {
        val n = it.name.lowercase(Locale.getDefault())
        n.startsWith(q) || n.contains(q) || q.contains(n)
    }.distinctBy { it.name.lowercase(Locale.getDefault()) }.take(5)
    val exact = matches.any { it.name.equals(q, true) }
    if (matches.isEmpty() || exact) return
    SuggestionMenuCard(
        title = "Suggestions",
        items = matches.map { d -> SuggestionItem(d.name, d.category) { onPick(d) } }
    )
}

private val INVESTIGATION_GROUPS: List<Pair<String, List<String>>> = listOf(
    "Labs" to listOf(
        "CBC", "ESR", "CRP", "Blood sugar (fasting)", "Blood sugar (random)", "HbA1c",
        "Urea", "Creatinine", "Electrolytes", "LFTs", "Serum amylase", "Lipase",
        "Troponin", "CK-MB", "D-dimer", "PT/INR", "APTT", "Blood group", "Urine complete",
        "Urine culture", "Pregnancy test", "Serum uric acid", "Lipid profile", "Thyroid profile"
    ),
    "Imaging" to listOf(
        "X-ray chest PA", "X-ray abdomen", "X-ray spine", "Ultrasound abdomen", "Ultrasound pelvis",
        "CT head", "CT abdomen", "MRI", "ECG", "Echocardiography", "Doppler study", "Mammography"
    ),
    "Microbiology" to listOf(
        "Blood culture", "Sputum culture", "Throat swab", "Wound swab", "Stool culture",
        "Malaria smear", "Dengue NS1/IgM", "Typhidot", "Hepatitis B/C screening", "HIV screening"
    ),
    "Special" to listOf(
        "Endoscopy", "Colonoscopy", "Biopsy", "Spirometry", "ABG", "Lumbar puncture",
        "Bone marrow", "Allergy testing", "Nerve conduction study", "EEG"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InvestigationPickerSheet(onDismiss: () -> Unit, onAdd: (List<String>) -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cs = MaterialTheme.colorScheme
    var category by remember { mutableStateOf("Labs") }
    var query by remember { mutableStateOf("") }
    val selected = remember { mutableStateListOf<String>() }
    val q = query.trim().lowercase(Locale.getDefault())
    val source = INVESTIGATION_GROUPS.firstOrNull { it.first == category }?.second ?: emptyList()
    val visible = if (q.isBlank()) source else INVESTIGATION_GROUPS.flatMap { it.second }.distinct()
        .filter { it.lowercase(Locale.getDefault()).contains(q) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = cs.surfaceContainer, contentColor = cs.onSurface) {
        LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Text("Pick investigations", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = cs.onSurface) }
            item { Text("Tick any number of tests, then tap Add selected.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search tests") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, null) } },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp)
                )
            }
            if (q.isBlank()) {
                item {
                    var catMenu by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(expanded = catMenu, onExpandedChange = { catMenu = !catMenu }) {
                        OutlinedTextField(
                            value = category,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Category") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(catMenu) },
                            modifier = Modifier.menuAnchor().fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            singleLine = true
                        )
                        ExposedDropdownMenu(expanded = catMenu, onDismissRequest = { catMenu = false }, shape = RoundedCornerShape(20.dp)) {
                            INVESTIGATION_GROUPS.forEach { (name, _) ->
                                DropdownMenuItem(text = { Text(name) }, onClick = { category = name; catMenu = false })
                            }
                        }
                    }
                }
            }
            items(visible) { name ->
                val checked = name in selected
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { c -> if (c) selected.add(name) else selected.remove(name) }
                    )
                    Text(name, fontSize = 14.sp)
                }
            }
            if (visible.isEmpty()) {
                item { Text("No test matches \"$query\".", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            item {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = { onAdd(selected.toList()) },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    enabled = selected.isNotEmpty(),
                    shape = RoundedCornerShape(20.dp)
                ) { Text(if (selected.isEmpty()) "Add selected" else "Add selected (${selected.size})") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScorePickerDialog(defs: List<ScoreDef>, customScores: List<com.pulse.emr.data.CustomScore>, onDismiss: () -> Unit, onApply: (String) -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cs = MaterialTheme.colorScheme
    var selected by remember { mutableStateOf<ScoreDef?>(null) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainer,
        contentColor = cs.onSurface
    ) {
        val def = selected
        if (def == null) {
            LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item { Text("Add clinical score", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = cs.onSurface) }
                item { Text("Pick a score, tick the criteria present, then tap \"Save this score\" to add it to this visit.", fontSize = 12.sp, color = cs.onSurfaceVariant) }
                if (defs.isEmpty()) {
                    item { Text("No scores are enabled. Turn them on in Settings → Clinical scores.", fontSize = 13.sp, color = cs.onSurfaceVariant) }
                }
                items(defs, key = { it.key }) { d ->
                    Surface(onClick = { selected = d }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = cs.surfaceContainerHigh, contentColor = cs.onSurface, border = androidx.compose.foundation.BorderStroke(1.dp, cs.outlineVariant)) {
                        Column(Modifier.padding(12.dp)) {
                            Text(d.title, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = cs.onSurface)
                            Text(d.subtitle, fontSize = 11.sp, color = cs.onSurfaceVariant)
                        }
                    }
                }
            }
        } else {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { selected = null }) { Text("← All scores") }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = cs.onSurface) }
                }
                Text(def.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                Text(def.subtitle, fontSize = 12.sp, color = cs.onSurfaceVariant)
                Text("Tick the criteria present, then save the score to this visit.", fontSize = 11.sp, color = cs.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                ScoreRunner(def.key, customScores) { result -> onApply(result.detail) }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InvestigationPickerSheet(onDismiss: () -> Unit, onAdd: (List<String>) -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cs = MaterialTheme.colorScheme
    var category by remember { mutableStateOf("Labs") }
    var query by remember { mutableStateOf("") }
    val selected = remember { mutableStateListOf<String>() }
    val q = query.trim().lowercase(Locale.getDefault())
    val source = INVESTIGATION_GROUPS.firstOrNull { it.first == category }?.second ?: emptyList()
    val visible = if (q.isBlank()) source else INVESTIGATION_GROUPS.flatMap { it.second }.distinct()
        .filter { it.lowercase(Locale.getDefault()).contains(q) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = cs.surfaceContainer, contentColor = cs.onSurface) {
        LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Text("Pick investigations", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = cs.onSurface) }
            item { Text("Tick any number of tests, then tap Add selected.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search tests") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, null) } },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp)
                )
            }
            if (q.isBlank()) {
                item {
                    var catMenu by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(expanded = catMenu, onExpandedChange = { catMenu = !catMenu }) {
                        OutlinedTextField(
                            value = category,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Category") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(catMenu) },
                            modifier = Modifier.menuAnchor().fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            singleLine = true
                        )
                        ExposedDropdownMenu(expanded = catMenu, onDismissRequest = { catMenu = false }, shape = RoundedCornerShape(20.dp)) {
                            INVESTIGATION_GROUPS.forEach { (name, _) ->
                                DropdownMenuItem(text = { Text(name) }, onClick = { category = name; catMenu = false })
                            }
                        }
                    }
                }
            }
            items(visible) { name ->
                val checked = name in selected
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { c -> if (c) selected.add(name) else selected.remove(name) }
                    )
                    Text(name, fontSize = 14.sp)
                }
            }
            if (visible.isEmpty()) {
                item { Text("No test matches \"$query\".", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            item {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = { onAdd(selected.toList()) },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    enabled = selected.isNotEmpty(),
                    shape = RoundedCornerShape(20.dp)
                ) { Text(if (selected.isEmpty()) "Add selected" else "Add selected (${selected.size})") }
            }
        }
    }
}
