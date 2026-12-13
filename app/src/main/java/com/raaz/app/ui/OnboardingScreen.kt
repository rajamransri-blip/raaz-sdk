package com.raaz.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raaz.app.theme.RaazBackground
import com.raaz.app.theme.RaazColors

@Composable
fun OnboardingScreen(onFinished: () -> Unit) {
    RaazBackground {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(18.dp))
            Icon(Icons.Rounded.Code, null, tint = RaazColors.CyanNeon, modifier = Modifier.size(72.dp))
            Spacer(Modifier.height(18.dp))
            Text("RAAZ IDE", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
            Text("Build Android apps on your phone", color = RaazColors.CyanNeon, fontSize = 15.sp)
            Spacer(Modifier.height(30.dp))
            OnboardingFeature(Icons.Rounded.Build, "Offline APK builds", "Compiler binaries are bundled inside the app.")
            OnboardingFeature(Icons.Rounded.Android, "Mobile-first workspace", "Files, editor, visual designer and build log in one flow.")
            OnboardingFeature(Icons.Rounded.Extension, "Templates and visual canvas", "Start from bundled projects; canvas state saves locally. Code-generation sync is still being built.")
            Spacer(Modifier.weight(1f))
            Text(
                "The optional NDK can be installed later when an internet connection is available.",
                color = RaazColors.TextMuted, fontSize = 12.sp, lineHeight = 17.sp
            )
            Spacer(Modifier.height(14.dp))
            TextButton(
                onClick = onFinished,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(
                    Brush.horizontalGradient(listOf(RaazColors.VioletGlow, RaazColors.PurpleNeon))
                ).padding(vertical = 5.dp)
            ) {
                Text("Start building", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun OnboardingFeature(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, body: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, null, tint = RaazColors.GreenNeon, modifier = Modifier.size(28.dp))
        Column {
            Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(body, color = RaazColors.TextMuted, fontSize = 12.sp, lineHeight = 17.sp)
        }
    }
}
