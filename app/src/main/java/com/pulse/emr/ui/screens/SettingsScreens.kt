package com.pulse.emr.ui.screens

import android.net.Uri
import android.os.Process
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import com.pulse.emr.ui.theme.LocalPulse
import com.pulse.emr.ui.theme.glass
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.emr.data.Accent
import com.pulse.emr.data.BackupAction
import com.pulse.emr.data.BackupFrequency
import com.pulse.emr.data.CustomScore
import com.pulse.emr.data.DoctorProfile
import com.pulse.emr.data.Letterhead
import com.pulse.emr.data.DiagnosisTemplate
import com.pulse.emr.data.MedicineTemplate
import com.pulse.emr.data.SymptomTemplate
import com.pulse.emr.data.ThemeMode
import com.pulse.emr.data.UiStyle
import com.pulse.emr.ui.Dest
import com.pulse.emr.ui.PulseViewModel
import com.pulse.emr.ui.components.*
import com.pulse.emr.util.BackupManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class SettingsUiState(
    val doctorName: String,
    val clinic: String,
    val speciality: String,
    val regNo: String,
    val appearanceSummary: String,
    val letterheadName: String,
    val backupFrequency: String,
    val driveSignedIn: Boolean,
    val appLockEnabled: Boolean,
    val versionName: String,
)

@Composable
fun SettingsHomeScreen(vm: PulseViewModel, onOpen: (Dest) -> Unit) {
    val settings by vm.settingsState.collectAsState()
    val p = settings.profile
    val state = SettingsUiState(
        doctorName = p.doctorName.ifBlank { "Your name" },
        clinic = listOf(p.clinicName, p.hospitalName).firstOrNull { it.isNotBlank() } ?: "Add clinic",
        speciality = listOf(p.qualification, p.specialization).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "Add qualification" },
        regNo = p.pmdc.ifBlank { "—" },
        appearanceSummary = "${settings.themeMode.name} · ${settings.accent.name} accent",
        letterheadName = when (settings.letterhead) {
            Letterhead.PHC -> "PHC"
            Letterhead.Minimal -> "Minimal"
            Letterhead.ModernCard -> "Modern Card"
            Letterhead.Classic -> "Classic"
            Letterhead.Compact -> "Compact"
        },
        backupFrequency = if (settings.autoBackup) settings.backupFrequency.label else "Off",
        driveSignedIn = settings.driveEmail.isNotBlank() || settings.backupFolderUri.isNotBlank(),
        appLockEnabled = settings.appLockEnabled,
        versionName = runCatching {
            val ctx = androidx.compose.ui.platform.LocalContext.current
            ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "1.0"
        }.getOrDefault("1.0")
    )

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold)

        ProfileCard(state, onEdit = { onOpen(Dest.SettingsProfile) }, onChangePhoto = { onOpen(Dest.SettingsProfile) })

        SectionLabel("Personalise")
        SettingsGroup {
            SettingsRow(
                icon = Icons.Rounded.Palette,
                title = "Appearance",
                subtitle = state.appearanceSummary,
                onClick = { onOpen(Dest.SettingsAppearance) },
                trailing = { AccentDots() },
            )
        }

        SectionLabel("Clinical")
        SettingsGroup {
            SettingsRow(
                icon = Icons.Rounded.MedicalServices,
                title = "Tools",
                subtitle = "Medicines, diagnoses, symptoms, scores",
                onClick = { onOpen(Dest.SettingsTools) },
                trailing = { Chevron() },
            )
            SettingsRow(
                icon = Icons.Rounded.Description,
                title = "Prescription letterhead",
                subtitle = "Template for printed prescriptions",
                onClick = { onOpen(Dest.SettingsLetterhead) },
                showDivider = true,
                trailing = { ValueChip(state.letterheadName) },
            )
        }

        SectionLabel("Data & security")
        SettingsGroup {
            SettingsRow(
                icon = Icons.Rounded.Backup,
                title = "Backup & restore",
                subtitle = "Encrypted backup, merge or replace",
                onClick = { onOpen(Dest.SettingsBackup) },
                trailing = { ValueChip(state.backupFrequency) },
            )
            SettingsRow(
                icon = Icons.Rounded.Cloud,
                title = "Google Drive / folder sync",
                subtitle = "Two-way sync (no sign-in needed with folder)",
                onClick = { onOpen(Dest.SettingsDrive) },
                showDivider = true,
                trailing = { ValueChip(if (state.driveSignedIn) "Connected" else "Not set up") },
            )
            SettingsRow(
                icon = Icons.Rounded.Lock,
                title = "Privacy & security",
                subtitle = "App lock, data stays on this device",
                onClick = { onOpen(Dest.SettingsPrivacy) },
                showDivider = true,
                trailing = { Chevron() },
            )
        }

        SectionLabel("About")
        SettingsGroup {
            SettingsRow(
                icon = Icons.Rounded.Info,
                title = "About Pulse EMR",
                subtitle = "Offline-first electronic medical record",
                onClick = { onOpen(Dest.SettingsAbout) },
                trailing = { ValueChip("v${state.versionName}") },
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

/* ---------- Profile ---------- */

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileCard(state: SettingsUiState, onEdit: () -> Unit, onChangePhoto: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val x = LocalPulse.current
    val shape = RoundedCornerShape(28.dp)
    val body: @Composable ColumnScope.() -> Unit = {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(Modifier.size(76.dp)) {
                    Box(
                        Modifier.fillMaxSize().clip(androidx.compose.foundation.shape.CircleShape).background(cs.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            initialsOf(state.doctorName),
                            color = cs.onPrimary,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                    IconButton(
                        onClick = onChangePhoto,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(4.dp, 4.dp)
                            .size(30.dp)
                            .background(cs.surfaceContainerHigh, androidx.compose.foundation.shape.CircleShape)
                            .border(3.dp, cs.surfaceContainer, androidx.compose.foundation.shape.CircleShape),
                    ) {
                        Icon(Icons.Rounded.CameraAlt, "Change photo", Modifier.size(14.dp), tint = cs.onSurface)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        state.doctorName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text("${state.clinic} · ${state.speciality}", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Reg. no. ${state.regNo}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ValueChip("Offline-first", highlighted = true)
                ValueChip("Encrypted backup", highlighted = true)
                ValueChip(if (state.appLockEnabled) "App lock on" else "App lock off", highlighted = state.appLockEnabled)
            }
            Button(onClick = onEdit, modifier = Modifier.fillMaxWidth().height(48.dp), shape = androidx.compose.foundation.shape.CircleShape) {
                Icon(Icons.Rounded.Edit, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Edit profile", fontWeight = FontWeight.Bold)
            }
        }
    }
    if (x.stream && x.glass) {
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides cs.onSurface) {
            Column(Modifier.fillMaxWidth().glass(shape), content = body)
        }
    } else {
        val solid = when {
            x.stream && !x.glass -> if (x.isDark) Color(0xFF15171B) else cs.surfaceContainerHigh
            else -> cs.surfaceContainerHigh.copy(alpha = 0.92f)
        }
        Surface(shape = shape, color = solid, contentColor = cs.onSurface, border = androidx.compose.foundation.BorderStroke(1.dp, cs.outlineVariant)) {
            Column(content = body)
        }
    }
}

private fun initialsOf(name: String): String =
    name.split(" ", ".").filter { it.isNotBlank() && !it.equals("Dr", true) }
        .take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "DR" }

/* ---------- Reusable pieces ---------- */

@Composable
fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        modifier = Modifier.padding(start = 12.dp, top = 10.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
    )
}

@Composable
fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    val cs = MaterialTheme.colorScheme
    val x = LocalPulse.current
    val shape = RoundedCornerShape(28.dp)
    if (x.stream && x.glass) {
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides cs.onSurface) {
            Column(
                Modifier.fillMaxWidth().glass(shape).padding(vertical = 6.dp),
                content = content
            )
        }
    } else {
        val solid = when {
            x.stream && !x.glass -> if (x.isDark) Color(0xFF15171B) else cs.surfaceContainerHigh
            else -> cs.surfaceContainerHigh.copy(alpha = 0.92f)
        }
        Surface(
            shape = shape,
            color = solid,
            contentColor = cs.onSurface,
            border = androidx.compose.foundation.BorderStroke(1.dp, cs.outlineVariant),
        ) {
            Column(Modifier.padding(vertical = 6.dp), content = content)
        }
    }
}

@Composable
fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDivider: Boolean = false,
    trailing: @Composable () -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme
    if (showDivider) HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        IconTile(icon)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
        trailing()
    }
}

