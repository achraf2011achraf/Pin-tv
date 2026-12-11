package com.pintv.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pintv.app.AppController
import com.pintv.app.ui.components.ScreenTitle
import com.pintv.app.ui.theme.PinColors

@Composable
fun SettingsScreen(ctl: AppController) {
    val state = ctl.state
    var confirmSignOut by remember { mutableStateOf(false) }
    BackHandler { ctl.goHome() }

    Column(
        Modifier
            .fillMaxSize()
            .background(PinColors.Bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 56.dp, vertical = 40.dp)
    ) {
        ScreenTitle("Settings")
        Spacer(Modifier.height(24.dp))
        Column(Modifier.fillMaxWidth(0.75f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingRow(Icons.Rounded.DarkMode, "Dark mode", "Darkens Pinterest and the app", if (state.darkMode) "On" else "Off") {
                ctl.toggleDark()
            }
            SettingRow(Icons.Rounded.Mouse, "Cursor mode", "Arrows move a pointer — best for login and menus", if (state.cursorMode) "On" else "Off") {
                ctl.toggleCursor()
            }
            SettingRow(Icons.Rounded.Timer, "Slideshow speed", "Time each image stays on screen", "${state.slideshowSeconds} s") {
                ctl.cycleSlideshow()
            }
            SettingRow(Icons.Rounded.Refresh, "Reload Pinterest", "Use this if the page looks stuck", "") {
                ctl.reload()
            }
            SettingRow(
                Icons.AutoMirrored.Rounded.Logout,
                if (confirmSignOut) "Press OK again to sign out" else "Sign out & clear data",
                "Removes your login, cookies and cache",
                ""
            ) {
                if (confirmSignOut) {
                    confirmSignOut = false
                    ctl.clearLogin()
                } else confirmSignOut = true
            }
        }
        Spacer(Modifier.height(30.dp))
        Text("Remote tips", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        listOf(
            "Arrows: move between pins · OK: open a pin",
            "Left at the first column: open the side menu",
            "Hold OK or press Menu: quick menu (cursor, dark mode, reload)",
            "Back: previous page · press twice on the first page to exit",
            "Channel +/−: scroll the page fast",
        ).forEach { Text("•  $it", color = PinColors.TextSecondary, fontSize = 16.sp) }
    }
}

@Composable
private fun SettingRow(icon: ImageVector, title: String, subtitle: String, value: String, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.02f else 1f, label = "row")
    Row(
        Modifier
            .fillMaxWidth()
            .scale(scale)
            .onFocusChanged { focused = it.isFocused }
            .clip(RoundedCornerShape(18.dp))
            .background(if (focused) PinColors.SurfaceHi else PinColors.Surface)
            .border(
                2.dp,
                if (focused) PinColors.Accent else Color.Transparent,
                RoundedCornerShape(18.dp)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 22.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (focused) PinColors.Accent else PinColors.TextSecondary, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = PinColors.TextSecondary, fontSize = 15.sp)
        }
        if (value.isNotEmpty()) {
            Text(
                value,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (value == "On" || focused) PinColors.Accent else PinColors.SurfaceHi)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }
    }
}
