package com.solarcleaner.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import com.solarcleaner.app.ui.components.LogoMark
import com.solarcleaner.app.ui.theme.SolarColors

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val appear = remember { Animatable(0f) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        appear.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        progress.animateTo(1f, tween(900))
        onFinished()
    }

    Column(
        Modifier.fillMaxSize().background(SolarColors.Background),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        LogoMark(
            size = 120.dp,
            modifier = Modifier.alpha(appear.value).scale(0.8f + 0.2f * appear.value),
        )
        Spacer(Modifier.height(24.dp))
        Text(
            "Solar Cleaner",
            modifier = Modifier.alpha(appear.value),
            style = MaterialTheme.typography.headlineLarge,
            color = SolarColors.TextPrimary,
        )
        Text(
            "ESP32 Control",
            modifier = Modifier.alpha(appear.value),
            style = MaterialTheme.typography.labelMedium,
            color = SolarColors.Cyan,
        )
        Spacer(Modifier.height(40.dp))
        LinearProgressIndicator(
            progress = { progress.value },
            modifier = Modifier.width(160.dp).alpha(appear.value),
            color = SolarColors.Green,
            trackColor = SolarColors.Outline,
        )
    }
}
