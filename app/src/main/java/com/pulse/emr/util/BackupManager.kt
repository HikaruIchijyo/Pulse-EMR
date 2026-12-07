package com.pulse.emr.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.pulse.emr.data.AppDatabase
import com.pulse.emr.data.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Local, offline backup of the Pulse database and app settings.
 *
 * Backups are written as a single .zip into a folder the user picks with the
 * system folder picker (Storage Access Framework). No network is involved.
 */
object BackupManager {

    private const val KEEP_BACKUPS = 10
    private const val FILE_PREFIX = "pulse-backup-"

    data class Result(val ok: Boolean, val message: String, val uri: Uri? = null)

    /** Persist read/write access to the folder the user selected. */
    fun persistPermission(context: Context, uri: Uri) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        }
    }

    /** Human readable folder name for a tree uri. */
    fun folderName(context: Context, uri: Uri): String {
        val doc = DocumentFile.fromTreeUri(context, uri)
        return doc?.name ?: uri.lastPathSegment ?: "Selected folder"
    }

    private fun appVersion(context: Context): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
    }.getOrDefault("?")

    /** Create a new backup zip in the given folder. */
    suspend fun backupNow(context: Context, treeUri: Uri, settings: SettingsStore): Result =
        withContext(Dispatchers.IO) {
            runCatching {
                val tree = DocumentFile.fromTreeUri(context, treeUri)
                    ?: return@withContext Result(false, "The backup folder is no longer available. Pick it again.")

                // Fold the write-ahead log into the main database file first.
                runCatching {
                    AppDatabase.get(context).openHelper.writableDatabase
                        .query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() }
                }

                val stamp = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(Date())
                val name = "$FILE_PREFIX$stamp.zip"
                val target = tree.createFile("application/zip", name)
                    ?: return@withContext Result(false, "Could not create the backup file in this folder.")

                val db = context.getDatabasePath("pulse.db")
                val datastore = File(context.filesDir, "datastore/pulse_settings.preferences_pb")
                if (!db.exists()) {
                    target.delete()
                    return@withContext Result(false, "No local database found to back up.")
                }

                context.contentResolver.openOutputStream(target.uri)?.use { raw ->
                    ZipOutputStream(BufferedOutputStream(raw)).use { zip ->
                        fun put(entry: String, file: File) {
                            if (file.exists()) {
                                zip.putNextEntry(ZipEntry(entry))
                                file.inputStream().use { it.copyTo(zip) }
                                zip.closeEntry()
                            }
                        }
                        put("pulse.db", db)
                        put("pulse.db-wal", File(db.path + "-wal"))
                        put("pulse.db-shm", File(db.path + "-shm"))
                        put("settings.preferences_pb", datastore)
                        zip.putNextEntry(ZipEntry("backup-info.txt"))
                        val info = buildString {
                            appendLine("Pulse EMR backup")
                            appendLine("created=${Date()}")
                            appendLine("appVersion=${appVersion(context)}")
                            appendLine("databaseBytes=${db.length()}")
                            appendLine("format=1")
                        }
                        zip.write(info.toByteArray())
                        zip.closeEntry()
                    }
                } ?: run {
                    target.delete()
                    return@withContext Result(false, "Could not write the backup file.")
                }

                prune(tree)
                settings.setLastBackup(System.currentTimeMillis())
                Result(true, "Backup saved to ${tree.name ?: "folder"}.", target.uri)
            }.getOrElse { e ->
                Result(false, "Backup failed: ${e.message ?: "unknown error"}")
            }
        }

    /** Keep only the newest [KEEP_BACKUPS] backups so storage does not grow forever. */
    private fun prune(tree: DocumentFile) {
        runCatching {
            val backups = tree.listFiles()
                .filter { it.isFile && it.name?.startsWith(FILE_PREFIX) == true }
                .sortedByDescending { it.lastModified() }
            backups.drop(KEEP_BACKUPS).forEach { it.delete() }
        }
    }

    /**
     * Restore the database and settings from a backup zip. The process must be
     * restarted afterwards (the caller does that) because Room is closed here.
     */
    suspend fun restore(context: Context, uri: Uri): Result = withContext(Dispatchers.IO) {
        runCatching {
            AppDatabase.close()
            val db = context.getDatabasePath("pulse.db")
            db.parentFile?.mkdirs()
            val datastore = File(context.filesDir, "datastore/pulse_settings.preferences_pb")
            datastore.parentFile?.mkdirs()
            var restoredDb = false

            context.contentResolver.openInputStream(uri)?.use { raw ->
                ZipInputStream(raw).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        val target = when (entry.name) {
                            "pulse.db" -> db.also { restoredDb = true }
                            "pulse.db-wal" -> File(db.path + "-wal")
                            "pulse.db-shm" -> File(db.path + "-shm")
                            "settings.preferences_pb" -> datastore
                            else -> null
                        }
                        if (target != null) {
                            target.outputStream().use { zip.copyTo(it) }
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
            } ?: return@withContext Result(false, "Could not open the backup file.")

            if (!restoredDb) {
                AppDatabase.close()
                return@withContext Result(false, "That file is not a Pulse backup (pulse.db missing).")
            }

            Result(true, "Backup restored. Pulse will restart now.")
        }.getOrElse { e ->
            Result(false, "Restore failed: ${e.message ?: "unknown error"}")
        }
    }
}
