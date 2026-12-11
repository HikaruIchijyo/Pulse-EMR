package com.pulse.emr.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val Context.dataStore by preferencesDataStore("pulse_settings")

enum class ThemeMode { System, Light, Dark, Amoled }
enum class Accent { Lime, Teal, Seafoam, Indigo, Rose, Graphite }
enum class Letterhead { PHC, Minimal, ModernCard, Classic, Compact }
enum class UiStyle { Classic, Stream }

enum class BackupFrequency(val days: Long, val label: String) {
    Daily(1, "Daily"),
    Weekly(7, "Weekly"),
    Monthly(30, "Monthly")
}

/** What a restore does by default: merge into the current records or replace them. */
enum class BackupAction(val label: String, val hint: String) {
    Merge("Merge", "Keep current records and add what is missing from the backup"),
    Replace("Replace", "Replace everything on this phone with the backup")
}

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
    val defaultRefill: String = "0",
    val designation: String = "",
    val hospitalName: String = "",
    val hospitalAddress: String = ""
)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.System,
    val accent: Accent = Accent.Lime,
    val letterhead: Letterhead = Letterhead.PHC,
    val filledNav: Boolean = true,
    val profile: DoctorProfile = DoctorProfile(),
    val backupFolderUri: String = "",
    val backupFolderName: String = "",
    val autoBackup: Boolean = false,
    val backupFrequency: BackupFrequency = BackupFrequency.Weekly,
    val lastBackupAt: Long = 0L,
    val lastManualBackupAt: Long = 0L,
    val lastAutoBackupAt: Long = 0L,
    val lastRestoreAt: Long = 0L,
    val lastSafSyncAt: Long = 0L,
    val lastDriveSyncAt: Long = 0L,
    val backupEncrypted: Boolean = true,
    val backupKeepCount: Int = 10,
    val backupCount: Int = 0,
    val appLockEnabled: Boolean = false,
    val disabledScores: Set<String> = emptySet(),
    val backupDefaultAction: BackupAction = BackupAction.Merge,
    val onboardingDone: Boolean = false,
    val driveAccessToken: String = "",
    val driveEmail: String = "",
    val uiStyle: UiStyle = UiStyle.Stream,
    val glassCards: Boolean = true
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
        val DESIGNATION = stringPreferencesKey("designation")
        val HOSPITAL = stringPreferencesKey("hospital")
        val HOSPITAL_ADDR = stringPreferencesKey("hospital_address")
        val BACKUP_URI = stringPreferencesKey("backup_uri")
        val BACKUP_NAME = stringPreferencesKey("backup_name")
        val AUTO_BACKUP = booleanPreferencesKey("auto_backup")
        val BACKUP_FREQ = stringPreferencesKey("backup_freq")
        val LAST_BACKUP = longPreferencesKey("last_backup")
        val LAST_MANUAL_BACKUP = longPreferencesKey("last_manual_backup")
        val LAST_AUTO_BACKUP = longPreferencesKey("last_auto_backup")
        val LAST_RESTORE = longPreferencesKey("last_restore")
        val LAST_SAF_SYNC = longPreferencesKey("last_saf_sync")
        val LAST_DRIVE_SYNC = longPreferencesKey("last_drive_sync")
        val BACKUP_ENCRYPTED = booleanPreferencesKey("backup_encrypted")
        val BACKUP_KEEP = intPreferencesKey("backup_keep")
        val BACKUP_COUNT = intPreferencesKey("backup_count")
        val APP_LOCK = booleanPreferencesKey("app_lock")
        val SCORES_DISABLED = stringSetPreferencesKey("scores_disabled")
        val BACKUP_ACTION = stringPreferencesKey("backup_action")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val DRIVE_TOKEN = stringPreferencesKey("drive_token")
        val DRIVE_EMAIL = stringPreferencesKey("drive_email")
        val UI_STYLE = stringPreferencesKey("ui_style")
        val GLASS_CARDS = booleanPreferencesKey("glass_cards")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            themeMode = runCatching { ThemeMode.valueOf(p[K.THEME] ?: "System") }.getOrDefault(ThemeMode.System),
            accent = runCatching { Accent.valueOf(p[K.ACCENT] ?: "Lime") }.getOrDefault(Accent.Lime),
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
                defaultRefill = p[K.REFILL] ?: "0",
                designation = p[K.DESIGNATION] ?: "",
                hospitalName = p[K.HOSPITAL] ?: "",
                hospitalAddress = p[K.HOSPITAL_ADDR] ?: ""
            ),
            backupFolderUri = p[K.BACKUP_URI] ?: "",
            backupFolderName = p[K.BACKUP_NAME] ?: "",
            autoBackup = p[K.AUTO_BACKUP] ?: false,
            backupFrequency = runCatching { BackupFrequency.valueOf(p[K.BACKUP_FREQ] ?: "Weekly") }
                .getOrDefault(BackupFrequency.Weekly),
            lastBackupAt = p[K.LAST_BACKUP] ?: 0L,
            lastManualBackupAt = p[K.LAST_MANUAL_BACKUP] ?: 0L,
            lastAutoBackupAt = p[K.LAST_AUTO_BACKUP] ?: 0L,
            lastRestoreAt = p[K.LAST_RESTORE] ?: 0L,
            lastSafSyncAt = p[K.LAST_SAF_SYNC] ?: 0L,
            lastDriveSyncAt = p[K.LAST_DRIVE_SYNC] ?: 0L,
            backupEncrypted = p[K.BACKUP_ENCRYPTED] ?: true,
            backupKeepCount = p[K.BACKUP_KEEP] ?: 10,
            backupCount = p[K.BACKUP_COUNT] ?: 0,
            appLockEnabled = p[K.APP_LOCK] ?: false,
            disabledScores = p[K.SCORES_DISABLED] ?: emptySet(),
            backupDefaultAction = runCatching { BackupAction.valueOf(p[K.BACKUP_ACTION] ?: "Merge") }
                .getOrDefault(BackupAction.Merge),
            onboardingDone = p[K.ONBOARDING_DONE] ?: false,
            driveAccessToken = p[K.DRIVE_TOKEN] ?: "",
            driveEmail = p[K.DRIVE_EMAIL] ?: "",
            uiStyle = runCatching { UiStyle.valueOf(p[K.UI_STYLE] ?: "Stream") }.getOrDefault(UiStyle.Stream),
            glassCards = p[K.GLASS_CARDS] ?: true
        )
    }

    suspend fun current(): AppSettings = settings.first()

    suspend fun setTheme(mode: ThemeMode) { context.dataStore.edit { it[K.THEME] = mode.name } }
    suspend fun setAccent(accent: Accent) { context.dataStore.edit { it[K.ACCENT] = accent.name } }
    suspend fun setLetterhead(l: Letterhead) { context.dataStore.edit { it[K.LETTERHEAD] = l.name } }
    suspend fun setFilledNav(enabled: Boolean) { context.dataStore.edit { it[K.FILLED_NAV] = enabled } }

    suspend fun setBackupFolder(uri: String, name: String) {
        context.dataStore.edit { it[K.BACKUP_URI] = uri; it[K.BACKUP_NAME] = name }
    }

    suspend fun setAutoBackup(enabled: Boolean) { context.dataStore.edit { it[K.AUTO_BACKUP] = enabled } }
    suspend fun setBackupFrequency(freq: BackupFrequency) { context.dataStore.edit { it[K.BACKUP_FREQ] = freq.name } }
    suspend fun setLastBackup(at: Long) { context.dataStore.edit { it[K.LAST_BACKUP] = at } }
    suspend fun setLastManualBackup(at: Long) { context.dataStore.edit { it[K.LAST_MANUAL_BACKUP] = at } }
    suspend fun setLastAutoBackup(at: Long) { context.dataStore.edit { it[K.LAST_AUTO_BACKUP] = at } }
    suspend fun setLastRestore(at: Long) { context.dataStore.edit { it[K.LAST_RESTORE] = at } }
    suspend fun setLastSafSync(at: Long) { context.dataStore.edit { it[K.LAST_SAF_SYNC] = at } }
    suspend fun setLastDriveSync(at: Long) { context.dataStore.edit { it[K.LAST_DRIVE_SYNC] = at } }
    suspend fun setBackupEncrypted(enabled: Boolean) { context.dataStore.edit { it[K.BACKUP_ENCRYPTED] = enabled } }
    suspend fun setBackupKeepCount(count: Int) { context.dataStore.edit { it[K.BACKUP_KEEP] = count.coerceIn(1, 100) } }
    suspend fun setBackupCount(count: Int) { context.dataStore.edit { it[K.BACKUP_COUNT] = count.coerceAtLeast(0) } }
    suspend fun setAppLockEnabled(enabled: Boolean) { context.dataStore.edit { it[K.APP_LOCK] = enabled } }
    suspend fun setBackupDefaultAction(action: BackupAction) { context.dataStore.edit { it[K.BACKUP_ACTION] = action.name } }
    suspend fun setOnboardingDone(enabled: Boolean) { context.dataStore.edit { it[K.ONBOARDING_DONE] = enabled } }
    suspend fun setDriveAccessToken(token: String) { context.dataStore.edit { it[K.DRIVE_TOKEN] = token } }
    suspend fun setDriveEmail(email: String) { context.dataStore.edit { it[K.DRIVE_EMAIL] = email } }
    suspend fun setUiStyle(style: UiStyle) { context.dataStore.edit { it[K.UI_STYLE] = style.name } }
    suspend fun setGlassCards(enabled: Boolean) { context.dataStore.edit { it[K.GLASS_CARDS] = enabled } }

    suspend fun setScoreEnabled(key: String, enabled: Boolean) {
        context.dataStore.edit { p ->
            val current = p[K.SCORES_DISABLED] ?: emptySet()
            p[K.SCORES_DISABLED] = if (enabled) current - key else current + key
        }
    }

    suspend fun saveProfile(p: DoctorProfile) {
        context.dataStore.edit {
            it[K.DOCTOR] = p.doctorName; it[K.QUAL] = p.qualification; it[K.SPEC] = p.specialization
            it[K.PMDC] = p.pmdc; it[K.CLINIC] = p.clinicName; it[K.ADDR] = p.clinicAddress
            it[K.CONTACT] = p.clinicContact; it[K.PHC] = p.phcReg; it[K.PHCRL] = p.phcRl
            it[K.TIMINGS] = p.clinicTimings; it[K.REFILL] = p.defaultRefill
            it[K.DESIGNATION] = p.designation; it[K.HOSPITAL] = p.hospitalName; it[K.HOSPITAL_ADDR] = p.hospitalAddress
        }
    }
}
