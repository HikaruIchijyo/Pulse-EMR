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

    val ivItems = items.filter { it.route.equals("IV", true) || it.route.equals("IM", true) || it.route.equals("SC", true) }
    val oralItems = items.filter { it.route.equals("oral", true) || it.route.equals("sublingual", true) }
    val otherItems = items.filter { it !in ivItems && it !in oralItems }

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
                val uri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(share, "Share prescription"))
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

        item { SectionHeader("IV / Injectable medicines", "Add") { addType = "IV" } }
        if (ivItems.isEmpty()) {
            item { PulseCard { Text("No IV/injectable medicines added.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp) } }
        } else {
            items(ivItems, key = { it.id }) { item -> RxRow(item, onEdit = { editItem = item }, onDelete = { vm.deleteRxItem(item) }) }
        }

        item { SectionHeader("Oral medicines", "Add") { addType = "Oral" } }
        if (oralItems.isEmpty()) {
            item { PulseCard { Text("No oral medicines added.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp) } }
        } else {
            items(oralItems, key = { it.id }) { item -> RxRow(item, onEdit = { editItem = item }, onDelete = { vm.deleteRxItem(item) }) }
        }

        item { SectionHeader("Other / topical / inhaled", "Add") { addType = "Other" } }
        if (otherItems.isEmpty()) {
            item { PulseCard { Text("No other medicines added.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp) } }
        } else {
            items(otherItems, key = { it.id }) { item -> RxRow(item, onEdit = { editItem = item }, onDelete = { vm.deleteRxItem(item) }) }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Button(onClick = { addType = "Oral" }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) {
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
    PulseCard {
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
    val forms = listOf("Tab", "Cap", "Syp", "Inj", "Infusion", "Drops", "Cream", "Oint", "Inhaler", "Neb")
    var formMenu by remember { mutableStateOf(false) }
    var routeMenu by remember { mutableStateOf(false) }
    val routes = listOf("oral", "IV", "IM", "SC", "topical", "inhale", "nebulized", "sublingual", "PR")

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
            item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { SmallField("Frequency", freq, { freq = it }, Modifier.weight(1f), "TDS / once"); SmallField("Duration", duration, { duration = it }, Modifier.weight(1f), "5 days / stat") } }
            item { Field("Instructions / caution", instr, { instr = it }, placeholder = "after meals, slow IV, etc.") }
            item {
                Button(onClick = { onSave((existing ?: RxItem(prescriptionId = 0)).copy(dosageForm = form, name = name.trim(), strength = strength.trim(), dose = dose.trim(), route = route.trim(), frequency = freq.trim(), duration = duration.trim(), instruction = instr.trim())) }, enabled = name.isNotBlank(), modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) { Text("Save medicine") }
            }
        }
    }
}
