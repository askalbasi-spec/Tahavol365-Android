package ir.enginplus.tahavol365

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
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
    val startText = remember { prefs.getString("start_date", todayText) ?: todayText }
    val startDate = remember(startText) { runCatching { LocalDate.parse(startText) }.getOrDefault(today) }
    val elapsed = (ChronoUnit.DAYS.between(startDate, today) + 1).coerceAtLeast(1)
    val dayNumber = elapsed.coerceAtMost(365).toInt()
    var selectedTab by remember { mutableIntStateOf(0) }
    var note by remember { mutableStateOf(prefs.getString("reflection_" + todayText, "") ?: "") }
    val allPrograms = growthAreas.sumOf { it.programs.size }
    val completedToday = growthAreas.sumOf { areaIndex ->
        areaIndex.programs.count { program ->
            prefs.getBoolean(doneKey(todayText, areaIndex.name, program.title), false)
        }
    }
    val percent = completedToday.toFloat() / allPrograms.toFloat()

    MaterialTheme(colorScheme = lightColorScheme()) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Scaffold(
                topBar = {
                    TopAppBar(title = {
                        Column {
                            Text("تحول ۳۶۵", fontWeight = FontWeight.Bold)
                            Text("سامانه جامع برنامه‌ریزی و پایش رشد فردی", style = MaterialTheme.typography.labelSmall)
                        }
                    })
                }
            ) { padding ->
                Column(
                    Modifier.fillMaxSize().padding(padding),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Card(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("روز $dayNumber از ۳۶۵", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text("امروز $completedToday تمرین از $allPrograms تمرین روزانه تکمیل شده است.")
                            LinearProgressIndicator(progress = { percent }, modifier = Modifier.fillMaxWidth())
                            Text("پیشرفت اجرای امروز: ${(percent * 100).toInt()}٪", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    ScrollableTabRow(
                        selectedTabIndex = selectedTab,
                        edgePadding = 8.dp,
                        divider = {}
                    ) {
                        growthAreas.forEachIndexed { index, area ->
                            Tab(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                text = { Text(area.name, maxLines = 1) }
                            )
                        }
                    }
                    val area = growthAreas[selectedTab]
                    Column(
                        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(area.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(area.description, style = MaterialTheme.typography.bodyMedium)
                        val areaDone = area.programs.count { prefs.getBoolean(doneKey(todayText, area.name, it.title), false) }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("پیشرفت این اسلوب: $areaDone از ۱۰", fontWeight = FontWeight.SemiBold)
                            LinearProgressIndicator(
                                progress = { areaDone / 10f },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        area.programs.forEachIndexed { index, program ->
                            ProgramCard(
                                areaName = area.name,
                                programNumber = index + 1,
                                program = program,
                                dateText = todayText,
                                prefs = prefs
                            )
                        }
                        if (selectedTab == 0) {
                            Card(shape = RoundedCornerShape(16.dp)) {
                                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("پایش روزانه و بازتاب", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("در پایان روز بنویسید: امروز چه چیزی انجام شد؟ چه چیزی دشوار بود؟ فردا چه تغییری می‌دهم؟")
                                    OutlinedTextField(
                                        value = note,
                                        onValueChange = {
                                            note = it
                                            prefs.edit().putString("reflection_" + todayText, it).apply()
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        minLines = 3,
                                        label = { Text("بازتاب و آموخته‌های امروز") }
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(20.dp))
                    }
                }
            }
        }
    }
}

private fun doneKey(date: String, area: String, title: String) =
    "done_" + date + "_" + area + "_" + title

@Composable
private fun ProgramCard(
    areaName: String,
    programNumber: Int,
    program: DailyProgram,
    dateText: String,
    prefs: android.content.SharedPreferences
) {
    val key = doneKey(dateText, areaName, program.title)
    var checked by remember(key) { mutableStateOf(prefs.getBoolean(key, false)) }
    val reflectionKey = "reflection_" + dateText + "_" + areaName + "_" + program.title
    var reflection by remember(reflectionKey) {
        mutableStateOf(prefs.getString(reflectionKey, "") ?: "")
    }
    Card(shape = RoundedCornerShape(16.dp), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("برنامه $programNumber: ${program.title}", modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Checkbox(checked = checked, onCheckedChange = {
                    checked = it
                    prefs.edit().putBoolean(key, it).apply()
                })
            }
            Text("هدف", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(program.purpose)
            Text("تمرین اجرایی امروز", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(program.practice)
            Text("روش اجرا", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(program.method)
            Text("شاخص ثبت نتیجه: ${program.measure}", style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = reflection,
                onValueChange = {
                    reflection = it
                    prefs.edit().putString(reflectionKey, it).apply()
                },
                modifier = Modifier.fillMaxWidth(),
                minLines = 1,
                label = { Text("نتیجه، عدد یا یادداشت اجرای امروز") }
            )
            Text(if (checked) "وضعیت: انجام شد" else "وضعیت: در انتظار اجرا",
                color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium)
        }
    }
}
