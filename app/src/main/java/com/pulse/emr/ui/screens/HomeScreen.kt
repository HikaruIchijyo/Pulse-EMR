package com.pulse.emr.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.emr.ui.theme.Display
import kotlinx.coroutines.delay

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

private val H = 20.dp

@Composable
fun HomeScreen(
    state: HomeUiState,
    onNewVisit: () -> Unit, onNewPatient: () -> Unit, onPrescriptions: () -> Unit,
    onSchedule: () -> Unit, onPatients: () -> Unit,
    onOpenPatient: (String) -> Unit, onCall: (String) -> Unit, onBackup: () -> Unit
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 128.dp)) {
        item { Hero(state, onNewVisit, onNewPatient, onSchedule, onBackup) }
        item { Section("Due follow-ups") }
        if (state.due.isEmpty()) {
            item { Box(Modifier.padding(horizontal = H)) { CalmCard(Icons.Rounded.CheckCircle, "All caught up", "No follow-ups due today") } }
        } else {
            item { LazyRow(contentPadding = PaddingValues(horizontal = H), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(state.due, key = { it.name }) { Tile(it.name.take(1).uppercase(), it.name, it.note) { onSchedule() } }
            } }
        }
        item { Section("Tools") }
        item {
            LazyRow(contentPadding = PaddingValues(horizontal = H), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                item { Tool(Icons.Rounded.MonitorHeart, "New visit", Color(0xFF22C55E), onNewVisit) }
                item { Tool(Icons.Rounded.PersonAdd, "New patient", Color(0xFF818CF8), onNewPatient) }
                item { Tool(Icons.Rounded.Description, "Prescriptions", Color(0xFFF87171), onPrescriptions) }
                item { Tool(Icons.Rounded.CloudDone, "Backup", Color(0xFF38BDF8), onBackup) }
            }
        }
        item { Section("Recent patients", "All", onPatients) }
        if (state.recent.isEmpty()) {
            item { Box(Modifier.padding(horizontal = H)) { CalmCard(Icons.Rounded.PersonAdd, "No patients yet", "Add your first patient to get started") } }
        } else {
            item { LazyRow(contentPadding = PaddingValues(horizontal = H), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(state.recent, key = { it.id }) { p -> Tile(p.name.take(1).uppercase(), p.name, "${p.code}, ${p.phone}") { onOpenPatient(p.id) } }
            } }
        }
    }
}

