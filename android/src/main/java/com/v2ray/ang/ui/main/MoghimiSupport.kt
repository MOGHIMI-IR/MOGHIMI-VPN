package com.v2ray.ang.ui.main

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.MoghimiLicenseManager

private const val MOGHIMI_SUPPORT_CARD = "6037998221406068"
private const val MOGHIMI_APP_REPOSITORY = "https://github.com/MOGHIMI-IR/MOGHIMI-VPN"
private const val MOGHIMI_BOT_REPOSITORY = "https://github.com/MOGHIMI-IR/bot-telegram_moghimi"
private const val GITHUB_STAR_GUIDE =
    "https://github.com/MOGHIMI-IR/MOGHIMI-VPN/blob/main/docs/STAR_GUIDE_FA.md"

private val SupportVoid = Color(0xFF0B0C13)
private val SupportPanel = Color(0xFF151827)
private val SupportRaised = Color(0xFF202438)
private val SupportLine = Color(0xFF343A55)
private val SupportLime = Color(0xFFB7A2FF)
private val SupportText = Color(0xFFF3F1FA)
private val SupportMuted = Color(0xFFB5B4C6)

private fun copySupportCard(context: Context) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("شماره کارت حمایت", MOGHIMI_SUPPORT_CARD))
    Toast.makeText(context, "شماره کارت کپی شد", Toast.LENGTH_SHORT).show()
}

private fun openSupportLink(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }.onFailure {
        Toast.makeText(context, "بازکردن پیوند ممکن نشد", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun MoghimiSupportSettingsSection() {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SupportPanel, RoundedCornerShape(16.dp))
            .border(1.dp, SupportLine, RoundedCornerShape(3.dp))
            .padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            "SUPPORT / PROJECT SIGNAL",
            color = SupportLime,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.3.sp
        )
        Text(
            "پشتیبانی از توسعه",
            color = SupportText,
            fontSize = 16.sp,
            fontWeight = FontWeight.Black
        )
        Text(
            "با کمک مالی یا یک ستاره در GitHub، به ادامهٔ توسعه و نگهداری برنامه کمک می‌کنی.",
            color = SupportMuted,
            fontSize = 11.sp,
            lineHeight = 17.sp
        )
        Text("شماره کارت", color = SupportMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Surface(
            modifier = Modifier.fillMaxWidth().clickable { copySupportCard(context) },
            shape = RoundedCornerShape(2.dp),
            color = SupportRaised,
            border = BorderStroke(1.dp, SupportLine)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    MOGHIMI_SUPPORT_CARD,
                    modifier = Modifier.weight(1f),
                    color = SupportText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black
                )
                Text("COPY", color = SupportLime, fontSize = 9.sp, fontWeight = FontWeight.Black)
            }
        }
        SupportAction(
            label = "کپی شماره کارت",
            code = "COPY",
            onClick = { copySupportCard(context) },
            primary = true
        )
        SupportAction(
            label = "رفتن به مخزن و ثبت ستاره",
            code = "GITHUB",
            onClick = { openSupportLink(context, MOGHIMI_APP_REPOSITORY) }
        )
        SupportAction(
            label = "آموزش فارسی ستاره‌دادن",
            code = "GUIDE",
            onClick = { openSupportLink(context, GITHUB_STAR_GUIDE) }
        )
        SupportAction(
            label = "مشاهدهٔ مخزن برنامه",
            code = "SOURCE",
            onClick = { openSupportLink(context, MOGHIMI_APP_REPOSITORY) }
        )
        SupportAction(
            label = "مشاهدهٔ مخزن بات تلگرام",
            code = "BOT",
            onClick = { openSupportLink(context, MOGHIMI_BOT_REPOSITORY) }
        )
    }
}

@Composable
private fun SupportAction(
    label: String,
    code: String,
    onClick: () -> Unit,
    primary: Boolean = false
) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(48.dp).clickable(onClick = onClick),
        color = if (primary) SupportLime else SupportRaised,
        shape = RoundedCornerShape(2.dp),
        border = BorderStroke(1.dp, if (primary) SupportLime else SupportLine)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label,
                modifier = Modifier.weight(1f),
                color = if (primary) SupportVoid else SupportText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                code,
                color = if (primary) SupportVoid else SupportLime,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
fun MoghimiForcedUpdateDialog() {
    val context = LocalContext.current
    val license by MoghimiLicenseManager.state.collectAsStateWithLifecycle()
    val downloadUrl = license.latestApkUrl
    if (!license.updateAvailable || downloadUrl.isNullOrBlank()) return

    AlertDialog(
        onDismissRequest = { },
        title = {
            Text("به‌روزرسانی اجباری", color = SupportText, fontWeight = FontWeight.Black)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text(
                    "نسخهٔ " + (license.latestVersionName ?: "جدید") +
                        " منتشر شده است. برای ادامهٔ استفاده از VPN باید برنامه را به‌روزرسانی کنی.",
                    color = SupportText
                )
                Text(
                    "DOWNLOAD ENDPOINT",
                    color = SupportLime,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black
                )
                Text(downloadUrl, color = SupportMuted, fontSize = 10.sp)
                license.releaseNotes?.takeIf { it.isNotBlank() }?.let {
                    Text(it, color = SupportMuted, fontSize = 11.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { openSupportLink(context, downloadUrl) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = SupportLime,
                    contentColor = SupportVoid
                )
            ) {
                Text("دانلود نسخهٔ جدید", fontWeight = FontWeight.Black)
            }
        },
        containerColor = SupportPanel,
        titleContentColor = SupportText,
        textContentColor = SupportMuted
    )
}
