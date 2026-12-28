package com.v2ray.ang.ui.main

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.MoghimiLicenseManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private object MoghimiProfileVisual {
    val void = Color(0xFF0B0C13)
    val ground = Color(0xFF10121D)
    val panel = Color(0xFF151827)
    val deep = Color(0xFF101523)
    val raised = Color(0xFF202438)
    val line = Color(0xFF343A55)
    val lineSoft = Color(0xFF252A3D)
    val violet = Color(0xFFB7A2FF)
    val blue = Color(0xFF8FD3F4)
    val mint = Color(0xFF83DDBB)
    val amber = Color(0xFFF4BB78)
    val red = Color(0xFFFF817F)
    val text = Color(0xFFF3F1FA)
    val muted = Color(0xFFB5B4C6)
    val faint = Color(0xFF777B94)
}

@Composable
fun MoghimiProfilePage() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val license by MoghimiLicenseManager.state.collectAsStateWithLifecycle()
    var username by rememberSaveable { mutableStateOf(MoghimiLicenseManager.username(context)) }
    var phone by rememberSaveable { mutableStateOf(MoghimiLicenseManager.phone(context)) }
    var activationCode by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var recoveryBusy by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (!MoghimiLicenseManager.hasProfile(context)) {
            try {
                withContext(Dispatchers.IO) { MoghimiLicenseManager.recoverProfile(context) }
            } catch (e: Exception) {
                error = e.localizedMessage ?: "بازیابی خودکار حساب انجام نشد."
            }
        }
    }

    val statusText = when {
        !license.networkAvailable -> "ذخیره‌شده / آفلاین"
        license.error != null -> "وضعیت نامشخص"
        license.isLoading && !license.isServerVerified -> "در حال بررسی"
        license.accessAllowed -> "دسترسی فعال"
        else -> "نیازمند تمدید"
    }
    val statusColor = when {
        !license.networkAvailable || license.error != null -> MoghimiProfileVisual.amber
        license.accessAllowed -> MoghimiProfileVisual.mint
        else -> MoghimiProfileVisual.red
    }
    val allUsed = license.freeUsedBytes + license.paidUsedBytes
    val allGranted = (license.freeLimitBytes + license.paidGrantedBytes).coerceAtLeast(1L)
    val allRemaining = (license.freeRemainingBytes + license.paidRemainingBytes).coerceAtLeast(0L)
    val usedProgress = (allUsed.toDouble() / allGranted.toDouble()).toFloat().coerceIn(0f, 1f)
    val freeProgress = (
        license.freeUsedBytes.toDouble() / license.freeLimitBytes.coerceAtLeast(1L).toDouble()
    ).toFloat().coerceIn(0f, 1f)
    val paidProgress = (
        license.paidUsedBytes.toDouble() / license.paidGrantedBytes.coerceAtLeast(1L).toDouble()
    ).toFloat().coerceIn(0f, 1f)

    Column(
        modifier = Modifier.fillMaxSize()
            .background(MoghimiProfileVisual.void)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(Modifier.weight(1f)) {
                Text("PERSONAL IDENTITY  /  03", color = MoghimiProfileVisual.violet, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                Text(
                    "حساب کاربری",
                    color = MoghimiProfileVisual.text,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.semantics { heading() }
                )
                Text("هویت دستگاه، اعتبار و وضعیت اشتراک", color = MoghimiProfileVisual.muted, fontSize = 10.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("ACCOUNT", color = MoghimiProfileVisual.faint, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text(if (license.isRegistered) "REGISTERED" else "NEW DEVICE", color = MoghimiProfileVisual.violet, fontSize = 9.sp, fontWeight = FontWeight.Black)
            }
        }

        if (!license.isRegistered) {
            Column(
                modifier = Modifier.fillMaxWidth()
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF24213A), MoghimiProfileVisual.panel))
                    )
                    .border(1.dp, MoghimiProfileVisual.line, RoundedCornerShape(22.dp))
                    .padding(17.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ProfileEyebrow("DEVICE IDENTITY  /  SETUP")
                Text("شروع با حساب دستگاه", color = MoghimiProfileVisual.text, fontSize = 19.sp, fontWeight = FontWeight.Black)
                Text(
                    "نام کاربری تلگرام را ثبت کن تا حساب دستگاه ساخته و سهمیه‌ی رایگان فعال شود. شماره موبایل اختیاری است.",
                    color = MoghimiProfileVisual.muted,
                    fontSize = 11.sp,
                    lineHeight = 18.sp
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it.trimStart('@') },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("نام کاربری تلگرام") },
                    placeholder = { Text("username") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter(Char::isDigit).take(11) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("شماره موبایل (اختیاری)") },
                    placeholder = { Text("09xxxxxxxxx") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                )
                error?.let { MoghimiProfileMessage(it, MoghimiProfileVisual.red) }
                Button(
                    onClick = {
                        busy = true
                        error = null
                        message = null
                        scope.launch {
                            try {
                                withContext(Dispatchers.IO) {
                                    MoghimiLicenseManager.register(context, username, phone.ifBlank { null })
                                }
                                message = "پروفایل دستگاه ثبت شد."
                            } catch (e: Exception) {
                                error = e.localizedMessage ?: "ثبت پروفایل انجام نشد."
                            } finally {
                                busy = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    enabled = !busy && username.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MoghimiProfileVisual.violet,
                        contentColor = Color(0xFF171322)
                    ),
                    shape = RoundedCornerShape(15.dp)
                ) {
                    Text(if (busy) "در حال ثبت…" else "ساخت حساب و دریافت سهمیه", fontWeight = FontWeight.Black)
                }
                OutlinedButton(
                    onClick = {
                        recoveryBusy = true
                        error = null
                        message = null
                        scope.launch {
                            try {
                                val recovered = withContext(Dispatchers.IO) {
                                    MoghimiLicenseManager.recoverProfile(context)
                                }
                                message = if (recovered) {
                                    "حساب قبلی این دستگاه بازیابی شد."
                                } else {
                                    "حساب قبلی برای این دستگاه پیدا نشد؛ در صورت اولین استفاده، حساب جدید بساز."
                                }
                            } catch (e: Exception) {
                                error = e.localizedMessage ?: "بازیابی حساب انجام نشد."
                            } finally {
                                recoveryBusy = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(49.dp),
                    enabled = !busy && !recoveryBusy,
                    shape = RoundedCornerShape(15.dp)
                ) {
                    Text(if (recoveryBusy) "در حال شناسایی دستگاه…" else "بازیابی حساب قبلی")
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth()
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF25213A), Color(0xFF171A2A)))
                    )
                    .border(1.dp, MoghimiProfileVisual.line, RoundedCornerShape(22.dp))
                    .padding(17.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        ProfileEyebrow("REGISTERED DEVICE")
                        Text(
                            "@" + license.username,
                            color = MoghimiProfileVisual.text,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            if (license.phone.isBlank()) "شماره‌ای ثبت نشده" else license.phone,
                            color = MoghimiProfileVisual.muted,
                            fontSize = 10.sp
                        )
                    }
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(13.dp))
                            .background(statusColor.copy(alpha = 0.10f))
                            .border(1.dp, statusColor.copy(alpha = 0.40f), RoundedCornerShape(13.dp))
                            .padding(horizontal = 11.dp, vertical = 9.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text("DEVICE STATUS", color = statusColor, fontSize = 7.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp)
                        Text(statusText, color = MoghimiProfileVisual.text, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Box(Modifier.fillMaxWidth().height(1.dp).background(MoghimiProfileVisual.strokeSoft))
                Text("اعتبار قابل استفاده", color = MoghimiProfileVisual.muted, fontSize = 10.sp)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        MoghimiLicenseManager.formatBytes(allRemaining),
                        color = MoghimiProfileVisual.text,
                        fontSize = 31.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("باقی‌مانده", color = MoghimiProfileVisual.muted, fontSize = 10.sp, modifier = Modifier.padding(bottom = 5.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("مصرف‌شده: " + MoghimiLicenseManager.formatBytes(allUsed), color = MoghimiProfileVisual.muted, fontSize = 9.sp)
                    Spacer(Modifier.weight(1f))
                    Text("کل: " + MoghimiLicenseManager.formatBytes(allGranted), color = MoghimiProfileVisual.faint, fontSize = 9.sp)
                }
                LinearProgressIndicator(
                    progress = { usedProgress },
                    modifier = Modifier.fillMaxWidth().height(7.dp),
                    color = MoghimiProfileVisual.violet,
                    trackColor = MoghimiProfileVisual.lineSoft
                )

                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    MoghimiProfileQuotaColumn(
                        modifier = Modifier.weight(1f),
                        title = "سهمیه رایگان",
                        remaining = MoghimiLicenseManager.formatBytes(license.freeRemainingBytes),
                        used = MoghimiLicenseManager.formatBytes(license.freeUsedBytes),
                        granted = MoghimiLicenseManager.formatBytes(license.freeLimitBytes),
                        progress = freeProgress,
                        tint = MoghimiProfileVisual.blue
                    )
                    MoghimiProfileQuotaColumn(
                        modifier = Modifier.weight(1f),
                        title = "بسته‌های خریداری‌شده",
                        remaining = MoghimiLicenseManager.formatBytes(license.paidRemainingBytes),
                        used = MoghimiLicenseManager.formatBytes(license.paidUsedBytes),
                        granted = MoghimiLicenseManager.formatBytes(license.paidGrantedBytes),
                        progress = paidProgress,
                        tint = MoghimiProfileVisual.mint
                    )
                }

                license.paidExpiresAt?.let {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("پایان اعتبار بسته", color = MoghimiProfileVisual.muted, fontSize = 9.sp, modifier = Modifier.weight(1f))
                        Text(it.replace("T", " ").take(16), color = MoghimiProfileVisual.text, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (!license.networkAvailable || license.error != null) {
                    MoghimiProfileMessage(
                        license.error ?: "ارتباط با سرور برقرار نیست؛ آخرین اطلاعات ذخیره‌شده نمایش داده می‌شود.",
                        MoghimiProfileVisual.amber
                    )
                } else if (!license.accessAllowed) {
                    MoghimiProfileMessage(
                        "سهمیه‌ی قابل استفاده تمام شده است. برای ادامه، اشتراک تهیه کن.",
                        MoghimiProfileVisual.red
                    )
                }

                Button(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/Moghimi_vpn_bot"))
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MoghimiProfileVisual.violet,
                        contentColor = Color(0xFF171322)
                    ),
                    shape = RoundedCornerShape(15.dp)
                ) {
                    Text("خرید یا تمدید اشتراک در بات تلگرام", fontWeight = FontWeight.Black)
                }
                OutlinedButton(
                    onClick = {
                        refreshing = true
                        scope.launch {
                            try {
                                withContext(Dispatchers.IO) {
                                    MoghimiLicenseManager.refreshStatus(context)
                                }
                                message = "وضعیت حساب دوباره بررسی شد."
                            } catch (e: Exception) {
                                error = e.localizedMessage ?: "بررسی وضعیت انجام نشد."
                            } finally {
                                refreshing = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(45.dp),
                    enabled = !refreshing,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(if (refreshing) "در حال بررسی…" else "بررسی دوباره وضعیت حساب")
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth()
                    .background(MoghimiProfileVisual.panel)
                    .border(1.dp, MoghimiProfileVisual.line, RoundedCornerShape(20.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProfileEyebrow("ACTIVATION  /  ONE-TIME CODE")
                Text("فعال‌سازی کد اشتراک", color = MoghimiProfileVisual.text, fontSize = 16.sp, fontWeight = FontWeight.Black)
                Text(
                    "کد یک‌بارمصرفی را که پس از تأیید رسید از بات دریافت کرده‌ای وارد کن.",
                    color = MoghimiProfileVisual.muted,
                    fontSize = 10.sp,
                    lineHeight = 17.sp
                )
                OutlinedTextField(
                    value = activationCode,
                    onValueChange = {
                        activationCode = it.uppercase()
                            .filter { c -> c in 'A'..'F' || c in '0'..'9' }
                            .take(64)
                    },
                    modifier = Modifier.fillMaxWidth().height(76.dp),
                    label = { Text("کد فعال‌سازی") },
                    placeholder = { Text("کد ۳۲ تا ۶۴ کاراکتری") },
                    textStyle = MaterialTheme.typography.titleLarge.copy(letterSpacing = 2.sp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Ascii,
                        capitalization = KeyboardCapitalization.Characters,
                        autoCorrect = false
                    ),
                    minLines = 2,
                    singleLine = false
                )
                Button(
                    onClick = {
                        busy = true
                        error = null
                        message = null
                        scope.launch {
                            try {
                                withContext(Dispatchers.IO) {
                                    MoghimiLicenseManager.claimActivationCode(context, activationCode)
                                }
                                activationCode = ""
                                message = "اشتراک فعال شد."
                            } catch (e: Exception) {
                                error = e.localizedMessage ?: "فعال‌سازی انجام نشد."
                            } finally {
                                busy = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    enabled = !busy && activationCode.length >= 32,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MoghimiProfileVisual.violet,
                        contentColor = Color(0xFF171322)
                    ),
                    shape = RoundedCornerShape(15.dp)
                ) {
                    Text(if (busy) "در حال بررسی…" else "ثبت و فعال‌سازی کد", fontWeight = FontWeight.Black)
                }
            }
        }

        error?.let { MoghimiProfileMessage(it, MoghimiProfileVisual.red) }
        message?.let { MoghimiProfileMessage(it, MoghimiProfileVisual.mint) }
        if (license.error != null && error == null) {
            MoghimiProfileMessage(license.error ?: "", MoghimiProfileVisual.red)
        }
        Spacer(Modifier.height(5.dp))
    }
}

@Composable
private fun ProfileEyebrow(value: String) {
    Text(value, color = MoghimiProfileVisual.violet, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.3.sp)
}

@Composable
private fun MoghimiProfileQuotaColumn(
    modifier: Modifier,
    title: String,
    remaining: String,
    used: String,
    granted: String,
    progress: Float,
    tint: Color
) {
    Column(
        modifier = modifier
            .background(MoghimiProfileVisual.deep, RoundedCornerShape(15.dp))
            .border(1.dp, MoghimiProfileVisual.lineSoft, RoundedCornerShape(15.dp))
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(title, color = MoghimiProfileVisual.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Text(remaining, color = tint, fontSize = 14.sp, fontWeight = FontWeight.Black, maxLines = 1)
        Text("مصرف " + used + " / " + granted, color = MoghimiProfileVisual.faint, fontSize = 8.sp, maxLines = 1)
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(5.dp),
            color = tint,
            trackColor = MoghimiProfileVisual.lineSoft
        )
    }
}

@Composable
private fun MoghimiProfileMessage(message: String, tint: Color) {
    Text(
        message,
        modifier = Modifier.fillMaxWidth()
            .background(tint.copy(alpha = 0.08f), RoundedCornerShape(13.dp))
            .border(1.dp, tint.copy(alpha = 0.25f), RoundedCornerShape(13.dp))
            .padding(12.dp),
        color = tint,
        fontSize = 10.sp,
        lineHeight = 16.sp
    )
}
