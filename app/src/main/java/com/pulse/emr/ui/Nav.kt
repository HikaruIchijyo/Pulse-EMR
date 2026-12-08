package com.pulse.emr.ui

sealed class Dest(val route: String) {
    data object Home : Dest("home")
    data object Onboarding : Dest("onboarding")
    data object Patients : Dest("patients")
    data object Schedule : Dest("schedule")
    data object Settings : Dest("settings")
    data object SettingsAppearance : Dest("settings/appearance")
    data object SettingsProfile : Dest("settings/profile")
    data object SettingsLetterhead : Dest("settings/letterhead")
    data object SettingsBackup : Dest("settings/backup")
    data object SettingsDrive : Dest("settings/drive")
    data object SettingsPrivacy : Dest("settings/privacy")
    data object SettingsScores : Dest("settings/scores")
    data object SettingsCustomScores : Dest("settings/custom-scores")
    data object SettingsMedicines : Dest("settings/medicines")
    data object SettingsSymptoms : Dest("settings/symptoms")
    data object SettingsDiagnoses : Dest("settings/diagnoses")
    data object SettingsTools : Dest("settings/tools")
    data object SettingsAbout : Dest("settings/about")
    data object PatientDetail : Dest("patient/{id}") { fun of(id: Long) = "patient/$id" }
    data object Visit : Dest("visit?patientId={patientId}&visitId={visitId}") {
        fun newFor(patientId: Long) = "visit?patientId=$patientId&visitId=0"
        fun edit(visitId: Long) = "visit?patientId=0&visitId=$visitId"
    }
    data object Prescription : Dest("prescription/{visitId}") { fun of(visitId: Long) = "prescription/$visitId" }
}

enum class Tab(val label: String, val dest: Dest) {
    Home("Home", Dest.Home),
    Patients("Patients", Dest.Patients),
    Schedule("Schedule", Dest.Schedule),
    Settings("Settings", Dest.Settings)
}
