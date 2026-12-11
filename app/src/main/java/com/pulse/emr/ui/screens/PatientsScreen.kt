package com.pulse.emr.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.emr.data.Patient
import com.pulse.emr.ui.PulseViewModel
import com.pulse.emr.ui.components.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientsScreen(vm: PulseViewModel, onOpen: (Long) -> Unit, onNewPatient: () -> Unit = {}) {
    val q by vm.query.collectAsState()
    val patients by vm.searchResults.collectAsState()

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 110.dp)) {
        item {
            ScreenHeader("Patients", "Your records")
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = q, onValueChange = { vm.setQuery(it) },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Search name, phone, ID") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    shape = androidx.compose.foundation.shape.CircleShape,
                    singleLine = true
                )
                FilledTonalIconButton(onClick = onNewPatient, modifier = Modifier.size(52.dp), shape = androidx.compose.foundation.shape.CircleShape) {
                    Icon(Icons.Rounded.PersonAddAlt1, "New patient")
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        item {
            Button(onClick = onNewPatient, modifier = Modifier.fillMaxWidth().height(54.dp), shape = androidx.compose.foundation.shape.CircleShape) {
                Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(8.dp)); Text("Create new patient")
            }
            Spacer(Modifier.height(10.dp))
        }
        if (patients.isEmpty()) {
            item { PulseCard { EmptyState(Icons.Rounded.PersonSearch, "No patients found", "Create a patient profile or try a different search.") } }
        } else {
            item {
                PulseCard {
                    patients.forEachIndexed { i, p ->
                        ListRow(
                            initials(p.name), p.name,
                            "${p.patientId} · ${p.age.ifBlank { "-" }} ${p.gender}".trim() + if (p.phone.isNotBlank()) " · ${p.phone}" else "",
                            onClick = { onOpen(p.id) }
                        ) {
                            Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (i < patients.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPatientSheet(existing: Patient? = null, onDismiss: () -> Unit, onSave: (Patient) -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var father by remember { mutableStateOf(existing?.fatherName ?: "") }
    var age by remember { mutableStateOf(existing?.age ?: "") }
    var gender by remember { mutableStateOf(existing?.gender ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var address by remember { mutableStateOf(existing?.address ?: "") }
    var allergies by remember { mutableStateOf(existing?.allergies ?: "") }
    var tried by remember { mutableStateOf(false) }

    val valid = name.isNotBlank() && age.isNotBlank() && gender.isNotBlank() && phone.isNotBlank()

    val cs = MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = cs.surfaceContainerHigh.copy(alpha = 0.96f), contentColor = cs.onSurface, tonalElevation = 0.dp, scrimColor = cs.scrim.copy(alpha = 0.32f)) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(if (existing == null) "Create patient profile" else "Edit patient", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
            Text("Required: name, age, gender, contact number.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Field("Patient name *", name, { name = it })
            Field("S/o, D/o, W/o", father, { father = it })
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SmallField("Age *", age, { age = it }, Modifier.weight(1f))
                GenderPicker(gender, { gender = it }, Modifier.weight(1f))
            }
            Field("Contact number *", phone, { phone = it })
            Field("Address", address, { address = it })
            Field("Allergies", allergies, { allergies = it })
            if (tried && !valid) Text("Please fill name, age, gender and contact number.", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    tried = true
                    if (!valid) return@Button
                    val base = existing ?: Patient(patientId = "", name = "")
                    onSave(base.copy(name = name.trim(), fatherName = father.trim(), age = age.trim(), gender = gender.trim(), phone = phone.trim(), address = address.trim(), allergies = allergies.trim()))
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(20.dp)
            ) { Text(if (existing == null) "Save & continue" else "Save patient") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GenderPicker(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }
    val options = listOf("Male", "Female", "Other")
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }, modifier = modifier) {
        OutlinedTextField(
            value = value, onValueChange = {}, readOnly = true, label = { Text("Gender *", fontSize = 12.sp) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth(), shape = RoundedCornerShape(20.dp), singleLine = true
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, shape = RoundedCornerShape(20.dp)) {
            options.forEach { o -> DropdownMenuItem(text = { Text(o) }, onClick = { onChange(o); expanded = false }) }
        }
    }
}
