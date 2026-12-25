package ir.enginplus.tahavol365

import android.os.Bundle
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.window.DialogProperties
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import ir.cafebazaar.poolakey.Connection
import ir.cafebazaar.poolakey.ConnectionState
import ir.cafebazaar.poolakey.Payment
import ir.cafebazaar.poolakey.config.PaymentConfiguration
import ir.cafebazaar.poolakey.config.SecurityCheck
import ir.cafebazaar.poolakey.request.PurchaseRequest

class MainActivity : ComponentActivity() {
    private lateinit var payment: Payment
    private var paymentConnection: Connection? = null
    var billingConnected by mutableStateOf(false)
        private set
    var adsPermanentlyRemoved by mutableStateOf(false)
        private set
    var billingMessage by mutableStateOf("در انتظار اتصال به کافه‌بازار")
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("tahavol365", MODE_PRIVATE)
        adsPermanentlyRemoved = prefs.getBoolean("ads_removed_lifetime", false)
        val securityCheck = SecurityCheck.Enable(rsaPublicKey = BuildConfig.IN_APP_BILLING_KEY)
        val paymentConfig = PaymentConfiguration(localSecurityCheck = securityCheck)
        payment = Payment(context = this, config = paymentConfig)
        paymentConnection = payment.connect {
            connectionSucceed {
                runOnUiThread {
                    billingConnected = true
                    billingMessage = "اتصال به کافه‌بازار برقرار شد."
                }
                restoreAdRemoval()
            }
            connectionFailed { throwable ->
                runOnUiThread {
                    billingConnected = false
                    billingMessage = "اتصال ناموفق: ${throwable.message ?: "خطای نامشخص"}"
                }
            }
            disconnected {
                runOnUiThread {
                    billingConnected = false
                    billingMessage = "اتصال کافه‌بازار قطع شد."
                }
            }
        }
        setContent { TahavolApp() }
    }

    private fun restoreAdRemoval() {
        payment.getPurchasedProducts {
            querySucceed { purchases ->
                val owned = purchases.any { it.productId == "remove_ads_lifetime" }
                runOnUiThread {
                    adsPermanentlyRemoved = owned
                    getSharedPreferences("tahavol365", MODE_PRIVATE).edit()
                        .putBoolean("ads_removed_lifetime", owned).apply()
                    billingMessage = if (owned) "حذف دائمی تبلیغات فعال است." else "آماده خرید حذف دائمی تبلیغات."
                }
            }
            queryFailed { throwable ->
                runOnUiThread {
                    billingMessage = "بازیابی خرید ناموفق بود: ${throwable.message ?: "خطای نامشخص"}"
                }
            }
        }
    }

    fun purchaseAdRemoval() {
        if (!billingConnected) {
            billingMessage = "اتصال به کافه‌بازار برقرار نیست."
            return
        }
        if (adsPermanentlyRemoved) {
            billingMessage = "این محصول قبلاً خریداری شده است."
            return
        }
        payment.purchaseProduct(
            registry = activityResultRegistry,
            request = PurchaseRequest(
                productId = "remove_ads_lifetime",
                payload = "tahavol365_remove_ads"
            )
        ) {
            purchaseFlowBegan {
                runOnUiThread { billingMessage = "در انتظار تکمیل پرداخت..." }
            }
            failedToBeginFlow { throwable ->
                runOnUiThread { billingMessage = "شروع پرداخت ناموفق بود: ${throwable.message ?: "خطای نامشخص"}" }
            }
            purchaseSucceed {
                runOnUiThread {
                    adsPermanentlyRemoved = true
                    getSharedPreferences("tahavol365", MODE_PRIVATE).edit()
                        .putBoolean("ads_removed_lifetime", true).apply()
                    billingMessage = "خرید موفق بود؛ حذف دائمی تبلیغات فعال شد."
                }
            }
            purchaseCanceled {
                runOnUiThread { billingMessage = "خرید لغو شد." }
            }
            purchaseFailed { throwable ->
                runOnUiThread { billingMessage = "خرید ناموفق بود: ${throwable.message ?: "خطای نامشخص"}" }
            }
        }
    }

    override fun onDestroy() {
        paymentConnection?.disconnect()
        super.onDestroy()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TahavolApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("tahavol365", 0) }
    val today = LocalDate.now()
    val startText = prefs.getString("start_date", today.toString()) ?: today.toString()
    val startDate = remember(startText) { runCatching { LocalDate.parse(startText) }.getOrDefault(today) }
    var selectedDate by remember { mutableStateOf(today) }
    var selectedArea by remember { mutableIntStateOf(-1) }
    var showDatePicker by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var areas by remember { mutableStateOf(loadGrowthAreas(prefs)) }
    var showAddArea by remember { mutableStateOf(false) }
    var showAddProgram by remember { mutableStateOf(false) }
    var showExitSave by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var pendingExitSave by remember { mutableStateOf(false) }
    var loggedIn by remember { mutableStateOf(prefs.getBoolean("auth_logged_in", false)) }
    var showProfileEditor by remember { mutableStateOf(false) }
    var profileRefresh by remember { mutableIntStateOf(0) }
    var editAreaIndex by remember { mutableIntStateOf(-1) }
    var deleteAreaIndex by remember { mutableIntStateOf(-1) }
    var editProgramIndex by remember { mutableIntStateOf(-1) }
    var deleteProgramIndex by remember { mutableIntStateOf(-1) }
    var themeId by remember { mutableStateOf(prefs.getString("theme_id", "green") ?: "green") }
    val dateText = selectedDate.toString()
    val dayNumber = (ChronoUnit.DAYS.between(startDate, selectedDate) + 1).toInt()
    val allPrograms = areas.sumOf { it.programs.size }
    val completedToday = areas.sumOf { area ->
        area.programs.count { prefs.getBoolean(doneKey(dateText, area.name, it.title), false) }
    }
    val percent = if (allPrograms == 0) 0f else completedToday.toFloat() / allPrograms.toFloat()
    BackHandler(enabled = loggedIn) { if (selectedArea >= 0) selectedArea = -1 else showExitSave = true }

    MaterialTheme(colorScheme = schemeForTheme(themeById(themeId))) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            if (!loggedIn) {
                LoginScreen(prefs = prefs, onLogin = { loggedIn = true; profileRefresh++ })
            } else {
            var selectedTab by remember { mutableIntStateOf(0) }
            Scaffold(
                containerColor = Color.Transparent,
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text("تحول ۳۶۵", fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                                Text(listOf("خانه و کیف پول", "اسلوب‌ها و برنامه‌ها", "تحلیل عملکرد", "بازی‌های پیشرفته", "فروشگاه")[selectedTab], style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    )
                },
                bottomBar = { FiveTabBar(selectedTab) { selectedTab = it; selectedArea = -1 } }
            ) { padding ->
                Box(Modifier.fillMaxSize()) {
                    WellnessBackdrop(areaIndex = selectedArea)
                    Column(
                        Modifier.fillMaxSize().padding(padding).padding(horizontal = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (selectedArea >= 0) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                                TextButton(onClick = { selectedArea = -1 }) { Text("← بازگشت به اسلوب‌ها") }
                            }
                            AreaScreen(
                                areas = areas, areaIndex = selectedArea, dateText = dateText, prefs = prefs,
                                onChanged = { refresh++ }, onAddProgram = { showAddProgram = true },
                                onEditProgram = { editProgramIndex = it }, onDeleteProgram = { deleteProgramIndex = it }
                            )
                        } else when (selectedTab) {
                            0 -> {
                                DateNavigator(
                                    date = selectedDate, dayNumber = dayNumber,
                                    onPrevious = { selectedDate = selectedDate.minusDays(1) },
                                    onNext = { selectedDate = selectedDate.plusDays(1) },
                                    onPick = { showDatePicker = true }
                                )
                                HomeOverview(
                                    prefs = prefs, completed = completedToday, total = allPrograms, percent = percent,
                                    onEditProfile = { showProfileEditor = true },
                                    onLogout = { prefs.edit().putBoolean("auth_logged_in", false).commit(); loggedIn = false },
                                    refresh = refresh,
                                    onBackupRestored = {
                                        areas = loadGrowthAreas(prefs)
                                        themeId = prefs.getString("theme_id", "green") ?: "green"
                                        refresh++; profileRefresh++; selectedArea = -1
                                    }
                                )
                            }
                            1 -> {
                                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("اسلوب‌های رشد و توسعه", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                    Text("پنج اسلوب نخست رایگان‌اند؛ سایر اسلوب‌ها با امتیاز یا خرید قابل دسترسی هستند.", style = MaterialTheme.typography.bodySmall)
                                    Button(onClick = { showAddArea = true }, modifier = Modifier.fillMaxWidth()) { Text("＋ افزودن اسلوب جدید • $ADD_AREA_COST امتیاز") }
                                    areas.forEachIndexed { index, area ->
                                        val done = area.programs.count { prefs.getBoolean(doneKey(dateText, area.name, it.title), false) }
                                        AreaDashboardButton(area.name, done, area.programs.size, index, prefs) { selectedArea = index }
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                                            TextButton(onClick = { editAreaIndex = index }) { Text("ویرایش") }
                                            TextButton(onClick = { deleteAreaIndex = index }) { Text("حذف", color = MaterialTheme.colorScheme.error) }
                                        }
                                    }
                                    Spacer(Modifier.height(12.dp))
                                }
                            }
                            2 -> AnalyticsTab(prefs, areas, refresh)
                            3 -> GamesTab(prefs) { refresh++ }
                            else -> StoreTab(prefs, areas, onAddArea = { selectedTab = 1; showAddArea = true }, onOpenAreas = { selectedTab = 1 }, onChanged = { refresh++ }, billingConnected = (context as? MainActivity)?.billingConnected == true, adsRemoved = (context as? MainActivity)?.adsPermanentlyRemoved == true, billingMessage = (context as? MainActivity)?.billingMessage ?: "اتصال پرداخت در دسترس نیست.", onBuyAdRemoval = { (context as? MainActivity)?.purchaseAdRemoval() })
                        }
                    }
                }
            }

            if (showProfileEditor) {
                ProfileEditorDialog(prefs = prefs, onDismiss = { showProfileEditor = false }, onSaved = { profileRefresh++ })
            }
            if (editAreaIndex in areas.indices) {
                EditAreaDialog(areas[editAreaIndex], { editAreaIndex = -1 }) { name, description ->
                    val list = areas.toMutableList()
                    list[editAreaIndex] = list[editAreaIndex].copy(name = name, description = description)
                    areas = list
                    saveGrowthAreas(prefs, areas)
                    editAreaIndex = -1
                    refresh++
                }
            }
            if (deleteAreaIndex in areas.indices) {
                ConfirmDeleteDialog("حذف اسلوب", "آیا اسلوب انتخاب‌شده و تمام برنامه‌های آن حذف شود؟", { deleteAreaIndex = -1 }) {
                    areas = areas.toMutableList().also { it.removeAt(deleteAreaIndex) }
                    saveGrowthAreas(prefs, areas)
                    deleteAreaIndex = -1
                    selectedArea = -1
                    refresh++
                }
            }
            if (editProgramIndex >= 0 && selectedArea in areas.indices && editProgramIndex < areas[selectedArea].programs.size) {
                EditProgramDialog(areas[selectedArea].programs[editProgramIndex], { editProgramIndex = -1 }) { program ->
                    val list = areas.toMutableList()
                    val area = list[selectedArea]
                    list[selectedArea] = area.copy(programs = area.programs.toMutableList().also { it[editProgramIndex] = program })
                    areas = list
                    saveGrowthAreas(prefs, areas)
                    editProgramIndex = -1
                    refresh++
                }
            }
            if (deleteProgramIndex >= 0 && selectedArea in areas.indices && deleteProgramIndex < areas[selectedArea].programs.size) {
                ConfirmDeleteDialog("حذف برنامه", "آیا این برنامه حذف شود؟", { deleteProgramIndex = -1 }) {
                    val list = areas.toMutableList()
                    val area = list[selectedArea]
                    list[selectedArea] = area.copy(programs = area.programs.toMutableList().also { it.removeAt(deleteProgramIndex) })
                    areas = list
                    saveGrowthAreas(prefs, areas)
                    deleteProgramIndex = -1
                    refresh++
                }
            }
            if (showAddArea) {
                AddAreaDialog(onDismiss = { showAddArea = false }) { name, description ->
                    if (spendPoints(prefs, ADD_AREA_COST)) {
                        val newArea = GrowthArea(name, description, emptyList())
                        areas = areas + newArea
                        prefs.edit().putBoolean(areaPermanentKey(name), true).apply()
                        saveGrowthAreas(prefs, areas)
                        showAddArea = false
                    }
                }
            }
            if (showAddProgram && selectedArea in areas.indices) {
                AddProgramDialog(onDismiss = { showAddProgram = false }) { program ->
                    if (spendPoints(prefs, ADD_PROGRAM_COST)) {
                        val updated = areas.toMutableList(); val a = updated[selectedArea]
                        updated[selectedArea] = a.copy(programs = a.programs + program)
                        areas = updated; saveGrowthAreas(prefs, areas); refresh++; showAddProgram = false
                    } else {
                        showAddProgram = false
                    }
                }
            }
            if (showExitSave) {
                AlertDialog(onDismissRequest = { showExitSave = false },
                    title = { Text("ذخیره تغییرات") },
                    text = { Text("آیا تغییرات و اطلاعات ثبت‌شده ذخیره گردد؟") },
                    confirmButton = { TextButton(onClick = { pendingExitSave = true; showExitSave = false; showExitConfirm = true }) { Text("بله، ذخیره شود") } },
                    dismissButton = { TextButton(onClick = { pendingExitSave = false; showExitSave = false; showExitConfirm = true }) { Text("خیر، ذخیره نشود") } })
            }
            if (showExitConfirm) {
                AlertDialog(onDismissRequest = { showExitConfirm = false },
                    title = { Text("تأیید نهایی خروج") },
                    text = { Text("آیا مطمئن هستید که می‌خواهید از برنامه خارج شوید؟") },
                    confirmButton = { TextButton(onClick = { if (pendingExitSave) prefs.edit().commit(); showExitConfirm = false; (context as? android.app.Activity)?.finish() }) { Text("بله، خارج شو") } },
                    dismissButton = { TextButton(onClick = { showExitConfirm = false }) { Text("خیر، بازگشت به برنامه") } })
            }

            if (showDatePicker) {
                val pickerState = rememberDatePickerState(
                    initialSelectedDateMillis = selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
                )
                DatePickerDialog(
                    onDismissRequest = { showDatePicker = false },
                    confirmButton = {
                        TextButton(onClick = {
                            val millis = pickerState.selectedDateMillis
                            if (millis != null) selectedDate = LocalDate.ofEpochDay(millis / 86400000L)
                            showDatePicker = false
                        }) { Text("تأیید تاریخ") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDatePicker = false }) { Text("انصراف") }
                    }
                ) {
                    DatePicker(state = pickerState)
                }
            }
            }
        }
    }
}

