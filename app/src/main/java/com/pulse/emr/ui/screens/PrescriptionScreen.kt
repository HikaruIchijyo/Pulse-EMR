package com.pulse.emr.ui.screens

import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.emr.data.RxItem
import com.pulse.emr.ui.PulseViewModel
import com.pulse.emr.ui.components.*
import com.pulse.emr.util.PdfGenerator
import com.pulse.emr.util.QrUtil
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrescriptionScreen(vm: PulseViewModel, visitId: Long, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by vm.settingsState.collectAsState()
    val presWithItems by vm.prescriptionForVisit(visitId).collectAsState(initial = null)

    var visit by remember { mutableStateOf<com.pulse.emr.data.Visit?>(null) }
    var patient by remember { mutableStateOf<com.pulse.emr.data.Patient?>(null) }
    var addType by remember { mutableStateOf<String?>(null) } // "IV" or "Oral" or "Other"
    var editItem by remember { mutableStateOf<RxItem?>(null) }

    LaunchedEffect(visitId) {
        val v = vm.getVisit(visitId)
        visit = v
        if (v != null) {
            patient = vm.getPatient(v.patientIdFk)
            vm.ensurePrescription(v.id, v.patientIdFk) {}
        }
    }

    val p = presWithItems?.prescription
    val items = presWithItems?.items ?: emptyList()
    val v = visit
    val pt = patient

    // Single list (no separate injection/oral/inhaler sections)

    fun generatePdf(andPrint: Boolean) {
        val pres = p ?: return
        val vv = v ?: return
        val pat = pt ?: return
        scope.launch {
            val file = withContext(Dispatchers.IO) {
                PdfGenerator.generate(context, settings.profile, settings.letterhead, pat, vv, pres, items)
            }
            if (andPrint) {
                val pm = context.getSystemService(PrintManager::class.java)
                val adapter = PdfGenerator.PrintAdapter(file)
                pm.print("Pulse-${pres.refNo}", adapter, PrintAttributes.Builder().build())
            } else {
                // PDF button should open print screen (per request)
                val pm = context.getSystemService(PrintManager::class.java)
                val adapter = PdfGenerator.PrintAdapter(file)
                pm.print("Pulse-${pres.refNo}", adapter, PrintAttributes.Builder().build())
            }
        }
    }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 120.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            ScreenHeader("Treatment plan", p?.refNo ?: "Preparing...", onBack = onBack, trailing = {
                IconBox(Icons.Rounded.Share, "Share PDF") { generatePdf(false) }
            })
        }

        item {
            PulseCard {
                Text(pt?.name ?: "Patient", fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text("${pt?.patientId ?: ""} · Visit #${v?.visitNumber ?: "-"}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                if (!v?.provisionalDiagnosis.isNullOrBlank()) Text("Dx: ${v?.provisionalDiagnosis}", fontSize = 13.sp, maxLines = 2)
                if (!v?.clinicalScores.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text("Clinical scores", fontWeight = FontWeight.Medium, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    Text(v?.clinicalScores ?: "", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // QR (offline, contains full prescription text)
        item {
            if (p != null && v != null && pt != null) {
                val qrText = remember(p, v, pt, items) { QrUtil.prescriptionText(settings.profile, pt, v, p, items) }
                val qrBmp = remember(qrText) { QrUtil.makeQr(qrText) }
                PulseCard {
                    Text("Prescription QR (offline)", fontWeight = FontWeight.SemiBold)
                    Text("Scan to view full prescription data. No internet/server needed.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    if (qrBmp != null) {
                        Image(bitmap = qrBmp.asImageBitmap(), contentDescription = "Prescription QR", modifier = Modifier.size(180.dp).align(Alignment.CenterHorizontally))
                    } else {
                        Text("QR could not be generated for this prescription.", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { generatePdf(false) }, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Rounded.PictureAsPdf, null); Spacer(Modifier.width(6.dp)); Text("PDF")
                }
                Button(onClick = { generatePdf(true) }, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Rounded.Print, null); Spacer(Modifier.width(6.dp)); Text("Print")
                }
            }
        }

        item { SectionHeader("Treatment plan (medicines)", "Add") { addType = "Any" } }
        item {
            PulseCard {
                Text("One list for all medicines. Select injection/oral/inhaler type when adding.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (items.isEmpty()) {
            item { PulseCard { Text("No medicines added.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp) } }
        } else {
            items(items, key = { it.id }) { item -> RxRow(item, onEdit = { editItem = item }, onDelete = { vm.deleteRxItem(item) }) }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Button(onClick = { addType = "Any" }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(8.dp)); Text("Add medicine")
            }
        }
    }

    val type = addType
    if (type != null || editItem != null) {
        val defaultRoute = when (type) { "IV" -> "IV"; "Oral" -> "oral"; "Other" -> "topical"; else -> (editItem?.route ?: "oral") }
        val defaultForm = when (type) { "IV" -> "Inj"; "Oral" -> "Tab"; "Other" -> "Cream"; else -> (editItem?.dosageForm ?: "Tab") }
        PrescriptionRxItemSheet(existing = editItem, defaultRoute = defaultRoute, defaultForm = defaultForm, onDismiss = { addType = null; editItem = null }, onSave = { item ->
            val pres = p ?: return@PrescriptionRxItemSheet
            vm.saveRxItem(item.copy(prescriptionId = pres.id))
            addType = null; editItem = null
        })
    }
}

@Composable
private fun RxRow(item: RxItem, onEdit: () -> Unit, onDelete: () -> Unit) {
    val isInjection = item.route.equals("IV", true) || item.route.equals("IM", true) || item.route.equals("SC", true) || item.dosageForm.equals("Inj", true) || item.dosageForm.equals("Infusion", true)
    val line = buildString {
        append(item.dosageForm)
        if (item.name.isNotBlank()) append(" ").append(item.name)
        if (item.strength.isNotBlank()) append(" ").append(item.strength)
        if (isInjection && item.fluid.isNotBlank()) append(" in ").append(item.fluid)
        else if (item.dose.isNotBlank()) append(" - ").append(item.dose)
    }.trim()
    val meta = listOfNotNull(item.route.takeIf { it.isNotBlank() }, item.frequency.takeIf { it.isNotBlank() }, item.duration.takeIf { it.isNotBlank() }).joinToString(" · ")
    PulseCard {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(line, fontWeight = FontWeight.Medium, maxLines = 2)
                Text(meta.ifBlank { "No details" }, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                if (item.instruction.isNotBlank()) Text(item.instruction, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, maxLines = 2)
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) { Icon(Icons.Rounded.Edit, "Edit") }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) { Icon(Icons.Rounded.DeleteOutline, "Delete", tint = MaterialTheme.colorScheme.error) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrescriptionRxItemSheet(existing: RxItem?, defaultRoute: String = "oral", defaultForm: String = "Tab", onDismiss: () -> Unit, onSave: (RxItem) -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var form by remember { mutableStateOf(existing?.dosageForm ?: defaultForm) }
    var name by remember { mutableStateOf(existing?.name ?: "") }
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

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Text(if (existing == null) "Add medicine" else "Edit medicine", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold) }
            item { Text("One form for all types. Pick type/route and fields adjust.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExposedDropdownMenuBox(expanded = formMenu, onExpandedChange = { formMenu = !formMenu }, modifier = Modifier.weight(1f)) {
                        OutlinedTextField(value = form, onValueChange = {}, readOnly = true, label = { Text("Type / Form") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(formMenu) }, modifier = Modifier.menuAnchor().fillMaxWidth(), shape = RoundedCornerShape(12.dp), singleLine = true)
                        ExposedDropdownMenu(expanded = formMenu, onDismissRequest = { formMenu = false }) { forms.forEach { f -> DropdownMenuItem(text = { Text(f) }, onClick = { form = f; formMenu = false }) } }
                    }
                    ExposedDropdownMenuBox(expanded = routeMenu, onExpandedChange = { routeMenu = !routeMenu }, modifier = Modifier.weight(1f)) {
                        OutlinedTextField(value = route, onValueChange = {}, readOnly = true, label = { Text("Route") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(routeMenu) }, modifier = Modifier.menuAnchor().fillMaxWidth(), shape = RoundedCornerShape(12.dp), singleLine = true)
                        ExposedDropdownMenu(expanded = routeMenu, onDismissRequest = { routeMenu = false }) { routes.forEach { r -> DropdownMenuItem(text = { Text(r) }, onClick = { route = r; routeMenu = false }) } }
                    }
                }
            }
            item { Field("Medicine name *", name, { name = it }, placeholder = if (isInjectionLike()) "e.g. Paracetamol" else "e.g. Amoxicillin") }
            if (isInjectionLike()) {
                item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { SmallField("Strength (amount)", strength, { strength = it }, Modifier.weight(1f), "1g / 500mg"); SmallField("Frequency", freq, { freq = it }, Modifier.weight(1f), "stat / TDS") } }
                item {
                    ExposedDropdownMenuBox(expanded = fluidMenu, onExpandedChange = { fluidMenu = !fluidMenu }) {
                        OutlinedTextField(value = fluid, onValueChange = { fluid = it }, label = { Text("Fluid (optional)") }, placeholder = { Text("100ml Normal saline") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(fluidMenu) }, modifier = Modifier.menuAnchor().fillMaxWidth(), shape = RoundedCornerShape(12.dp), singleLine = true)
                        ExposedDropdownMenu(expanded = fluidMenu, onDismissRequest = { fluidMenu = false }) { fluids.forEach { f -> DropdownMenuItem(text = { Text(f) }, onClick = { fluid = f; fluidMenu = false }) } }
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
                Button(onClick = { onSave((existing ?: RxItem(prescriptionId = 0)).copy(dosageForm = form, name = name.trim(), strength = strength.trim(), dose = finalDose, route = route.trim(), frequency = freq.trim(), duration = duration.trim(), instruction = instr.trim(), fluid = if (isInjectionLike()) fluid.trim() else "")) }, enabled = name.isNotBlank(), modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) { Text("Save medicine") }
            }
        }
    }
}
