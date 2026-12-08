package com.pulse.emr.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.pulse.emr.data.AppDatabase
import com.pulse.emr.data.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Local, offline backup of the Pulse database and app settings.
 *
 * Backups are written as a single .pulse.zip (plain) or .pulse.enc (encrypted)
 * into a folder the user picks (SAF). No network is involved.
 *
 * "Merge" behavior: a new backup is ADDED to the folder (never replaces older
 * backups). Only pruning enforces the keep limit. Restore can read any backup.
 */
object BackupManager {

    private const val KEEP_DEFAULT = 10
    private const val FILE_PREFIX = "pulse-backup-"
    private const val ENC_MAGIC = "PULSEENC1" // 9 bytes
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val KEY_LEN = 256
    private const val ITERATIONS = 120_000

    data class Result(val ok: Boolean, val message: String, val uri: Uri? = null)
    data class BackupInfo(val count: Int, val lastModified: Long)
    enum class BackupSource { MANUAL, AUTO, SAF_SYNC, DRIVE_SYNC }

    fun persistPermission(context: Context, uri: Uri) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        }
    }

    fun folderName(context: Context, uri: Uri): String {
        val doc = DocumentFile.fromTreeUri(context, uri)
        return doc?.name ?: uri.lastPathSegment ?: "Selected folder"
    }

    private fun appVersion(context: Context): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
    }.getOrDefault("?")

    fun isBackupFile(name: String?): Boolean {
        val n = name ?: return false
        return n.startsWith(FILE_PREFIX) && (n.endsWith(".zip") || n.endsWith(".pulse.enc"))
    }

    /** Count backup files in folder and return latest modified time. */
    fun getBackupInfo(context: Context, treeUri: Uri): BackupInfo {
        return runCatching {
            val tree = DocumentFile.fromTreeUri(context, treeUri) ?: return BackupInfo(0, 0L)
            val files = tree.listFiles().filter { it.isFile && isBackupFile(it.name) }
            BackupInfo(files.size, files.maxOfOrNull { it.lastModified() } ?: 0L)
        }.getOrDefault(BackupInfo(0, 0L))
    }

    /** Create a new backup in the given folder. Adds a file (merge), never replaces. */
    suspend fun backupNow(context: Context, treeUri: Uri, settings: SettingsStore, source: BackupSource = BackupSource.MANUAL): Result =
        withContext(Dispatchers.IO) {
            runCatching {
                val s = settings.current()
                val tree = DocumentFile.fromTreeUri(context, treeUri)
                    ?: return@withContext Result(false, "The backup folder is no longer available. Pick it again.")

                // Fold WAL into main db first.
                runCatching {
                    AppDatabase.get(context).openHelper.writableDatabase
                        .query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() }
                }

                val stamp = SimpleDateFormat("yyyy-MM-dd_HHmmss", Locale.US).format(Date())
                val encrypted = s.backupEncrypted
                val ext = if (encrypted) ".pulse.enc" else ".zip"
                val name = "$FILE_PREFIX$stamp$ext"
                val mime = if (encrypted) "application/octet-stream" else "application/zip"
                val target = tree.createFile(mime, name)
                    ?: return@withContext Result(false, "Could not create the backup file in this folder.")

                val db = context.getDatabasePath("pulse.db")
                val datastore = File(context.filesDir, "datastore/pulse_settings.preferences_pb")
                if (!db.exists()) {
                    target.delete()
                    return@withContext Result(false, "No local database found to back up.")
                }

                val ok = context.contentResolver.openOutputStream(target.uri)?.use { raw ->
                    val out = if (encrypted) {
                        // header: magic + salt + iv, then AES-GCM encrypted zip stream
                        val salt = randomBytes(SALT_LEN)
                        val iv = randomBytes(IV_LEN)
                        raw.write(ENC_MAGIC.toByteArray(Charsets.UTF_8))
                        raw.write(salt)
                        raw.write(iv)
                        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                        cipher.init(Cipher.ENCRYPT_MODE, deriveKey(salt), GCMParameterSpec(128, iv))
                        CipherOutputStream(BufferedOutputStream(raw), cipher)
                    } else {
                        BufferedOutputStream(raw)
                    }
                    ZipOutputStream(out).use { zip ->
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
                        zip.putNextEntry(ZipEntry("backup-info.json"))
                        val info = JSONObject().apply {
                            put("app", "Pulse EMR")
                            put("created", Date().toString())
                            put("appVersion", appVersion(context))
                            put("databaseBytes", db.length())
                            put("format", 2)
                            put("encrypted", encrypted)
                        }
                        zip.write(info.toString(2).toByteArray())
                        zip.closeEntry()
                    }
                    true
                } ?: false

                if (!ok) {
                    target.delete()
                    return@withContext Result(false, "Could not write the backup file.")
                }

                val keep = s.backupKeepCount.coerceIn(1, 100)
                prune(tree, keep)
                val infoNow = getBackupInfo(context, treeUri)
                val now = System.currentTimeMillis()
                settings.setLastBackup(now)
                when (source) {
                    BackupSource.MANUAL -> settings.setLastManualBackup(now)
                    BackupSource.AUTO -> settings.setLastAutoBackup(now)
                    BackupSource.SAF_SYNC -> settings.setLastSafSync(now)
                    BackupSource.DRIVE_SYNC -> settings.setLastDriveSync(now)
                }
                settings.setBackupCount(infoNow.count)
                val encLabel = if (encrypted) "encrypted" else "plain"
                Result(true, "Backup saved ($encLabel). ${infoNow.count} backup(s) stored in ${tree.name ?: "folder"}.", target.uri)
            }.getOrElse { e ->
                Result(false, "Backup failed: ${e.message ?: "unknown error"}")
            }
        }

    /** Keep only the newest [keep] backups. Merges by adding; only prunes overflow. */
    private fun prune(tree: DocumentFile, keep: Int) {
        runCatching {
            val backups = tree.listFiles()
                .filter { it.isFile && isBackupFile(it.name) }
                .sortedByDescending { it.lastModified() }
            backups.drop(keep).forEach { it.delete() }
        }
    }

    /**
     * Restore from a backup file (.zip or .pulse.enc). DB is replaced; process must restart.
     */
    suspend fun restore(context: Context, uri: Uri): Result = withContext(Dispatchers.IO) {
        runCatching {
            AppDatabase.close()
            val db = context.getDatabasePath("pulse.db")
            db.parentFile?.mkdirs()
            val datastore = File(context.filesDir, "datastore/pulse_settings.preferences_pb")
            datastore.parentFile?.mkdirs()
            // clear wal/shm
            File(db.path + "-wal").delete(); File(db.path + "-shm").delete()
            var restoredDb = false

            context.contentResolver.openInputStream(uri)?.use { raw ->
                val input = maybeDecrypt(raw)
                ZipInputStream(input).use { zip ->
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
                            target.outputStream().use { out -> zip.copyTo(out) }
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
            } ?: return@withContext Result(false, "Could not open the backup file.")

            if (!restoredDb) {
                return@withContext Result(false, "That file is not a Pulse backup (pulse.db missing).")
            }

            Result(true, "Backup restored. Pulse will restart now.")
        }.getOrElse { e ->
            Result(false, "Restore failed: ${e.message ?: "unknown error"}")
        }
    }

    // --- encryption helpers (local-only; key derived from a fixed app salt + device-agnostic passphrase) ---
    // Note: this provides at-rest obfuscation/encryption for the backup file so casual access can't read it.
    // It is NOT a user-password E2E scheme (no server / no key prompt) — which matches offline local backup.
    private fun passphrase(): CharArray = "Pulse-EMR-local-backup-v1".toCharArray()

    private fun deriveKey(salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase(), salt, ITERATIONS, KEY_LEN)
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return SecretKeySpec(key, "AES")
    }

    private fun randomBytes(n: Int): ByteArray = ByteArray(n).also { java.security.SecureRandom().nextBytes(it) }

    private fun maybeDecrypt(raw: java.io.InputStream): java.io.InputStream {
        val buffered = raw.buffered()
        buffered.mark(ENC_MAGIC.length + SALT_LEN + IV_LEN + 8)
        val magic = ByteArray(ENC_MAGIC.length)
        val readMagic = buffered.read(magic)
        val isEnc = readMagic == magic.size && String(magic, Charsets.UTF_8) == ENC_MAGIC
        return if (isEnc) {
            val salt = ByteArray(SALT_LEN).also { buffered.readFully(it) }
            val iv = ByteArray(IV_LEN).also { buffered.readFully(it) }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, deriveKey(salt), GCMParameterSpec(128, iv))
            CipherInputStream(buffered, cipher)
        } else {
            buffered.reset()
            buffered
        }
    }

    private fun java.io.InputStream.readFully(buf: ByteArray) {
        var off = 0
        while (off < buf.size) {
            val n = this.read(buf, off, buf.size - off)
            if (n <= 0) throw java.io.IOException("Unexpected end of backup file")
            off += n
        }
    }

    /**
     * Merge backup into current data (adds missing records; does not replace existing).
     */
    suspend fun mergeIntoCurrent(context: Context, uri: Uri, repo: com.pulse.emr.data.Repository): Result =
        withContext(Dispatchers.IO) {
            val tmp = File(context.cacheDir, "pulse-merge-${System.currentTimeMillis()}.db")
            runCatching {
                var restoredDb = false
                context.contentResolver.openInputStream(uri)?.use { raw ->
                    val input = maybeDecrypt(raw)
                    ZipInputStream(input).use { zip ->
                        var entry = zip.nextEntry
                        while (entry != null) {
                            if (entry.name == "pulse.db") {
                                tmp.outputStream().use { out -> zip.copyTo(out) }
                                restoredDb = true
                            }
                            zip.closeEntry()
                            entry = zip.nextEntry
                        }
                    }
                } ?: return@withContext Result(false, "Could not open the backup file.")
                if (!restoredDb || !tmp.exists()) return@withContext Result(false, "That file is not a Pulse backup (pulse.db missing).")

                val db = android.database.sqlite.SQLiteDatabase.openDatabase(tmp.path, null, android.database.sqlite.SQLiteDatabase.OPEN_READONLY)
                val result = repo.mergeFromBackupDb(db)
                db.close()
                Result(true, "Merge complete. Added ${result.patientsAdded} patient(s), ${result.visitsAdded} visit(s), ${result.prescriptionsAdded} prescription(s), ${result.rxAdded} medicine line(s), ${result.medicinesAdded} medicine(s), ${result.symptomsAdded} symptom(s), ${result.diagnosesAdded} diagnosis(es), ${result.customScoresAdded} score(s). Existing data was kept.")
            }.getOrElse { e -> Result(false, "Merge failed: ${e.message ?: "unknown error"}") }
                .also { tmp.delete() }
        }

    /** Latest backup file in a SAF folder (by last modified), or null. */
    fun latestBackupInFolder(context: Context, treeUri: Uri): DocumentFile? {
        val tree = DocumentFile.fromTreeUri(context, treeUri) ?: return null
        return tree.listFiles()
            .filter { it.isFile && isBackupFile(it.name) }
            .maxByOrNull { it.lastModified() }
    }

    /**
     * Two-way sync via a SAF folder (works with Google Drive folders picked in the system picker,
     * no Google sign-in / no Cloud Console needed).
     * 1) If a backup exists in the folder, merge it into local data (keeps existing).
     * 2) Write a fresh encrypted backup to the folder.
     */
    suspend fun syncWithFolder(context: Context, treeUri: Uri, settings: SettingsStore, repo: com.pulse.emr.data.Repository): Result =
        withContext(Dispatchers.IO) {
            runCatching {
                persistPermission(context, treeUri)
                val latest = latestBackupInFolder(context, treeUri)
                val mergeMsg = if (latest != null) {
                    val merged = mergeIntoCurrent(context, latest.uri, repo)
                    if (!merged.ok) return@withContext Result(false, "Sync stopped: ${merged.message}")
                    merged.message
                } else {
                    "No existing backup found in folder (first sync)."
                }
                val up = backupNow(context, treeUri, settings, BackupSource.SAF_SYNC)
                if (!up.ok) return@withContext Result(false, "Merged from folder, but upload failed: ${up.message}")
                settings.setLastSafSync(System.currentTimeMillis())
                val prefix = if (latest != null) "Two-way sync complete. " else "Sync complete. "
                Result(true, prefix + mergeMsg.replace("Merge complete. ", "Merged: ") + " " + up.message)
            }.getOrElse { e -> Result(false, "Folder sync failed: ${e.message ?: "unknown error"}") }
        }

    // ---- Google Drive two-way sync (encrypted local <-> Drive backups) ----

    private const val DRIVE_BASE = "https://www.googleapis.com/drive/v3"
    private const val DRIVE_UPLOAD = "https://www.googleapis.com/upload/drive/v3"
    private const val DRIVE_FILE_NAME = "pulse-drive-backup.pulse.enc"

    fun encrypt(plain: ByteArray): ByteArray {
        val salt = randomBytes(SALT_LEN)
        val iv = randomBytes(IV_LEN)
        val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, deriveKey(salt), javax.crypto.spec.GCMParameterSpec(128, iv))
        val ct = cipher.doFinal(plain)
        val out = ByteArray(salt.size + iv.size + ct.size)
        System.arraycopy(salt, 0, out, 0, salt.size)
        System.arraycopy(iv, 0, out, salt.size, iv.size)
        System.arraycopy(ct, 0, out, salt.size + iv.size, ct.size)
        return out
    }

    fun decrypt(enc: ByteArray): ByteArray {
        if (enc.size < SALT_LEN + IV_LEN) throw java.io.IOException("Bad backup envelope")
        val salt = enc.copyOfRange(0, SALT_LEN)
        val iv = enc.copyOfRange(SALT_LEN, SALT_LEN + IV_LEN)
        val ct = enc.copyOfRange(SALT_LEN + IV_LEN, enc.size)
        val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(javax.crypto.Cipher.DECRYPT_MODE, deriveKey(salt), javax.crypto.spec.GCMParameterSpec(128, iv))
        return cipher.doFinal(ct)
    }

    private fun checkpointDb(context: Context) {
        runCatching {
            AppDatabase.get(context).openHelper.writableDatabase
                .query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() }
        }
    }

    private fun buildEncryptedBackupBytes(context: Context): ByteArray {
        checkpointDb(context)
        val dbFile = context.getDatabasePath("pulse.db")
        val datastore = java.io.File(context.filesDir, "datastore/pulse_settings.preferences_pb")
        val plain = java.io.ByteArrayOutputStream()
        java.util.zip.ZipOutputStream(plain).use { zip ->
            fun put(entry: String, file: java.io.File) {
                if (file.exists()) {
                    zip.putNextEntry(java.util.zip.ZipEntry(entry))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
            put("pulse.db", dbFile)
            put("pulse.db-wal", java.io.File(dbFile.path + "-wal"))
            put("pulse.db-shm", java.io.File(dbFile.path + "-shm"))
            put("settings.preferences_pb", datastore)
            zip.putNextEntry(java.util.zip.ZipEntry("backup-info.json"))
            val info = org.json.JSONObject().apply {
                put("app", "Pulse EMR")
                put("created", Date().toString())
                put("format", 2)
                put("encrypted", true)
                put("source", "drive-sync")
            }
            zip.write(info.toString(2).toByteArray())
            zip.closeEntry()
        }
        return encrypt(plain.toByteArray())
    }

    private fun driveRequest(token: String, method: String, url: String, body: ByteArray? = null, contentType: String? = null): ByteArray {
        val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
        conn.requestMethod = method
        conn.connectTimeout = 20000
        conn.readTimeout = 45000
        conn.setRequestProperty("Authorization", "Bearer $token")
        if (contentType != null) conn.setRequestProperty("Content-Type", contentType)
        if (body != null) {
            conn.doOutput = true
            conn.setFixedLengthStreamingMode(body.size.toLong())
            conn.outputStream.use { it.write(body) }
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val bytes = stream?.use { it.readBytes() } ?: ByteArray(0)
        if (code !in 200..299) {
            throw java.io.IOException("Drive API error $code: ${String(bytes, Charsets.UTF_8).take(300)}")
        }
        return bytes
    }

    private fun findDriveFileId(token: String): String? {
        val listUrl = "$DRIVE_BASE/files?q=name%3D%27$DRIVE_FILE_NAME%27%20and%20trashed%3Dfalse&fields=files(id,name,modifiedTime)&pageSize=5&orderBy=modifiedTime%20desc"
        val bytes = driveRequest(token, "GET", listUrl)
        val root = org.json.JSONObject(String(bytes, Charsets.UTF_8))
        val files = root.optJSONArray("files") ?: return null
        return if (files.length() > 0) files.getJSONObject(0).optString("id").takeIf { it.isNotBlank() } else null
    }

    suspend fun syncToDrive(context: Context, accessToken: String, settings: SettingsStore): Result = withContext(Dispatchers.IO) {
        try {
            val bytes = buildEncryptedBackupBytes(context)
            val boundary = "pulse-sync-${System.currentTimeMillis()}"
            val meta = org.json.JSONObject().apply {
                put("name", DRIVE_FILE_NAME)
                put("mimeType", "application/octet-stream")
            }.toString()
            val body = java.io.ByteArrayOutputStream()
            body.write(("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$meta\r\n--$boundary\r\nContent-Type: application/octet-stream\r\n\r\n").toByteArray(Charsets.UTF_8))
            body.write(bytes)
            body.write(("\r\n--$boundary--\r\n").toByteArray(Charsets.UTF_8))
            val bodyBytes = body.toByteArray()

            val existingId = runCatching { findDriveFileId(accessToken) }.getOrNull()
            if (existingId != null) {
                val url = "$DRIVE_UPLOAD/files/$existingId?uploadType=multipart"
                driveRequest(accessToken, "PATCH", url, bodyBytes, "multipart/related; boundary=$boundary")
            } else {
                val url = "$DRIVE_UPLOAD/files?uploadType=multipart"
                driveRequest(accessToken, "POST", url, bodyBytes, "multipart/related; boundary=$boundary")
            }
            val now = System.currentTimeMillis()
            settings.setLastBackup(now)
            settings.setLastDriveSync(now)
            Result(true, "Encrypted backup synced to Google Drive.")
        } catch (e: Exception) {
            Result(false, "Drive upload failed: ${e.message ?: "unknown error"}")
        }
    }

    suspend fun syncFromDrive(context: Context, accessToken: String, repo: com.pulse.emr.data.Repository): Result = withContext(Dispatchers.IO) {
        try {
            val id = findDriveFileId(accessToken) ?: return@withContext Result(false, "No Pulse backup found in Google Drive.")
            val enc = driveRequest(accessToken, "GET", "$DRIVE_BASE/files/$id?alt=media")
            val plain = decrypt(enc)
            val zipFile = java.io.File(context.cacheDir, "pulse-drive-${System.currentTimeMillis()}.zip")
            zipFile.outputStream().use { it.write(plain) }
            val merged = java.io.FileInputStream(zipFile).use { input -> mergeFromBackupStream(context, input, repo) }
            zipFile.delete()
            if (merged.ok) Result(true, "Downloaded from Drive and merged. ${merged.message}") else merged
        } catch (e: Exception) {
            Result(false, "Drive sync failed: ${e.message ?: "unknown error"}")
        }
    }

    /** Two-way sync: merge remote changes in, then upload the merged local backup. */
    suspend fun syncNow(context: Context, accessToken: String, settings: SettingsStore, repo: com.pulse.emr.data.Repository): Result = withContext(Dispatchers.IO) {
        val down = syncFromDrive(context, accessToken, repo)
        // If no remote backup exists yet, that's fine - we still upload.
        if (!down.ok && !down.message.contains("No Pulse backup found", ignoreCase = true)) {
            return@withContext down
        }
        val up = syncToDrive(context, accessToken, settings)
        if (!up.ok) return@withContext up
        val msg = if (down.ok) "Two-way sync complete. ${down.message.removePrefix("Downloaded from Drive and merged. ")}" else "Two-way sync complete. Uploaded local data to Drive (no existing Drive backup was found)."
        Result(true, msg)
    }

    suspend fun mergeFromBackupStream(context: Context, raw: java.io.InputStream, repo: com.pulse.emr.data.Repository): Result =
        withContext(Dispatchers.IO) {
            val tmp = java.io.File(context.cacheDir, "pulse-merge-${System.currentTimeMillis()}.db")
            runCatching {
                var restoredDb = false
                val input = maybeDecrypt(raw)
                java.util.zip.ZipInputStream(input).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        if (entry.name == "pulse.db") { tmp.outputStream().use { out -> zip.copyTo(out) }; restoredDb = true }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
                if (!restoredDb || !tmp.exists()) return@withContext Result(false, "That file is not a Pulse backup (pulse.db missing).")
                val db = android.database.sqlite.SQLiteDatabase.openDatabase(tmp.path, null, android.database.sqlite.SQLiteDatabase.OPEN_READONLY)
                val result = repo.mergeFromBackupDb(db)
                db.close()
                Result(true, "Merge complete. Added ${result.patientsAdded} patient(s), ${result.visitsAdded} visit(s), ${result.prescriptionsAdded} prescription(s), ${result.rxAdded} medicine line(s), ${result.medicinesAdded} medicine(s), ${result.symptomsAdded} symptom(s), ${result.diagnosesAdded} diagnosis(es), ${result.customScoresAdded} score(s). Existing data was kept.")
            }.getOrElse { e -> Result(false, "Merge failed: ${e.message ?: "unknown error"}") }
                .also { tmp.delete() }
        }
}
