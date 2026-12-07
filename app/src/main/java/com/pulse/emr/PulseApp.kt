package com.pulse.emr

import android.app.Application
import com.pulse.emr.data.AppDatabase
import com.pulse.emr.data.Repository
import com.pulse.emr.data.SettingsStore

class PulseApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.get(this) }
    val repository: Repository by lazy { Repository(database) }
    val settings: SettingsStore by lazy { SettingsStore(this) }
}
