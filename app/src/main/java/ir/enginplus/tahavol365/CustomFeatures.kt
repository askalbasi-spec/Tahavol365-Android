package ir.enginplus.tahavol365

import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

internal fun loadGrowthAreas(prefs: SharedPreferences): List<GrowthArea> {
    val raw = prefs.getString("growth_areas_json", null) ?: return growthAreas
    return runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val a = arr.getJSONObject(i)
            val ps = a.getJSONArray("programs")
            val programs = List(ps.length()) { j ->
                val p = ps.getJSONObject(j)
                DailyProgram(p.getString("title"), p.getString("purpose"), p.getString("practice"), p.getString("method"), p.getString("measure"))
            }
            GrowthArea(a.getString("name"), a.getString("description"), programs)
        }
    }.getOrDefault(growthAreas)
}

internal fun saveGrowthAreas(prefs: SharedPreferences, areas: List<GrowthArea>) {
    val arr = JSONArray()
    areas.forEach { area ->
        val a = JSONObject().put("name", area.name).put("description", area.description)
        val ps = JSONArray()
        area.programs.forEach { p ->
            ps.put(JSONObject().put("title", p.title).put("purpose", p.purpose).put("practice", p.practice).put("method", p.method).put("measure", p.measure))
        }
        a.put("programs", ps); arr.put(a)
    }
    prefs.edit().putString("growth_areas_json", arr.toString()).commit()
}

@Composable
internal fun AddAreaDialog(onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss,
        title = { Text("افزودن اسلوب جدید") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("عنوان اسلوب") }, singleLine = true)
            OutlinedTextField(description, { description = it }, label = { Text("توضیح و هدف اسلوب") }, minLines = 2)
        } },
        confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = { onSave(name.trim(), description.trim().ifBlank { "اسلوب جدید برای رشد و توسعه فردی." }) }) { Text("افزودن") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } })
}

@Composable
internal fun AddProgramDialog(onDismiss: () -> Unit, onSave: (DailyProgram) -> Unit) {
    var title by remember { mutableStateOf("") }
    var purpose by remember { mutableStateOf("") }
    var practice by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("") }
    var measure by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss,
        title = { Text("افزودن برنامه جدید") },
        text = { Column(Modifier.heightIn(max = 480.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("عنوان برنامه") }, singleLine = true)
                OutlinedTextField(purpose, { purpose = it }, label = { Text("هدف") }, minLines = 2)
                OutlinedTextField(practice, { practice = it }, label = { Text("تمرین اجرایی") }, minLines = 2)
                OutlinedTextField(method, { method = it }, label = { Text("روش اجرا") }, minLines = 2)
                OutlinedTextField(measure, { measure = it }, label = { Text("شاخص سنجش") }, minLines = 2)
            }
        } },
        confirmButton = { TextButton(enabled = title.isNotBlank(), onClick = {
            onSave(DailyProgram(title.trim(), purpose.trim(), practice.trim(), method.trim(), measure.trim()))
        }) { Text("ذخیره برنامه") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } })
}

@Composable
internal fun WellnessBackdrop(areaIndex: Int) {
    val context = LocalContext.current
    val bitmap = remember {
        runCatching {
            val encoded = context.assets.open("backgrounds.b64").bufferedReader().use { it.readText() }
            val bytes = Base64.decode(encoded, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }
    val tile = remember(bitmap, areaIndex) {
        bitmap?.let {
            val col = if (areaIndex < 0) 0 else (areaIndex + 1) % 4
            val row = if (areaIndex < 0) 0 else ((areaIndex + 1) / 4).coerceAtMost(2)
            val w = it.width / 4
            val h = it.height / 3
            Bitmap.createBitmap(it, col * w, row * h, w, h)
        }
    }
    Box(Modifier.fillMaxSize().background(Color(0xFFF4F7F2))) {
        if (tile != null) {
            Image(bitmap = tile.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.78f)))
        }
    }
}
