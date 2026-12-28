package com.v2ray.ang.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MoghimiHomeHeader(
    isRunning: Boolean,
    serverCount: Int,
    onCloudSyncClick: () -> Unit
) {
    val lime = Color(0xFFC8FF38)
    val ground = Color(0xFF10140D)
    val panel = Color(0xFF171D12)
    val muted = Color(0xFFADB69C)
    val stateTint = if (isRunning) Color(0xFF7DE4C2) else Color(0xFFFFB85B)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 15.dp, vertical = 7.dp)
            .background(ground, RoundedCornerShape(3.dp))
            .border(1.dp, Color(0xFF5A6D47), RoundedCornerShape(3.dp))
            .padding(horizontal = 13.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "PATH INVENTORY  /  04",
                    color = lime,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.3.sp
                )
                Text(
                    "آرشیو پیکربندی‌ها",
                    color = Color(0xFFF2F4EB),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    "MOGHIMI PRIVATE NETWORK",
                    color = muted,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp
                )
            }
            Surface(
                modifier = Modifier
                    .size(54.dp)
                    .clickable(onClick = onCloudSyncClick),
                color = panel,
                shape = RoundedCornerShape(3.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, lime.copy(alpha = 0.45f))
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("⇣", color = lime, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Text("SYNC", color = Color(0xFFF2F4EB), fontSize = 8.sp, fontWeight = FontWeight.Black)
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(panel, RoundedCornerShape(2.dp))
                .padding(horizontal = 11.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(6.dp)
                    .background(stateTint, CircleShape)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                if (isRunning) "RELAY ACTIVE" else "RELAY STANDBY",
                color = stateTint,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.8.sp
            )
            Spacer(Modifier.weight(1f))
            Text(
                serverCount.toString().padStart(2, '0') + "  PATHS AVAILABLE",
                color = muted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(lime, lime.copy(alpha = 0.12f), Color.Transparent)
                    )
                )
        )
    }
}
