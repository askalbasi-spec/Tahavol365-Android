package ir.enginplus.tahavol365

import android.content.SharedPreferences
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.random.Random

internal fun faDigits(value: Any): String = value.toString().map { ch ->
    if (ch in '0'..'9') ('۰'.code + (ch.code - '0'.code)).toChar() else ch
}.joinToString("")

@Composable
internal fun HomeOverview(
    prefs: SharedPreferences,
    completed: Int,
    total: Int,
    percent: Float,
    onEditProfile: () -> Unit,
    onLogout: () -> Unit,
    refresh: Int,
    onBackupRestored: () -> Unit
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ProfileHeader(prefs, onEditProfile, onLogout)
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("کیف پول امتیاز", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(faDigits(currentPoints(prefs)) + " امتیاز", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
                Text("سطح کاربری " + faDigits(currentPoints(prefs) / 100 + 1) + "  •  استمرار " + faDigits(prefs.getInt("daily_streak", 0)) + " روز")
                RewardsCenter(prefs, refresh)
            }
        }
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("پیشرفت امروز", fontWeight = FontWeight.Bold)
                    Text("${faDigits(completed)} از ${faDigits(total)} برنامه انجام شده")
                    Text(faDigits((percent * 100).toInt()) + "٪", style = MaterialTheme.typography.headlineMedium)
                }
                ProgressDonut(percent, Modifier.size(90.dp))
            }
        }
        ThemeSelectorForTabs(prefs)
        BackupCenter(prefs, onBackupRestored)
    }
}

@Composable
private fun ThemeSelectorForTabs(prefs: SharedPreferences) {
    var theme by remember { mutableStateOf(prefs.getString("theme_id", "green") ?: "green") }
    var expanded by remember { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("قالب ظاهری", Modifier.weight(1f))
            Box {
                TextButton(onClick = { expanded = true }) { Text(themeById(theme).title + " ▾") }
                DropdownMenu(expanded, { expanded = false }) {
                    appThemes.forEach { item -> DropdownMenuItem(text = { Text(item.title) }, onClick = {
                        theme = item.id; prefs.edit().putString("theme_id", theme).apply(); expanded = false
                    }) }
                }
            }
        }
    }
}

