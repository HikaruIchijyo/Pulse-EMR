package com.pulse.emr.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.emr.data.Accent
import com.pulse.emr.data.DoctorProfile
import com.pulse.emr.data.Letterhead
import com.pulse.emr.data.ThemeMode
import com.pulse.emr.ui.Dest
import com.pulse.emr.ui.PulseViewModel
import com.pulse.emr.ui.components.*

@Composable
fun SettingsHomeScreen(onOpen: (Dest) -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 110.dp)) {
        item { ScreenHeader("Settings", "Manage your EMR") }
        item {
            PulseCard {
                SettingsRow(Icons.Rounded.Palette, "Appearance", "Theme, AMOLED & accent color") { onOpen(Dest.SettingsAppearance) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(Icons.Rounded.Badge, "Doctor & clinic profile", "Name, PMDC, clinic details") { onOpen(Dest.SettingsProfile) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(Icons.Rounded.Description, "Prescription letterhead", "PHC format & templates") { onOpen(Dest.SettingsLetterhead) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(Icons.Rounded.Calculate, "Extra / Scoring", "Alvarado, GCS, NEWS2") { onOpen(Dest.Scoring) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(Icons.Rounded.Backup, "Backup & sync", "Local backup, Google Drive") { onOpen(Dest.SettingsBackup) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(Icons.Rounded.Info, "About", "Version & data info") { onOpen(Dest.SettingsAbout) }
            }
        }
    }
}

@Composable
private fun SettingsRow(icon: ImageVector, title: String, body: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(10.dp).size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Medium, maxLines = 1)
            Text(body, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun SettingsAppearanceScreen(vm: PulseViewModel, onBack: () -> Unit) {
    val settings by vm.settingsState.collectAsState()
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenHeader("Appearance", "Theme & colors", onBack = onBack) }
        item {
            PulseCard {
                Text("Theme", fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(ThemeMode.System, ThemeMode.Light, ThemeMode.Dark, ThemeMode.Amoled).forEach { m ->
                        FilterChip(selected = settings.themeMode == m, onClick = { vm.setTheme(m) }, label = { Text(m.name) })
                    }
                }
            }
        }
        item {
            PulseCard {
                Text("Accent color", fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Accent.entries.forEach { a ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { vm.setAccent(a) }.padding(vertical = 4.dp)) {
                            RadioButton(selected = settings.accent == a, onClick = { vm.setAccent(a) })
                            Text(a.name, modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                }
            }
        }
        item {
            PulseCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Filled selected tab", fontWeight = FontWeight.Medium)
                        Text("Show accent-filled rounded-square highlight with icon and name for the selected bottom tab.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = settings.filledNav, onCheckedChange = { vm.setFilledNav(it) })
                }
            }
        }
    }
}

@Composable
fun SettingsLetterheadScreen(vm: PulseViewModel, onBack: () -> Unit) {
    val settings by vm.settingsState.collectAsState()
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenHeader("Letterhead", "Prescription template", onBack = onBack) }
        item {
            PulseCard {
                Text("Choose template", fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Letterhead.entries.forEach { l ->
                        val label = when (l) {
                            Letterhead.PHC -> "PHC Recommended (compulsory format)"
                            Letterhead.Minimal -> "Minimal Clean"
                            Letterhead.ModernCard -> "Modern Card"
                            Letterhead.Classic -> "Classic Serif"
                            Letterhead.Compact -> "Compact Rx"
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { vm.setLetterhead(l) }.padding(vertical = 2.dp)) {
                            RadioButton(selected = settings.letterhead == l, onClick = { vm.setLetterhead(l) })
                            Text(label, modifier = Modifier.padding(start = 4.dp), maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsProfileScreen(vm: PulseViewModel, onBack: () -> Unit) {
    val settings by vm.settingsState.collectAsState()
    var profile by remember(settings.profile) { mutableStateOf(settings.profile) }
    var saved by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenHeader("Doctor & clinic", "Used on prescriptions", onBack = onBack) }
        item {
            PulseCard {
                Field("Doctor name", profile.doctorName, { profile = profile.copy(doctorName = it); saved = false })
                Spacer(Modifier.height(8.dp))
                Field("Qualification", profile.qualification, { profile = profile.copy(qualification = it); saved = false })
                Spacer(Modifier.height(8.dp))
                Field("Specialization", profile.specialization, { profile = profile.copy(specialization = it); saved = false })
                Spacer(Modifier.height(8.dp))
                Field("PM&DC Reg. No.", profile.pmdc, { profile = profile.copy(pmdc = it); saved = false })
                Spacer(Modifier.height(8.dp))
                Field("Clinic / HCE name", profile.clinicName, { profile = profile.copy(clinicName = it); saved = false })
                Spacer(Modifier.height(8.dp))
                Field("Address", profile.clinicAddress, { profile = profile.copy(clinicAddress = it); saved = false })
                Spacer(Modifier.height(8.dp))
                Field("Contact number", profile.clinicContact, { profile = profile.copy(clinicContact = it); saved = false })
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SmallField("PHC Reg. No.", profile.phcReg, { profile = profile.copy(phcReg = it); saved = false }, Modifier.weight(1f))
                    SmallField("PHC RL No.", profile.phcRl, { profile = profile.copy(phcRl = it); saved = false }, Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Field("Clinic days & timings", profile.clinicTimings, { profile = profile.copy(clinicTimings = it); saved = false }, placeholder = "Mon-Sat, 10:00 to 14:00")
                Spacer(Modifier.height(8.dp))
                Field("Default refill (0-4)", profile.defaultRefill, { profile = profile.copy(defaultRefill = it); saved = false })
                Spacer(Modifier.height(12.dp))
                Button(onClick = { vm.saveProfile(profile); saved = true }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Rounded.Save, null); Spacer(Modifier.width(8.dp)); Text(if (saved) "Saved" else "Save profile")
                }
            }
        }
    }
}

@Composable
fun SettingsBackupScreen(onBack: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenHeader("Backup & sync", "Keep your data safe", onBack = onBack) }
        item {
            PulseCard {
                InfoBlock(Icons.Rounded.Backup, "Auto local backup", "Backups are stored on device storage automatically. Fully offline. (Backup worker can be enabled in next build.)")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                InfoBlock(Icons.Rounded.CloudSync, "Google Drive sync (optional)", "Sign in to auto-sync. Off by default — your data stays on device unless you enable it.")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                InfoBlock(Icons.Rounded.Lock, "App lock", "PIN / biometric lock planned for a next build.")
            }
        }
    }
}

@Composable
fun SettingsAboutScreen(onBack: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenHeader("About", "Pulse EMR", onBack = onBack) }
        item {
            PulseCard {
                Text("Pulse EMR", fontWeight = FontWeight.SemiBold)
                Text("Version 0.1.2 · Offline-first electronic medical record", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Text("• Data stored locally on this device (Room DB)\n• No data leaves device unless Google Drive sync is enabled\n• PHC-recommended prescription letterhead\n• Built with Kotlin + Jetpack Compose", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 18.sp)
            }
        }
    }
}

@Composable
private fun InfoBlock(icon: ImageVector, title: String, body: String) {
    Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.Top) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, fontWeight = FontWeight.Medium, maxLines = 1)
            Text(body, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
