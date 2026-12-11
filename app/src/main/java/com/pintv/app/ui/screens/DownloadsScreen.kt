package com.pintv.app.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.pintv.app.AppController
import com.pintv.app.ViewerState
import com.pintv.app.ui.components.ScreenTitle
import com.pintv.app.ui.components.TvButton
import com.pintv.app.ui.theme.PinColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DownloadsScreen(ctl: AppController) {
    var items by remember { mutableStateOf<List<Uri>?>(null) }
    LaunchedEffect(ctl.state.downloadsVersion) { items = ctl.store.list() }
    BackHandler { ctl.goHome() }

    val list = items
    Column(Modifier.fillMaxSize().background(PinColors.Bg).padding(start = 40.dp, top = 36.dp, end = 40.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.weight(1f)) {
                ScreenTitle("Downloads", list?.let { "${it.size} saved pins · Pictures/PinTV" })
            }
            if (!list.isNullOrEmpty()) {
                TvButton("Slideshow", Icons.Rounded.Slideshow, primary = true) {
                    ctl.openViewer(list, 0, play = true)
                }
            }
        }
        Spacer(Modifier.height(24.dp))

        when {
            list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PinColors.Accent)
            }

            list.isEmpty() -> Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.PhotoLibrary, null, tint = PinColors.TextSecondary, modifier = Modifier.size(64.dp))
                Spacer(Modifier.height(16.dp))
                Text("No downloads yet", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("Open a pin and choose “Download to TV”.", color = PinColors.TextSecondary, fontSize = 17.sp)
                Spacer(Modifier.height(24.dp))
                TvButton("Browse pins", Icons.Rounded.Home, primary = true) { ctl.goHome() }
            }

            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(190.dp),
                contentPadding = PaddingValues(8.dp, 8.dp, 8.dp, 40.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                itemsIndexed(list) { i, uri ->
                    ImageCard(uri) { ctl.openViewer(list, i, play = false) }
                }
            }
        }
    }
}

@Composable
private fun ImageCard(uri: Uri, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.06f else 1f, label = "card")
    Box(
        Modifier
            .aspectRatio(0.75f)
            .scale(scale)
            .onFocusChanged { focused = it.isFocused }
            .clip(RoundedCornerShape(18.dp))
            .border(
                if (focused) 3.dp else 1.dp,
                if (focused) PinColors.Accent else Color.White.copy(alpha = 0.06f),
                RoundedCornerShape(18.dp)
            )
            .background(PinColors.Surface)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        AsyncImage(model = uri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
    }
}

/** Full-screen viewer + slideshow for downloaded images. */
@Composable
fun ImageViewer(v: ViewerState, ctl: AppController) {
    val scope = rememberCoroutineScope()
    var list by remember(v) { mutableStateOf(v.items) }
    var index by remember(v) { mutableIntStateOf(v.start.coerceIn(0, (v.items.size - 1).coerceAtLeast(0))) }
    var playing by remember(v) { mutableStateOf(v.play) }
    var barVisible by remember { mutableStateOf(true) }
    var interaction by remember { mutableIntStateOf(0) }
    val first = com.pintv.app.ui.components.rememberAutoFocus(v)

    BackHandler { ctl.closeViewer() }

    if (list.isEmpty()) {
        LaunchedEffect(Unit) { ctl.closeViewer() }
        return
    }

    LaunchedEffect(index, playing, list.size, ctl.state.slideshowSeconds) {
        if (playing && list.size > 1) {
            delay(ctl.state.slideshowSeconds * 1000L)
            index = (index + 1) % list.size
        }
    }
    LaunchedEffect(interaction, playing) {
        barVisible = true
        if (playing) {
            delay(3500)
            barVisible = false
        }
    }
    val barAlpha by animateFloatAsState(if (barVisible) 1f else 0f, label = "bar")

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val wasHidden = !barVisible
                interaction++
                wasHidden // first key press only wakes the control bar
            }
    ) {
        Crossfade(targetState = list[index.coerceIn(0, list.size - 1)], label = "img") { uri ->
            AsyncImage(model = uri, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
        }

        Text(
            "${index + 1} / ${list.size}",
            color = Color.White,
            fontSize = 16.sp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(28.dp)
                .graphicsLayer { alpha = barAlpha }
                .clip(RoundedCornerShape(50))
                .background(PinColors.Glass)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )

        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp)
                .graphicsLayer { alpha = barAlpha }
                .clip(RoundedCornerShape(24.dp))
                .background(PinColors.Glass)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TvButton("Prev", Icons.Rounded.ChevronLeft) {
                index = (index - 1 + list.size) % list.size
            }
            TvButton(
                if (playing) "Pause" else "Play",
                if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                primary = true,
                focusRequester = first
            ) { playing = !playing }
            TvButton("Next", Icons.Rounded.ChevronRight) {
                index = (index + 1) % list.size
            }
            TvButton("Delete", Icons.Rounded.Delete) {
                val target = list[index]
                scope.launch {
                    if (ctl.store.delete(target)) {
                        list = list - target
                        index = index.coerceAtMost((list.size - 1).coerceAtLeast(0))
                        ctl.state.downloadsVersion++
                        ctl.toast("Deleted")
                    } else ctl.toast("Couldn't delete this image")
                }
            }
            TvButton("Close", Icons.AutoMirrored.Rounded.ArrowBack) { ctl.closeViewer() }
        }
    }
}
