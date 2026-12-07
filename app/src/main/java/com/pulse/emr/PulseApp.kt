package com.pulse.emr

import android.app.Application
import com.pulse.emr.data.AppDatabase
import com.pulse.emr.data.Repository
import com.pulse.emr.data.SettingsStore
import com.pulse.emr.work.BackupScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PulseApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.get(this) }
    val repository: Repository by lazy { Repository(database) }
    val settings: SettingsStore by lazy { SettingsStore(this) }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // Re-apply the auto-backup schedule on every start (survives reboots/updates).
        appScope.launch {
            val s = settings.settings.first()
            BackupScheduler.apply(this@PulseApp, s.autoBackup, s.backupFrequency)
        }
        // First run (or a restore into an empty db): fill the starter libraries.
        appScope.launch { runCatching { repository.seedStarterData() } }
    }
}
