package com.pulse.emr.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.*
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.emr.data.Patient
import com.pulse.emr.data.RxItem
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

    var complaints by remember { mutableStateOf("") }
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
    var diagnosis by remember { mutableStateOf("") }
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
    var showPatientPicker by remember { mutableStateOf(false) }
    var templateMenu by remember { mutableStateOf(false) }

    LaunchedEffect(visitIdArg, patientIdArg) {
        if (loaded) return@LaunchedEffect
        if (visitIdArg != 0L) {
            val v = vm.getVisit(visitIdArg)
            if (v != null) {
                visitId = v.id; patientIdFk = v.patientIdFk; visitDate = v.visitDate; visitNumber = v.visitNumber
                complaints = v.presentingComplaints
                selectedTemplate = detectTemplate(v.history)
                val parsed = parseHistoryToBlocks(v.history)
                historyValues = parsed.first
                historyFree = parsed.second
                examValues = parseExamToBlocks(v.findings)
                shownExam = (DEFAULT_EXAM + examValues.keys).toSet()
                diagnosis = v.provisionalDiagnosis; investigations = v.investigations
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
            presentingComplaints = complaints.trim(), history = composeHistory(), findings = composeExam(),
            provisionalDiagnosis = diagnosis.trim(), investigations = investigations.trim(), treatmentPlan = treatment.trim(), advice = advice.trim(), clinicalScores = clinicalScores.trim(),
            followUpDate = fup, followUpStatus = status
        )
    }

    fun save(andPrescription: Boolean, stay: Boolean = false, after: ((Long) -> Unit)? = null) {
        if (patientIdFk == 0L) { showPatientPicker = true; return }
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
        item { Field("Presenting complaint", complaints, { complaints = it }, lines = 2, placeholder = "Chief complaint (default shown)") }
        item {
            PulseCard {
                Text("History template", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                ExposedDropdownMenuBox(expanded = templateMenu, onExpandedChange = { templateMenu = !templateMenu }) {
                    OutlinedTextField(
                        value = selectedTemplate, onValueChange = {}, readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(templateMenu) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(), shape = RoundedCornerShape(12.dp), singleLine = true,
                        label = { Text("Template") }
                    )
                    ExposedDropdownMenu(expanded = templateMenu, onDismissRequest = { templateMenu = false }) {
                        HISTORY_TEMPLATES.forEach { t ->
                            DropdownMenuItem(text = { Text(t.name) }, onClick = { selectedTemplate = t.name; templateMenu = false })
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                when {
                    template.name == "None" -> Text("No history template selected. Presenting complaint will be saved.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    template.fields.isEmpty() -> Field("History (free text)", historyFree, { historyFree = it }, lines = 5, placeholder = "Write history...")
                    else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        template.fields.forEach { field ->
                            SmallField(field, historyValues[field] ?: "", { v -> historyValues = historyValues + (field to v) }, Modifier.fillMaxWidth(), "Enter $field")
                        }
                        Spacer(Modifier.height(4.dp))
                        Field("Additional notes (optional)", historyFree, { historyFree = it }, lines = 2, placeholder = "Any extra history note")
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
        item { Field("Provisional diagnosis", diagnosis, { diagnosis = it }, lines = 2) }
        item { Field("Investigations", investigations, { investigations = it }, lines = 2) }

        item { SectionHeader("Clinical scores", "Add score") { showScorePicker = true } }
        item {
            PulseCard {
                Text("Add calculated scores (Alvarado/MANTRELS, Ranson, CURB-65, Wells, GCS, NEWS2 etc.). They appear on prescription.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Field("Scores / criteria summary", clinicalScores, { clinicalScores = it }, lines = 4, placeholder = "e.g. Alvarado (MANTRELS): 7/10 (Migration +1, Anorexia +1, Tenderness RLQ +2, Leukocytosis +2, Shift to left +1) — Probable appendicitis")
            }
        }

        item { SectionHeader("Plan & Follow-up") }
        item { Field("Treatment plan summary", treatment, { treatment = it }, lines = 2, placeholder = "Short summary (medicines added below)") }
        item { Field("Advice", advice, { advice = it }, lines = 2) }
        item { Field("Follow-up date (YYYY-MM-DD)", followUp, { followUp = it }, placeholder = "2026-12-20") }

        // TREATMENT PLAN (same screen)
        item { SectionHeader("Treatment plan (medicines)", "Add") {
            if (visitId == 0L || pres == null) { pendingRxType = "Oral"; save(andPrescription = false, stay = true) {} } else addRxType = "Oral"
        } }
        item {
            Text("Medicines are sectioned in the prescription. Empty history/exam fields use sensible defaults.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val ivItems = rxItemsDb.filter { it.route.equals("IV", true) || it.route.equals("IM", true) || it.route.equals("SC", true) }
        val oralItems = rxItemsDb.filter { it.route.equals("oral", true) || it.route.equals("sublingual", true) }
        val otherItems = rxItemsDb.filter { it !in ivItems && it !in oralItems }

        item { RxSectionCard("IV / Injectable", ivItems, onAdd = { if (visitId == 0L || pres == null) { pendingRxType = "IV"; save(false, stay = true) {} } else addRxType = "IV" }, onEdit = { editRx = it }, onDelete = { vm.deleteRxItem(it) }) }
        item { RxSectionCard("Oral medicines", oralItems, onAdd = { if (visitId == 0L || pres == null) { pendingRxType = "Oral"; save(false, stay = true) {} } else addRxType = "Oral" }, onEdit = { editRx = it }, onDelete = { vm.deleteRxItem(it) }) }
        item { RxSectionCard("Other / topical / inhaled", otherItems, onAdd = { if (visitId == 0L || pres == null) { pendingRxType = "Other"; save(false, stay = true) {} } else addRxType = "Other" }, onEdit = { editRx = it }, onDelete = { vm.deleteRxItem(it) }) }

        item { Spacer(Modifier.height(6.dp)) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { save(false) }, modifier = Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(16.dp)) {
                    Icon(Icons.Rounded.Save, null); Spacer(Modifier.width(6.dp)); Text("Save visit")
                }
                Button(onClick = {
                    save(true)
                }, modifier = Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(16.dp), enabled = patientIdFk != 0L) {
                    Icon(Icons.Rounded.Description, null); Spacer(Modifier.width(6.dp)); Text("Prescription / PDF")
                }
            }
        }
        item { Text("Visit time: ${df.format(Date(visitDate))}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }

    if (showAddExam) {
        AlertDialog(
            onDismissRequest = { showAddExam = false },
            confirmButton = { TextButton(onClick = { showAddExam = false }) { Text("Done") } },
            title = { Text("Add examination systems") },
            text = {
                LazyColumn {
                    items(EXAM_SYSTEMS.map { it.first }) { sys ->
                        val checked = sys in shownExam
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = checked, onCheckedChange = { c -> shownExam = if (c) shownExam + sys else shownExam - sys })
                            Text(sys)
                        }
                    }
                }
            }
        )
    }

    val rxType = addRxType
    if ((rxType != null || editRx != null) && pres != null) {
        val defaultRoute = when (rxType) { "IV" -> "IV"; "Oral" -> "oral"; "Other" -> "topical"; else -> (editRx?.route ?: "oral") }
        val defaultForm = when (rxType) { "IV" -> "Inj"; "Oral" -> "Tab"; "Other" -> "Cream"; else -> (editRx?.dosageForm ?: "Tab") }
        VisitRxItemSheet(existing = editRx, defaultRoute = defaultRoute, defaultForm = defaultForm, onDismiss = { addRxType = null; editRx = null }, onSave = { item ->
            vm.saveRxItem(item.copy(prescriptionId = pres.id))
            addRxType = null; editRx = null
        })
    }

    if (showPatientPicker) {
        AlertDialog(
            onDismissRequest = { showPatientPicker = false },
            confirmButton = { TextButton(onClick = { showPatientPicker = false }) { Text("Close") } },
            title = { Text("Select patient") },
            text = {
                LazyColumn {
                    items(patients, key = { it.id }) { p ->
                        ListRow(initials(p.name), p.name, p.patientId, onClick = { patient = p; patientIdFk = p.id; showPatientPicker = false })
                    }
                }
            }
        )
    }
    if (showScorePicker) {
        ScorePickerDialog(
            onDismiss = { showScorePicker = false },
            onApply = { block -> clinicalScores = if (clinicalScores.isBlank()) block else clinicalScores.trimEnd() + "\n" + block; showScorePicker = false }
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
private fun ScorePickerDialog(onDismiss: () -> Unit, onApply: (String) -> Unit) {
    val tabs = listOf("Alvarado","Ranson","CURB-65","Wells DVT","Centor","GCS","NEWS2")
    var tab by remember { mutableStateOf(0) }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        title = { Text("Add clinical score") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                ScrollableTabRow(selectedTabIndex = tab, edgePadding = 0.dp, containerColor = MaterialTheme.colorScheme.surface) {
                    tabs.forEachIndexed { i, name -> Tab(selected = tab==i, onClick = { tab = i }, text = { Text(name, maxLines = 1, fontSize = 12.sp) }) }
                }
                Spacer(Modifier.height(8.dp))
                when (tab) {
                    0 -> AlvaradoMini(onApply)
                    1 -> RansonMini(onApply)
                    2 -> CurbMini(onApply)
                    3 -> WellsMini(onApply)
                    4 -> CentorMini(onApply)
                    5 -> GcsMini(onApply)
                    6 -> News2Mini(onApply)
                }
            }
        }
    )
}

@Composable private fun MiniRow(label:String, points:Int, checked:Boolean, onChange:(Boolean)->Unit){
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked=checked,onCheckedChange=onChange)
        Text(label, modifier=Modifier.weight(1f), fontSize=13.sp)
        Text((if(points>=0) "+" else "")+"$points", fontSize=12.sp, color=MaterialTheme.colorScheme.primary)
    }
}
@Composable private fun MiniResult(text:String, onApply:(String)->Unit){
    Spacer(Modifier.height(6.dp))
    Text(text, fontSize=12.sp, color=MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(6.dp))
    Button(onClick={ onApply(text) }, modifier=Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) { Text("Insert into clinical scores") }
}

@Composable private fun AlvaradoMini(onApply:(String)->Unit){
    var m by remember{mutableStateOf(false)}; var a by remember{mutableStateOf(false)}; var n by remember{mutableStateOf(false)}
    var t by remember{mutableStateOf(false)}; var r by remember{mutableStateOf(false)}; var e by remember{mutableStateOf(false)}
    var l by remember{mutableStateOf(false)}; var s by remember{mutableStateOf(false)}
    val score=(if(m)1 else 0)+(if(a)1 else 0)+(if(n)1 else 0)+(if(t)2 else 0)+(if(r)1 else 0)+(if(e)1 else 0)+(if(l)2 else 0)+(if(s)1 else 0)
    val interp = when{score<=4->"Low risk (1-4): less likely"; score<=6->"Equivocal (5-6): possible"; score<=8->"Probable (7-8)"; else->"Very probable (9-10)"}
    val pos = listOfNotNull("Migration".takeIf{m},"Anorexia".takeIf{a},"Nausea/vomiting".takeIf{n},"Tenderness RLQ".takeIf{t},"Rebound".takeIf{r},"Elevated temp".takeIf{e},"Leukocytosis".takeIf{l},"Shift to left".takeIf{s})
    Column { MiniRow("M Migration of pain to RIF",1,m,{m=it}); MiniRow("A Anorexia",1,a,{a=it}); MiniRow("N Nausea/vomiting",1,n,{n=it}); MiniRow("T Tenderness in RIF",2,t,{t=it}); MiniRow("R Rebound tenderness",1,r,{r=it}); MiniRow("E Elevated temperature",1,e,{e=it}); MiniRow("L Leukocytosis",2,l,{l=it}); MiniRow("S Shift to left",1,s,{s=it})
        MiniResult("Alvarado (MANTRELS) $score/10 — $interp. Positive: ${pos.ifEmpty{listOf("none")}.joinToString(", ")}.", onApply) }
}
@Composable private fun RansonMini(onApply:(String)->Unit){
    var age by remember{mutableStateOf(false)}; var wbc by remember{mutableStateOf(false)}; var glu by remember{mutableStateOf(false)}; var ast by remember{mutableStateOf(false)}; var ldh by remember{mutableStateOf(false)}
    var hct by remember{mutableStateOf(false)}; var bun by remember{mutableStateOf(false)}; var ca by remember{mutableStateOf(false)}; var pao2 by remember{mutableStateOf(false)}; var base by remember{mutableStateOf(false)}; var fluid by remember{mutableStateOf(false)}
    val score=listOf(age,wbc,glu,ast,ldh,hct,bun,ca,pao2,base,fluid).count{it}
    val interp=when{score<=2->"Mild (0-2)"; score<=4->"Moderate (3-4)"; score<=6->"Severe (5-6)"; else->"Very severe (7-11)"}
    val pos=listOfNotNull("Age>55".takeIf{age},"WBC>16000".takeIf{wbc},"Glucose>200".takeIf{glu},"AST>250".takeIf{ast},"LDH>350".takeIf{ldh},"Hct fall>10%".takeIf{hct},"BUN rise>5".takeIf{bun},"Ca<8".takeIf{ca},"PaO2<60".takeIf{pao2},"Base deficit>4".takeIf{base},"Fluid sequestration>6L".takeIf{fluid})
    Column { Text("Admission", fontWeight=FontWeight.Medium, fontSize=12.sp); MiniRow("Age>55",1,age,{age=it}); MiniRow("WBC>16000",1,wbc,{wbc=it}); MiniRow("Glucose>200 mg/dL",1,glu,{glu=it}); MiniRow("AST>250",1,ast,{ast=it}); MiniRow("LDH>350",1,ldh,{ldh=it})
        Text("48 hours", fontWeight=FontWeight.Medium, fontSize=12.sp); MiniRow("Hct fall >10%",1,hct,{hct=it}); MiniRow("BUN rise >5 mg/dL",1,bun,{bun=it}); MiniRow("Calcium <8 mg/dL",1,ca,{ca=it}); MiniRow("PaO2 <60 mmHg",1,pao2,{pao2=it}); MiniRow("Base deficit >4 mEq/L",1,base,{base=it}); MiniRow("Fluid sequestration >6 L",1,fluid,{fluid=it})
        MiniResult("Ranson criteria (pancreatitis) $score/11 — $interp. Positive: ${pos.ifEmpty{listOf("none")}.joinToString(", ")}.", onApply) }
}
@Composable private fun CurbMini(onApply:(String)->Unit){
    var c by remember{mutableStateOf(false)}; var u by remember{mutableStateOf(false)}; var r by remember{mutableStateOf(false)}; var b by remember{mutableStateOf(false)}; var a by remember{mutableStateOf(false)}
    val score=listOf(c,u,r,b,a).count{it}; val interp=when{score<=1->"Low (0-1): outpatient considered"; score==2->"Moderate (2)"; else->"Severe (3-5): admit/ICU consider"}
    val pos=listOfNotNull("Confusion".takeIf{c},"Urea high".takeIf{u},"RR>=30".takeIf{r},"Low BP".takeIf{b},"Age>=65".takeIf{a})
    Column { MiniRow("Confusion",1,c,{c=it}); MiniRow("Urea >19 mg/dL",1,u,{u=it}); MiniRow("RR >=30/min",1,r,{r=it}); MiniRow("SBP<90 or DBP<=60",1,b,{b=it}); MiniRow("Age >=65",1,a,{a=it}); MiniResult("CURB-65 $score/5 — $interp. Positive: ${pos.ifEmpty{listOf("none")}.joinToString(", ")}.", onApply) }
}
@Composable private fun WellsMini(onApply:(String)->Unit){
    var cancer by remember{mutableStateOf(false)}; var par by remember{mutableStateOf(false)}; var bed by remember{mutableStateOf(false)}; var tend by remember{mutableStateOf(false)}; var swell by remember{mutableStateOf(false)}; var calf by remember{mutableStateOf(false)}; var pit by remember{mutableStateOf(false)}; var veins by remember{mutableStateOf(false)}; var prev by remember{mutableStateOf(false)}; var alt by remember{mutableStateOf(false)}
    val score=listOf(cancer,par,bed,tend,swell,calf,pit,veins,prev).count{it} + if(alt) -2 else 0
    val interp=when{score<=0->"Low probability"; score<=2->"Moderate probability"; else->"High probability (DVT likely)"}
    Column { MiniRow("Active cancer",1,cancer,{cancer=it}); MiniRow("Paralysis/paresis/plaster",1,par,{par=it}); MiniRow("Bedridden >3d / major surgery",1,bed,{bed=it}); MiniRow("Deep vein tenderness",1,tend,{tend=it}); MiniRow("Entire leg swollen",1,swell,{swell=it}); MiniRow("Calf swelling >3cm",1,calf,{calf=it}); MiniRow("Pitting edema (symptomatic leg)",1,pit,{pit=it}); MiniRow("Collateral superficial veins",1,veins,{veins=it}); MiniRow("Previous DVT",1,prev,{prev=it}); MiniRow("Alternative diagnosis as likely", -2,alt,{alt=it}); MiniResult("Wells DVT score $score — $interp.", onApply) }
}
@Composable private fun CentorMini(onApply:(String)->Unit){
    var fever by remember{mutableStateOf(false)}; var ex by remember{mutableStateOf(false)}; var nodes by remember{mutableStateOf(false)}; var cough by remember{mutableStateOf(false)}; var age by remember{mutableStateOf(1)}
    val score=listOf(fever,ex,nodes,cough).count{it} + when(age){0->1;2->-1;else->0}
    val interp=when{score<=0->"Low risk"; score<=1->"Low risk"; score<=3->"Intermediate (test/culture)"; else->"High risk (>=4)"}
    Column { MiniRow("Fever/history of fever",1,fever,{fever=it}); MiniRow("Tonsillar exudates/swelling",1,ex,{ex=it}); MiniRow("Tender anterior cervical nodes",1,nodes,{nodes=it}); MiniRow("Absence of cough",1,cough,{cough=it}); Row{ FilterChip(selected=age==0,onClick={age=0},label={Text("Age 3-14 (+1)")}); Spacer(Modifier.width(6.dp)); FilterChip(selected=age==1,onClick={age=1},label={Text("15-44 (0)")}); Spacer(Modifier.width(6.dp)); FilterChip(selected=age==2,onClick={age=2},label={Text(">=45 (-1)")}) }
        MiniResult("Centor/McIsaac $score — $interp.", onApply) }
}
@Composable private fun GcsMini(onApply:(String)->Unit){
    var e by remember{mutableStateOf(4f)}; var v by remember{mutableStateOf(5f)}; var m by remember{mutableStateOf(6f)}
    val total=e.toInt()+v.toInt()+m.toInt(); val interp=when{total>=13->"Mild"; total>=9->"Moderate"; else->"Severe"}
    Column { Text("E ${e.toInt()}  V ${v.toInt()}  M ${m.toInt()} = $total/15", fontWeight=FontWeight.Medium); Slider(value=e,onValueChange={e=it},valueRange=1f..4f,steps=2); Slider(value=v,onValueChange={v=it},valueRange=1f..5f,steps=3); Slider(value=m,onValueChange={m=it},valueRange=1f..6f,steps=4); MiniResult("GCS E${e.toInt()}V${v.toInt()}M${m.toInt()} = $total/15 — $interp.", onApply) }
}
@Composable private fun News2Mini(onApply:(String)->Unit){
    var rr by remember{mutableStateOf("")}; var spo2 by remember{mutableStateOf("")}; var temp by remember{mutableStateOf("")}; var sbp by remember{mutableStateOf("")}; var pulse by remember{mutableStateOf("")}; var avpu by remember{mutableStateOf(false)}
    fun s(v:String)=v.trim().toDoubleOrNull()
    val score=listOfNotNull(s(rr)?.let{when{it<=8->3;it<=11->1;it<=20->0;it<=24->2;else->3}}, s(spo2)?.let{when{it<=91->3;it<=93->2;it<=95->1;else->0}}, s(temp)?.let{when{it<=35.0->3;it<=36.0->1;it<=38.0->0;it<=39.0->1;else->2}}, s(sbp)?.let{when{it<=90->3;it<=100->2;it<=110->1;it<=219->0;else->3}}, s(pulse)?.let{when{it<=40->3;it<=50->1;it<=90->0;it<=110->1;it<=130->2;else->3}}, if(avpu) 3 else 0).sum()
    val interp=when{score>=7->"High (>=7)"; score>=5->"Medium (5-6)"; score>=1->"Low (1-4)"; else->"0"}
    Column { Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){ SmallField("RR",rr,{rr=it},Modifier.weight(1f)); SmallField("SpO2",spo2,{spo2=it},Modifier.weight(1f)); SmallField("Temp",temp,{temp=it},Modifier.weight(1f)) }
        Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){ SmallField("SBP",sbp,{sbp=it},Modifier.weight(1f)); SmallField("Pulse",pulse,{pulse=it},Modifier.weight(1f)); Spacer(Modifier.weight(1f)) }
        Row(verticalAlignment=Alignment.CenterVertically){ Checkbox(avpu,{avpu=it}); Text("New confusion / V,P,U", fontSize=12.sp) }
        MiniResult("NEWS2 $score — $interp.", onApply) }
}
@Composable
private fun RxRow(item: RxItem, onEdit: () -> Unit, onDelete: () -> Unit) {
    Row(verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) {
            Text("${item.dosageForm} ${item.name} ${item.strength}".trim(), fontWeight = FontWeight.Medium, maxLines = 1)
            Text(listOf(item.dose, item.route, item.frequency, item.duration).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "No dose details" }, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            if (item.instruction.isNotBlank()) Text(item.instruction, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, maxLines = 2)
        }
        IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) { Icon(Icons.Rounded.Edit, "Edit") }
        IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) { Icon(Icons.Rounded.DeleteOutline, "Delete", tint = MaterialTheme.colorScheme.error) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VisitRxItemSheet(existing: RxItem?, defaultRoute: String = "oral", defaultForm: String = "Tab", onDismiss: () -> Unit, onSave: (RxItem) -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var form by remember { mutableStateOf(existing?.dosageForm ?: defaultForm) }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var strength by remember { mutableStateOf(existing?.strength ?: "") }
    var dose by remember { mutableStateOf(existing?.dose ?: "") }
    var route by remember { mutableStateOf(existing?.route ?: defaultRoute) }
    var freq by remember { mutableStateOf(existing?.frequency ?: "") }
    var duration by remember { mutableStateOf(existing?.duration ?: "") }
    var instr by remember { mutableStateOf(existing?.instruction ?: "") }
    val forms = listOf("Tab", "Cap", "Syrup", "Inj", "Infusion", "Drops", "Cream", "Oint", "Inhaler", "Neb", "Powder")
    val routes = listOf("oral", "IV", "IM", "SC", "topical", "inhale", "nebulized", "sublingual", "PR")
    val freqs = listOf("OD (once daily)", "BD (twice daily)", "TDS (3 times/day)", "QID (4 times/day)", "HS (at bedtime)", "PRN (as needed)", "STAT (once now)", "q6h", "q8h", "q12h", "weekly")
    var formMenu by remember { mutableStateOf(false) }
    var routeMenu by remember { mutableStateOf(false) }
    var freqMenu by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Text(if (existing == null) "Add medicine" else "Edit medicine", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExposedDropdownMenuBox(expanded = formMenu, onExpandedChange = { formMenu = !formMenu }, modifier = Modifier.weight(1f)) {
                        OutlinedTextField(value = form, onValueChange = {}, readOnly = true, label = { Text("Form") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(formMenu) }, modifier = Modifier.menuAnchor().fillMaxWidth(), shape = RoundedCornerShape(12.dp), singleLine = true)
                        ExposedDropdownMenu(expanded = formMenu, onDismissRequest = { formMenu = false }) { forms.forEach { f -> DropdownMenuItem(text = { Text(f) }, onClick = { form = f; formMenu = false }) } }
                    }
                    ExposedDropdownMenuBox(expanded = routeMenu, onExpandedChange = { routeMenu = !routeMenu }, modifier = Modifier.weight(1f)) {
                        OutlinedTextField(value = route, onValueChange = {}, readOnly = true, label = { Text("Route") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(routeMenu) }, modifier = Modifier.menuAnchor().fillMaxWidth(), shape = RoundedCornerShape(12.dp), singleLine = true)
                        ExposedDropdownMenu(expanded = routeMenu, onDismissRequest = { routeMenu = false }) { routes.forEach { r -> DropdownMenuItem(text = { Text(r) }, onClick = { route = r; routeMenu = false }) } }
                    }
                }
            }
            item { Field("Medicine name *", name, { name = it }, placeholder = "e.g. Paracetamol / Normal Saline") }
            item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { SmallField("Strength", strength, { strength = it }, Modifier.weight(1f), "500 mg / 100ml"); SmallField("Dose", dose, { dose = it }, Modifier.weight(1f), "1 tab / 100ml") } }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExposedDropdownMenuBox(expanded = freqMenu, onExpandedChange = { freqMenu = !freqMenu }, modifier = Modifier.weight(1f)) {
                        OutlinedTextField(value = freq, onValueChange = { freq = it }, label = { Text("Frequency") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(freqMenu) }, modifier = Modifier.menuAnchor().fillMaxWidth(), shape = RoundedCornerShape(12.dp), singleLine = true)
                        ExposedDropdownMenu(expanded = freqMenu, onDismissRequest = { freqMenu = false }) { freqs.forEach { f -> DropdownMenuItem(text = { Text(f) }, onClick = { freq = f; freqMenu = false }) } }
                    }
                    SmallField("Duration", duration, { duration = it }, Modifier.weight(1f), "5 days / stat")
                }
            }
            item { Field("Instructions / caution", instr, { instr = it }, placeholder = "after meals, slow IV, etc.") }
            item {
                Button(onClick = { onSave((existing ?: RxItem(prescriptionId = 0)).copy(dosageForm = form, name = name.trim(), strength = strength.trim(), dose = dose.trim(), route = route.trim(), frequency = freq.trim(), duration = duration.trim(), instruction = instr.trim())) }, enabled = name.isNotBlank(), modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) { Text("Save medicine") }
            }
        }
    }
}
