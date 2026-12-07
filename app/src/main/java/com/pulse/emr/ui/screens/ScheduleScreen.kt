package com.pulse.emr.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.emr.ui.PulseViewModel
import com.pulse.emr.ui.components.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ScheduleScreen(vm: PulseViewModel, onOpenVisit: (Long) -> Unit) {
    val followUps by vm.followUps.collectAsState()
    val visits by vm.allVisits.collectAsState()
    val df = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    val todayStart = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY,0); set(Calendar.MINUTE,0); set(Calendar.SECOND,0); set(Calendar.MILLISECOND,0) }.timeInMillis
    val tomorrowStart = todayStart + 24*60*60*1000L

    val overdue = followUps.filter { (it.followUpDate ?: Long.MAX_VALUE) < todayStart }
    val today = followUps.filter { (it.followUpDate ?: 0) in todayStart until tomorrowStart }
    val upcoming = followUps.filter { (it.followUpDate ?: 0) >= tomorrowStart }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 110.dp)) {
        item { ScreenHeader("Schedule", "Follow-ups & visits") }

        fun section(title: String, list: List<com.pulse.emr.data.Visit>) {
            item { SectionHeader(title, "${list.size}") }
            if (list.isEmpty()) {
                item { PulseCard { Text("Nothing here.", color = MaterialTheme.colorScheme.onSurfaceVariant) }; Spacer(Modifier.height(8.dp)) }
            } else {
                items(list) { v ->
                    val p = visits.firstOrNull { it.visit.id == v.id }?.patient
                    PulseCard(modifier = Modifier.padding(bottom = 10.dp), onClick = { onOpenVisit(v.id) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Avatar(initials(p?.name ?: "P"))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(p?.name ?: "Patient", fontWeight = FontWeight.Medium)
                                Text("Visit #${v.visitNumber} · ${v.followUpDate?.let { df.format(Date(it)) } ?: "-"}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusChip(v.followUpStatus.replaceFirstChar { it.uppercase() }, statusColor(v.followUpStatus, MaterialTheme.colorScheme))
                            Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        if (followUps.isEmpty()) {
            item { PulseCard { EmptyState(Icons.Rounded.EventBusy, "No follow-ups scheduled", "Set a follow-up date when recording a visit and it will appear here.") } }
        } else {
            section("Overdue", overdue)
            section("Today", today)
            section("Upcoming", upcoming)
        }
    }
}
