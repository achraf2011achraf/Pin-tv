package com.pintv.app.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pintv.app.AppController
import com.pintv.app.bridge.PinInfo
import com.pintv.app.ui.components.TvButton
import com.pintv.app.ui.components.qrBitmap
import com.pintv.app.ui.components.rememberAutoFocus
import com.pintv.app.ui.theme.PinColors
import com.pintv.app.webview.REFERER
import kotlinx.coroutines.launch

private enum class Dl { IDLE, LOADING, DONE }

/** Shown when a pin is clicked: big image, QR code for the phone, download button. */
@Composable
fun PinDetailScreen(pin: PinInfo, ctl: AppController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val first = rememberAutoFocus(pin)

    var url by remember(pin) { mutableStateOf(pin.imageUrl.ifBlank { pin.fallbackUrl }) }
    var dl by remember(pin) { mutableStateOf(Dl.IDLE) }
    val qr = remember(pin.pageUrl) { qrBitmap(pin.pageUrl).asImageBitmap() }
    val request = remember(url) {
        ImageRequest.Builder(context)
            .data(url)
            .addHeader("Referer", REFERER)
            .crossfade(true)
            .build()
    }

    BackHandler { ctl.closePin() }

    Box(Modifier.fillMaxSize().background(PinColors.Bg)) {
        // Blurred copy of the image as an ambient background (blur needs Android 12+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().blur(48.dp).graphicsLayer { alpha = 0.45f }
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.horizontalGradient(listOf(PinColors.Bg.copy(alpha = 0.35f), PinColors.Bg.copy(alpha = 0.96f)))
            )
        )

        Row(
            Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 36.dp),
            horizontalArrangement = Arrangement.spacedBy(48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                AsyncImage(
                    model = request,
                    contentDescription = pin.title,
                    contentScale = ContentScale.Fit,
                    onError = {
                        // The "originals" size doesn't exist for every pin: fall back to the page's image.
                        if (url != pin.fallbackUrl && pin.fallbackUrl.isNotBlank()) url = pin.fallbackUrl
                    },
                    modifier = Modifier.clip(RoundedCornerShape(24.dp))
                )
            }

            Column(Modifier.width(400.dp), verticalArrangement = Arrangement.Center) {
                Text("PIN", color = PinColors.Accent, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                Spacer(Modifier.height(6.dp))
                Text(
                    pin.title.ifBlank { "Untitled pin" },
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(20.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White)
                            .padding(12.dp)
                    ) {
                        Image(
                            qr,
                            contentDescription = "QR code",
                            filterQuality = FilterQuality.None,
                            modifier = Modifier.size(170.dp)
                        )
                    }
                    Spacer(Modifier.width(18.dp))
                    Column {
                        Icon(Icons.Rounded.QrCode2, null, tint = PinColors.Accent, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Scan with your phone camera to open this pin on your phone or any device",
                            color = PinColors.TextSecondary,
                            fontSize = 15.sp,
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TvButton(
                        text = when (dl) {
                            Dl.IDLE -> "Download to TV"
                            Dl.LOADING -> "Downloading…"
                            Dl.DONE -> "Saved to Pictures/PinTV"
                        },
                        icon = if (dl == Dl.DONE) Icons.Rounded.CheckCircle else Icons.Rounded.Download,
                        primary = true,
                        fill = true,
                        focusRequester = first,
                    ) {
                        if (dl == Dl.LOADING) return@TvButton
                        dl = Dl.LOADING
                        scope.launch {
                            val result = ctl.store.download(pin)
                            dl = if (result.isSuccess) Dl.DONE else Dl.IDLE
                            if (result.isSuccess) ctl.state.downloadsVersion++
                            ctl.toast(
                                if (result.isSuccess) "Saved to Pictures/PinTV"
                                else "Download failed: ${result.exceptionOrNull()?.message ?: "unknown error"}"
                            )
                        }
                    }
                    TvButton("Open pin page", Icons.Rounded.OpenInBrowser, fill = true) { ctl.openPinPage(pin) }
                    TvButton("Back", Icons.AutoMirrored.Rounded.ArrowBack, fill = true) { ctl.closePin() }
                }
            }
        }
    }
}
