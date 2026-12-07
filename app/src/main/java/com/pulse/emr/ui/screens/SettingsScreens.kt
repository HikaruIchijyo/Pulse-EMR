package com.pulse.emr.ui.screens

import android.net.Uri
import android.os.Process
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.emr.data.Accent
import com.pulse.emr.data.BackupFrequency
import com.pulse.emr.data.DoctorProfile
import com.pulse.emr.data.Letterhead
import com.pulse.emr.data.ThemeMode
import com.pulse.emr.ui.Dest
import com.pulse.emr.ui.PulseViewModel
import com.pulse.emr.ui.components.*
import com.pulse.emr.util.BackupManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
fun SettingsBackupScreen(vm: PulseViewModel, onBack: () -> Unit) {
    val settings by vm.settingsState.collectAsState()
    val context = LocalContext.current
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var pendingAutoEnable by remember { mutableStateOf(false) }
    var confirmRestore by remember { mutableStateOf<Uri?>(null) }
    var restored by remember { mutableStateOf(false) }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            BackupManager.persistPermission(context, uri)
            vm.setBackupFolder(uri, BackupManager.folderName(context, uri))
            status = "Backup folder selected."
            if (pendingAutoEnable) {
                vm.setAutoBackup(true)
                pendingAutoEnable = false
            }
        }
    }

    val restorePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) confirmRestore = uri
    }

    val lastBackup = remember(settings.lastBackupAt) {
        if (settings.lastBackupAt <= 0L) "Never"
        else SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault()).format(Date(settings.lastBackupAt))
    }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { ScreenHeader("Backup & sync", "Keep your records safe", onBack = onBack) }

        item {
            PulseCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.FolderOpen, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Backup folder", fontWeight = FontWeight.Medium)
                        Text(
                            settings.backupFolderName.ifBlank { "No folder selected" },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    TextButton(onClick = { folderPicker.launch(null) }) {
                        Text(if (settings.backupFolderUri.isBlank()) "Choose" else "Change")
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Backups are plain .zip files (database + settings) in the folder you pick. Everything stays on this device and works fully offline.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            PulseCard {
                Text("Back up now", fontWeight = FontWeight.Medium)
                Text("Last backup: $lastBackup", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        busy = true
                        status = null
                        vm.backupNow { r ->
                            busy = false
                            status = r.message
                        }
                    },
                    enabled = !busy && settings.backupFolderUri.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (busy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Rounded.Backup, null)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(if (busy) "Backing up…" else "Back up now")
                }
                if (settings.backupFolderUri.isBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text("Choose a folder first.", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                }
                status?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        item {
            PulseCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Automatic backup", fontWeight = FontWeight.Medium)
                        Text(
                            "Runs in the background into the selected folder, even when the app is closed. Keeps the latest 10 backups.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.autoBackup,
                        onCheckedChange = { on ->
                            status = null
                            if (on && settings.backupFolderUri.isBlank()) {
                                pendingAutoEnable = true
                                folderPicker.launch(null)
                            } else {
                                vm.setAutoBackup(on)
                            }
                        }
                    )
                }
                if (settings.autoBackup) {
                    Spacer(Modifier.height(10.dp))
                    Text("Frequency", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BackupFrequency.entries.forEach { f ->
                            FilterChip(
                                selected = settings.backupFrequency == f,
                                onClick = { vm.setBackupFrequency(f) },
                                label = { Text(f.label) }
                            )
                        }
                    }
                }
            }
        }

        item {
            PulseCard {
                Text("Restore", fontWeight = FontWeight.Medium)
                Text(
                    "Replace the current data with a backup .zip. This cannot be undone — a safety backup is recommended first.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { restorePicker.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Restore, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Restore from backup file")
                }
            }
        }

        item {
            PulseCard {
                InfoBlock(Icons.Rounded.CloudSync, "Google Drive sync (optional)", "Planned for a later build. Off by default — your data never leaves the device unless you enable it.")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                InfoBlock(Icons.Rounded.Lock, "App lock", "PIN / biometric lock planned for a later build.")
            }
        }
    }

    confirmRestore?.let { uri ->
        AlertDialog(
            onDismissRequest = { confirmRestore = null },
            title = { Text("Restore this backup?") },
            text = { Text("Your current patients and visits will be replaced with the data in the backup file. Pulse will restart afterwards.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmRestore = null
                    busy = true
                    vm.restoreBackup(uri) { r ->
                        busy = false
                        status = r.message
                        restored = r.ok
                    }
                }) { Text("Restore") }
            },
            dismissButton = {
                TextButton(onClick = { confirmRestore = null }) { Text("Cancel") }
            }
        )
    }

    if (restored) {
        AlertDialog(
            onDismissRequest = { },
            title = { Text("Restore complete") },
            text = { Text("Pulse needs to restart to load the restored data.") },
            confirmButton = {
                TextButton(onClick = { Process.killProcess(Process.myPid()) }) { Text("Restart now") }
            }
        )
    }
}

@Composable
fun SettingsAboutScreen(onBack: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenHeader("About", "Pulse EMR", onBack = onBack) }
        item {
            PulseCard {
                Text("Pulse EMR", fontWeight = FontWeight.SemiBold)
                Text("Version 0.1 · Offline-first electronic medical record", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
