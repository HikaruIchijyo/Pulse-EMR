package com.pulse.emr.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.emr.ui.PulseViewModel
import com.pulse.emr.ui.components.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun HomeScreen(vm: PulseViewModel, onNewVisit: () -> Unit, onPatients: () -> Unit, onSchedule: () -> Unit, onOpenPatient: (Long) -> Unit, onOpenVisit: (Long) -> Unit) {
    val patients by vm.recentPatients.collectAsState()
    val allPatients by vm.patients.collectAsState()
    val visits by vm.allVisits.collectAsState()
    val followUps by vm.followUps.collectAsState()
    val today by vm.todayCount.collectAsState()
    val settings by vm.settingsState.collectAsState()
    val df = SimpleDateFormat("dd MMM", Locale.getDefault())

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 110.dp)) {
        item {
            ScreenHeader(
                title = settings.profile.clinicName.ifBlank { "Pulse" },
                subtitle = greet(),
                trailing = { IconBox(Icons.Rounded.CalendarMonth, "Schedule", onSchedule) }
            )
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Today", today.toString(), Icons.Rounded.Today, Modifier.weight(1f))
                StatCard("Patients", allPatients.size.toString(), Icons.Rounded.People, Modifier.weight(1f))
                StatCard("Follow-ups", followUps.size.toString(), Icons.Rounded.EventRepeat, Modifier.weight(1f))
            }
        }
        item {
            SectionHeader("Quick actions")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickAction("New visit", Icons.Rounded.AddCircle, onNewVisit, Modifier.weight(1f))
                QuickAction("Patients", Icons.Rounded.PersonSearch, onPatients, Modifier.weight(1f))
            }
        }
        item {
            SectionHeader("Google Drive")
            item {
                PulseCard {
                    val connected = vm.driveAccessToken.isNotBlank()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Backup, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(if (connected) "Google Drive connected" else "Google Drive not connected", fontWeight = FontWeight.Medium, maxLines = 1)
                            Text(if (connected) "Two-way encrypted sync on" else "Two-way encrypted sync off", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = { vm.syncNow { } }, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(14.dp)) { Text("Sync now") }
                }
            }
        }
        item { SectionHeader("Due follow-ups", if (followUps.isNotEmpty()) "See all" else null, onSchedule) }
        if (followUps.isEmpty()) {
            item { PulseCard { Text("No pending follow-ups.", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
        } else {
            items(followUps.take(3), key = { it.id }) { v ->
                val patient = visits.firstOrNull { it.visit.id == v.id }?.patient
                PulseCard(modifier = Modifier.padding(bottom = 10.dp), onClick = { onOpenVisit(v.id) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(initials(patient?.name ?: "P"))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(patient?.name ?: "Patient", fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Follow-up: ${v.followUpDate?.let { df.format(Date(it)) } ?: "-"}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                        StatusChip(v.followUpStatus.replaceFirstChar { it.uppercase() }, statusColor(v.followUpStatus, MaterialTheme.colorScheme))
                    }
                }
            }
        }
        item { SectionHeader("Recent patients", "All", onPatients) }
        if (patients.isEmpty()) {
            item { PulseCard { EmptyState(Icons.Rounded.People, "No patients yet", "Create a patient profile to start recording visits and prescriptions.") } }
        } else {
            item {
                PulseCard {
                    patients.take(5).forEachIndexed { i, p ->
                        ListRow(initials(p.name), p.name, "${p.patientId} · ${p.phone.ifBlank { p.gender.ifBlank { "No phone" } }}", onClick = { onOpenPatient(p.id) })
                        if (i < patients.take(5).lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier) {
    PulseCard(modifier = modifier) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
private fun QuickAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit, modifier: Modifier) {
    Surface(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.primaryContainer) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp))
            Text(label, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun greet(): String {
    val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when { h < 12 -> "Good morning"; h < 17 -> "Good afternoon"; else -> "Good evening" }
}
