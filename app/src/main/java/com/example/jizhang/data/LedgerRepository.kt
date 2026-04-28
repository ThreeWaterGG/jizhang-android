package com.example.jizhang.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class LedgerRepository(context: Context) {
    private val appContext = context.applicationContext
    private val sharedPreferences =
        appContext.getSharedPreferences("ledger_storage", Context.MODE_PRIVATE)
    private val database = LedgerDatabase.getInstance(appContext)
    private val dao = database.ledgerDao()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val entries: Flow<List<LedgerEntry>> = dao.observeEntries().map { list ->
        list.map { it.toModel() }
    }

    fun getLastBackupUri(): Uri? = sharedPreferences.getString(KEY_LAST_BACKUP_URI, null)?.let(Uri::parse)

    fun getLastBackupLabel(): String? = sharedPreferences.getString(KEY_LAST_BACKUP_LABEL, null)

    fun getHeroNote(): String = sharedPreferences.getString(KEY_HERO_NOTE, DEFAULT_HERO_NOTE) ?: DEFAULT_HERO_NOTE

    fun saveHeroNote(note: String) {
        sharedPreferences.edit().putString(KEY_HERO_NOTE, note.ifBlank { DEFAULT_HERO_NOTE }).apply()
    }

    init {
        scope.launch {
            migrateLegacyEntriesIfNeeded()
        }
    }

    suspend fun addEntry(title: String, amount: Double) {
        dao.insert(LedgerEntity.fromModel(LedgerEntry(title = title.trim(), amount = amount)))
    }

    suspend fun deleteEntry(id: String) {
        dao.deleteById(id)
    }

    suspend fun exportBackup(uri: Uri) {
        val snapshot = dao.observeEntries().first()
        writeBackup(uri, snapshot)
        sharedPreferences.edit()
            .putString(KEY_LAST_BACKUP_URI, uri.toString())
            .putString(KEY_LAST_BACKUP_LABEL, buildBackupLabel(uri, LocalDateTime.now()))
            .apply()
    }

    suspend fun importBackup(uri: Uri): Int {
        val imported = readBackup(uri)
        dao.clear()
        dao.insertAll(imported.map { LedgerEntity.fromModel(it) })
        return imported.size
    }

    private suspend fun migrateLegacyEntriesIfNeeded() {
        if (dao.count() > 0) return
        val legacy = loadLegacyEntries()
        if (legacy.isNotEmpty()) {
            dao.insertAll(legacy.map { LedgerEntity.fromModel(it) })
            sharedPreferences.edit().remove(KEY_ENTRIES).apply()
        }
    }

    private fun writeBackup(uri: Uri, entries: List<LedgerEntity>) {
        val jsonArray = JSONArray()
        entries.forEach { entry ->
            jsonArray.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("title", entry.title)
                    put("amount", entry.amount)
                    put("createdAt", entry.createdAt)
                }
            )
        }
        appContext.contentResolver.openOutputStream(uri, "wt")?.use { outputStream ->
            OutputStreamWriter(outputStream).use { writer ->
                writer.write(jsonArray.toString())
            }
        } ?: error("Unable to open backup destination")
    }

    private fun readBackup(uri: Uri): List<LedgerEntry> {
        val raw = appContext.contentResolver.openInputStream(uri)?.use { inputStream ->
            BufferedReader(InputStreamReader(inputStream)).readText()
        } ?: error("Unable to open backup file")
        val jsonArray = JSONArray(raw)
        return buildList {
            for (index in 0 until jsonArray.length()) {
                val json = jsonArray.getJSONObject(index)
                add(
                    LedgerEntry.fromJsonObject(
                        id = json.getString("id"),
                        title = json.getString("title"),
                        amount = json.getDouble("amount"),
                        createdAt = json.getString("createdAt")
                    )
                )
            }
        }.sortedByDescending { it.createdAt }
    }

    private fun loadLegacyEntries(): List<LedgerEntry> {
        val raw = sharedPreferences.getString(KEY_ENTRIES, null) ?: return emptyList()
        val jsonArray = JSONArray(raw)
        return buildList {
            for (index in 0 until jsonArray.length()) {
                val json = jsonArray.getJSONObject(index)
                add(
                    LedgerEntry.fromJsonObject(
                        id = json.getString("id"),
                        title = json.getString("title"),
                        amount = json.getDouble("amount"),
                        createdAt = json.getString("createdAt")
                    )
                )
            }
        }.sortedByDescending { it.createdAt }
    }

    companion object {
        private const val KEY_ENTRIES = "entries"
        private const val KEY_LAST_BACKUP_URI = "last_backup_uri"
        private const val KEY_LAST_BACKUP_LABEL = "last_backup_label"
        private const val KEY_HERO_NOTE = "hero_note"
        private const val DEFAULT_HERO_NOTE = "少点冲动消费呀，今天也要记清每一笔开销"
        private val backupTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    }

    private fun buildBackupLabel(uri: Uri, exportedAt: LocalDateTime): String {
        val displayName = resolveDisplayName(uri) ?: runCatching {
            val documentId = DocumentsContract.getDocumentId(uri)
            documentId.substringAfter(':', documentId).ifBlank { documentId }
        }.getOrElse {
            uri.lastPathSegment ?: uri.toString()
        }
        return "$displayName\n导出时间：${backupTimeFormatter.format(exportedAt)}"
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (!cursor.moveToFirst()) return@use null
                    val columnIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (columnIndex == -1) null else cursor.getString(columnIndex)
                }
        }.getOrNull()
    }
}