@Composable
private fun Hero(s: HomeUiState, onNewVisit: () -> Unit, onNewPatient: () -> Unit, onSchedule: () -> Unit, onBackup: () -> Unit) {
    val c = MaterialTheme.colorScheme
    var page by remember { mutableIntStateOf(0) }
    LaunchedEffect(page) { delay(6000); page = (page + 1) % 3 }
    val (title, chips) = when (page) {
        0 -> (if (s.visitsToday == 0) "Your day is clear" else "${s.visitsToday} visits today") to listOf(s.dateLabel, "${s.patients} patients")
        1 -> (if (s.due.isEmpty()) "No follow-ups due" else "${s.due.size} follow-ups due") to listOf("${s.followUps} scheduled", s.nextVisit ?: "Nothing next")
        else -> (if (s.lastBackup == null) "No backup yet" else "Backed up on this phone") to listOfNotNull(s.lastBackup, if (s.driveConnected) "Drive sync on" else null)
    }
    Box(Modifier.fillMaxWidth().height(420.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Brush.radialGradient(listOf(c.primary.copy(alpha = .40f), Color.Transparent), Offset(size.width * .85f, size.height * .30f), size.width * .5f), size.width * .5f, Offset(size.width * .85f, size.height * .30f))
            val y = size.height * .42f; val w = size.width
            val p = Path().apply {
                moveTo(0f, y); lineTo(w * .30f, y); lineTo(w * .36f, y - 70f); lineTo(w * .43f, y + 90f); lineTo(w * .49f, y - 30f); lineTo(w * .54f, y); lineTo(w, y)
            }
            drawPath(p, c.primary.copy(alpha = .35f), style = Stroke(8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 18.dp, vertical = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Glass(Modifier.size(46.dp)) { Icon(Icons.Rounded.MonitorHeart, null, tint = c.onSurface) }
            Glass(Modifier.height(46.dp)) {
                Row(Modifier.padding(horizontal = 6.dp)) {
                    IconButton(onBackup) { Icon(Icons.Rounded.Sync, "Backup") }
                    IconButton(onSchedule) { Icon(Icons.Rounded.CalendarMonth, "Schedule") }
                }
            }
        }
        Column(Modifier.align(Alignment.BottomStart).padding(horizontal = H, vertical = 20.dp)) {
            Text(title, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, lineHeight = 38.sp, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { chips.forEach { Chip(it) } }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onNewVisit, Modifier.height(54.dp), contentPadding = PaddingValues(horizontal = 26.dp)) {
                    Icon(Icons.Rounded.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text("Start visit", fontWeight = FontWeight.Bold)
                }
                Glass(Modifier.size(54.dp).clickable(onClick = onNewPatient)) { Icon(Icons.Rounded.Add, "New patient") }
                Row(Modifier.weight(1f).padding(start = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(3) { i ->
                        Box(Modifier.weight(1f).height(5.dp).clip(CircleShape).background(if (i == page) c.primary else c.onSurface.copy(alpha = .18f)).clickable { page = i })
                    }
                }
            }
        }
    }
}

@Composable
private fun Glass(modifier: Modifier, content: @Composable BoxScope.() -> Unit) {
    val c = MaterialTheme.colorScheme
    val stream = com.pulse.emr.ui.theme.LocalPulse.current.stream
    Box(modifier.clip(CircleShape).background(if (stream) c.surfaceContainerHigh.copy(alpha = 0.55f) else c.surfaceContainerHigh.copy(alpha = 0.88f)).border(1.dp, c.outlineVariant, CircleShape), Alignment.Center, content = content)
}

@Composable
private fun Chip(text: String) {
    val c = MaterialTheme.colorScheme
    val stream = com.pulse.emr.ui.theme.LocalPulse.current.stream
    Text(text, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1,
        modifier = Modifier.clip(CircleShape).background(if (stream) c.surfaceContainerHigh.copy(alpha = 0.55f) else c.surfaceContainerHigh.copy(alpha = 0.88f)).border(1.dp, c.outlineVariant, CircleShape).padding(horizontal = 12.dp, vertical = 5.dp))
}

@Composable
private fun Section(title: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(start = H, end = H, top = 26.dp, bottom = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        if (action != null) Text("$action ›", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.clickable(onClick = onAction))
    }
}

@Composable
private fun Tile(letter: String, name: String, sub: String, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(Modifier.width(130.dp).clickable(onClick = onClick)) {
        Box(Modifier.size(130.dp).clip(RoundedCornerShape(26.dp)).background(c.surfaceContainerHigh.copy(alpha = 0.85f)).border(1.dp, c.outlineVariant, RoundedCornerShape(26.dp)), Alignment.Center) {
            Text(letter, fontFamily = Display, fontWeight = FontWeight.ExtraBold, fontSize = 44.sp, color = c.primary)
        }
        Text(name, Modifier.padding(top = 8.dp), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, color = MaterialTheme.colorScheme.onSurface)
        Text(sub, color = c.onSurfaceVariant, fontSize = 12.sp, maxLines = 1)
    }
}

@Composable
private fun Tool(icon: ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(24.dp)
    Row(
        Modifier.width(176.dp).clip(shape).background(Brush.horizontalGradient(listOf(tint.copy(alpha = .22f), c.surfaceContainerHigh.copy(alpha = 0.88f))))
            .border(1.dp, c.outlineVariant, shape).clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(15.dp)).background(Brush.linearGradient(listOf(tint, tint.copy(alpha = .6f)))), Alignment.Center) {
            Icon(icon, null, tint = Color.White)
        }
        Text(label, Modifier.padding(start = 12.dp), fontWeight = FontWeight.SemiBold, maxLines = 1, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun CalmCard(icon: ImageVector, title: String, body: String) {
    val c = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth(), RoundedCornerShape(26.dp), c.surfaceContainerHigh.copy(alpha = 0.90f), border = BorderStroke(1.dp, c.outlineVariant)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = c.primary, modifier = Modifier.size(32.dp))
            Column(Modifier.padding(start = 14.dp)) { Text(title, fontWeight = FontWeight.SemiBold, color = c.onSurface); Text(body, color = c.onSurfaceVariant, fontSize = 13.sp) }
        }
    }
}
