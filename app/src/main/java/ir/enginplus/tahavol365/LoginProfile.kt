package ir.enginplus.tahavol365

import android.content.SharedPreferences
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import android.graphics.BitmapFactory
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

private fun makePasswordHash(password: String, salt: ByteArray): String {
    val spec = PBEKeySpec(password.toCharArray(), salt, 120000, 256)
    val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded
    spec.clearPassword()
    return Base64.encodeToString(bytes, Base64.NO_WRAP)
}

private fun passwordMatches(prefs: SharedPreferences, password: String): Boolean {
    val saltText = prefs.getString("auth_salt", null) ?: return false
    val expected = prefs.getString("auth_hash", null) ?: return false
    val salt = Base64.decode(saltText, Base64.NO_WRAP)
    val actual = makePasswordHash(password, salt)
    return java.security.MessageDigest.isEqual(actual.toByteArray(), expected.toByteArray())
}

@Composable
internal fun LoginScreen(prefs: SharedPreferences, onLogin: () -> Unit) {
    val context = LocalContext.current
    val hasAccount = remember { !prefs.getString("auth_username", "").isNullOrBlank() }
    var username by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var avatarUri by remember { mutableStateOf(prefs.getString("profile_avatar", "") ?: "") }
    var error by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            avatarUri = uri.toString()
        }
    }
    Column(
        Modifier.fillMaxSize().background(Color(0xFFF0F5F1)).imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        AppMark(Modifier.size(88.dp))
        Spacer(Modifier.height(12.dp))
        Text("تحول ۳۶۵", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = Color(0xFF205C49))
        Text("هر روز، یک قدم به نسخه بهتر خودت", color = Color(0xFF527064))
        Spacer(Modifier.height(20.dp))
        AvatarView(avatarUri, Modifier.size(76.dp))
        TextButton(onClick = { picker.launch(arrayOf("image/*")) }) { Text("انتخاب تصویر پروفایل از گالری") }
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (hasAccount) "ورود به حساب" else "ساخت حساب شخصی", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (!hasAccount) {
                    OutlinedTextField(displayName, { displayName = it }, modifier = Modifier.fillMaxWidth(), label = { Text("نام نمایشی") }, singleLine = true)
                }
                OutlinedTextField(username, { username = it }, modifier = Modifier.fillMaxWidth(), label = { Text("نام کاربری") }, singleLine = true)
                OutlinedTextField(password, { password = it }, modifier = Modifier.fillMaxWidth(), label = { Text("رمز عبور") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
                if (!hasAccount) {
                    OutlinedTextField(confirmPassword, { confirmPassword = it }, modifier = Modifier.fillMaxWidth(), label = { Text("تکرار رمز عبور") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
                }
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                Button(
                    onClick = {
                        if (!hasAccount) {
                            when {
                                displayName.isBlank() -> error = "نام نمایشی را وارد کنید."
                                username.trim().length < 3 -> error = "نام کاربری باید حداقل ۳ نویسه باشد."
                                password.length < 6 -> error = "رمز عبور باید حداقل ۶ نویسه باشد."
                                password != confirmPassword -> error = "تکرار رمز عبور با رمز اصلی یکسان نیست."
                                else -> {
                                    val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
                                    prefs.edit()
                                        .putString("auth_username", username.trim())
                                        .putString("profile_name", displayName.trim())
                                        .putString("auth_salt", Base64.encodeToString(salt, Base64.NO_WRAP))
                                        .putString("auth_hash", makePasswordHash(password, salt))
                                        .putString("profile_avatar", avatarUri)
                                        .putBoolean("auth_logged_in", true).commit()
                                    onLogin()
                                }
                            }
                        } else {
                            if (username.trim().equals(prefs.getString("auth_username", ""), ignoreCase = true) && passwordMatches(prefs, password)) {
                                prefs.edit().putBoolean("auth_logged_in", true).commit()
                                error = ""; onLogin()
                            } else error = "نام کاربری یا رمز عبور صحیح نیست."
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (hasAccount) "ورود به تحول ۳۶۵" else "ساخت حساب و شروع") }
                Text("اطلاعات حساب فقط روی همین دستگاه ذخیره می‌شود.", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
        }
    }
}

@Composable
internal fun ProfileHeader(prefs: SharedPreferences, onEdit: () -> Unit, onLogout: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFFE5F0E9)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AvatarView(prefs.getString("profile_avatar", "") ?: "", Modifier.size(56.dp))
        Column(Modifier.weight(1f)) {
            Text(prefs.getString("profile_name", "کاربر تحول") ?: "کاربر تحول", fontWeight = FontWeight.Bold)
            Text("@"+(prefs.getString("auth_username", "") ?: ""), style = MaterialTheme.typography.labelSmall, color = Color(0xFF527064))
        }
        TextButton(onClick = onEdit) { Text("ویرایش") }
        TextButton(onClick = onLogout) { Text("خروج") }
    }
}

@Composable
internal fun ProfileEditorDialog(prefs: SharedPreferences, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(prefs.getString("profile_name", "") ?: "") }
    var avatar by remember { mutableStateOf(prefs.getString("profile_avatar", "") ?: "") }
    var showPassword by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            avatar = uri.toString()
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("پروفایل من") },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AvatarView(avatar, Modifier.size(76.dp).align(Alignment.CenterHorizontally))
                TextButton(onClick = { picker.launch(arrayOf("image/*")) }, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("تغییر تصویر") }
                OutlinedTextField(name, { name = it }, label = { Text("نام نمایشی") }, singleLine = true)
                TextButton(onClick = { showPassword = true }) { Text("تغییر رمز عبور") }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                prefs.edit().putString("profile_name", name.trim()).putString("profile_avatar", avatar).commit()
                onSaved(); onDismiss()
            }, enabled = name.isNotBlank()) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
    if (showPassword) ChangePasswordDialog(prefs, { showPassword = false })
}

