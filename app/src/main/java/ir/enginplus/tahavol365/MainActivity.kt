package ir.enginplus.tahavol365

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private val areas = listOf(
    "سلامت جسم", "تغذیه", "خواب و بازیابی", "ذهن‌آگاهی",
    "شخصیت و انضباط", "روابط و خانواده", "گویندگی",
    "سخنرانی", "سواد تخصصی", "رشد و معنا"
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { TahavolApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TahavolApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("tahavol365", 0) }
    val today = LocalDate.now()
    val todayText = today.toString()
    val startDateText = remember {
        prefs.getString("start_date", todayText) ?: todayText
    }
    val startDate = remember(startDateText) {
        runCatching { LocalDate.parse(startDateText) }.getOrDefault(today)
    }
    val elapsed = (ChronoUnit.DAYS.between(startDate, today) + 1).coerceAtLeast(1)
    val dayNumber = elapsed.coerceAtMost(365).toInt()
    val todayKey = "done_" + todayText
    var completed by remember(todayKey) {
        mutableStateOf(prefs.getStringSet(todayKey, emptySet())?.toSet() ?: emptySet())
    }
    var weight by remember { mutableStateOf(prefs.getString("weight", "") ?: "") }
    var waist by remember { mutableStateOf(prefs.getString("waist", "") ?: "") }
    var note by remember { mutableStateOf(prefs.getString("note_" + todayText, "") ?: "") }

    MaterialTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Scaffold(topBar = {
                TopAppBar(title = {
                    Column {
                        Text("تحول ۳۶۵", fontWeight = FontWeight.Bold)
                        Text("هر روز، یک قدم بهتر", style = MaterialTheme.typography.labelMedium)
                    }
                })
            }) { padding ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 16.dp)
                ) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                                Text("مسیر یک‌ساله شما", style = MaterialTheme.typography.titleMedium)
                                Text("روز $dayNumber از ۳۶۵", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                                val progress = (dayNumber / 365f).coerceIn(0f, 1f)
                                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
                                Text("${(progress * 100).toInt()}٪ از مسیر زمانی", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    item {
                        Text("برنامه امروز", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("تمرین‌های کوچک، تغییرهای بزرگ", style = MaterialTheme.typography.bodyMedium)
                    }
                    items(areas) { area ->
                        Card(shape = RoundedCornerShape(14.dp)) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = area in completed, onCheckedChange = { checked ->
                                    val updated = completed.toMutableSet().apply {
                                        if (checked) add(area) else remove(area)
                                    }.toSet()
                                    completed = updated
                                    prefs.edit().putStringSet(todayKey, updated).apply()
                                })
                                Text(area, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                                if (area in completed) Text("انجام شد", color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    item {
                        Card(shape = RoundedCornerShape(16.dp)) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("ثبت وضعیت جسمانی", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                OutlinedTextField(value = weight, onValueChange = {
                                    weight = it; prefs.edit().putString("weight", it).apply()
                                }, label = { Text("وزن امروز (کیلوگرم)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                                OutlinedTextField(value = waist, onValueChange = {
                                    waist = it; prefs.edit().putString("waist", it).apply()
                                }, label = { Text("دور کمر (سانتی‌متر)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            }
                        }
                    }
                    item {
                        Card(shape = RoundedCornerShape(16.dp)) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("یادداشت امروز", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                OutlinedTextField(value = note, onValueChange = {
                                    note = it; prefs.edit().putString("note_" + todayText, it).apply()
                                }, label = { Text("امروز چه چیزی یاد گرفتم؟") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                            }
                        }
                    }
                    item {
                        Text("امروز ${completed.size} مورد از ${areas.size} مورد انجام شده است.",
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
