package ir.enginplus.tahavol365

import android.content.SharedPreferences
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.temporal.ChronoUnit

internal const val AREA_UNLOCK_COST = 100
internal const val AREA_UNLOCK_DAYS = 7
internal const val ADD_AREA_COST = 150
internal const val ADD_PROGRAM_COST = 30

internal fun currentPoints(prefs: SharedPreferences) = prefs.getInt("reward_points", 0).coerceAtLeast(0)
internal fun spendPoints(prefs: SharedPreferences, amount: Int): Boolean {
    val balance = currentPoints(prefs)
    if (amount <= 0 || balance < amount) return false
    prefs.edit().putInt("reward_points", balance - amount).apply()
    return true
}
internal fun areaPermanentKey(name: String) = "area_permanent_" + name
private fun areaUnlockKey(name: String) = "area_unlock_until_" + name
internal fun isAreaUnlocked(prefs: SharedPreferences, index: Int, name: String): Boolean =
    index < 5 || prefs.getBoolean(areaPermanentKey(name), false) ||
        prefs.getLong(areaUnlockKey(name), 0L) > System.currentTimeMillis()

internal fun unlockAreaForSevenDays(prefs: SharedPreferences, name: String): Boolean {
    if (!spendPoints(prefs, AREA_UNLOCK_COST)) return false
    prefs.edit().putLong(areaUnlockKey(name), System.currentTimeMillis() + AREA_UNLOCK_DAYS * 86400000L).apply()
    return true
}

internal fun awardProgramCompletion(prefs: SharedPreferences, date: String, areaName: String, programTitle: String): Int {
    val rewardKey = "program_rewarded_" + date + "_" + areaName + "_" + programTitle
    if (prefs.getBoolean(rewardKey, false)) return 0
    val earnedKey = "program_points_earned_" + date
    val earned = prefs.getInt(earnedKey, 0)
    val award = minOf(3, (15 - earned).coerceAtLeast(0))
    prefs.edit().putBoolean(rewardKey, true).putInt(earnedKey, earned + award)
        .putInt("reward_points", currentPoints(prefs) + award).apply()
    return award
}

private fun surveyWeekKey(): String {
    val d = LocalDate.now()
    return "survey_completed_" + d.year + "_" + ((d.dayOfYear - 1) / 7)
}
private fun claimDailyReward(prefs: SharedPreferences): Int {
    val today = LocalDate.now()
    if (prefs.getString("daily_reward_date", "") == today.toString()) return 0
    val previous = prefs.getString("daily_reward_date", "") ?: ""
    val oldStreak = prefs.getInt("daily_streak", 0)
    val streak = if (runCatching { ChronoUnit.DAYS.between(LocalDate.parse(previous), today) == 1L }.getOrDefault(false)) oldStreak + 1 else 1
    val award = 5 + if (streak % 7 == 0) 10 else 0
    prefs.edit().putString("daily_reward_date", today.toString()).putInt("daily_streak", streak)
        .putInt("reward_points", currentPoints(prefs) + award).apply()
    return award
}
private fun awardGame(prefs: SharedPreferences, gameId: String): Boolean {
    val today = LocalDate.now().toString()
    val claimKey = "game_reward_" + today + "_" + gameId
    if (prefs.getBoolean(claimKey, false)) return false
    val totalKey = "game_points_earned_" + today
    val earned = prefs.getInt(totalKey, 0)
    if (earned >= 15) return false
    val award = minOf(5, 15 - earned)
    prefs.edit().putBoolean(claimKey, true).putInt(totalKey, earned + award)
        .putInt("reward_points", currentPoints(prefs) + award).apply()
    return true
}

