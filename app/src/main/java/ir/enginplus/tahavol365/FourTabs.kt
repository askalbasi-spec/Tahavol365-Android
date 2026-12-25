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
    var selected by remember { mutableIntStateOf(-1) }
    val names = listOf("معمای لغزشی ۴×۴", "اتاق خاموشی", "رمزشکن حرفه‌ای", "ماتریس الگوها", "حافظه توالی")
    val desc = listOf("حل پازل با کمترین حرکت", "خاموش‌کردن تمام خانه‌های روشن", "شکستن کد چهاررقمی با راهنمایی", "کشف خانه گمشده در ماتریس", "به‌خاطرسپردن توالی رو به رشد")
    val symbols = listOf("▦", "◉", "⌘", "▧", "◈")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("آرکید ذهن | چالش‌های پیشرفته", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
        Text("پنج بازی مهارتی با مرحله‌بندی، ثبت رکورد و پاداش روزانه؛ حداکثر ۱۵ امتیاز از بازی‌ها در روز.")
        names.forEachIndexed { i, name ->
            Card(Modifier.fillMaxWidth().clickable { selected = i }, shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = if (i % 2 == 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer)) {
                Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(64.dp).background(MaterialTheme.colorScheme.surface.copy(alpha=.7f), RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) {
                        Text(symbols[i], style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        Text(desc[i], style = MaterialTheme.typography.bodySmall)
                        Text("پاداش تکمیل: ۵ امتیاز", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                    }
                    Text("ورود ←", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    when (selected) {
        0 -> SlidingPuzzle(prefs, { selected = -1 }, onPointsChanged)
        1 -> LightsOutPuzzle(prefs, { selected = -1 }, onPointsChanged)
        2 -> CodeBreaker(prefs, { selected = -1 }, onPointsChanged)
        3 -> MatrixPuzzle(prefs, { selected = -1 }, onPointsChanged)
        4 -> SequencePuzzle(prefs, { selected = -1 }, onPointsChanged)
    }
}

private fun gameReward(prefs: SharedPreferences, id: String): Boolean {
    val today = LocalDate.now().toString()
    val key = "arcade_${today}_${id}"
    val totalKey = "arcade_points_${today}"
    val total = prefs.getInt(totalKey, 0)
    if (prefs.getBoolean(key, false) || total >= 15) return false
    val add = minOf(5, 15 - total)
    prefs.edit().putBoolean(key, true).putInt(totalKey, total + add)
        .putInt("reward_points", currentPoints(prefs) + add).apply()
    return true
}

@Composable
private fun GameFrame(title: String, subtitle: String, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    AlertDialog(onDismissRequest = onClose, title = {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, fontWeight = FontWeight.ExtraBold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
    }, text = { Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp), content = content) },
        confirmButton = { TextButton(onClick = onClose) { Text("خروج از بازی") } })
}

@Composable
private fun SlidingPuzzle(prefs: SharedPreferences, close: () -> Unit, changed: () -> Unit) {
    var board by remember { mutableStateOf((1..15).toList() + 0) }
    var moves by remember { mutableIntStateOf(0) }
    var won by remember { mutableStateOf(false) }
    val target = (1..15).toList() + 0
    fun shuffleBoard(): List<Int> {
        var b = target
        repeat(90) {
            val z = b.indexOf(0)
            val choices = listOf(z-4,z+4,z-1,z+1).filter { it in 0..15 && (kotlin.math.abs(it/4-z/4)+kotlin.math.abs(it%4-z%4)==1) }
            val next = choices.random()
            b = b.toMutableList().also { it[z] = it[next]; it[next] = 0 }
        }
        return b
    }
    GameFrame("معمای لغزشی ۴×۴", "ترتیب اعداد را با کمترین حرکت کامل کن", close) {
        Text("حرکت‌ها: ${faDigits(moves)}  •  رکورد بهتر یعنی حرکت کمتر")
        for (r in 0..3) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (c in 0..3) {
                val i=r*4+c; val v=board[i]
                Button(onClick = {
                    val z=board.indexOf(0)
                    if (kotlin.math.abs(i/4-z/4)+kotlin.math.abs(i%4-z%4)==1 && !won) {
                        board=board.toMutableList().also { it[z]=it[i]; it[i]=0 }; moves++
                        if (board==target) { won=true; if(gameReward(prefs,"slide")) changed() }
                    }
                }, modifier=Modifier.weight(1f).aspectRatio(1f), contentPadding=PaddingValues(0.dp),
                    colors=ButtonDefaults.buttonColors(containerColor=if(v==0) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary)) {
                    Text(if(v==0) "" else faDigits(v), style=MaterialTheme.typography.titleLarge, fontWeight=FontWeight.Bold)
                }
            }
        }
        if(won) Text("حل شد! ${faDigits(moves)} حرکت ثبت شد؛ پاداش روزانه بررسی شد.", color=MaterialTheme.colorScheme.primary)
        OutlinedButton(onClick={board=shuffleBoard();moves=0;won=false}, modifier=Modifier.fillMaxWidth()) { Text("شروع چالش جدید") }
    }
}

@Composable
private fun LightsOutPuzzle(prefs: SharedPreferences, close: () -> Unit, changed: () -> Unit) {
    var cells by remember { mutableStateOf(List(25) { Random.nextBoolean() }) }
    var moves by remember { mutableIntStateOf(0) }
    var won by remember { mutableStateOf(false) }
    GameFrame("اتاق خاموشی", "با هر لمس، خانه و همسایه‌هایش تغییر می‌کنند؛ همه را خاموش کن", close) {
        Text("تعداد حرکت: ${faDigits(moves)}")
        for(r in 0..4) Row(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
            for(c in 0..4) {
                val i=r*5+c
                Surface(Modifier.weight(1f).aspectRatio(1f).clickable(enabled=!won) {
                    val ids=listOf(i,i-5,i+5,i-1,i+1).filter { x -> x in 0..24 && (x==i || (x/5==i/5 && kotlin.math.abs(x-i)==1) || kotlin.math.abs(x-i)==5) }
                    cells=cells.toMutableList().also { list->ids.forEach { list[it]=!list[it] } }; moves++
                    if(cells.none { it }) { won=true; if(gameReward(prefs,"lights")) changed() }
                }, shape=RoundedCornerShape(10.dp), color=if(cells[i]) Color(0xFF25C9B7) else MaterialTheme.colorScheme.surfaceVariant) {}
            }
        }
        if(won) Text("ممتاز! أطفأت اللوحة بالكامل.", color=MaterialTheme.colorScheme.primary)
        OutlinedButton(onClick={cells=List(25){Random.nextBoolean()};moves=0;won=false}, modifier=Modifier.fillMaxWidth()) { Text("چیدمان تازه") }
    }
}

@Composable
private fun CodeBreaker(prefs: SharedPreferences, close: () -> Unit, changed: () -> Unit) {
    val secret=remember { (0..9).shuffled().take(4) }
    var guess by remember { mutableStateOf(List(4){0}) }
    var tries by remember { mutableIntStateOf(0) }
    var won by remember { mutableStateOf(false) }
    var hints by remember { mutableStateOf("") }
    GameFrame("رمزشکن حرفه‌ای", "کد چهاررقمی بدون تکرار را در حداکثر ۸ تلاش پیدا کن", close) {
        Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            guess.forEachIndexed { i,n ->
                var expanded by remember { mutableStateOf(false) }
                Box(Modifier.weight(1f)) {
                    OutlinedButton(onClick={expanded=true}, modifier=Modifier.fillMaxWidth()) { Text(faDigits(n), style=MaterialTheme.typography.headlineSmall) }
                    DropdownMenu(expanded,{expanded=false}) { (0..9).forEach { d-> DropdownMenuItem(text={Text(faDigits(d))},onClick={guess=guess.toMutableList().also{it[i]=d};expanded=false}) } }
                }
            }
        }
        Button(onClick={
            if(guess.distinct().size==4 && !won && tries<8) {
                tries++
                val exact=guess.indices.count{guess[it]==secret[it]}
                val near=guess.count{it in secret}-exact
                hints="جایگاه درست: ${faDigits(exact)}  |  رقم درست، جایگاه نادرست: ${faDigits(near)}"
                if(exact==4){won=true;if(gameReward(prefs,"code"))changed()}
                else if(tries>=8) hints+="  •  کد: "+secret.joinToString(""){faDigits(it)}
            }
        }, modifier=Modifier.fillMaxWidth(), enabled=!won && tries<8) { Text("بررسی کد") }
        Text("تلاش: ${faDigits(tries)} از ۸")
        if(hints.isNotBlank()) Text(hints, color=MaterialTheme.colorScheme.primary)
        if(won) Text("رمز شکسته شد؛ آفرین!", color=MaterialTheme.colorScheme.primary)
        OutlinedButton(onClick={guess=List(4){0};tries=0;hints="";won=false},modifier=Modifier.fillMaxWidth()){Text("شروع مجدد")}
    }
}

@Composable
private fun MatrixPuzzle(prefs: SharedPreferences, close: () -> Unit, changed: () -> Unit) {
    val answer=remember { Random.nextInt(0,4) }
    var selected by remember { mutableIntStateOf(-1) }
    var finished by remember { mutableStateOf(false) }
    GameFrame("ماتریس الگوها", "قانون تغییر شکل‌ها را کشف کن و خانه گمشده را انتخاب کن", close) {
        Text("●  ▲  ■\n▲  ■  ◆\n■  ◆  ؟", style=MaterialTheme.typography.headlineMedium, fontWeight=FontWeight.Bold)
        val options=listOf("●","▲","■","◆")
        options.forEachIndexed { i,s ->
            OutlinedButton(onClick={if(!finished){selected=i;finished=true;if(i==0 && gameReward(prefs,"matrix"))changed()}}, modifier=Modifier.fillMaxWidth()) { Text(s, style=MaterialTheme.typography.titleLarge) }
        }
        if(finished) Text(if(selected==0) "تحلیل درست؛ ماتریس کامل شد." else "پاسخ درست: ●", color=MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun SequencePuzzle(prefs: SharedPreferences, close: () -> Unit, changed: () -> Unit) {
    val sequence=remember { List(6){Random.nextInt(1,10)} }
    var stage by remember { mutableIntStateOf(0) }
    var input by remember { mutableStateOf("") }
    var done by remember { mutableStateOf(false) }
    GameFrame("حافظه توالی", "توالی را به خاطر بسپار و بدون خطا بازسازی کن", close) {
        Text("مرحله ${faDigits(stage+1)} از ۶", fontWeight=FontWeight.Bold)
        if(stage==0) {
            Text(sequence.take(3).joinToString("  •  "){faDigits(it)}, style=MaterialTheme.typography.headlineMedium)
            Button(onClick={stage=1},modifier=Modifier.fillMaxWidth()){Text("توالی را پنهان کن")}
        } else {
            Text("عدد بعدی را انتخاب کن:")
            (1..9).chunked(3).forEach { row->Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){row.forEach{n->OutlinedButton(onClick={
                if(!done){if(n==sequence[stage-1]){stage++;if(stage>6){done=true;if(gameReward(prefs,"sequence"))changed()}}else{stage=0}}
            },modifier=Modifier.weight(1f)){Text(faDigits(n))}}} }
            Text("پیشرفت: ${faDigits((stage-1).coerceAtLeast(0))} از ۶")
            if(done) Text("توالی کامل شد؛ حافظه عالی!", color=MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
internal fun StoreTab(prefs: SharedPreferences, areas: List<GrowthArea>, onAddArea: () -> Unit, onOpenAreas: () -> Unit, onChanged: () -> Unit, billingConnected: Boolean, adsRemoved: Boolean, billingMessage: String, onBuyAdRemoval: () -> Unit) {
    var selected by remember { mutableIntStateOf(-1) }
    var refresh by remember { mutableIntStateOf(0) }
    val points=currentPoints(prefs)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Text("فروشگاه تحول ۳۶۵", style=MaterialTheme.typography.headlineSmall, fontWeight=FontWeight.ExtraBold)
        Card(Modifier.fillMaxWidth(), shape=RoundedCornerShape(24.dp), colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primaryContainer)) {
            Column(Modifier.padding(18.dp)) {
                Text("موجودی کیف پول", style=MaterialTheme.typography.titleMedium)
                Text(faDigits(points)+" امتیاز", style=MaterialTheme.typography.displaySmall, fontWeight=FontWeight.Black)
                Text("امتیازها برای بازکردن امکانات و خریدهای درون‌برنامه‌ای قابل استفاده‌اند.")
            }
        }
        StoreOffer("بازکردن اسلوب پولی", "دسترسی ۷ روزه به یک اسلوب قفل‌شده", "۱۰۰ امتیاز", "انتخاب اسلوب") { selected=1 }
        StoreOffer("افزودن اسلوب جدید", "ساخت یک اسلوب شخصی", "۱۵۰ امتیاز", "خرید با امتیاز") {
            onAddArea()
        }
        StoreOffer("افزودن برنامه", "افزودن برنامه به اسلوب انتخابی", "۳۰ امتیاز", "رفتن به اسلوب‌ها") { onOpenAreas() }
        Card(Modifier.fillMaxWidth(), shape=RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text("خرید درون‌برنامه‌ای کافه‌بازار", style=MaterialTheme.typography.titleLarge, fontWeight=FontWeight.Bold)
                Text("حذف دائمی تبلیغات با پرداخت یک‌باره از طریق کافه‌بازار.")
                Text("قیمت ثبت‌شده: ۵۹٬۰۰۰ تومان", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                if (adsRemoved) {
                    Text("این محصول قبلاً خریداری شده است؛ تبلیغات حذف شده‌اند.", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                } else {
                    Button(onClick = onBuyAdRemoval, enabled = billingConnected, modifier = Modifier.fillMaxWidth()) {
                        Text(if (billingConnected) "خرید و حذف دائمی تبلیغات" else "در انتظار اتصال به کافه‌بازار")
                    }
                }
                Text(billingMessage, style = MaterialTheme.typography.bodySmall)
                Text("بازیابی مالکیت خرید به‌صورت خودکار هنگام اتصال به کافه‌بازار انجام می‌شود.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    if(selected==1) AlertDialog(onDismissRequest={selected=-1},title={Text("انتخاب اسلوب")},text={
        Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
            areas.forEachIndexed { i,a ->
                if(i>=5 && !isAreaUnlocked(prefs,i,a.name)) OutlinedButton(onClick={
                    if(unlockAreaForSevenDays(prefs,a.name)){refresh++;onChanged()}
                    selected=-1
                },modifier=Modifier.fillMaxWidth(),enabled=points>=AREA_UNLOCK_COST){Text("${a.name} • ۱۰۰ امتیاز")}
            }
        }
    },confirmButton={TextButton(onClick={selected=-1}){Text("بستن")}})
    if(selected==2) AlertDialog(onDismissRequest={selected=-1},title={Text("افزودن اسلوب")},text={Text("برای ساخت اسلوب جدید از تب اسلوب‌ها استفاده کن؛ هزینه آن ۱۵۰ امتیاز است.")},confirmButton={TextButton(onClick={selected=-1}){Text("باشه")}})
    if(selected==3) AlertDialog(onDismissRequest={selected=-1},title={Text("افزودن برنامه")},text={Text("ابتدا اسلوب موردنظر را در تب اسلوب‌ها باز کن و سپس افزودن برنامه را انتخاب کن.")},confirmButton={TextButton(onClick={selected=-1}){Text("باشه")}})
}

@Composable
private fun StoreOffer(title:String, description:String, cost:String, action:String, onClick:()->Unit) {
    Card(Modifier.fillMaxWidth(), shape=RoundedCornerShape(20.dp)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement=Arrangement.spacedBy(4.dp)) {
                Text(title,fontWeight=FontWeight.Bold)
                Text(description,style=MaterialTheme.typography.bodySmall)
                Text(cost,color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold)
            }
            Button(onClick=onClick){Text(action)}
        }
    }
}

@Composable
internal fun FiveTabBar(selected: Int, onSelect: (Int) -> Unit) {
    NavigationBar {
        listOf("خانه" to "⌂", "اسلوب‌ها" to "▦", "تحلیل" to "▥", "بازی‌ها" to "✦", "فروشگاه" to "◈").forEachIndexed { i, item ->
            NavigationBarItem(selected==i,onClick={onSelect(i)},icon={Text(item.second)},label={Text(item.first)})
        }
    }
}
