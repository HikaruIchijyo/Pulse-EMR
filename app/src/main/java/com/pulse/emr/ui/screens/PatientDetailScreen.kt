package com.pulse.emr.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun PatientDetailScreen(vm: PulseViewModel, patientId: Long, onBack: () -> Unit, onNewVisit: (Long) -> Unit, onOpenVisit: (Long) -> Unit) {
    val patient by vm.patient(patientId).collectAsState(initial = null)
    val visits by vm.visitsForPatient(patientId).collectAsState(initial = emptyList())
    var showEdit by remember { mutableStateOf(false) }
    val p = patient ?: return
    val df = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 110.dp)) {
        item {
            ScreenHeader(p.name, p.patientId, onBack = onBack, trailing = {
                IconBox(Icons.Rounded.Edit, "Edit") { showEdit = true }
            })
        }
        item {
            PulseCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(initials(p.name), size = 54.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        Text(listOfNotNull(p.age.ifBlank { null }, p.gender.ifBlank { null }).joinToString(" · ").ifBlank { "No age/gender" }, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (p.phone.isNotBlank()) Text(p.phone, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    }
                }
                if (p.fatherName.isNotBlank() || p.address.isNotBlank() || p.allergies.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(12.dp))
                    InfoLine("S/o, D/o, W/o", p.fatherName)
                    InfoLine("Address", p.address)
                    InfoLine("Allergies", p.allergies)
                    InfoLine("Conditions", p.conditions)
                }
            }
        }
        item {
            Spacer(Modifier.height(12.dp))
            Button(onClick = { onNewVisit(p.id) }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = androidx.compose.foundation.shape.CircleShape) {
                Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(8.dp)); Text("New visit / prescription")
            }
        }
        item { SectionHeader("Visit history", "${visits.size} visits") }
        if (visits.isEmpty()) {
            item { PulseCard { EmptyState(Icons.Rounded.EventNote, "No visits yet", "Start a visit to record history, vitals, diagnosis and prescription.") } }
        } else {
            items(visits) { vw ->
                val v = vw.visit
                PulseCard(modifier = Modifier.padding(bottom = 10.dp), onClick = { onOpenVisit(v.id) }) {
                    val visitSummary = listOfNotNull(
                        v.presentingComplaints.ifBlank { null },
                        v.provisionalDiagnosis.ifBlank { null }
                    ).joinToString(" · ")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (visitSummary.isBlank()) "Visit ${v.visitNumber}" else "Visit ${v.visitNumber} · $visitSummary",
                                fontWeight = FontWeight.Medium,
                                maxLines = 2,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(df.format(Date(v.visitDate)), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (v.followUpStatus != "none") StatusChip(v.followUpStatus.replaceFirstChar { it.uppercase() }, statusColor(v.followUpStatus, MaterialTheme.colorScheme))
                        Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (showEdit) {
        AddPatientSheet(existing = p, onDismiss = { showEdit = false }, onSave = { updated ->
            vm.savePatient(updated) { showEdit = false }
        })
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    if (value.isBlank()) return
    Row(Modifier.padding(vertical = 3.dp)) {
        Text("$label: ", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
    }
}
