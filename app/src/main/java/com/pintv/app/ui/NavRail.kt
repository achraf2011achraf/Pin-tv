package com.pintv.app.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pintv.app.Screen
import com.pintv.app.ui.components.AppLogo
import com.pintv.app.ui.components.Wordmark
import com.pintv.app.ui.theme.PinColors

val RAIL_COLLAPSED = 84.dp
private val RAIL_EXPANDED = 250.dp

private data class RailEntry(val screen: Screen, val icon: ImageVector, val label: String)

private val ENTRIES = listOf(
    RailEntry(Screen.HOME, Icons.Rounded.Home, "Home"),
    RailEntry(Screen.SEARCH, Icons.Rounded.Search, "Search"),
    RailEntry(Screen.DOWNLOADS, Icons.Rounded.Download, "Downloads"),
    RailEntry(Screen.SETTINGS, Icons.Rounded.Settings, "Settings"),
)

/** Side menu: collapsed icons, expands with labels when the remote moves onto it. */
@Composable
fun NavRail(
    current: Screen,
    suppressExpand: Boolean,
    requesters: Map<Screen, FocusRequester>,
    onSelect: (Screen) -> Unit,
    onRight: () -> Boolean,
    modifier: Modifier = Modifier,
) {
    var hasFocus by remember { mutableStateOf(false) }
    val expanded = hasFocus && !suppressExpand
    val width by animateDpAsState(if (expanded) RAIL_EXPANDED else RAIL_COLLAPSED, label = "rail")

    Column(
        modifier
            .fillMaxHeight()
            .width(width)
            .then(if (expanded) Modifier.shadow(24.dp) else Modifier)
            .background(if (expanded) PinColors.Glass else PinColors.Bg)
            .onFocusChanged { hasFocus = it.hasFocus }
            .onPreviewKeyEvent { e ->
                if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionRight) onRight() else false
            }
            .padding(vertical = 28.dp, horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(56.dp)) {
            Box(Modifier.width(56.dp), contentAlignment = Alignment.Center) { AppLogo(44.dp) }
            if (expanded) {
                Spacer(Modifier.width(10.dp))
                Wordmark(26.sp)
            }
        }
        Spacer(Modifier.height(26.dp))
        ENTRIES.forEach { entry ->
            RailItem(
                icon = entry.icon,
                label = entry.label,
                selected = entry.screen == current,
                expanded = expanded,
                requester = requesters.getValue(entry.screen),
                onClick = { onSelect(entry.screen) },
            )
        }
        Spacer(Modifier.weight(1f))
        if (expanded) {
            Text(
                "Hold OK for the quick menu",
                color = PinColors.TextSecondary,
                fontSize = 13.sp,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
    }
}

@Composable
private fun RailItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    expanded: Boolean,
    requester: FocusRequester,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val active = focused && expanded
    val bg = when {
        active -> PinColors.Accent
        selected -> PinColors.SurfaceHi
        else -> Color.Transparent
    }
    val tint = when {
        active -> Color.White
        selected -> PinColors.Accent
        else -> PinColors.TextSecondary
    }
    Row(
        Modifier
            .height(56.dp)
            .fillMaxWidth()
            .focusRequester(requester)
            .onFocusChanged { focused = it.isFocused }
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(26.dp))
        if (expanded) {
            Spacer(Modifier.width(16.dp))
            Text(
                label,
                color = if (active) Color.White else PinColors.TextPrimary,
                fontSize = 18.sp,
                fontWeight = if (selected || active) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}