@Composable
internal fun RewardsCenter(prefs: SharedPreferences, refresh: Int) {
    var points by remember(refresh) { mutableIntStateOf(currentPoints(prefs)) }
    var streak by remember(refresh) { mutableIntStateOf(prefs.getInt("daily_streak", 0)) }
    var showShop by remember { mutableStateOf(false) }
    var showMemory by remember { mutableStateOf(false) }
    var showFocus by remember { mutableStateOf(false) }
    var showQuiz by remember { mutableStateOf(false) }
    var showSurvey by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val claimed = prefs.getString("daily_reward_date", "") == LocalDate.now().toString()
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("کیف پول امتیاز تحول", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("موجودی: $points امتیاز", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                    Text("روزهای استمرار: $streak", style = MaterialTheme.typography.bodySmall)
                }
                Text("★", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
            }
            Button(onClick = {
                val earned = claimDailyReward(prefs)
                points = currentPoints(prefs)
                streak = prefs.getInt("daily_streak", 0)
                message = if (earned > 0) "امروز $earned امتیاز دریافت کردی." else "امتیاز امروز قبلاً دریافت شده است."
            }, enabled = !claimed, modifier = Modifier.fillMaxWidth()) {
                Text(if (claimed) "امتیاز روزانه دریافت شده" else "دریافت ۵ امتیاز روزانه")
            }
            if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showShop = true }, modifier = Modifier.weight(1f)) { Text("فروشگاه امتیاز") }
                OutlinedButton(onClick = { showSurvey = true }, modifier = Modifier.weight(1f),
                    enabled = !prefs.getBoolean(surveyWeekKey(), false)) { Text("نظرسنجی +۱۰") }
            }
            Text("بازی‌های امتیازی؛ هر بازی روزانه تا ۵ امتیاز", fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { showMemory = true }, modifier = Modifier.weight(1f)) { Text("حافظه") }
                OutlinedButton(onClick = { showFocus = true }, modifier = Modifier.weight(1f)) { Text("تمرکز") }
                OutlinedButton(onClick = { showQuiz = true }, modifier = Modifier.weight(1f)) { Text("دانستنی") }
            }
            Text("با تکمیل برنامه‌ها نیز امتیاز می‌گیری؛ حداکثر ۱۵ امتیاز در روز.", style = MaterialTheme.typography.bodySmall)
            Text("سطح کاربری: ${points / 100 + 1}  |  تا سطح بعدی: ${100 - (points % 100)} امتیاز",
                style = MaterialTheme.typography.labelMedium)
        }
    }
    if (showShop) AlertDialog(onDismissRequest = { showShop = false }, title = { Text("فروشگاه امتیاز") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("موجودی شما: $points امتیاز")
            Text("بازکردن اسلوب پولی: $AREA_UNLOCK_COST امتیاز برای $AREA_UNLOCK_DAYS روز")
            Text("افزودن اسلوب جدید: $ADD_AREA_COST امتیاز")
            Text("افزودن برنامه جدید: $ADD_PROGRAM_COST امتیاز")
            Text("اسلوبی که با امتیاز ایجاد کنی، برای همیشه روی همین دستگاه باز می‌ماند.")
        } }, confirmButton = { TextButton(onClick = { showShop = false }) { Text("متوجه شدم") } })
    if (showMemory) MemoryGameDialog(prefs, { showMemory = false }) { points = currentPoints(prefs) }
    if (showFocus) FocusGameDialog(prefs, { showFocus = false }) { points = currentPoints(prefs) }
    if (showQuiz) QuizGameDialog(prefs, { showQuiz = false }) { points = currentPoints(prefs) }
    if (showSurvey) SurveyDialog(prefs, { showSurvey = false }) {
        points = currentPoints(prefs)
        message = "ممنون از شرکت در نظرسنجی؛ ۱۰ امتیاز دریافت کردی."
    }
}

@Composable
private fun MemoryGameDialog(prefs: SharedPreferences, onClose: () -> Unit, onPointsChanged: () -> Unit) {
    val symbols = remember { listOf("●", "▲", "■", "◆", "●", "▲", "■", "◆").shuffled() }
    var first by remember { mutableIntStateOf(-1) }
    var matched by remember { mutableStateOf(setOf<Int>()) }
    var finished by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onClose, title = { Text("بازی حافظه") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("چهار جفت شکل مشابه را پیدا کن.")
            (0 until 4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (0 until 2).forEach { col ->
                        val index = row * 2 + col
                        val visible = index in matched || index == first
                        OutlinedButton(onClick = {
                            if (!finished && index !in matched) {
                                if (first < 0) first = index
                                else if (first == index) first = -1
                                else if (symbols[first] == symbols[index]) {
                                    matched = matched + first + index
                                    first = -1
                                    if (matched.size == 8) {
                                        finished = true
                                        if (awardGame(prefs, "memory")) onPointsChanged()
                                    }
                                } else first = index
                            }
                        }, modifier = Modifier.weight(1f), enabled = !finished && index !in matched) {
                            Text(if (visible) symbols[index] else "؟", style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }
            if (finished) Text("آفرین! بازی کامل شد؛ اگر پاداش امروز آزاد بود ۵ امتیاز گرفتی.")
            else Text("جفت‌های پیدا شده: ${matched.size / 2} از ۴")
        } }, confirmButton = { TextButton(onClick = onClose) { Text("بستن") } })
}

@Composable
private fun FocusGameDialog(prefs: SharedPreferences, onClose: () -> Unit, onPointsChanged: () -> Unit) {
    val options = remember { listOf("●", "▲", "■", "◆").shuffled() }
    val target = remember { options.random() }
    var answered by remember { mutableStateOf(false) }
    var success by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onClose, title = { Text("بازی تمرکز") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("شکل هدف را پیدا کن:")
            Text(target, style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.primary)
            options.forEach { option ->
                OutlinedButton(onClick = {
                    if (option == target) {
                        success = true
                        answered = true
                        if (awardGame(prefs, "focus")) onPointsChanged()
                    } else answered = true
                }, modifier = Modifier.fillMaxWidth(), enabled = !answered) { Text(option, style = MaterialTheme.typography.titleLarge) }
            }
            if (answered) Text(if (success) "درست بود! پاداش روزانه بازی بررسی شد." else "پاسخ اشتباه بود؛ فردا دوباره تلاش کن.")
        } }, confirmButton = { TextButton(onClick = onClose) { Text("بستن") } })
}