@Composable
fun IconTile(icon: ImageVector, size: androidx.compose.ui.unit.Dp = 44.dp, circle: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier
            .size(size)
            .clip(if (circle) androidx.compose.foundation.shape.CircleShape else RoundedCornerShape(15.dp))
            .background(cs.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, Modifier.size(22.dp), tint = cs.primary)
    }
}

@Composable
fun ValueChip(text: String, highlighted: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = androidx.compose.foundation.shape.CircleShape,
        color = if (highlighted) cs.primaryContainer else Color.Transparent,
        border = if (highlighted) null else androidx.compose.foundation.BorderStroke(1.dp, cs.outlineVariant),
    ) {
        Text(
            text,
            Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (highlighted) cs.primary else cs.onSurfaceVariant,
        )
    }
}

@Composable
private fun Chevron() = Icon(
    Icons.AutoMirrored.Rounded.KeyboardArrowRight, null,
    tint = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
private fun AccentDots() {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        listOf(0xFFC6F432, 0xFF2DD4BF, 0xFF6366F1, 0xFFF43F5E).forEach {
            Box(Modifier.size(14.dp).background(Color(it), androidx.compose.foundation.shape.CircleShape))
        }
    }
}

@Composable
fun SettingsAppearanceScreen(vm: PulseViewModel, onBack: () -> Unit) {
    val settings by vm.settingsState.collectAsState()
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenHeader("Appearance", "Theme & colors", onBack = onBack) }
        if (settings.uiStyle == UiStyle.Classic) {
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
                Text("Interface style", fontWeight = FontWeight.Medium)
                Text("Classic is the original Pulse look and supports Light/System/Dark/AMOLED themes. Modern is a single fixed dark glass look.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    UiStyle.values().forEach { s ->
                        val label = when (s) { UiStyle.Classic -> "Classic"; UiStyle.Stream -> "Modern" }
                        FilterChip(selected = settings.uiStyle == s, onClick = { vm.setUiStyle(s) }, label = { Text(label) })
                    }
                }
                if (settings.uiStyle == UiStyle.Stream) {
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(4.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Glass cards", fontWeight = FontWeight.Medium)
                            Text("Use translucent glass-tinted cards. Turn off for solid dark cards.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = settings.glassCards, onCheckedChange = { vm.setGlassCards(it) })
                    }
                }
            }
        }
        if (settings.uiStyle == UiStyle.Classic) {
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsProfileScreen(vm: PulseViewModel, onBack: () -> Unit) {
    val settings by vm.settingsState.collectAsState()
    var profile by remember(settings.profile) { mutableStateOf(settings.profile) }
    var saved by remember { mutableStateOf(false) }
    var showQualPicker by remember { mutableStateOf(false) }
    var showSpecPicker by remember { mutableStateOf(false) }
    val qualifications = listOf("MBBS", "BDS", "FCPS", "MCPS", "MD", "MS", "MRCP", "FRCS", "DPT", "Pharm-D", "DNB", "MPH", "MPhil", "PhD", "Diploma")
    val specializations = listOf("General Physician", "General Surgeon", "Pediatrician", "Gynecologist / Obs", "Cardiologist", "Dermatologist", "Orthopedic Surgeon", "ENT Specialist", "Neurologist", "Psychiatrist", "Ophthalmologist", "Urologist", "Gastroenterologist", "Pulmonologist", "Endocrinologist", "Nephrologist", "Anesthesiologist", "Radiologist", "Pathologist", "Family Medicine")

    LazyColumn(Modifier.fillMaxSize().imePadding().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenHeader("Doctor & clinic", "Used on prescriptions", onBack = onBack) }
        item {
            PulseCard {
                Field("Doctor name", profile.doctorName, { profile = profile.copy(doctorName = it); saved = false })
                Spacer(Modifier.height(8.dp))
                PickerField("Qualification", profile.qualification, "e.g. MBBS, MCPS") { showQualPicker = true }
                Spacer(Modifier.height(8.dp))
                PickerField("Specialization", profile.specialization, "e.g. General Physician") { showSpecPicker = true }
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
                Button(onClick = { vm.saveProfile(profile); saved = true }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = androidx.compose.foundation.shape.CircleShape) {
                    Icon(Icons.Rounded.Save, null); Spacer(Modifier.width(8.dp)); Text(if (saved) "Saved" else "Save profile")
                }
            }
        }
    }

    if (showQualPicker) {
        MultiOptionPickerSheet("Qualification", "Select one or more (e.g. MBBS, MCPS)", qualifications, profile.qualification, onDismiss = { showQualPicker = false }) {
            profile = profile.copy(qualification = it); saved = false; showQualPicker = false
        }
    }
    if (showSpecPicker) {
        OptionPickerSheet("Specialization", "Select one or type your own", specializations, profile.specialization, onDismiss = { showSpecPicker = false }) {
            profile = profile.copy(specialization = it); saved = false; showSpecPicker = false
        }
    }
}

