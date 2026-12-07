package com.pulse.emr.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.emr.ui.Dest

@Composable
fun FloatingNavBar(current: Dest, onSelect: (Dest) -> Unit, onNewVisit: () -> Unit, modifier: Modifier = Modifier, filledStyle: Boolean = true) {
    val c = MaterialTheme.colorScheme
    Surface(
        modifier.navigationBarsPadding().padding(horizontal = 14.dp, vertical = 12.dp).fillMaxWidth().height(74.dp),
        shape = RoundedCornerShape(28.dp), color = c.surfaceContainer.copy(alpha = 0.97f),
        border = androidx.compose.foundation.BorderStroke(1.dp, c.outlineVariant), shadowElevation = 14.dp
    ) {
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            NavItem(Icons.Rounded.Home, "Home", current == Dest.Home, { onSelect(Dest.Home) }, Modifier.weight(1f), filledStyle)
            NavItem(Icons.Rounded.People, "Patients", current == Dest.Patients || current == Dest.PatientDetail, { onSelect(Dest.Patients) }, Modifier.weight(1f), filledStyle)
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(54.dp).clip(RoundedCornerShape(20.dp)).background(c.primary)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onNewVisit),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.Add, "New", tint = c.onPrimary, modifier = Modifier.size(28.dp)) }
            }
            NavItem(Icons.Rounded.CalendarMonth, "Schedule", current == Dest.Schedule, { onSelect(Dest.Schedule) }, Modifier.weight(1f), filledStyle)
            NavItem(Icons.Rounded.Settings, "Settings", isSettings(current), { onSelect(Dest.Settings) }, Modifier.weight(1f), filledStyle)
        }
    }
}

private fun isSettings(d: Dest) = d == Dest.Settings || d == Dest.SettingsAppearance || d == Dest.SettingsProfile || d == Dest.SettingsLetterhead || d == Dest.SettingsBackup || d == Dest.SettingsPrivacy || d == Dest.SettingsScores || d == Dest.SettingsAbout

@Composable
private fun NavItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier, filledStyle: Boolean) {
    val c = MaterialTheme.colorScheme
    val tint = if (selected) c.primary else c.onSurfaceVariant
    val bg = if (selected && filledStyle) c.primaryContainer else androidx.compose.ui.graphics.Color.Transparent
    val shape = RoundedCornerShape(14.dp)
    Column(modifier.clip(shape).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.height(32.dp).width(52.dp).clip(shape).background(bg), contentAlignment = Alignment.Center) {
            Icon(icon, label, tint = tint, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(2.dp))
        Text(label, color = tint, fontSize = 10.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
    }
}
