package com.pintv.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pintv.app.ui.theme.PinColors
import kotlinx.coroutines.delay

/** Gives this screen keyboard focus as soon as it appears. */
@Composable
fun rememberAutoFocus(key: Any? = Unit): FocusRequester {
    val requester = remember { FocusRequester() }
    val view = LocalView.current
    LaunchedEffect(key) {
        delay(60)
        view.requestFocus()
        runCatching { requester.requestFocus() }
    }
    return requester
}

/** Remote-friendly button: grows and turns red when focused. */
@Composable
fun TvButton(
    text: String,
    icon: ImageVector?,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    focusRequester: FocusRequester? = null,
    fill: Boolean = false,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.07f else 1f, label = "btn")
    val bg = when {
        focused -> PinColors.Accent
        primary -> PinColors.Accent.copy(alpha = 0.22f)
        else -> PinColors.SurfaceHi
    }
    Row(
        modifier
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .then(if (fill) Modifier.fillMaxWidth() else Modifier)
            .scale(scale)
            .onFocusChanged { focused = it.isFocused }
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(
                1.dp,
                if (focused) Color.White.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.06f),
                RoundedCornerShape(16.dp)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 22.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (fill) Arrangement.Start else Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
        }
        Text(text, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** Original PinTV logo: red rounded square with a white TV and a pin dot. */
@Composable
fun AppLogo(size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val stroke = w * 0.07f
        drawRoundRect(
            brush = Brush.linearGradient(listOf(PinColors.AccentLight, PinColors.Accent)),
            cornerRadius = CornerRadius(w * 0.26f)
        )
        drawRoundRect(
            Color.White,
            topLeft = Offset(w * 0.2f, w * 0.3f),
            size = Size(w * 0.6f, w * 0.42f),
            cornerRadius = CornerRadius(w * 0.08f),
            style = Stroke(stroke)
        )
        drawLine(Color.White, Offset(w * 0.38f, w * 0.17f), Offset(w * 0.5f, w * 0.29f), stroke, StrokeCap.Round)
        drawLine(Color.White, Offset(w * 0.62f, w * 0.17f), Offset(w * 0.5f, w * 0.29f), stroke, StrokeCap.Round)
        drawCircle(Color.White, radius = w * 0.08f, center = Offset(w * 0.5f, w * 0.51f))
        drawLine(Color.White, Offset(w * 0.38f, w * 0.83f), Offset(w * 0.62f, w * 0.83f), stroke, StrokeCap.Round)
    }
}

@Composable
fun Wordmark(size: TextUnit) {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = Color.White)) { append("Pin") }
            withStyle(SpanStyle(color = PinColors.Accent)) { append("TV") }
        },
        fontSize = size,
        fontWeight = FontWeight.Black,
    )
}

/** Small pill message at the bottom of the screen. */
@Composable
fun ToastHost(message: String?, id: Int, onDone: () -> Unit) {
    var last by remember { mutableStateOf("") }
    val shown = message ?: last
    LaunchedEffect(id) {
        if (message != null) {
            last = message
            delay(2600)
            onDone()
        }
    }
    Box(Modifier.fillMaxSize().padding(bottom = 44.dp), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(
            visible = message != null,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut()
        ) {
            Text(
                shown,
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(PinColors.Glass)
                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(50))
                    .padding(horizontal = 26.dp, vertical = 14.dp)
            )
        }
    }
}

/** Header used by the Downloads / Search / Settings screens. */
@Composable
fun ScreenTitle(title: String, subtitle: String? = null) {
    Column {
        Text(title, color = PinColors.TextPrimary, fontSize = 36.sp, fontWeight = FontWeight.Bold)
        if (subtitle != null) {
            Text(subtitle, color = PinColors.TextSecondary, fontSize = 17.sp)
        }
    }
}
