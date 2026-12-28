package com.v2ray.ang.ui.main

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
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
    val void = Color(0xFF090C08)
    val ground = Color(0xFF10140D)
    val panel = Color(0xFF171D12)
    val deep = Color(0xFF0C110A)
    val raised = Color(0xFF20281A)
    val line = Color(0xFF5A6D47)
    val lineSoft = Color(0xFF283222)
    val lime = Color(0xFFC8FF38)
    val mint = Color(0xFF7DE4C2)
    val amber = Color(0xFFFFB85B)
    val red = Color(0xFFFF7569)
    val text = Color(0xFFF2F4EB)
    val muted = Color(0xFFADB69C)
    val faint = Color(0xFF76816B)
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
        !license.networkAvailable -> "OFFLINE CACHE"
        license.error != null -> "STATUS UNKNOWN"
        license.isLoading && !license.isServerVerified -> "VERIFYING"
        license.accessAllowed -> "ACCESS ACTIVE"
        else -> "ACCESS EXHAUSTED"
    }
    val statusColor = when {
        !license.networkAvailable || license.error != null -> MoghimiProfileVisual.amber
        license.accessAllowed -> MoghimiProfileVisual.mint
        else -> MoghimiProfileVisual.red
    }
    val allUsed = license.freeUsedBytes + license.paidUsedBytes
    val allGranted = (license.freeLimitBytes + license.paidGrantedBytes).coerceAtLeast(1L)
    val allProgress = (allUsed.toDouble() / allGranted.toDouble()).toFloat().coerceIn(0f, 1f)
    val freeProgress = (
        license.freeUsedBytes.toDouble() / license.freeLimitBytes.coerceAtLeast(1L).toDouble()
    ).toFloat().coerceIn(0f, 1f)
    val paidProgress = (
        license.paidUsedBytes.toDouble() / license.paidGrantedBytes.coerceAtLeast(1L).toDouble()
    ).toFloat().coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MoghimiProfileVisual.void)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 17.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "IDENTITY / DATA VAULT  02",
                    color = MoghimiProfileVisual.lime,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.4.sp
                )
                Text(
                    "هویت و اعتبار",
                    color = MoghimiProfileVisual.text,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    "حساب دستگاه، سهمیه و مجوز دسترسی",
                    color = MoghimiProfileVisual.muted,
                    fontSize = 11.sp
                )
            }
            Column(
                modifier = Modifier
                    .border(1.dp, MoghimiProfileVisual.line, RoundedCornerShape(3.dp))
                    .background(MoghimiProfileVisual.panel)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text("MG / ID", color = MoghimiProfileVisual.lime, fontSize = 13.sp, fontWeight = FontWeight.Black)
                Text("LOCAL DEVICE", color = MoghimiProfileVisual.faint, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (!license.isRegistered) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MoghimiProfileVisual.panel, RoundedCornerShape(3.dp))
                    .border(1.dp, MoghimiProfileVisual.line, RoundedCornerShape(3.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("NEW IDENTITY / 01", color = MoghimiProfileVisual.lime, fontSize = 9.sp, fontWeight = FontWeight.Black)
                Text("ساخت پروفایل دستگاه", color = MoghimiProfileVisual.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(
                    "نام کاربری تلگرام را وارد کن تا حساب دستگاه ثبت و سهمیه رایگان فعال شود. شماره موبایل اختیاری است.",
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
                        containerColor = MoghimiProfileVisual.lime,
                        contentColor = MoghimiProfileVisual.void
                    ),
                    shape = RoundedCornerShape(3.dp)
                ) {
                    Text(if (busy) "در حال ثبت…" else "ثبت پروفایل و دریافت سهمیه", fontWeight = FontWeight.Black)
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
                                    "برای این دستگاه حساب قبلی پیدا نشد؛ در صورت اولین استفاده، پروفایل جدید بساز."
                                }
                            } catch (e: Exception) {
                                error = e.localizedMessage ?: "بازیابی حساب انجام نشد."
                            } finally {
                                recoveryBusy = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    enabled = !busy && !recoveryBusy,
                    shape = RoundedCornerShape(3.dp)
                ) {
                    Text(if (recoveryBusy) "در حال شناسایی دستگاه…" else "بازیابی خودکار حساب قبلی")
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MoghimiProfileVisual.panel, RoundedCornerShape(3.dp))
                    .border(1.dp, MoghimiProfileVisual.line, RoundedCornerShape(3.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("REGISTERED DEVICE", color = MoghimiProfileVisual.lime, fontSize = 9.sp, fontWeight = FontWeight.Black)
                        Text(
                            "@" + license.username,
                            color = MoghimiProfileVisual.text,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            if (license.phone.isBlank()) "شماره‌ای ثبت نشده" else license.phone,
                            color = MoghimiProfileVisual.muted,
                            fontSize = 11.sp
                        )
                    }
                    Column(
                        modifier = Modifier
                            .background(statusColor.copy(alpha = 0.10f), RoundedCornerShape(3.dp))
                            .border(1.dp, statusColor.copy(alpha = 0.42f), RoundedCornerShape(3.dp))
                            .padding(horizontal = 9.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(statusText, color = statusColor, fontSize = 8.sp, fontWeight = FontWeight.Black)
                        Text(
                            if (license.accessAllowed) "دسترسی مجاز" else "نیازمند بررسی",
                            color = MoghimiProfileVisual.text,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        MoghimiLicenseManager.formatBytes(
                            (license.freeRemainingBytes + license.paidRemainingBytes).coerceAtLeast(0L)
                        ),
                        color = MoghimiProfileVisual.text,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("اعتبار باقی‌مانده", color = MoghimiProfileVisual.muted, fontSize = 11.sp, modifier = Modifier.padding(bottom = 5.dp))
                }
                Text(
                    MoghimiLicenseManager.formatBytes(allUsed) + " مصرف‌شده از " +
                        MoghimiLicenseManager.formatBytes(allGranted),
                    color = MoghimiProfileVisual.muted,
                    fontSize = 10.sp
                )
                MoghimiProfileSegments(allProgress)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MoghimiProfileQuotaColumn(
                        modifier = Modifier.weight(1f),
                        title = "سهمیه رایگان",
                        remaining = MoghimiLicenseManager.formatBytes(license.freeRemainingBytes),
                        used = MoghimiLicenseManager.formatBytes(license.freeUsedBytes),
                        granted = MoghimiLicenseManager.formatBytes(license.freeLimitBytes),
                        progress = freeProgress,
                        tint = MoghimiProfileVisual.lime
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
                    Text(
                        "اعتبار بسته تا: " + it.replace("T", " ").take(16),
                        color = MoghimiProfileVisual.muted,
                        fontSize = 10.sp
                    )
                }
                if (!license.networkAvailable || license.error != null) {
                    MoghimiProfileMessage(
                        license.error ?: "ارتباط با سرور اشتراک برقرار نیست؛ اطلاعات ذخیره‌شده نمایش داده می‌شود.",
                        MoghimiProfileVisual.amber
                    )
                } else if (!license.accessAllowed) {
                    MoghimiProfileMessage(
                        "سهمیه قابل‌استفاده تمام شده است. برای ادامه اشتراک تهیه کنید.",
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
                        containerColor = MoghimiProfileVisual.lime,
                        contentColor = MoghimiProfileVisual.void
                    ),
                    shape = RoundedCornerShape(3.dp)
                ) {
                    Text("خرید اشتراک از بات تلگرام", fontWeight = FontWeight.Black)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MoghimiProfileVisual.panel, RoundedCornerShape(3.dp))
                    .border(1.dp, MoghimiProfileVisual.line, RoundedCornerShape(3.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("ACTIVATION / 03", color = MoghimiProfileVisual.lime, fontSize = 9.sp, fontWeight = FontWeight.Black)
                Text("فعال‌سازی اشتراک", color = MoghimiProfileVisual.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    "کد یک‌بارمصرفی را که پس از تأیید رسید از بات دریافت کرده‌ای وارد کن.",
                    color = MoghimiProfileVisual.muted,
                    fontSize = 11.sp,
                    lineHeight = 18.sp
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
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    enabled = !busy && activationCode.length >= 32,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MoghimiProfileVisual.lime,
                        contentColor = MoghimiProfileVisual.void
                    ),
                    shape = RoundedCornerShape(3.dp)
                ) {
                    Text(if (busy) "در حال بررسی…" else "فعال‌سازی کد", fontWeight = FontWeight.Black)
                }
            }
        }
        error?.let { MoghimiProfileMessage(it, MoghimiProfileVisual.red) }
        message?.let { MoghimiProfileMessage(it, MoghimiProfileVisual.mint) }
        if (license.error != null && error == null) {
            MoghimiProfileMessage(license.error ?: "", MoghimiProfileVisual.red)
        }
    }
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
            .background(MoghimiProfileVisual.deep, RoundedCornerShape(3.dp))
            .border(1.dp, MoghimiProfileVisual.lineSoft, RoundedCornerShape(3.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(title, color = MoghimiProfileVisual.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Text(remaining, color = tint, fontSize = 14.sp, fontWeight = FontWeight.Black, maxLines = 1)
        Text("مصرف " + used + " / " + granted, color = MoghimiProfileVisual.faint, fontSize = 8.sp, maxLines = 1)
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(4.dp),
            color = tint,
            trackColor = MoghimiProfileVisual.lineSoft
        )
    }
}

@Composable
private fun MoghimiProfileSegments(progress: Float) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
        repeat(24) { index ->
            val active = progress >= (index + 1).toFloat() / 24f
            Box(
                Modifier
                    .weight(1f)
                    .height(7.dp)
                    .background(
                        if (active) MoghimiProfileVisual.lime else MoghimiProfileVisual.lineSoft,
                        RoundedCornerShape(1.dp)
                    )
            )
        }
    }
}

@Composable
private fun MoghimiProfileMessage(message: String, tint: Color) {
    Text(
        message,
        modifier = Modifier
            .fillMaxWidth()
            .background(tint.copy(alpha = 0.08f), RoundedCornerShape(3.dp))
            .border(1.dp, tint.copy(alpha = 0.25f), RoundedCornerShape(3.dp))
            .padding(10.dp),
        color = tint,
        fontSize = 10.sp,
        lineHeight = 16.sp
    )
}
