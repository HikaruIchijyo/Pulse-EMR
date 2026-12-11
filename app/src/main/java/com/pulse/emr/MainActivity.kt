package com.pulse.emr

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PersonAddAlt1
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pulse.emr.ui.Dest
import com.pulse.emr.ui.PulseViewModel
import com.pulse.emr.ui.components.FloatingNavBar
import com.pulse.emr.ui.components.ListRow
import com.pulse.emr.ui.components.initials
import com.pulse.emr.ui.screens.*
import com.pulse.emr.ui.theme.PulseTheme
import com.pulse.emr.ui.theme.pulseGround
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as PulseApp
        setContent {
            val vm: PulseViewModel = viewModel(factory = PulseViewModel.factory(app.repository, app.settings, app))
            val settings by vm.settingsState.collectAsState()
            val settingsLoaded by vm.settingsLoaded.collectAsState()
            val startDestination = if (settings.onboardingDone) Dest.Home else Dest.Onboarding
            var unlocked by remember { mutableStateOf(false) }
            var authError by remember { mutableStateOf<String?>(null) }
            var promptedForLock by remember { mutableStateOf(false) }
            fun promptUnlock() {
                try {
                    val executor = androidx.core.content.ContextCompat.getMainExecutor(this@MainActivity)
                    val biometric = androidx.biometric.BiometricPrompt(this@MainActivity, executor,
                        object : androidx.biometric.BiometricPrompt.AuthenticationCallback() {
                            override fun onAuthenticationSucceeded(result: androidx.biometric.BiometricPrompt.AuthenticationResult) { unlocked = true; authError = null }
                            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) { authError = errString.toString() }
                            override fun onAuthenticationFailed() { authError = "Not recognized. Try again." }
                        })
                    val promptInfo = androidx.biometric.BiometricPrompt.PromptInfo.Builder()
                        .setTitle("Unlock Pulse")
                        .setSubtitle("Use fingerprint, face, or device PIN/pattern")
                        .setAllowedAuthenticators(androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK or androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                        .build()
                    biometric.authenticate(promptInfo)
                } catch (e: Exception) {
                    authError = "Could not open device lock. You can disable app lock in settings after unlocking."
                    unlocked = true // fail-open to avoid lockout if device has no credential
                }
            }
            LaunchedEffect(settings.appLockEnabled) {
                if (!settings.appLockEnabled) {
                    unlocked = true
                    promptedForLock = false
                    authError = null
                } else if (!promptedForLock) {
                    unlocked = false
                    promptedForLock = true
                    promptUnlock()
                }
            }
            PulseTheme(settings.themeMode, settings.accent, settings.uiStyle, settings.glassCards) {
                Surface(Modifier.fillMaxSize().pulseGround(), color = androidx.compose.ui.graphics.Color.Transparent, contentColor = MaterialTheme.colorScheme.onSurface) {
                    if (!settingsLoaded) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    } else if (!settings.appLockEnabled || unlocked) {
                        PulseNav(vm, filledNav = settings.filledNav, startDestination = startDestination)
                    } else {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                                Text("Pulse is locked", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(8.dp))
                                Text("Unlock with your device fingerprint, face, or PIN.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                authError?.let { Spacer(Modifier.height(8.dp)); Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
                                Spacer(Modifier.height(16.dp))
                                Button(onClick = { promptUnlock() }) { Text("Unlock") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PulseNav(vm: PulseViewModel, filledNav: Boolean = true, startDestination: Dest = Dest.Home) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route ?: Dest.Home.route

    val currentDest: Dest = when {
        route.startsWith("patient/") -> Dest.PatientDetail
        route.startsWith("visit") -> Dest.Visit
        route.startsWith("prescription/") -> Dest.Prescription
        route == Dest.Patients.route -> Dest.Patients
        route == Dest.Schedule.route -> Dest.Schedule
        route == Dest.Settings.route -> Dest.Settings
        route == Dest.SettingsAppearance.route -> Dest.SettingsAppearance
        route == Dest.SettingsProfile.route -> Dest.SettingsProfile
        route == Dest.SettingsLetterhead.route -> Dest.SettingsLetterhead
        route == Dest.SettingsBackup.route -> Dest.SettingsBackup
        route == Dest.SettingsPrivacy.route -> Dest.SettingsPrivacy
        route == Dest.SettingsScores.route -> Dest.SettingsScores
        route == Dest.SettingsCustomScores.route -> Dest.SettingsCustomScores
        route == Dest.SettingsMedicines.route -> Dest.SettingsMedicines
        route == Dest.SettingsSymptoms.route -> Dest.SettingsSymptoms
        route == Dest.SettingsDiagnoses.route -> Dest.SettingsDiagnoses
        route == Dest.SettingsTools.route -> Dest.SettingsTools
        route == Dest.SettingsAbout.route -> Dest.SettingsAbout
        route == Dest.Onboarding.route -> Dest.Onboarding
        else -> Dest.Home
    }

    // Bottom nav only on the primary tabs. Settings and secondary screens are full-screen.
    val showBar = currentDest in listOf(Dest.Home, Dest.Patients, Dest.Schedule)

    var activeSheet by remember { mutableStateOf<String?>(null) } // null | "chooser" | "existing" | "newPatient"
    fun closeAllSheets() { activeSheet = null }

    Box(Modifier.fillMaxSize()) {
        NavHost(navController = nav, startDestination = startDestination.route, modifier = Modifier.fillMaxSize()) {
            composable(Dest.Onboarding.route) { SettingsOnboardingScreen(vm, onDone = { nav.navigate(Dest.Home.route) { popUpTo(Dest.Onboarding.route) { inclusive = true }; launchSingleTop = true } }) }
            composable(Dest.Home.route) {
                val patientsState = vm.patients.collectAsState()
                val fupsState = vm.followUps.collectAsState()
                val allVisitsState = vm.allVisits.collectAsState()
                val recentListState = vm.recentPatients.collectAsState()
                val appSettingsState = vm.settingsState.collectAsState()
                val dateLabel = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
                val startOfDay: Long = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
                val nextVisit: String? = allVisitsState.value
                    .filter { it.visit.visitDate >= startOfDay && it.visit.visitDate < startOfDay + 86400000L }
                    .sortedBy { it.visit.visitDate }
                    .firstOrNull()
                    ?.let { "${it.patient.name}, ${SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(it.visit.visitDate))}" }
                val due = fupsState.value.mapNotNull { v ->
                    if (v.followUpStatus.isBlank() || v.followUpStatus == "none") return@mapNotNull null
                    val pname = patientsState.value.firstOrNull { it.id == v.patientIdFk }?.name ?: "Patient"
                    DueFollowUp(pname, v.followUpDate?.let { SimpleDateFormat("dd MMM, h:mm a", Locale.getDefault()).format(Date(it)) } ?: v.followUpStatus)
                }
                val recent = recentListState.value.map { RecentPatient(id = it.id.toString(), code = it.patientId, name = it.name, phone = it.phone) }
                val lastBackup: String? = if (appSettingsState.value.lastBackupAt > 0L) SimpleDateFormat("dd MMM, h:mm a", Locale.getDefault()).format(Date(appSettingsState.value.lastBackupAt)) else null
                val homeState = HomeUiState(
                    doctorName = appSettingsState.value.profile.doctorName,
                    dateLabel = dateLabel,
                    visitsToday = vm.todayCount.value,
                    patients = patientsState.value.size,
                    followUps = fupsState.value.size,
                    nextVisit = nextVisit,
                    due = due,
                    recent = recent,
                    lastBackup = lastBackup,
                    driveConnected = appSettingsState.value.driveAccessToken.isNotBlank()
                )
                HomeScreen(homeState,
                    onNewVisit = { activeSheet = "chooser" },
                    onNewPatient = { activeSheet = "newPatient" },
                    onPrescriptions = {
                        val latest = allVisitsState.value.maxByOrNull { it.visit.visitDate }
                        if (latest != null) nav.navigate(Dest.Prescription.of(latest.visit.id))
                    },
                    onSchedule = { nav.navigate(Dest.Schedule.route) { launchSingleTop = true } },
                    onPatients = { nav.navigate(Dest.Patients.route) { launchSingleTop = true } },
                    onOpenPatient = { pid -> nav.navigate(Dest.PatientDetail.of(pid.toLong())) },
                    onCall = { },
                    onBackup = { nav.navigate(Dest.SettingsBackup.route) { launchSingleTop = true } }
                )
            }
            composable(Dest.Patients.route) {
                PatientsScreen(vm, onOpen = { nav.navigate(Dest.PatientDetail.of(it)) }, onNewPatient = { activeSheet = "newPatient" })
            }
            composable(
                Dest.PatientDetail.route,
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { e ->
                val id = e.arguments?.getLong("id") ?: 0L
                PatientDetailScreen(vm, id,
                    onBack = { nav.popBackStack() },
                    onNewVisit = { pid -> nav.navigate(Dest.Visit.newFor(pid)) },
                    onOpenVisit = { vid -> nav.navigate(Dest.Visit.edit(vid)) }
                )
            }
            composable(Dest.Schedule.route) {
                ScheduleScreen(vm, onOpenVisit = { nav.navigate(Dest.Visit.edit(it)) })
            }
            composable(
                Dest.Visit.route,
                arguments = listOf(
                    navArgument("patientId") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("visitId") { type = NavType.LongType; defaultValue = 0L }
                )
            ) { e ->
                val pid = e.arguments?.getLong("patientId") ?: 0L
                val vid = e.arguments?.getLong("visitId") ?: 0L
                VisitScreen(vm, pid, vid,
                    onBack = { nav.popBackStack() },
                    onOpenPrescription = { visitId -> nav.navigate(Dest.Prescription.of(visitId)) }
                )
            }
            composable(
                Dest.Prescription.route,
                arguments = listOf(navArgument("visitId") { type = NavType.LongType })
            ) { e ->
                val vid = e.arguments?.getLong("visitId") ?: 0L
                PrescriptionScreen(vm, vid, onBack = { nav.popBackStack() })
            }
            composable(Dest.Settings.route) { SettingsHomeScreen(vm = vm, onOpen = { nav.navigate(it.route) }) }
            composable(Dest.SettingsAppearance.route) { SettingsAppearanceScreen(vm, onBack = { nav.popBackStack() }) }
            composable(Dest.SettingsProfile.route) { SettingsProfileScreen(vm, onBack = { nav.popBackStack() }) }
            composable(Dest.SettingsLetterhead.route) { SettingsLetterheadScreen(vm, onBack = { nav.popBackStack() }) }
            composable(Dest.SettingsBackup.route) { SettingsBackupScreen(vm, onBack = { nav.popBackStack() }) }
            composable(Dest.SettingsDrive.route) { SettingsDriveScreen(vm, onBack = { nav.popBackStack() }) }
            composable(Dest.SettingsPrivacy.route) { SettingsPrivacyScreen(vm, onBack = { nav.popBackStack() }) }
            composable(Dest.SettingsScores.route) { SettingsScoresScreen(vm, onBack = { nav.popBackStack() }, onAddCustom = { nav.navigate(Dest.SettingsCustomScores.route) }) }
            composable(Dest.SettingsCustomScores.route) { SettingsCustomScoresScreen(vm, onBack = { nav.popBackStack() }) }
            composable(Dest.SettingsMedicines.route) { SettingsMedicinesScreen(vm, onBack = { nav.popBackStack() }) }
            composable(Dest.SettingsSymptoms.route) { SettingsSymptomsScreen(vm, onBack = { nav.popBackStack() }) }
            composable(Dest.SettingsDiagnoses.route) { SettingsDiagnosesScreen(vm, onBack = { nav.popBackStack() }) }
            composable(Dest.SettingsTools.route) { SettingsToolsScreen(onBack = { nav.popBackStack() }, onOpen = { nav.navigate(it.route) }) }
            composable(Dest.SettingsAbout.route) { SettingsAboutScreen(onBack = { nav.popBackStack() }) }
        }

        if (showBar) {
            FloatingNavBar(
                current = currentDest,
                onSelect = { dest ->
                    nav.navigate(dest.route) {
                        popUpTo(Dest.Home.route) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onNewVisit = { activeSheet = "chooser" },
                modifier = Modifier.align(Alignment.BottomCenter),
                filledStyle = filledNav
            )
        }
    }

    if (activeSheet == "chooser") {
        ModalBottomSheet(onDismissRequest = { closeAllSheets() }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("New visit", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text("Create a patient profile first, or select an existing patient.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NewChoiceCard("New patient", "Register first", Icons.Rounded.PersonAddAlt1, Modifier.weight(1f)) { activeSheet = "newPatient" }
                    NewChoiceCard("Existing", "Search patient", Icons.Rounded.PersonSearch, Modifier.weight(1f)) { activeSheet = "existing" }
                }
            }
        }
    }

    if (activeSheet == "existing") {
        ExistingPatientPicker(vm, onDismiss = { closeAllSheets() }, onPick = { pid ->
            closeAllSheets()
            nav.navigate(Dest.Visit.newFor(pid)) { launchSingleTop = true }
        }, onCreateNew = { activeSheet = "newPatient" })
    }

    if (activeSheet == "newPatient") {
        AddPatientSheet(onDismiss = { closeAllSheets() }, onSave = { p ->
            vm.savePatient(p) { id ->
                closeAllSheets()
                nav.navigate(Dest.Visit.newFor(id)) { launchSingleTop = true }
            }
        })
    }
}

@Composable
private fun NewChoiceCard(title: String, body: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Surface(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(20.dp), color = c.surfaceContainer, border = androidx.compose.foundation.BorderStroke(1.dp, c.outlineVariant)) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.Start) {
            Box(Modifier.size(44.dp).padding(0.dp), contentAlignment = Alignment.Center) {
                Surface(shape = RoundedCornerShape(14.dp), color = c.primaryContainer) {
                    Icon(icon, null, tint = c.primary, modifier = Modifier.padding(10.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(body, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExistingPatientPicker(vm: PulseViewModel, onDismiss: () -> Unit, onPick: (Long) -> Unit, onCreateNew: () -> Unit) {
    val q by vm.query.collectAsState()
    val patients by vm.searchResults.collectAsState()
    LaunchedEffect(Unit) { vm.setQuery("") }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 20.dp)) {
            Text("Select existing patient", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(value = q, onValueChange = { vm.setQuery(it) }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Search name, phone, ID") }, singleLine = true, shape = RoundedCornerShape(14.dp))
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onCreateNew) { Icon(Icons.Rounded.PersonAddAlt1, null); Spacer(Modifier.width(6.dp)); Text("Create new patient instead") }
            LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                items(patients, key = { it.id }) { p ->
                    ListRow(initials(p.name), p.name, "${p.patientId} · ${p.phone.ifBlank { p.age.ifBlank { "No details" } }}", onClick = { onPick(p.id) })
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                if (patients.isEmpty()) {
                    item { Text("No patients found.", modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
    }
}
