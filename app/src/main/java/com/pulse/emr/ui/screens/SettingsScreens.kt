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

private data class SettingsEntry(val icon: ImageVector, val title: String, val body: String, val dest: Dest)

private val SETTINGS_GROUPS: List<List<SettingsEntry>> = listOf(
    listOf(
        SettingsEntry(Icons.Rounded.Badge, "Doctor & clinic profile", "Name, PMDC, clinic details", Dest.SettingsProfile),
        SettingsEntry(Icons.Rounded.Description, "Prescription letterhead", "PHC format & templates", Dest.SettingsLetterhead)
    ),
    listOf(
        SettingsEntry(Icons.Rounded.Backup, "Backup & restore", "Encrypted local backups", Dest.SettingsBackup),
        SettingsEntry(Icons.Rounded.Lock, "Privacy & security", "App lock and data safety", Dest.SettingsPrivacy),
        SettingsEntry(Icons.Rounded.Palette, "Appearance", "Theme, AMOLED & accent color", Dest.SettingsAppearance)
    ),
    listOf(
        SettingsEntry(Icons.Rounded.Calculate, "Clinical scores", "Choose which scores appear in visits", Dest.SettingsScores)
    ),
    listOf(
        SettingsEntry(Icons.Rounded.Info, "About", "Version & data info", Dest.SettingsAbout)
    )
)

@Composable
fun SettingsHomeScreen(onOpen: (Dest) -> Unit) {
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase(Locale.getDefault())
    val groups = SETTINGS_GROUPS.map { entries ->
        entries.filter {
            q.isBlank() || it.title.lowercase(Locale.getDefault()).contains(q) || it.body.lowercase(Locale.getDefault()).contains(q)
        }
    }.filter { it.isNotEmpty() }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { ScreenHeader("Settings", "Manage your EMR") }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search settings") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, null) }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
        }
        if (groups.isEmpty()) {
            item {
                PulseCard { Text("No settings match \"$query\".", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp) }
            }
        } else {
            groups.forEach { entries ->
                item {
                    PulseCard {
                        entries.forEachIndexed { index, entry ->
                            SettingsRow(entry.icon, entry.title, entry.body) { onOpen(entry.dest) }
                            if (index != entries.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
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
    val ctx = LocalContext.current
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(settings.backupFolderUri) { vm.refreshBackupInfo() }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            val name = uri.lastPathSegment?.substringAfterLast(':') ?: "Selected folder"
            vm.setBackupFolder(uri, name)
            status = "Backup folder selected."
        }
    }
    val restorePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            busy = true
            status = "Restoring backup…"
            vm.restoreBackup(uri) { r ->
                status = r.message
                if (r.ok) {
                    (ctx as? android.app.Activity)?.let { act ->
                        act.finishAffinity()
                        act.startActivity(act.intent)
                    }
                    Process.killProcess(Process.myPid())
                } else {
                    busy = false
                }
            }
        }
    }
    val mergePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            busy = true
            status = "Merging backup into current data…"
            vm.mergeBackup(uri) { r ->
                busy = false
                status = r.message
            }
        }
    }

    val lastBackup = if (settings.lastBackupAt > 0L) {
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(settings.lastBackupAt))
    } else "Never"

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ScreenHeader("Backup & restore", "Local, offline, in your control", onBack = onBack) }

        item {
            PulseCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.FolderOpen, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Backup folder", fontWeight = FontWeight.SemiBold)
                        Text(settings.backupFolderName.ifBlank { "No folder selected" }, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Last backup: $lastBackup", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Backups stored in folder: ${settings.backupCount}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { folderPicker.launch(null) }, modifier = Modifier.weight(1f)) {
                        Text(if (settings.backupFolderUri.isBlank()) "Choose folder" else "Change folder")
                    }
                    Button(
                        onClick = {
                            busy = true
                            status = "Creating backup…"
                            vm.backupNow { r -> busy = false; status = r.message }
                        },
                        enabled = !busy && settings.backupFolderUri.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) { Text("Back up now") }
                }
            }
        }

        item {
            PulseCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Encrypted backup (recommended)", fontWeight = FontWeight.SemiBold)
                        Text("New backups are saved as encrypted .pulse.enc files (default on).", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = settings.backupEncrypted, onCheckedChange = { vm.setBackupEncrypted(it) })
                }
                Spacer(Modifier.height(10.dp))
                Text("How many backups to keep", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                Text("Older backups are removed only after this limit. New backups are added, not replaced.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 20, 50).forEach { n ->
                        FilterChip(selected = settings.backupKeepCount == n, onClick = { vm.setBackupKeepCount(n) }, label = { Text("$n") })
                    }
                }
            }
        }

        item {
            PulseCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Automatic backups", fontWeight = FontWeight.SemiBold)
                        Text("Saves a copy to your folder on a schedule. Works offline.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = settings.autoBackup, onCheckedChange = { vm.setAutoBackup(it) }, enabled = settings.backupFolderUri.isNotBlank())
                }
                if (settings.backupFolderUri.isBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text("Choose a folder to enable automatic backups.", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.height(8.dp))
                Text("Frequency", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(BackupFrequency.Daily, BackupFrequency.Weekly, BackupFrequency.Monthly).forEach { f ->
                        val selected = settings.backupFrequency == f
                        FilterChip(selected = selected, onClick = { vm.setBackupFrequency(f) }, label = { Text(f.label) }, enabled = settings.autoBackup)
                    }
                }
            }
        }

        item {
            PulseCard {
                Text("Restore / merge backup", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text("Merge adds missing data from a backup into this device (keeps current data). Replace restores the backup fully and restarts Pulse.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { mergePicker.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }, enabled = !busy, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.AddCircle, null); Spacer(Modifier.width(6.dp)); Text("Merge")
                    }
                    OutlinedButton(onClick = { restorePicker.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }, enabled = !busy, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Restore, null); Spacer(Modifier.width(6.dp)); Text("Replace")
                    }
                }
            }
        }

        item {
            PulseCard(color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.Info, null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(10.dp))
                    Text("Backups are stored only in the folder you choose. Pulse never uploads your data anywhere. Encrypted backups are on by default.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        status?.let { msg ->
            item { PulseCard(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)) { Text(msg, fontSize = 13.sp) } }
        }
    }
}

