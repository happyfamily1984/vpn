package com.happyfamily1984.bungaevpn.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 번개 전용 서버 소개 + 출시 알림 신청 */
@Composable
fun PremiumDialog(
    signedUp: Boolean,
    onSignUp: () -> Unit,
    onCancelSignUp: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.CardHi,
        title = { Text("번개 전용 서버 (준비 중)", color = C.Fg, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("지금 준비하고 있는 유료 서비스입니다. 아직 결제나 이용은 할 수 없습니다.",
                    color = C.Muted, fontSize = 14.sp, lineHeight = 20.sp)
                listOf(
                    "번개 VPN이 직접 운영하는 빠른 전용 서버",
                    "자원봉사 서버보다 안정적인 연결",
                    "광고 없음",
                ).forEach { line ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.CheckCircle, null, tint = C.Green, modifier = Modifier.size(18.dp))
                        Text(line, color = C.Fg, fontSize = 14.sp)
                    }
                }
                Text(
                    if (signedUp) "출시 알림을 신청하셨습니다. 출시되면 알림으로 알려 드립니다."
                    else "출시되면 알림으로 알려 드릴까요?",
                    color = if (signedUp) C.Green else C.Muted, fontSize = 14.sp, lineHeight = 20.sp,
                )
            }
        },
        confirmButton = {
            if (signedUp) TextButton(onDismiss) { Text("확인", color = C.Cyan, fontSize = 16.sp) }
            else TextButton(onSignUp) { Text("출시 알림 받기", color = C.Cyan, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            if (signedUp) TextButton(onCancelSignUp) { Text("알림 취소", color = C.Muted, fontSize = 16.sp) }
            else TextButton(onDismiss) { Text("닫기", color = C.Muted, fontSize = 16.sp) }
        },
    )
}