@Composable
private fun ChangePasswordDialog(prefs: SharedPreferences, onDismiss: () -> Unit) {
    var old by remember { mutableStateOf("") }
    var fresh by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("تغییر رمز عبور") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(old, { old = it }, label = { Text("رمز فعلی") }, visualTransformation = PasswordVisualTransformation())
            OutlinedTextField(fresh, { fresh = it }, label = { Text("رمز جدید") }, visualTransformation = PasswordVisualTransformation())
            OutlinedTextField(confirm, { confirm = it }, label = { Text("تکرار رمز جدید") }, visualTransformation = PasswordVisualTransformation())
            if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
        } },
        confirmButton = { TextButton(onClick = {
            when {
                !passwordMatches(prefs, old) -> error = "رمز فعلی صحیح نیست."
                fresh.length < 6 -> error = "رمز جدید باید حداقل ۶ نویسه باشد."
                fresh != confirm -> error = "تکرار رمز جدید یکسان نیست."
                else -> {
                    val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
                    prefs.edit().putString("auth_salt", Base64.encodeToString(salt, Base64.NO_WRAP))
                        .putString("auth_hash", makePasswordHash(fresh, salt)).commit()
                    onDismiss()
                }
            }
        }) { Text("ثبت رمز جدید") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } })
}

@Composable
internal fun AvatarView(uriText: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap = remember(uriText) {
        if (uriText.isBlank()) null else runCatching {
            context.contentResolver.openInputStream(Uri.parse(uriText))?.use { BitmapFactory.decodeStream(it) }
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(bitmap.asImageBitmap(), contentDescription = "تصویر پروفایل", modifier = modifier.clip(CircleShape), contentScale = ContentScale.Crop)
    } else {
        Box(modifier.clip(CircleShape).background(Color(0xFFD7E9DD)), contentAlignment = Alignment.Center) {
            Text("☺", color = Color(0xFF205C49), style = MaterialTheme.typography.headlineLarge)
        }
    }
}

@Composable
internal fun AppMark(modifier: Modifier = Modifier) {
    Box(modifier.clip(CircleShape).background(Color(0xFF205C49)), contentAlignment = Alignment.Center) {
        Text("✿", color = Color(0xFFFFE7A8), style = MaterialTheme.typography.displayLarge)
    }
}