@Composable
fun SettingsPrivacyScreen(vm: PulseViewModel, onBack: () -> Unit) {
    val settings by vm.settingsState.collectAsState()
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenHeader("Privacy & security", "Lock and data safety", onBack = onBack) }
        item {
            PulseCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("App lock", fontWeight = FontWeight.SemiBold)
                        Text("Require fingerprint, face, or device PIN when opening Pulse. Uses your Android lock.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = settings.appLockEnabled, onCheckedChange = { vm.setAppLockEnabled(it) })
                }
            }
        }
        item {
            PulseCard {
                Text("Your data stays on this device", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "• Patient records are stored locally in an on-device database.\n" +
                        "• Nothing is uploaded unless you choose to back up to a folder you control.\n" +
                        "• Backups are encrypted by default (.pulse.enc).\n" +
                        "• Prescription QR codes contain the record itself and work fully offline.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )
            }
        }
        item {
            PulseCard(color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(10.dp))
                    Text("App lock is a convenience lock. It does not encrypt the database; keep your device lock screen enabled for full protection.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

@Composable
fun SettingsScoresScreen(vm: PulseViewModel, onBack: () -> Unit) {
    val settings by vm.settingsState.collectAsState()
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenHeader("Clinical scores", "Choose scores for visits", onBack = onBack) }
        item {
            PulseCard {
                Text("Turn scores on or off. Enabled scores appear in the “Add score” list inside a visit; disabled ones stay hidden. All are on by default.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            PulseCard {
                ScoreDefs.forEachIndexed { index, def ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(def.title, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                            Text(def.subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = def.key !in settings.disabledScores,
                            onCheckedChange = { vm.setScoreEnabled(def.key, it) }
                        )
                    }
                    if (index != ScoreDefs.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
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
