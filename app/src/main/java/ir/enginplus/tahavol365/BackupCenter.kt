package ir.enginplus.tahavol365

import android.content.Context
import android.net.Uri
import android.content.SharedPreferences
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

private const val BACKUP_FORMAT = "tahavol365-backup"
private const val BACKUP_VERSION = 1

private fun createBackupJson(prefs: SharedPreferences): String {
    val root = JSONObject()
        .put("format", BACKUP_FORMAT)
        .put("version", BACKUP_VERSION)
        .put("createdAt", System.currentTimeMillis())
    val data = JSONObject()
    prefs.all.forEach { (key, value) ->
        if (key == "auth_logged_in") return@forEach
        val entry = JSONObject()
        when (value) {
            is String -> entry.put("type", "string").put("value", value)
            is Boolean -> entry.put("type", "boolean").put("value", value)
            is Int -> entry.put("type", "int").put("value", value)
            is Long -> entry.put("type", "long").put("value", value)
            is Float -> entry.put("type", "float").put("value", value.toDouble())
            is Set<*> -> {
                entry.put("type", "string_set")
                entry.put("value", JSONArray(value.filterIsInstance<String>()))
            }
            else -> return@forEach
        }
        data.put(key, entry)
    }
    return root.put("data", data).toString(2)
}

private fun restoreBackupJson(prefs: SharedPreferences, jsonText: String): Boolean {
    val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return false
    if (root.optString("format") != BACKUP_FORMAT) return false
    if (root.optInt("version", -1) != BACKUP_VERSION) return false
    val data = root.optJSONObject("data") ?: return false
    val parsed = LinkedHashMap<String, Any>()
    val keys = data.keys()
    while (keys.hasNext()) {
        val key = keys.next()
        val entry = data.optJSONObject(key) ?: return false
        val value = entry.opt("value")
        val restored: Any = when (entry.optString("type")) {
            "string" -> value as? String ?: return false
            "boolean" -> value as? Boolean ?: return false
            "int" -> (value as? Number)?.toInt() ?: return false
            "long" -> (value as? Number)?.toLong() ?: return false
            "float" -> (value as? Number)?.toFloat() ?: return false
            "string_set" -> {
                val array = value as? JSONArray ?: return false
                buildSet {
                    for (i in 0 until array.length()) add(array.getString(i))
                }
            }
            else -> return false
        }
        parsed[key] = restored
    }
    if (parsed.isEmpty()) return false

    val editor = prefs.edit().clear()
    parsed.forEach { (key, value) ->
        when (value) {
            is String -> editor.putString(key, value)
            is Boolean -> editor.putBoolean(key, value)
            is Int -> editor.putInt(key, value)
            is Long -> editor.putLong(key, value)
            is Float -> editor.putFloat(key, value)
            is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
        }
    }
    return editor.commit()
}

@Composable
internal fun BackupCenter(
    prefs: SharedPreferences,
    onRestored: () -> Unit
) {
    val context = LocalContext.current
    var status by remember { mutableStateOf("") }
    var pendingRestore by remember { mutableStateOf<String?>(null) }
    var showRestoreConfirm by remember { mutableStateOf(false) }

    val createDocument = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) {
            status = "ذخیره نسخه پشتیبان لغو شد."
        } else {
            status = runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                    it.write(createBackupJson(prefs))
                } ?: error("فایل برای نوشتن باز نشد")
                "نسخه پشتیبان با موفقیت ذخیره شد."
            }.getOrElse { "ذخیره پشتیبان ناموفق بود؛ دوباره تلاش کن." }
        }
    }

    val openDocument = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) {
            status = "انتخاب فایل لغو شد."
        } else {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull()
            if (content.isNullOrBlank()) {
                status = "فایل خوانده نشد یا خالی است."
            } else {
                pendingRestore = content
                showRestoreConfirm = true
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("پشتیبان‌گیری و بازیابی", style = MaterialTheme.typography.titleMedium)
            Text(
                "از اسلوب‌ها، برنامه‌ها، سوابق، یادداشت‌ها، امتیازها و تنظیمات یک فایل پشتیبان بساز یا آن را بازیابی کن.",
                style = MaterialTheme.typography.bodySmall
            )
            Button(
                onClick = { createDocument.launch("Tahavol365-Backup.json") },
                modifier = Modifier.fillMaxWidth()
            ) { Text("تهیه نسخه پشتیبان") }
            OutlinedButton(
                onClick = { openDocument.launch(arrayOf("application/json", "text/json", "text/plain")) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("بازیابی از فایل پشتیبان") }
            Text(
                "فایل فقط با انتخاب خودت ذخیره یا بازیابی می‌شود؛ اطلاعات به سرور ارسال نمی‌شود.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (status.isNotBlank()) {
                Text(status, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    if (showRestoreConfirm) {
        AlertDialog(
            onDismissRequest = {
                showRestoreConfirm = false
                pendingRestore = null
            },
            title = { Text("تأیید بازیابی") },
            text = { Text("بازیابی، اطلاعات فعلی برنامه را با اطلاعات فایل پشتیبان جایگزین می‌کند. بهتر است ابتدا از اطلاعات فعلی نیز پشتیبان بگیری. ادامه می‌دهی؟") },
            confirmButton = {
                TextButton(onClick = {
                    val data = pendingRestore
                    val restored = data != null && restoreBackupJson(prefs, data)
                    showRestoreConfirm = false
                    pendingRestore = null
                    status = if (restored) {
                        onRestored()
                        "اطلاعات با موفقیت بازیابی شد."
                    } else {
                        "فایل پشتیبان معتبر نیست یا بازیابی انجام نشد."
                    }
                }) { Text("بله، بازیابی کن") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showRestoreConfirm = false
                    pendingRestore = null
                }) { Text("انصراف") }
            }
        )
    }
}
