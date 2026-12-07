package com.pulse.emr.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.*

data class RecentPatient(val id: String, val code: String, val name: String, val phone: String)

data class DueFollowUp(val name: String, val note: String)

data class HomeUiState(
    val doctorName: String,
    val dateLabel: String,            // e.g. "Tuesday, 8 December"
    val visitsToday: Int,
    val patients: Int,
    val followUps: Int,
    val nextVisit: String? = null,    // e.g. "Saima Bibi, 11:15 am"
    val due: List<DueFollowUp> = emptyList(),
    val recent: List<RecentPatient> = emptyList(),
    val lastBackup: String? = null,   // e.g. "Today, 1:30 am"
    val driveConnected: Boolean = false
)

@Composable
fun HomeScreen(
    state: HomeUiState,
    onNewVisit: () -> Unit, onNewPatient: () -> Unit, onPrescriptions: () -> Unit,
    onSchedule: () -> Unit, onPatients: () -> Unit,
    onOpenPatient: (String) -> Unit, onCall: (String) -> Unit, onBackup: () -> Unit
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Header(state.doctorName, onSchedule) }
        item { HeroCard(state.dateLabel, state.visitsToday, state.nextVisit, onNewVisit) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(Icons.Rounded.People, state.patients, "Patients", Modifier.weight(1f))
                StatTile(Icons.Rounded.EventRepeat, state.followUps, "Follow-ups", Modifier.weight(1f))
            }
        }
        item { SectionTitle("Quick actions") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickAction(Icons.Rounded.Add, "New visit", true, onNewVisit, Modifier.weight(1f))
                QuickAction(Icons.Rounded.PersonAdd, "New patient", false, onNewPatient, Modifier.weight(1f))
                QuickAction(Icons.Rounded.Description, "Prescriptions", false, onPrescriptions, Modifier.weight(1f))
            }
        }
        item { SectionTitle("Due follow-ups") }
        if (state.due.isEmpty()) {
            item { InfoCard(Icons.Rounded.Check, "All caught up", "No follow-ups due today", Color(0xFF4ADE80)) }
        } else {
            items(state.due, key = { it.name }) { InfoCard(Icons.Rounded.EventRepeat, it.name, it.note, MaterialTheme.colorScheme.primary) }
        }
        item { SectionTitle("Recent patients", "See all", onPatients) }
        items(state.recent, key = { it.id }) { PatientRow(it, { onOpenPatient(it.id) }, { onCall(it.phone) }) }
        item {
            val subtitle = when {
                state.lastBackup != null && state.driveConnected -> "${state.lastBackup} • Google Drive connected"
                state.lastBackup != null -> state.lastBackup
                state.driveConnected -> "Google Drive connected"
                else -> "No backup yet. Tap to set up backup or Google Drive sync."
            }
            InfoCard(
                Icons.Rounded.CloudDone,
                if (state.lastBackup != null) "Backed up on this phone" else "Backup & Google Drive sync",
                subtitle,
                Color(0xFF4ADE80),
                trailing = { TextButton(onBackup) { Text(if (state.lastBackup != null) "Backup / Sync" else "Set up") } }
            )
        }
    }
}

@Composable
private fun Header(name: String, onSchedule: () -> Unit) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 10.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Good morning", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        }
        FilledTonalIconButton(onSchedule, Modifier.size(46.dp), shape = RoundedCornerShape(16.dp)) {
            Icon(Icons.Rounded.CalendarMonth, "Schedule")
        }
    }
}

@Composable
private fun HeroCard(date: String, visits: Int, next: String?, onNewVisit: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(28.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(Brush.linearGradient(listOf(c.primary.copy(alpha = 0.30f), c.primaryContainer)))
            .border(1.dp, c.primary.copy(alpha = 0.28f), shape).padding(20.dp)
    ) {
        Text(date, color = c.onPrimaryContainer.copy(alpha = 0.75f), style = MaterialTheme.typography.labelLarge)
        Row(verticalAlignment = Alignment.Bottom) {
            Text("$visits", fontSize = 56.sp, fontWeight = FontWeight.SemiBold, color = c.onPrimaryContainer)
            Text(if (visits == 1) "visit today" else "visits today", Modifier.padding(start = 8.dp, bottom = 10.dp),
                color = c.onPrimaryContainer.copy(alpha = 0.8f))
        }
        Text(next?.let { "Next: $it" } ?: "Your day is clear", color = c.onPrimaryContainer.copy(alpha = 0.8f))
        Spacer(Modifier.height(16.dp))
        Button(onNewVisit) {
            Icon(Icons.Rounded.Add, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); Text("Start a visit")
        }
    }
}

@Composable
private fun StatTile(icon: ImageVector, value: Int, label: String, modifier: Modifier) {
    val c = MaterialTheme.colorScheme
    Surface(modifier, RoundedCornerShape(22.dp), c.surfaceContainer, border = androidx.compose.foundation.BorderStroke(1.dp, c.outlineVariant)) {
        Column(Modifier.padding(14.dp)) {
            IconChip(icon, c.primary)
            Spacer(Modifier.height(10.dp))
            Text("$value", fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
            Text(label, color = c.onSurfaceVariant, fontSize = 13.sp)
        }
    }
}

@Composable
private fun QuickAction(icon: ImageVector, label: String, primary: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val c = MaterialTheme.colorScheme
    Surface(onClick, modifier, shape = RoundedCornerShape(22.dp),
        color = if (primary) c.primary else c.primaryContainer,
        contentColor = if (primary) c.onPrimary else c.primary) {
        Column(Modifier.padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, Modifier.size(26.dp))
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        }
    }
}

@Composable
private fun InfoCard(icon: ImageVector, title: String, subtitle: String, tint: Color, trailing: @Composable (() -> Unit)? = null) {
    val c = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth(), RoundedCornerShape(22.dp), c.surfaceContainer, border = androidx.compose.foundation.BorderStroke(1.dp, c.outlineVariant)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconChip(icon, tint, CircleShape)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) { Text(title); Text(subtitle, color = c.onSurfaceVariant, fontSize = 13.sp) }
            trailing?.invoke()
        }
    }
}

@Composable
private fun PatientRow(p: RecentPatient, onOpen: () -> Unit, onCall: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Surface(onClick = onOpen, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), color = c.surfaceContainer,
        border = androidx.compose.foundation.BorderStroke(1.dp, c.outlineVariant)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(46.dp).clip(CircleShape).background(Brush.linearGradient(listOf(c.primary, c.primaryContainer))),
                contentAlignment = Alignment.Center
            ) { Text(p.name.take(1).uppercase(), color = c.onPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(p.name)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(p.code, fontSize = 11.5.sp, color = c.onSurfaceVariant,
                        modifier = Modifier.clip(CircleShape).background(c.surfaceContainerHigh).padding(horizontal = 8.dp, vertical = 2.dp))
                    Text(p.phone, Modifier.padding(start = 6.dp), fontSize = 13.sp, color = c.onSurfaceVariant)
                }
            }
            FilledTonalIconButton(onCall, shape = RoundedCornerShape(14.dp)) { Icon(Icons.Rounded.Call, "Call ${p.name}") }
        }
    }
}

@Composable
private fun IconChip(icon: ImageVector, tint: Color, shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(13.dp)) {
    Box(Modifier.size(38.dp).clip(shape).background(tint.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun SectionTitle(title: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        if (action != null) TextButton(onAction) { Text(action) }
    }
}
