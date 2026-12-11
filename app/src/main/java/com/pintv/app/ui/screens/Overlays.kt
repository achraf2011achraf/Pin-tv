package com.pintv.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pintv.app.AppController
import com.pintv.app.Screen
import com.pintv.app.ui.components.AppLogo
import com.pintv.app.ui.components.TvButton
import com.pintv.app.ui.components.Wordmark
import com.pintv.app.ui.components.rememberAutoFocus
import com.pintv.app.ui.theme.PinColors
import kotlinx.coroutines.delay

/** Mouse pointer drawn over the page in cursor mode. */
@Composable
fun CursorOverlay(pos: Offset) {
    Canvas(Modifier.fillMaxSize()) {
        val s = density * 0.9f
        val x = pos.x
        val y = pos.y
        drawCircle(PinColors.Accent.copy(alpha = 0.30f), radius = 22f * s, center = pos)
        val p = Path().apply {
            moveTo(x, y)
            lineTo(x, y + 30f * s)
            lineTo(x + 8f * s, y + 23f * s)
            lineTo(x + 14f * s, y + 36f * s)
            lineTo(x + 19f * s, y + 33f * s)
            lineTo(x + 13f * s, y + 21f * s)
            lineTo(x + 23f * s, y + 21f * s)
            close()
        }
        drawPath(p, Color.White)
        drawPath(p, Color.Black, style = Stroke(width = 2f * s))
    }
}

/** Opened by holding OK (or the Menu button). */
@Composable
fun QuickMenu(ctl: AppController) {
    val state = ctl.state
    val first = rememberAutoFocus()
    BackHandler { ctl.closeQuickMenu() }

    fun act(action: () -> Unit) {
        ctl.closeQuickMenu()
        action()
    }

    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .width(440.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(PinColors.Glass)
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(28.dp))
                .padding(26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Quick menu", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            TvButton(
                if (state.cursorMode) "Cursor mode: ON" else "Cursor mode: OFF",
                Icons.Rounded.Mouse, focusRequester = first, fill = true
            ) { act { ctl.toggleCursor() } }
            TvButton(
                if (state.darkMode) "Dark mode: ON" else "Dark mode: OFF",
                Icons.Rounded.DarkMode, fill = true
            ) { act { ctl.toggleDark() } }
            TvButton("Home feed", Icons.Rounded.Home, fill = true) { act { ctl.homeFeed() } }
            TvButton("Search", Icons.Rounded.Search, fill = true) { act { ctl.select(Screen.SEARCH) } }
            TvButton("Downloads", Icons.Rounded.Download, fill = true) { act { ctl.select(Screen.DOWNLOADS) } }
            TvButton("Reload page", Icons.Rounded.Refresh, fill = true) { act { ctl.reload() } }
            TvButton("Close", Icons.Rounded.Close, fill = true) { ctl.closeQuickMenu() }
        }
    }
}

@Composable
fun SplashScreen(onDone: () -> Unit) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        anim.animateTo(1f, tween(800, easing = FastOutSlowInEasing))
        delay(700)
        onDone()
    }
    Box(Modifier.fillMaxSize().background(PinColors.Bg), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                alpha = anim.value
                val sc = 0.85f + 0.15f * anim.value
                scaleX = sc
                scaleY = sc
            }
        ) {
            AppLogo(120.dp)
            Spacer(Modifier.height(26.dp))
            Wordmark(56.sp)
            Spacer(Modifier.height(8.dp))
            Text("Your pins on the big screen", color = PinColors.TextSecondary, fontSize = 18.sp)
        }
    }
}