@Composable
private fun DateNavigator(
    date: LocalDate,
    dayNumber: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onPick: () -> Unit
) {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onPrevious) { Text("روز قبل") }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(toJalali(date), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text(if (dayNumber in 1..365) "روز " + faDigits(dayNumber) + " از ۳۶۵" else "خارج از بازه دوره",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(persianWeekday(date), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                TextButton(onClick = onPick) { Text("انتخاب از تقویم") }
            }
            TextButton(onClick = onNext) { Text("روز بعد") }
        }
    }
}

@Composable
private fun Dashboard(
    areas: List<GrowthArea>,
    dateText: String,
    completedToday: Int,
    allPrograms: Int,
    percent: Float,
    prefs: android.content.SharedPreferences,
    refresh: Int,
    onOpenArea: (Int) -> Unit,
    onAddArea: () -> Unit,
    profileRefresh: Int,
    onEditProfile: () -> Unit,
    onLogout: () -> Unit,
    themeId: String,
    onThemeChange: (String) -> Unit,
    onEditArea: (Int) -> Unit,
    onDeleteArea: (Int) -> Unit,
    onRestoreBackup: () -> Unit
) {
    var showAreaCostWarning by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ProfileHeader(prefs = prefs, onEdit = onEditProfile, onLogout = onLogout)
        ThemeSelector(selectedId = themeId, onSelected = onThemeChange)
        RewardsCenter(prefs = prefs, refresh = refresh)
        BackupCenter(prefs = prefs, onRestored = onRestoreBackup)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("پیشرفت روز انتخاب‌شده", fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium)
                    Text(completedToday.toString() + " تمرین از " + allPrograms + " تمرین انجام شده")
                    Text((percent * 100).toInt().toString() + "٪ تکمیل",
                        style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                }
                ProgressDonut(progress = percent, modifier = Modifier.size(104.dp))
            }
        }

        Text("اسلوب‌های تحول فردی", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        OutlinedButton(onClick = {
            if (currentPoints(prefs) >= ADD_AREA_COST) onAddArea() else showAreaCostWarning = true
        }, modifier = Modifier.fillMaxWidth()) { Text("＋ افزودن اسلوب جدید ($ADD_AREA_COST امتیاز)") }
        Text("برای ورود به برنامه‌های اجرایی هر اسلوب، دکمه مربوط را انتخاب کنید.",
            style = MaterialTheme.typography.bodySmall)

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            areas.indices.chunked(2).forEach { rowIndices ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowIndices.forEach { index ->
                        val area = areas[index]
                        val done = area.programs.count {
                            prefs.getBoolean(doneKey(dateText, area.name, it.title), false)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            AreaDashboardButton(
                                title = area.name,
                                done = done,
                                total = area.programs.size,
                                areaIndex = index,
                                prefs = prefs,
                                onClick = { onOpenArea(index) }
                            )
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                TextButton(onClick = { onEditArea(index) }) {
                                    Text("ویرایش", style = MaterialTheme.typography.labelSmall)
                                }
                                TextButton(onClick = { onDeleteArea(index) }) {
                                    Text("حذف", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                    if (rowIndices.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        Text("نمودار پیشرفت اسلوب‌ها", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        areas.forEach { area ->
            val done = area.programs.count {
                prefs.getBoolean(doneKey(dateText, area.name, it.title), false)
            }
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(area.name, modifier = Modifier.width(104.dp), style = MaterialTheme.typography.bodySmall)
                LinearProgressIndicator(progress = { done.toFloat() / area.programs.size.coerceAtLeast(1) }, modifier = Modifier.weight(1f), color = progressColor(done.toFloat() / area.programs.size.coerceAtLeast(1)))
                Text(done.toString() + "/" + area.programs.size, style = MaterialTheme.typography.labelSmall)
            }
        }
        Spacer(Modifier.height(20.dp))
    }
    if (showAreaCostWarning) {
        AlertDialog(
            onDismissRequest = { showAreaCostWarning = false },
            title = { Text("امتیاز کافی نیست") },
            text = { Text("برای افزودن اسلوب جدید به $ADD_AREA_COST امتیاز نیاز داری. موجودی: ${currentPoints(prefs)}") },
            confirmButton = { TextButton(onClick = { showAreaCostWarning = false }) { Text("متوجه شدم") } }
        )
    }
}

@Composable
private fun ThemeSelector(selectedId: String, onSelected: (String) -> Unit) {
 var expanded by remember { mutableStateOf(false) }
 Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
  Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
   Text("قالب ظاهری برنامه", Modifier.weight(1f))
   Box { TextButton(onClick = { expanded = true }) { Text(themeById(selectedId).title + " ▾") }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) { appThemes.forEach { option -> DropdownMenuItem(text = { Text(option.title) }, onClick = { onSelected(option.id); expanded = false }) } }
   }
  }
 }
}
private fun progressColor(progress: Float): Color = when { progress < 0.5f -> Color(0xFFD84343); progress < 0.8f -> Color(0xFFE0A322); else -> Color(0xFF2E8B57) }
@Composable
internal fun ProgressDonut(progress: Float, modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 12.dp.toPx()
            drawArc(
                color = androidx.compose.ui.graphics.Color(0xFFD7DCE5),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
                size = Size(size.width, size.height)
            )
            drawArc(
                color = androidx.compose.ui.graphics.Color(0xFF246B59),
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
                size = Size(size.width, size.height)
            )
        }
        Text((progress * 100).toInt().toString() + "٪", fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun AreaDashboardButton(
    title: String,
    done: Int,
    total: Int,
    areaIndex: Int,
    prefs: android.content.SharedPreferences,
    onClick: () -> Unit
) {
    var unlocked by remember(title, areaIndex) { mutableStateOf(isAreaUnlocked(prefs, areaIndex, title)) }
    var showUnlockDialog by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth().height(88.dp).clickable {
            if (unlocked) onClick() else showUnlockDialog = true
        },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(
            Modifier.fillMaxSize().padding(10.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title + if (unlocked) "" else " 🔒", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            Text(done.toString() + " از " + total + " تمرین", style = MaterialTheme.typography.labelSmall)
            LinearProgressIndicator(progress = { done.toFloat() / total.coerceAtLeast(1) }, modifier = Modifier.fillMaxWidth(), color = progressColor(done.toFloat() / total.coerceAtLeast(1)))
        }
    }
    if (showUnlockDialog) {
        AlertDialog(
            onDismissRequest = { showUnlockDialog = false },
            title = { Text("اسلوب پولی") },
            text = { Text("برای بازکردن این اسلوب به $AREA_UNLOCK_COST امتیاز نیاز داری. دسترسی به مدت $AREA_UNLOCK_DAYS روز فعال می‌شود. موجودی فعلی: ${currentPoints(prefs)} امتیاز.") },
            confirmButton = {
                TextButton(enabled = currentPoints(prefs) >= AREA_UNLOCK_COST, onClick = {
                    if (unlockAreaForSevenDays(prefs, title)) {
                        unlocked = true
                        showUnlockDialog = false
                        onClick()
                    }
                }) { Text("بازکردن با امتیاز") }
            },
            dismissButton = { TextButton(onClick = { showUnlockDialog = false }) { Text("بعداً") } }
        )
    }
}

@Composable
private fun AreaScreen(
    areas: List<GrowthArea>,
    areaIndex: Int,
    dateText: String,
    prefs: android.content.SharedPreferences,
    onChanged: () -> Unit,
    onAddProgram: () -> Unit,
    onEditProgram: (Int) -> Unit,
    onDeleteProgram: (Int) -> Unit
) {
    var showProgramCostWarning by remember { mutableStateOf(false) }
    val area = areas[areaIndex]
    val areaDone = area.programs.count {
        prefs.getBoolean(doneKey(dateText, area.name, it.title), false)
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(area.description, style = MaterialTheme.typography.bodyMedium)
        Text("پیشرفت این اسلوب: " + areaDone + " از " + area.programs.size,
            fontWeight = FontWeight.SemiBold)
        LinearProgressIndicator(progress = { areaDone.toFloat() / area.programs.size.coerceAtLeast(1) }, modifier = Modifier.fillMaxWidth(), color = progressColor(areaDone.toFloat() / area.programs.size.coerceAtLeast(1)))
        OutlinedButton(onClick = {
            if (currentPoints(prefs) >= ADD_PROGRAM_COST) onAddProgram() else showProgramCostWarning = true
        }, modifier = Modifier.fillMaxWidth()) { Text("＋ افزودن برنامه جدید ($ADD_PROGRAM_COST امتیاز)") }
        area.programs.forEachIndexed { index, program ->
            ProgramCard(
                areaName = area.name,
                programNumber = index + 1,
                program = program,
                dateText = dateText,
                prefs = prefs,
                onChanged = onChanged,
                onEdit = { onEditProgram(index) },
                onDelete = { onDeleteProgram(index) }
            )
        }
        DailyAreaReport(areaName = area.name, dateText = dateText, programTitles = area.programs.map { it.title }, prefs = prefs)
        Spacer(Modifier.height(20.dp))
    }
    if (showProgramCostWarning) {
        AlertDialog(
            onDismissRequest = { showProgramCostWarning = false },
            title = { Text("امتیاز کافی نیست") },
            text = { Text("برای افزودن برنامه جدید به $ADD_PROGRAM_COST امتیاز نیاز داری. موجودی: ${currentPoints(prefs)}") },
            confirmButton = { TextButton(onClick = { showProgramCostWarning = false }) { Text("متوجه شدم") } }
        )
    }
}

@Composable
private fun DailyAreaReport(
    areaName: String,
    dateText: String,
    programTitles: List<String>,
    prefs: android.content.SharedPreferences
) {
    val completed = programTitles.count { prefs.getBoolean(doneKey(dateText, areaName, it), false) }
    val notes = programTitles.count {
        !prefs.getString("reflection_" + dateText + "_" + areaName + "_" + it, "").isNullOrBlank()
    }
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("گزارش پیشرفت روزانه", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("اسلوب: " + areaName)
            Text("تاریخ: " + dateText)
            Text("تمرین‌های انجام‌شده: " + completed + " از " + programTitles.size)
            LinearProgressIndicator(progress = { completed.toFloat() / programTitles.size.coerceAtLeast(1) }, modifier = Modifier.fillMaxWidth(), color = progressColor(completed.toFloat() / programTitles.size.coerceAtLeast(1)))
            Text("درصد پیشرفت: " + (completed * 100 / programTitles.size.coerceAtLeast(1)) + "٪", color = progressColor(completed.toFloat() / programTitles.size.coerceAtLeast(1)), fontWeight = FontWeight.Bold)
            Text("یادداشت‌های ثبت‌شده: " + notes + " از " + programTitles.size)
            Text(if (completed == programTitles.size) "نتیجه امروز: همه تمرین‌ها انجام شده است." else "تمرین‌های باقی‌مانده: " + (programTitles.size - completed), color = progressColor(completed.toFloat() / programTitles.size.coerceAtLeast(1)), fontWeight = FontWeight.Bold)
        }
    }
}

private fun persianWeekday(date: LocalDate): String = when (date.dayOfWeek.value) {
    1 -> "دوشنبه"
    2 -> "سه‌شنبه"
    3 -> "چهارشنبه"
    4 -> "پنج‌شنبه"
    5 -> "جمعه"
    6 -> "شنبه"
    else -> "یکشنبه"
}

private fun toJalali(date: LocalDate): String {
    val gy = date.year
    val gm = date.monthValue
    val gd = date.dayOfMonth
    val monthDays = intArrayOf(0, 31, if (java.time.Year.isLeap(gy.toLong())) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
    var jy = if (gy > 1600) 979 else 0
    val gyBase = if (gy > 1600) gy - 1600 else gy - 621
    var days = 365 * gyBase + (gyBase + 3) / 4 - (gyBase + 99) / 100 + (gyBase + 399) / 400 - 80 + gd
    for (i in 1 until gm) days += monthDays[i]
    jy += 33 * (days / 12053).toInt()
    var rem = (days % 12053).toInt()
    jy += 4 * (rem / 1461)
    rem %= 1461
    if (rem > 365) {
        jy += (rem - 1) / 365
        rem = (rem - 1) % 365
    }
    val jm: Int
    val jd: Int
    if (rem < 186) {
        jm = 1 + rem / 31
        jd = 1 + rem % 31
    } else {
        jm = 7 + (rem - 186) / 30
        jd = 1 + (rem - 186) % 30
    }
    return String.format(java.util.Locale("fa"), "%04d/%02d/%02d", jy, jm, jd)
}

private fun doneKey(date: String, area: String, title: String) =
    "done_" + date + "_" + area + "_" + title

@Composable
private fun ProgramCard(
    areaName: String,
    programNumber: Int,
    program: DailyProgram,
    dateText: String,
    prefs: android.content.SharedPreferences,
    onChanged: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val key = doneKey(dateText, areaName, program.title)
    var checked by remember(key) { mutableStateOf(prefs.getBoolean(key, false)) }
    val reflectionKey = "reflection_" + dateText + "_" + areaName + "_" + program.title
    var reflection by remember(reflectionKey) {
        mutableStateOf(prefs.getString(reflectionKey, "") ?: "")
    }
    var saved by remember(reflectionKey) { mutableStateOf(true) }

    Card(shape = RoundedCornerShape(16.dp), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("برنامه " + programNumber + ": " + program.title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Checkbox(checked = checked, onCheckedChange = {
                    checked = it
                    prefs.edit().putBoolean(key, it).apply()
                    if (it && dateText == LocalDate.now().toString()) {
                        awardProgramCompletion(prefs, dateText, areaName, program.title)
                    }
                    onChanged()
                })
                TextButton(onClick = onEdit) { Text("ویرایش") }
                TextButton(onClick = onDelete) { Text("حذف", color = MaterialTheme.colorScheme.error) }
            }
            Text("هدف", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(program.purpose)
            Text("تمرین اجرایی امروز", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(program.practice)
            Text("روش اجرا", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(program.method)
            Text("شاخص ثبت نتیجه: " + program.measure,
                style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = reflection,
                onValueChange = {
                    reflection = it
                    saved = false
                },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                label = { Text("نتیجه، عدد یا یادداشت اجرای امروز") }
            )
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = {
                    prefs.edit().putString(reflectionKey, reflection).commit()
                    saved = true
                }) { Text("ذخیره یادداشت") }
                Text(if (saved) "ذخیره شده" else "تغییرات ذخیره نشده",
                    color = if (saved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelMedium)
            }
            Text(if (checked) "وضعیت: انجام شد" else "وضعیت: در انتظار اجرا",
                color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium)
        }
    }
}