@Composable
fun SettingsBackupScreen(vm: PulseViewModel, onBack: () -> Unit) {
    val settings by vm.settingsState.collectAsState()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(settings.backupFolderUri) { vm.refreshBackupInfo() }

    val gso = remember {
        com.google.android.gms.auth.api.signin.GoogleSignInOptions.Builder(com.google.android.gms.auth.api.signin.GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(com.google.android.gms.common.api.Scope("https://www.googleapis.com/auth/drive.file"))
            .build()
    }
    val googleClient = remember { com.google.android.gms.auth.api.signin.GoogleSignIn.getClient(ctx, gso) }

    val recoverLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { /* user returned from consent */ 
        val acct = com.google.android.gms.auth.api.signin.GoogleSignIn.getLastSignedInAccount(ctx)
        if (acct != null) {
            // retry token fetch after consent
            busy = true
            status = "Finishing Google Drive connection…"
            scope.launch(Dispatchers.IO) {
                val result = runCatching {
                    com.google.android.gms.auth.GoogleAuthUtil.getToken(
                        ctx, acct.account!!, "oauth2:https://www.googleapis.com/auth/drive.file"
                    )
                }
                withContext(Dispatchers.Main) {
                    busy = false
                    result.onSuccess { token ->
                        vm.setDriveEmail(acct.email ?: "")
                        vm.setDriveAccessToken(token)
                        status = "Google Drive connected${acct.email?.let { " as $it" } ?: ""}."
                    }.onFailure { e -> status = "Google sign-in failed: ${e.message ?: "could not get access"}" }
                }
            }
        }
    }

    fun fetchTokenAndSave(acct: com.google.android.gms.auth.api.signin.GoogleSignInAccount) {
        busy = true
        status = "Connecting Google Drive…"
        scope.launch(Dispatchers.IO) {
            val result = runCatching {
                com.google.android.gms.auth.GoogleAuthUtil.getToken(
                    ctx, acct.account!!, "oauth2:https://www.googleapis.com/auth/drive.file"
                )
            }
            withContext(Dispatchers.Main) {
                busy = false
                result.onSuccess { token ->
                    vm.setDriveEmail(acct.email ?: "")
                    vm.setDriveAccessToken(token)
                    status = "Google Drive connected${acct.email?.let { " as $it" } ?: ""}."
                }.onFailure { e ->
                    val recover = e as? com.google.android.gms.auth.UserRecoverableAuthException
                    if (recover != null) {
                        status = "Permission needed for Google Drive…"
                        runCatching { recoverLauncher.launch(recover.intent!!) }.onFailure {
                            status = "Google sign-in failed: allow Drive permission and try again."
                        }
                    } else {
                        status = "Google sign-in failed: ${e.message ?: "could not get access"}"
                    }
                }
            }
        }
    }

    fun googleSignInErrorMessage(e: Throwable): String {
        val api = e as? com.google.android.gms.common.api.ApiException
        val code = api?.statusCode
        val codeName = when (code) {
            10 -> "DEVELOPER_ERROR (10): This app build is not registered for Google OAuth (developer must add an Android OAuth client for package com.pulse.emr + this build's SHA-1 in Google Cloud Console once). Users do NOT need to do this. No-setup alternative: use 'Choose folder' backup and select Google Drive in the folder picker (no sign-in needed)."
            12501 -> "SIGN_IN_CANCELLED (12501): You cancelled sign-in."
            12500 -> "SIGN_IN_FAILED (12500): Google Play services sign-in failed. Update Google Play services and try again."
            7 -> "NETWORK_ERROR (7): Network problem. Check internet and try again."
            4 -> "SIGN_IN_REQUIRED (4): Sign-in required."
            else -> if (code != null) "Error ${code}: ${e.message ?: "unknown"}" else (e.message ?: "unknown error")
        }
        return "Google sign-in failed: $codeName"
    }

    val signInLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val task = com.google.android.gms.auth.api.signin.GoogleSignIn.getSignedInAccountFromIntent(res.data)
        runCatching { task.getResult(com.google.android.gms.common.api.ApiException::class.java) }
            .onSuccess { acct -> if (acct != null) fetchTokenAndSave(acct) else status = "Google sign-in cancelled." }
            .onFailure { e -> status = googleSignInErrorMessage(e) }
    }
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
            PulseCard {
                Text("Default restore action", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text("Both options stay available above. This picks the one Pulse highlights as the default.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BackupAction.entries.forEach { a ->
                        FilterChip(
                            selected = settings.backupDefaultAction == a,
                            onClick = { vm.setBackupDefaultAction(a) },
                            label = { Text(a.label) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    settings.backupDefaultAction.hint,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            PulseCard {
                Text("Backup history", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                val fmt = { ts: Long -> if (ts <= 0L) "Never" else java.text.SimpleDateFormat("dd MMM yyyy, h:mm a", java.util.Locale.getDefault()).format(java.util.Date(ts)) }
                BackupHistoryRow("Last manual backup", fmt(settings.lastManualBackupAt))
                BackupHistoryRow("Last auto backup", fmt(settings.lastAutoBackupAt))
                BackupHistoryRow("Last restore", fmt(settings.lastRestoreAt))
            }
        }

        item {
            PulseCard(color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.Info, null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(10.dp))
                    Text("Local backups stay in the folder you choose. Encrypted backups are on by default.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        item {
            PulseCard {
                Text("Sync history", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                val fmt = { ts: Long -> if (ts <= 0L) "Never" else java.text.SimpleDateFormat("dd MMM yyyy, h:mm a", java.util.Locale.getDefault()).format(java.util.Date(ts)) }
                BackupHistoryRow("Last folder (SAF) sync", fmt(settings.lastSafSyncAt))
                BackupHistoryRow("Last Google Drive sync", fmt(settings.lastDriveSyncAt))
            }
        }

        status?.let { msg ->
            item {
                PulseCard(color = if (msg.startsWith("Google sign-in failed")) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Text(msg, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            cm.setPrimaryClip(android.content.ClipData.newPlainText("Pulse error", msg))
                            status = "$msg\n(Copied)"
                        }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

    }
}

@Composable
private fun BackupHistoryRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun SettingsDriveScreen(vm: PulseViewModel, onBack: () -> Unit) {
    val settings by vm.settingsState.collectAsState()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(settings.backupFolderUri) { vm.refreshBackupInfo() }

    val gso = remember {
        com.google.android.gms.auth.api.signin.GoogleSignInOptions.Builder(com.google.android.gms.auth.api.signin.GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(com.google.android.gms.common.api.Scope("https://www.googleapis.com/auth/drive.file"))
            .build()
    }
    val googleClient = remember { com.google.android.gms.auth.api.signin.GoogleSignIn.getClient(ctx, gso) }

    val recoverLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { /* user returned from consent */
        val acct = com.google.android.gms.auth.api.signin.GoogleSignIn.getLastSignedInAccount(ctx)
        if (acct != null) {
            busy = true
            status = "Finishing Google Drive connection…"
            scope.launch(Dispatchers.IO) {
                val result = runCatching {
                    com.google.android.gms.auth.GoogleAuthUtil.getToken(
                        ctx, acct.account!!, "oauth2:https://www.googleapis.com/auth/drive.file"
                    )
                }
                withContext(Dispatchers.Main) {
                    busy = false
                    result.onSuccess { token ->
                        vm.setDriveEmail(acct.email ?: "")
                        vm.setDriveAccessToken(token)
                        status = "Google Drive connected${acct.email?.let { " as $it" } ?: ""}."
                    }.onFailure { e -> status = "Google sign-in failed: ${e.message ?: "could not get access"}" }
                }
            }
        }
    }

    fun fetchTokenAndSave(acct: com.google.android.gms.auth.api.signin.GoogleSignInAccount) {
        busy = true
        status = "Connecting Google Drive…"
        scope.launch(Dispatchers.IO) {
            val result = runCatching {
                com.google.android.gms.auth.GoogleAuthUtil.getToken(
                    ctx, acct.account!!, "oauth2:https://www.googleapis.com/auth/drive.file"
                )
            }
            withContext(Dispatchers.Main) {
                busy = false
                result.onSuccess { token ->
                    vm.setDriveEmail(acct.email ?: "")
                    vm.setDriveAccessToken(token)
                    status = "Google Drive connected${acct.email?.let { " as $it" } ?: ""}."
                }.onFailure { e ->
                    val recover = e as? com.google.android.gms.auth.UserRecoverableAuthException
                    if (recover != null) {
                        status = "Permission needed for Google Drive…"
                        runCatching { recoverLauncher.launch(recover.intent!!) }.onFailure {
                            status = "Google sign-in failed: allow Drive permission and try again."
                        }
                    } else {
                        status = "Google sign-in failed: ${e.message ?: "could not get access"}"
                    }
                }
            }
        }
    }

    fun googleSignInErrorMessage(e: Throwable): String {
        val api = e as? com.google.android.gms.common.api.ApiException
        val code = api?.statusCode
        val codeName = when (code) {
            10 -> "DEVELOPER_ERROR (10): This app build is not registered for Google OAuth (developer must add an Android OAuth client for package com.pulse.emr + this build's SHA-1 in Google Cloud Console once). Users do NOT need to do this. No-setup alternative: use 'Choose folder' backup and select Google Drive in the folder picker (no sign-in needed)."
            12501 -> "SIGN_IN_CANCELLED (12501): You cancelled sign-in."
            12500 -> "SIGN_IN_FAILED (12500): Google Play services sign-in failed. Update Google Play services and try again."
            7 -> "NETWORK_ERROR (7): Network problem. Check internet and try again."
            4 -> "SIGN_IN_REQUIRED (4): Sign-in required."
            else -> if (code != null) "Error ${code}: ${e.message ?: "unknown"}" else (e.message ?: "unknown error")
        }
        return "Google sign-in failed: $codeName"
    }

    val signInLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val task = com.google.android.gms.auth.api.signin.GoogleSignIn.getSignedInAccountFromIntent(res.data)
        runCatching { task.getResult(com.google.android.gms.common.api.ApiException::class.java) }
            .onSuccess { acct -> if (acct != null) fetchTokenAndSave(acct) else status = "Google sign-in cancelled." }
            .onFailure { e -> status = googleSignInErrorMessage(e) }
    }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            val name = uri.lastPathSegment?.substringAfterLast(':') ?: "Selected folder"
            vm.setBackupFolder(uri, name)
            status = "Sync folder selected."
        }
    }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenHeader("Google Drive / folder sync", "Two-way encrypted sync", onBack = onBack) }

        item {
            PulseCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CloudSync, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Folder sync (no sign-in)", fontWeight = FontWeight.SemiBold)
                        Text("Works with Google Drive folder, local storage, or any folder. No Google Cloud setup.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (settings.backupFolderUri.isNotBlank()) {
                    Text("Folder: ${settings.backupFolderName.ifBlank { "Selected folder" }}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { folderPicker.launch(null) }, enabled = !busy, modifier = Modifier.weight(1f)) {
                        Text(if (settings.backupFolderUri.isBlank()) "Choose Drive folder" else "Change folder")
                    }
                    Button(
                        onClick = {
                            busy = true
                            status = "Syncing folder (merge then backup)…"
                            vm.syncWithFolder { r -> busy = false; status = r.message }
                        },
                        enabled = !busy && settings.backupFolderUri.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Sync, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Sync now")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Tip: pick Google Drive in the system folder picker for cloud sync. Sync merges the latest backup from the folder, then saves a fresh encrypted backup back.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        item {
            PulseCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AccountCircle, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Google account sign-in (optional)", fontWeight = FontWeight.SemiBold)
                        Text("Direct Drive API sync. Only works if this app build is registered for Google OAuth (developer setup).", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(10.dp))

                if (settings.driveEmail.isNotBlank() || settings.driveAccessToken.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AccountCircle, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(settings.driveEmail.ifBlank { "Google account connected" }, fontWeight = FontWeight.Medium)
                                Text("Connected via Google (OAuth)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (settings.driveAccessToken.isBlank()) {
                        OutlinedButton(
                            onClick = { signInLauncher.launch(googleClient.signInIntent) },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Icon(Icons.Rounded.Login, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Sign in with Google")
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                busy = true
                                status = "Signing out of Google Drive…"
                                googleClient.signOut().addOnCompleteListener {
                                    vm.setDriveEmail("")
                                    vm.setDriveAccessToken("")
                                    busy = false
                                    status = "Google Drive disconnected."
                                }
                            },
                            enabled = !busy,
                            modifier = Modifier.weight(1f)
                        ) { Text("Disconnect") }
                        Button(
                            onClick = {
                                busy = true
                                status = "Syncing with Google Drive…"
                                vm.syncNow { r -> busy = false; status = r.message }
                            },
                            enabled = !busy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Sync, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Sync now")
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Optional. If sign-in fails with error 10, use folder sync above (no setup).", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        item {
            PulseCard {
                Text("Sync history", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                val fmt = { ts: Long -> if (ts <= 0L) "Never" else java.text.SimpleDateFormat("dd MMM yyyy, h:mm a", java.util.Locale.getDefault()).format(java.util.Date(ts)) }
                BackupHistoryRow("Last folder (SAF) sync", fmt(settings.lastSafSyncAt))
                BackupHistoryRow("Last Google Drive sync", fmt(settings.lastDriveSyncAt))
            }
        }

        status?.let { msg ->
            item {
                PulseCard(color = if (msg.startsWith("Google sign-in failed")) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Text(msg, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            cm.setPrimaryClip(android.content.ClipData.newPlainText("Pulse error", msg))
                            status = "$msg\n(Copied)"
                        }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
@Composable
fun SettingsPrivacyScreen(vm: PulseViewModel, onBack: () -> Unit) {
    val settings by vm.settingsState.collectAsState()
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }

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
        item {
            PulseCard(color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)) {
                Text("Delete all data", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(6.dp))
                Text("Deletes all patients, visits, prescriptions, medicines, symptoms, scores and app data from this device. Backups in your folder/Google Drive are NOT deleted.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { showDeleteConfirm = true },
                    enabled = !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Icon(Icons.Rounded.DeleteForever, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Delete all data")
                }
            }
        }
        status?.let { msg ->
            item {
                PulseCard(color = if (msg.startsWith("Backup failed")) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)) {
                    Text(msg, fontSize = 13.sp)
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { if (!busy) showDeleteConfirm = false },
            icon = { Icon(Icons.Rounded.DeleteForever, null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Delete all data?") },
            text = {
                Text("This will permanently delete all patients, visits, prescriptions, medicines, symptoms, scores and app data from this device.\n\nYour backup files in the selected folder / Google Drive will NOT be deleted. Make a backup first if you may need this data.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        busy = true
                        status = "Creating safety backup before deleting…"
                        vm.deleteAllData { r ->
                            busy = false
                            showDeleteConfirm = false
                            status = r.message
                        }
                    },
                    enabled = !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(if (busy) "Deleting…" else "Backup & delete") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }, enabled = !busy) { Text("Cancel") } }
        )
    }
}

@Composable
fun SettingsScoresScreen(vm: PulseViewModel, onBack: () -> Unit, onAddCustom: () -> Unit = {}) {
    val settings by vm.settingsState.collectAsState()
    val customScores by vm.customScores.collectAsState()
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenHeader("Clinical scores", "Choose scores for visits", onBack = onBack) }
        item {
            Button(onClick = onAddCustom, modifier = Modifier.fillMaxWidth().height(52.dp), shape = androidx.compose.foundation.shape.CircleShape) {
                Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(8.dp)); Text("Add custom score")
            }
        }
        if (customScores.isNotEmpty()) {
            item { SectionHeader("Custom scores (supported)") }
            item {
                PulseCard {
                    customScores.forEachIndexed { index, score ->
                        val key = "custom:${score.key}"
                        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(score.title, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                Text(score.subtitle.ifBlank { "${parseCriteria(score.criteriaJson).size} criteria" }, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = key !in settings.disabledScores, onCheckedChange = { vm.setScoreEnabled(key, it) })
                        }
                        if (index != customScores.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
        item { SectionHeader("Built-in scores") }
        item {
            PulseCard {
                Text("Turn scores on or off. Enabled scores appear in the “Add score” list inside a visit.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
fun SettingsToolsScreen(onBack: () -> Unit, onOpen: (Dest) -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenHeader("Tools", "Clinical libraries & calculators", onBack = onBack) }
        item {
            SettingsGroup {
                SettingsRow(Icons.Rounded.Medication, "Medicines", "Brand + formula starter list", onClick = { onOpen(Dest.SettingsMedicines) }, trailing = { Chevron() })
                SettingsRow(Icons.Rounded.MedicalServices, "Diagnoses", "Diagnosis library and quick suggestions", onClick = { onOpen(Dest.SettingsDiagnoses) }, showDivider = true, trailing = { Chevron() })
                SettingsRow(Icons.Rounded.Sick, "Symptoms", "Categorised symptom list", onClick = { onOpen(Dest.SettingsSymptoms) }, showDivider = true, trailing = { Chevron() })
                SettingsRow(Icons.Rounded.Calculate, "Clinical scores", "Enable scores and add custom ones", onClick = { onOpen(Dest.SettingsScores) }, showDivider = true, trailing = { Chevron() })
            }
        }
    }
}

@Composable
fun SettingsDiagnosesScreen(vm: PulseViewModel, onBack: () -> Unit) {
    val diagnoses by vm.diagnoses.collectAsState()
    var query by remember { mutableStateOf("") }
    var newName by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("General") }
    val categories = remember(diagnoses) { listOf("General") + diagnoses.map { it.category }.filter { it != "General" }.distinct().sorted() }
    val q = query.trim().lowercase(Locale.getDefault())
    val filtered = diagnoses.filter { q.isBlank() || it.name.lowercase(Locale.getDefault()).contains(q) || it.category.lowercase(Locale.getDefault()).contains(q) }
    val grouped = filtered.groupBy { it.category }.toSortedMap()

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenHeader("Diagnoses", "${diagnoses.size} in library", onBack = onBack) }
        item {
            PulseCard {
                Text("Add a diagnosis", fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field("Diagnosis", newName, { newName = it }, Modifier.weight(1f))
                    Button(
                        onClick = {
                            if (newName.isNotBlank()) { vm.saveDiagnosis(newName, category); newName = "" }
                        },
                        enabled = newName.isNotBlank(),
                        modifier = Modifier.padding(top = 6.dp)
                    ) { Text("Add") }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                    }
                }
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search diagnoses") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, null) } },
                singleLine = true,
                shape = RoundedCornerShape(20.dp)
            )
        }
        if (grouped.isEmpty()) {
            item { PulseCard { Text("No diagnoses match \"$query\".", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
        }
        grouped.forEach { (cat, list) ->
            item { SectionHeader(cat) }
            items(list, key = { it.id }) { d ->
                PulseCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(d.name, modifier = Modifier.weight(1f), fontSize = 14.sp)
                        IconButton(onClick = { vm.deleteDiagnosis(d) }) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsOnboardingScreen(vm: PulseViewModel, onDone: () -> Unit) {
    var doctorName by remember { mutableStateOf("") }
    var designation by remember { mutableStateOf("") }
    var qualification by remember { mutableStateOf("") }
    var specialization by remember { mutableStateOf("") }
    var pmdc by remember { mutableStateOf("") }
    var clinicName by remember { mutableStateOf("") }
    var clinicAddress by remember { mutableStateOf("") }
    var hospitalName by remember { mutableStateOf("") }
    var hospitalAddress by remember { mutableStateOf("") }
    var showQualPicker by remember { mutableStateOf(false) }
    var showSpecPicker by remember { mutableStateOf(false) }

    val qualifications = listOf(
        "MBBS", "BDS", "FCPS", "MCPS", "MD", "MS", "MRCP", "FRCS",
        "DPT", "Pharm-D", "DNB", "MPH", "MPhil", "PhD", "Diploma"
    )
    val specializations = listOf(
        "General Physician", "General Surgeon", "Pediatrician", "Gynecologist / Obs",
        "Cardiologist", "Dermatologist", "Orthopedic Surgeon", "ENT Specialist",
        "Neurologist", "Psychiatrist", "Ophthalmologist", "Urologist",
        "Gastroenterologist", "Pulmonologist", "Endocrinologist", "Nephrologist",
        "Anesthesiologist", "Radiologist", "Pathologist", "Family Medicine"
    )

    Column(
        Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Pulse EMR", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            TextButton(onClick = onDone) { Text("Skip", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        ScreenHeader("Welcome to Pulse", "Set up your profile. You can skip and edit later in Settings.")
        PulseCard {
            Text("Your details", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            Field("Your name", doctorName, { doctorName = it }, placeholder = "Dr. Ali Khan")
            Spacer(Modifier.height(10.dp))
            Text("Designation", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf("Owner", "Doctor", "Reception").forEach { d ->
                    FilterChip(selected = designation == d, onClick = { designation = d }, label = { Text(d) })
                }
            }
            if (designation == "Doctor") {
                Spacer(Modifier.height(10.dp))
                PickerField(
                    label = "Qualification",
                    value = qualification,
                    placeholder = "e.g. MBBS, MCPS (select multiple)",
                    onClick = { showQualPicker = true }
                )
                Spacer(Modifier.height(10.dp))
                PickerField(
                    label = "Specialization",
                    value = specialization,
                    placeholder = "e.g. General Physician",
                    onClick = { showSpecPicker = true }
                )
                Spacer(Modifier.height(10.dp))
                Field("PMDC / Reg no.", pmdc, { pmdc = it }, placeholder = "Optional")
            }
        }
        PulseCard {
            Text("Clinic & hospital details", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text("Fill what applies. You can skip and add later.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            Field("Clinic name", clinicName, { clinicName = it }, placeholder = "Optional")
            Spacer(Modifier.height(10.dp))
            Field("Clinic address", clinicAddress, { clinicAddress = it }, placeholder = "Optional")
            Spacer(Modifier.height(10.dp))
            Field("Hospital name", hospitalName, { hospitalName = it }, placeholder = "Optional")
            Spacer(Modifier.height(10.dp))
            Field("Hospital address", hospitalAddress, { hospitalAddress = it }, placeholder = "Optional")
        }
        Button(
            onClick = {
                val profile = vm.settingsState.value.profile.copy(
                    doctorName = doctorName.trim(),
                    designation = designation.trim(),
                    qualification = qualification.trim(),
                    specialization = specialization.trim(),
                    pmdc = pmdc.trim(),
                    clinicName = clinicName.trim(),
                    clinicAddress = clinicAddress.trim(),
                    hospitalName = hospitalName.trim(),
                    hospitalAddress = hospitalAddress.trim()
                )
                vm.completeOnboarding(profile)
                onDone()
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(20.dp)
        ) { Text("Start using Pulse") }
        Spacer(Modifier.height(16.dp))
    }

    if (showQualPicker) {
        MultiOptionPickerSheet(
            title = "Qualification",
            subtitle = "Select one or more (e.g. MBBS, MCPS)",
            options = qualifications,
            current = qualification,
            onDismiss = { showQualPicker = false },
            onConfirm = { qualification = it; showQualPicker = false }
        )
    }
    if (showSpecPicker) {
        OptionPickerSheet(
            title = "Specialization",
            subtitle = "Select one or type your own",
            options = specializations,
            current = specialization,
            onDismiss = { showSpecPicker = false },
            onSelect = { specialization = it; showSpecPicker = false }
        )
    }
}

@Composable
private fun PickerField(label: String, value: String, placeholder: String, onClick: () -> Unit) {
    val x = com.pulse.emr.ui.theme.LocalPulse.current
    val cs = MaterialTheme.colorScheme
    val container = when {
        x.stream && x.glass -> Color.Transparent
        x.stream -> if (x.isDark) Color(0xFF15171B) else cs.surfaceContainerHigh
        else -> cs.surface
    }
    val border = if (x.stream) cs.outline.copy(alpha = 0.45f) else cs.outline
    Box(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            modifier = Modifier.fillMaxWidth(),
            label = { Text(label) },
            placeholder = { Text(placeholder) },
            readOnly = true,
            enabled = false,
            trailingIcon = { Icon(Icons.Rounded.ArrowDropDown, null) },
            shape = RoundedCornerShape(20.dp),
            colors = OutlinedTextFieldDefaults.colors(
                disabledTextColor = cs.onSurface,
                disabledBorderColor = border,
                disabledLabelColor = cs.onSurfaceVariant,
                disabledPlaceholderColor = cs.onSurfaceVariant,
                disabledTrailingIconColor = cs.onSurfaceVariant,
                disabledContainerColor = container
            )
        )
        // Overlay to capture taps reliably over disabled field
        Box(Modifier.matchParentSize().clickable(onClick = onClick))
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun OptionPickerSheet(
    title: String,
    subtitle: String,
    options: List<String>,
    current: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    var custom by remember { mutableStateOf(if (current.isNotBlank() && current !in options) current else "") }
    val cs = MaterialTheme.colorScheme
    val x = com.pulse.emr.ui.theme.LocalPulse.current
    val sheetColor = when {
        x.stream && x.glass -> if (x.isDark) Color(0xFF1A1C20).copy(alpha = 0.94f) else cs.surface.copy(alpha = 0.94f)
        x.stream -> if (x.isDark) Color(0xFF15171B) else cs.surfaceContainerHigh
        else -> cs.surfaceContainerHigh.copy(alpha = 0.96f)
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = sheetColor, contentColor = cs.onSurface, tonalElevation = 0.dp, scrimColor = cs.scrim.copy(alpha = 0.32f)) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp).navigationBarsPadding().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
            Text(subtitle, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { opt ->
                    FilterChip(
                        selected = current == opt,
                        onClick = { onSelect(opt) },
                        label = { Text(opt) }
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            OutlinedTextField(
                value = custom,
                onValueChange = { custom = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Other (type your own)") },
                placeholder = { Text("Type here if not listed") },
                singleLine = true,
                shape = RoundedCornerShape(20.dp)
            )
            Button(
                onClick = { if (custom.isNotBlank()) onSelect(custom.trim()) },
                enabled = custom.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(20.dp)
            ) { Text("Use typed value") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MultiOptionPickerSheet(
    title: String,
    subtitle: String,
    options: List<String>,
    current: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    fun parse(s: String): List<String> = s.split(",").map { it.trim() }.filter { it.isNotBlank() }
    var selected by remember { mutableStateOf(parse(current).toSet()) }
    var custom by remember { mutableStateOf("") }
    val allOptions = remember(options, selected) { (options + selected.filter { it !in options }).distinct() }
    val cs = MaterialTheme.colorScheme
    val x = com.pulse.emr.ui.theme.LocalPulse.current
    val sheetColor = when {
        x.stream && x.glass -> if (x.isDark) Color(0xFF1A1C20).copy(alpha = 0.94f) else cs.surface.copy(alpha = 0.94f)
        x.stream -> if (x.isDark) Color(0xFF15171B) else cs.surfaceContainerHigh
        else -> cs.surfaceContainerHigh.copy(alpha = 0.96f)
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = sheetColor, contentColor = cs.onSurface, tonalElevation = 0.dp, scrimColor = cs.scrim.copy(alpha = 0.32f)) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp).navigationBarsPadding().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
            Text(subtitle, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                allOptions.forEach { opt ->
                    val on = opt in selected
                    FilterChip(
                        selected = on,
                        onClick = { selected = if (on) selected - opt else selected + opt },
                        label = { Text(opt) }
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = custom,
                    onValueChange = { custom = it },
                    modifier = Modifier.weight(1f),
                    label = { Text("Other (type & add)") },
                    placeholder = { Text("e.g. Diploma") },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp)
                )
                FilledTonalButton(onClick = {
                    val v = custom.trim()
                    if (v.isNotBlank()) { selected = selected + v; custom = "" }
                }, enabled = custom.isNotBlank(), shape = RoundedCornerShape(20.dp)) { Text("Add") }
            }
            Button(
                onClick = {
                    val ordered = options.filter { it in selected } + selected.filter { it !in options }
                    onConfirm(ordered.joinToString(", "))
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(20.dp)
            ) { Text("Done") }
        }
    }
}

@Composable
fun SettingsMedicinesScreen(vm: PulseViewModel, onBack: () -> Unit) {
    val medicines by vm.medicines.collectAsState()
    var query by remember { mutableStateOf("") }
    var showNew by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<MedicineTemplate?>(null) }
    val q = query.trim().lowercase(Locale.getDefault())
    val filtered = medicines.filter {
        q.isBlank() || it.name.lowercase(Locale.getDefault()).contains(q) ||
            it.generic.lowercase(Locale.getDefault()).contains(q)
    }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            ScreenHeader("Medicines", "${medicines.size} in library", onBack = onBack, trailing = {
                IconBox(Icons.Rounded.Add, "Add medicine") { showNew = true }
            })
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search brand or generic name") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, null) }
                },
                singleLine = true,
                shape = RoundedCornerShape(20.dp)
            )
        }
        item {
            PulseCard {
                Text("These are suggestions while you prescribe. Edits stay on this phone and are included in backups.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        items(filtered, key = { it.id }) { m ->
            PulseCard(onClick = { editing = m }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(listOf(m.dosageForm, m.name, m.strength).filter { it.isNotBlank() }.joinToString(" "), fontWeight = FontWeight.Medium, maxLines = 2)
                        if (m.generic.isNotBlank()) {
                            Text(m.generic, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                        }
                        val meta = listOf(m.defaultDose, m.defaultFrequency, m.defaultDuration).filter { it.isNotBlank() }.joinToString(" · ")
                        if (meta.isNotBlank()) Text(meta, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    IconButton(onClick = { vm.deleteMedicine(m) }) {
                        Icon(Icons.Rounded.DeleteOutline, "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                PulseCard {
                    Text(if (q.isBlank()) "No medicines yet. Tap + to add one." else "No medicines match \"$query\".", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    if (showNew) {
        MedicineEditorDialog(null, onDismiss = { showNew = false }) { vm.saveMedicine(it); showNew = false }
    }
    editing?.let { m ->
        MedicineEditorDialog(m, onDismiss = { editing = null }) { vm.saveMedicine(it); editing = null }
    }
}

@Composable
private fun MedicineEditorDialog(initial: MedicineTemplate?, onDismiss: () -> Unit, onSave: (MedicineTemplate) -> Unit) {
    var form by remember { mutableStateOf(initial?.dosageForm ?: "Tab") }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var generic by remember { mutableStateOf(initial?.generic ?: "") }
    var strength by remember { mutableStateOf(initial?.strength ?: "") }
    var dose by remember { mutableStateOf(initial?.defaultDose ?: "") }
    var route by remember { mutableStateOf(initial?.defaultRoute ?: "oral") }
    var frequency by remember { mutableStateOf(initial?.defaultFrequency ?: "") }
    var duration by remember { mutableStateOf(initial?.defaultDuration ?: "") }
    var instruction by remember { mutableStateOf(initial?.defaultInstruction ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add medicine" else "Edit medicine") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Tab", "Cap", "Inj", "Syp", "Infusion").forEach { f ->
                        FilterChip(selected = form == f, onClick = { form = f }, label = { Text(f) })
                    }
                }
                Field("Brand name", name, { name = it })
                Field("Generic / formula", generic, { generic = it })
                Field("Strength", strength, { strength = it }, placeholder = "500 mg")
                Field("Dose", dose, { dose = it }, placeholder = "1 tab / 500 mg")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallField("Route", route, { route = it }, Modifier.weight(1f))
                    SmallField("Frequency", frequency, { frequency = it }, Modifier.weight(1f))
                }
                Field("Duration", duration, { duration = it }, placeholder = "5 days")
                Field("Instruction", instruction, { instruction = it }, placeholder = "After food")
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        (initial ?: MedicineTemplate()).copy(
                            dosageForm = form,
                            name = name.trim(),
                            generic = generic.trim(),
                            strength = strength.trim(),
                            defaultDose = dose.trim(),
                            defaultRoute = route.trim(),
                            defaultFrequency = frequency.trim(),
                            defaultDuration = duration.trim(),
                            defaultInstruction = instruction.trim()
                        )
                    )
                },
                enabled = name.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun SettingsSymptomsScreen(vm: PulseViewModel, onBack: () -> Unit) {
    val symptoms by vm.symptoms.collectAsState()
    var query by remember { mutableStateOf("") }
    var newName by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("General") }
    val categories = remember(symptoms) { listOf("General") + symptoms.map { it.category }.filter { it != "General" }.distinct().sorted() }
    val q = query.trim().lowercase(Locale.getDefault())
    val filtered = symptoms.filter { q.isBlank() || it.name.lowercase(Locale.getDefault()).contains(q) }
    val grouped = filtered.groupBy { it.category }.toSortedMap()

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenHeader("Symptoms", "${symptoms.size} in library", onBack = onBack) }
        item {
            PulseCard {
                Text("Add a symptom", fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field("Symptom", newName, { newName = it }, Modifier.weight(1f))
                    Button(
                        onClick = {
                            if (newName.isNotBlank()) { vm.saveSymptom(newName, category); newName = "" }
                        },
                        enabled = newName.isNotBlank(),
                        modifier = Modifier.padding(top = 6.dp)
                    ) { Text("Add") }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                    }
                }
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search symptoms") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, null) }
                },
                singleLine = true,
                shape = RoundedCornerShape(20.dp)
            )
        }
        if (grouped.isEmpty()) {
            item { PulseCard { Text("No symptoms match \"$query\".", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
        }
        grouped.forEach { (cat, list) ->
            item { SectionHeader(cat) }
            items(list, key = { it.id }) { s ->
                PulseCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(s.name, modifier = Modifier.weight(1f), fontSize = 14.sp)
                        IconButton(onClick = { vm.deleteSymptom(s) }) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

private const val SAMPLE_SCORE_JSON = """{
  "key": "my_score",
  "title": "My score",
  "subtitle": "Optional hint shown while choosing",
  "criteria": [
    {"label": "Fever", "points": 1},
    {"label": "Hypotension", "points": 2}
  ],
  "bands": [
    {"min": 0, "max": 1, "label": "Low risk"},
    {"min": 2, "max": 3, "label": "High risk"}
  ]
}"""

private const val SCORE_AI_PROMPT = """Create a clinical score for Pulse EMR as JSON only (no markdown). Use this structure:
{"key":"short_snake_case_id","title":"Score name","subtitle":"Short use hint","criteria":[{"label":"Criterion text","points":1}],"bands":[{"min":0,"max":1,"label":"Low risk"}]}
Rules: key required; criteria required (label + integer points, can be negative); bands optional; return JSON only."""

@Composable
fun SettingsCustomScoresScreen(vm: PulseViewModel, onBack: () -> Unit) {
    val scores by vm.customScores.collectAsState()
    val ctx = LocalContext.current
    var json by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var ok by remember { mutableStateOf(true) }
    var showSample by remember { mutableStateOf(false) }

    fun copyText(label: String, text: String) {
        val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        cm.setPrimaryClip(android.content.ClipData.newPlainText(label, text))
        ok = true
        message = "$label copied."
    }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenHeader("Add custom score", "${scores.size} imported", onBack = onBack) }
        item {
            PulseCard {
                Text("Paste JSON from AI", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text("Ask any AI to generate a score in this format, then paste it here. Only criteria lines are printed on prescription/PDF.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { copyText("Prompt", SCORE_AI_PROMPT) }, modifier = Modifier.weight(1f)) { Text("Copy AI prompt") }
                    OutlinedButton(onClick = { copyText("Example JSON", SAMPLE_SCORE_JSON) }, modifier = Modifier.weight(1f)) { Text("Copy example") }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { showSample = !showSample }) { Text(if (showSample) "Hide example structure" else "Show example structure") }
                if (showSample) {
                    Spacer(Modifier.height(8.dp))
                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                        Text(SAMPLE_SCORE_JSON, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(10.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = json,
                    onValueChange = { json = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Paste score JSON") },
                    placeholder = { Text("{ \"key\": \"my_score\", ... }") },
                    minLines = 8,
                    maxLines = 16,
                    shape = RoundedCornerShape(20.dp)
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val parsed = parseCustomScoreJson(json)
                        if (parsed == null) {
                            ok = false
                            message = "That JSON is not usable. It needs a key and at least one criterion with a label."
                        } else {
                            vm.saveCustomScore(parsed) { saved ->
                                ok = saved
                                message = if (saved) "Saved \"${parsed.title}\". You can enable it in Clinical scores." else "Could not save this score."
                                if (saved) json = ""
                            }
                        }
                    },
                    enabled = json.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(20.dp)
                ) { Text("Import score") }
                message?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, fontSize = 12.sp, color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                }
            }
        }
        if (scores.isNotEmpty()) {
            item { SectionHeader("Imported scores") }
            items(scores, key = { it.id }) { s ->
                PulseCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(s.title, fontWeight = FontWeight.Medium, maxLines = 1)
                            if (s.subtitle.isNotBlank()) Text(s.subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            Text("${parseCriteria(s.criteriaJson).size} criteria · key: ${s.key}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                        IconButton(onClick = { vm.deleteCustomScore(s) }) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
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
                Text("Version 0.1.6 · Offline-first electronic medical record", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Text("• Data stored locally on this device (Room DB, app-private storage)\n• Backups and Google Drive sync are encrypted (AES-256-GCM)\n• No data leaves device unless you use Google Drive sync\n• PHC-recommended prescription letterhead\n• Built with Kotlin + Jetpack Compose", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 18.sp)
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