@Composable
internal fun AnalyticsTab(prefs: SharedPreferences, areas: List<GrowthArea>, refresh: Int) {
    var period by remember { mutableStateOf("روزانه") }
    val days = when (period) { "ماهانه" -> 30; "سالانه" -> 365; else -> 7 }
    val today = LocalDate.now()
    val values = (days - 1 downTo 0).map { offset ->
        val date = today.minusDays(offset.toLong()).toString()
        prefs.all.count { (key, value) -> key.startsWith("done_${date}_") && value == true }
    }
    val maxValue = (values.maxOrNull() ?: 0).coerceAtLeast(1)
    val done = values.sum()
    val planned = (areas.sumOf { it.programs.size } * days).coerceAtLeast(1)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("مرکز تحلیل عملکرد", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf("روزانه", "ماهانه", "سالانه").forEachIndexed { i, label ->
                SegmentedButton(selected = period == label, onClick = { period = label }, shape = SegmentedButtonDefaults.itemShape(i, 3)) { Text(label) }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("نمودار میله‌ای", fontWeight = FontWeight.Bold)
                Text("تعداد برنامه‌های تکمیل‌شده در بازه انتخابی")
                Row(Modifier.fillMaxWidth().height(150.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
                    values.forEachIndexed { index, value ->
                        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Bottom, horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.fillMaxWidth().fillMaxHeight((value.toFloat() / maxValue).coerceAtLeast(if (value > 0) .04f else 0f)).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)))
                            if (days <= 7 || index % 5 == 0) Text(faDigits(index + 1), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Box(Modifier.size(112.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawArc(Color(0xFFE4E8EC), -90f, 360f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(18.dp.toPx()))
                        drawArc(Color(0xFF15966A), -90f, 360f * (done.toFloat() / planned).coerceIn(0f, 1f), false, style = androidx.compose.ui.graphics.drawscope.Stroke(18.dp.toPx()))
                    }
                    Text(faDigits((done * 100 / planned).coerceAtMost(100)) + "٪", fontWeight = FontWeight.Bold)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("نمودار دایره‌ای", fontWeight = FontWeight.Bold)
                    Text("تمرین‌های انجام‌شده: ${faDigits(done)}")
                    Text("ظرفیت برنامه‌ریزی‌شده: ${faDigits(planned)}")
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("نمودار پلکانی پیشرفت", fontWeight = FontWeight.Bold)
                Canvas(Modifier.fillMaxWidth().height(130.dp)) {
                    val max = (values.maxOrNull() ?: 0).coerceAtLeast(1).toFloat()
                    val path = Path()
                    values.forEachIndexed { i, v ->
                        val x = if (values.size <= 1) 0f else size.width * i / (values.size - 1)
                        val y = size.height - (v / max) * (size.height - 8.dp.toPx())
                        if (i == 0) path.moveTo(x, y) else {
                            val previous = values[i - 1]
                            val py = size.height - (previous / max) * (size.height - 8.dp.toPx())
                            path.lineTo(x, py); path.lineTo(x, y)
                        }
                    }
                    drawPath(path, Color(0xFF15966A), style = androidx.compose.ui.graphics.drawscope.Stroke(4.dp.toPx()))
                }
                Text("مجموع تکمیل‌شده: ${faDigits(done)}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

private data class ProGame(val title: String, val subtitle: String, val question: String, val options: List<String>, val answer: Int, val insight: String)
@Composable
internal fun GamesTab(prefs: SharedPreferences, onPointsChanged: () -> Unit) {
    val games = remember {
        listOf(
            ProGame("حافظه فعال", "تمرین حافظه کاری و یادآوری", "دنباله ۴، ۹، ۲، ۷ را به خاطر بسپار. عدد دوم کدام بود؟", listOf("۴", "۹", "۲", "۷"), 1, "حافظه کاری با تمرین هدفمند تقویت می‌شود."),
            ProGame("تمرکز و توجه", "تشخیص سریع محرک هدف", "در میان گزینه‌ها فقط کدام مورد با بقیه متفاوت است؟", listOf("۸۸۸۸", "۸۸۸۸", "۸۳۸۸", "۸۸۸۸"), 2, "تمرکز یعنی انتخاب آگاهانه محرک مهم."),
            ProGame("منطق و استدلال", "حل مسئله و استنتاج", "اگر همه Aها، B باشند و هیچ Bای، C نباشد؛ کدام نتیجه درست است؟", listOf("برخی Aها C هستند", "هیچ Aای C نیست", "همه Cها A هستند"), 1, "استدلال دقیق بر پایه رابطه‌ها شکل می‌گیرد."),
            ProGame("الگویابی", "کشف قانون دنباله‌ها", "عدد بعدی چیست؟ ۳، ۶، ۱۲، ۲۴، ؟", listOf("۳۰", "۳۶", "۴۸", "۵۴"), 2, "الگویابی مهارت تشخیص ساختار در داده‌هاست."),
            ProGame("تصمیم‌گیری سریع", "انتخاب بهترین اقدام در زمان محدود", "برای یک کار مهم با ۳۰ دقیقه زمان، بهترین تصمیم چیست؟", listOf("شروع با مهم‌ترین بخش", "بازکردن چند کار هم‌زمان", "تعویق تا زمان آزاد"), 0, "تصمیم خوب، اولویت و محدودیت زمان را لحاظ می‌کند.")
        )
    }
    var selected by remember { mutableIntStateOf(-1) }
    var answered by remember { mutableStateOf(false) }
    var correct by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("آکادمی چالش‌های ذهنی", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
        Text("پنج چالش مهارتی؛ هر بازی موفق روزانه ۵ امتیاز، با سقف ۲۵ امتیاز از بازی‌ها.")
        games.forEachIndexed { index, game ->
            Card(Modifier.fillMaxWidth().clickable { selected = index; answered = false; message = "" }, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(52.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                        Text(faDigits(index + 1), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(game.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text(game.subtitle, style = MaterialTheme.typography.bodySmall)
                    }
                    Text("۵ امتیاز", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    if (selected >= 0) {
        val game = games[selected]
        AlertDialog(onDismissRequest = { selected = -1 }, title = { Text(game.title) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text(game.question, fontWeight = FontWeight.SemiBold)
                game.options.forEachIndexed { i, option ->
                    OutlinedButton(onClick = {
                        if (!answered) {
                            answered = true; correct = i == game.answer
                            if (correct) {
                                val today = LocalDate.now().toString()
                                val claim = "pro_game_${today}_${selected}"
                                val totalKey = "pro_game_points_${today}"
                                val earned = prefs.getInt(totalKey, 0)
                                if (!prefs.getBoolean(claim, false) && earned < 25) {
                                    prefs.edit().putBoolean(claim, true).putInt(totalKey, earned + 5)
                                        .putInt("reward_points", currentPoints(prefs) + 5).apply()
                                    message = "پاسخ صحیح؛ ۵ امتیاز به کیف پول اضافه شد."
                                    onPointsChanged()
                                } else message = "پاسخ صحیح است؛ پاداش این بازی امروز قبلاً دریافت شده یا سقف روزانه تکمیل شده است."
                            } else message = "این پاسخ درست نیست. ${game.insight}"
                        }
                    }, modifier = Modifier.fillMaxWidth(), enabled = !answered) { Text(option) }
                }
                if (answered) Text(message, color = if (correct) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
            } },
            confirmButton = { TextButton(onClick = { selected = -1 }) { Text("بستن") } })
    }
}

@Composable
internal fun FourTabBar(selected: Int, onSelect: (Int) -> Unit) {
    NavigationBar {
        listOf("خانه" to "⌂", "اسلوب‌ها" to "▦", "تحلیل" to "▥", "بازی‌ها" to "✦").forEachIndexed { i, item ->
            NavigationBarItem(selected == i, onClick = { onSelect(i) }, icon = { Text(item.second) }, label = { Text(item.first) })
        }
    }
}