private data class QuizQuestion(val question: String, val options: List<String>, val answer: Int)

@Composable
private fun QuizGameDialog(prefs: SharedPreferences, onClose: () -> Unit, onPointsChanged: () -> Unit) {
    val questions = remember { listOf(
        QuizQuestion("برای ایجاد یک عادت پایدار، کدام روش بهتر است؟", listOf("شروع کوچک و منظم", "تغییر همه چیز در یک روز", "منتظر انگیزه ماندن"), 0),
        QuizQuestion("هنگام انجام یک کار مهم، کدام انتخاب مفیدتر است؟", listOf("چندکار هم‌زمان", "تمرکز روی یک کار", "بررسی مداوم اعلان‌ها"), 1),
        QuizQuestion("پس از انجام‌نشدن یک برنامه، بهترین واکنش چیست؟", listOf("سرزنش خود", "رهاکردن هدف", "بررسی مانع و اصلاح برنامه"), 2)
    ) }
    var index by remember { mutableIntStateOf(0) }
    var correct by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onClose, title = { Text("بازی دانستنی‌ها") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!finished) {
                Text("پرسش ${index + 1} از ${questions.size}")
                Text(questions[index].question, fontWeight = FontWeight.Bold)
                questions[index].options.forEachIndexed { optionIndex, option ->
                    OutlinedButton(onClick = {
                        val newCorrect = correct + if (optionIndex == questions[index].answer) 1 else 0
                        correct = newCorrect
                        if (index == questions.lastIndex) {
                            finished = true
                            if (newCorrect >= 2) {
                                val earned = awardGame(prefs, "quiz")
                                result = if (earned) "پاسخ درست: $newCorrect از ۳؛ ۵ امتیاز گرفتی." else "پاسخ درست: $newCorrect از ۳؛ پاداش امروز قبلاً دریافت شده بود."
                                if (earned) onPointsChanged()
                            } else result = "پاسخ درست: $newCorrect از ۳؛ برای امتیاز دست‌کم ۲ پاسخ درست لازم است."
                        } else index++
                    }, modifier = Modifier.fillMaxWidth()) { Text(option) }
                }
            } else Text(result)
        } }, confirmButton = { TextButton(onClick = onClose) { Text("بستن") } })
}

@Composable
private fun SurveyDialog(prefs: SharedPreferences, onClose: () -> Unit, onCompleted: () -> Unit) {
    var selected by remember { mutableIntStateOf(-1) }
    AlertDialog(onDismissRequest = onClose, title = { Text("نظرسنجی تحول ۳۶۵") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("کدام بخش برنامه بیشترین کمک را به پیشرفت تو می‌کند؟")
            listOf("اسلوب‌ها و برنامه‌های روزانه", "نمودارها و گزارش پیشرفت", "بازی‌ها و امتیازها", "قالب‌ها و شخصی‌سازی").forEachIndexed { i, item ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { selected = i }) {
                    RadioButton(selected = selected == i, onClick = { selected = i })
                    Text(item)
                }
            }
        } },
        confirmButton = { TextButton(enabled = selected >= 0, onClick = {
            prefs.edit().putBoolean(surveyWeekKey(), true).putInt("reward_points", currentPoints(prefs) + 10).apply()
            onCompleted()
            onClose()
        }) { Text("ثبت پاسخ و دریافت ۱۰ امتیاز") } },
        dismissButton = { TextButton(onClick = onClose) { Text("انصراف") } })
}
