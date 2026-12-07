package com.pulse.emr.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore by preferencesDataStore("pulse_settings")

enum class ThemeMode { System, Light, Dark, Amoled }
enum class Accent { Teal, Seafoam, Indigo, Rose, Graphite }
enum class Letterhead { PHC, Minimal, ModernCard, Classic, Compact }

data class DoctorProfile(
    val doctorName: String = "",
    val qualification: String = "",
    val specialization: String = "",
    val pmdc: String = "",
    val clinicName: String = "",
    val clinicAddress: String = "",
    val clinicContact: String = "",
    val phcReg: String = "",
    val phcRl: String = "",
    val clinicTimings: String = "",
    val defaultRefill: String = "0"
)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.System,
    val accent: Accent = Accent.Teal,
    val letterhead: Letterhead = Letterhead.PHC,
    val filledNav: Boolean = true,
    val profile: DoctorProfile = DoctorProfile()
)

class SettingsStore(private val context: Context) {
    private object K {
        val THEME = stringPreferencesKey("theme")
        val ACCENT = stringPreferencesKey("accent")
        val LETTERHEAD = stringPreferencesKey("letterhead")
        val FILLED_NAV = booleanPreferencesKey("filled_nav")
        val DOCTOR = stringPreferencesKey("doctor")
        val QUAL = stringPreferencesKey("qual")
        val SPEC = stringPreferencesKey("spec")
        val PMDC = stringPreferencesKey("pmdc")
        val CLINIC = stringPreferencesKey("clinic")
        val ADDR = stringPreferencesKey("addr")
        val CONTACT = stringPreferencesKey("contact")
        val PHC = stringPreferencesKey("phc")
        val PHCRL = stringPreferencesKey("phcrl")
        val TIMINGS = stringPreferencesKey("timings")
        val REFILL = stringPreferencesKey("refill")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            themeMode = runCatching { ThemeMode.valueOf(p[K.THEME] ?: "System") }.getOrDefault(ThemeMode.System),
            accent = runCatching { Accent.valueOf(p[K.ACCENT] ?: "Teal") }.getOrDefault(Accent.Teal),
            letterhead = runCatching { Letterhead.valueOf(p[K.LETTERHEAD] ?: "PHC") }.getOrDefault(Letterhead.PHC),
            filledNav = p[K.FILLED_NAV] ?: true,
            profile = DoctorProfile(
                doctorName = p[K.DOCTOR] ?: "",
                qualification = p[K.QUAL] ?: "",
                specialization = p[K.SPEC] ?: "",
                pmdc = p[K.PMDC] ?: "",
                clinicName = p[K.CLINIC] ?: "",
                clinicAddress = p[K.ADDR] ?: "",
                clinicContact = p[K.CONTACT] ?: "",
                phcReg = p[K.PHC] ?: "",
                phcRl = p[K.PHCRL] ?: "",
                clinicTimings = p[K.TIMINGS] ?: "",
                defaultRefill = p[K.REFILL] ?: "0"
            )
        )
    }

    suspend fun setTheme(mode: ThemeMode) { context.dataStore.edit { it[K.THEME] = mode.name } }
    suspend fun setAccent(accent: Accent) { context.dataStore.edit { it[K.ACCENT] = accent.name } }
    suspend fun setLetterhead(l: Letterhead) { context.dataStore.edit { it[K.LETTERHEAD] = l.name } }
    suspend fun setFilledNav(enabled: Boolean) { context.dataStore.edit { it[K.FILLED_NAV] = enabled } }
    suspend fun saveProfile(p: DoctorProfile) {
        context.dataStore.edit {
            it[K.DOCTOR] = p.doctorName; it[K.QUAL] = p.qualification; it[K.SPEC] = p.specialization
            it[K.PMDC] = p.pmdc; it[K.CLINIC] = p.clinicName; it[K.ADDR] = p.clinicAddress
            it[K.CONTACT] = p.clinicContact; it[K.PHC] = p.phcReg; it[K.PHCRL] = p.phcRl
            it[K.TIMINGS] = p.clinicTimings; it[K.REFILL] = p.defaultRefill
        }
    }
}
