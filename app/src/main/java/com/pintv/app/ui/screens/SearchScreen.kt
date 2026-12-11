package com.pintv.app.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pintv.app.AppController
import com.pintv.app.ui.components.ScreenTitle
import com.pintv.app.ui.components.TvButton
import com.pintv.app.ui.components.rememberAutoFocus
import com.pintv.app.ui.theme.PinColors

private val SUGGESTIONS = listOf(
    "Living room ideas", "Moroccan interior", "4K wallpapers", "Easy recipes",
    "Outfit ideas", "Tattoo designs", "Garden design", "Travel photography",
    "Kitchen design", "Nail art", "Drawing ideas", "Cars",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(ctl: AppController) {
    var query by remember { mutableStateOf("") }
    val fieldFocus = rememberAutoFocus()

    val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val text = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!text.isNullOrBlank()) {
            query = text
            ctl.search(text)
        }
    }

    BackHandler { ctl.goHome() }

    Column(Modifier.fillMaxSize().background(PinColors.Bg).padding(horizontal = 56.dp, vertical = 40.dp)) {
        ScreenTitle("Search", "Type with the TV keyboard or use your remote's mic")
        Spacer(Modifier.height(26.dp))

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search for ideas…", color = PinColors.TextSecondary, fontSize = 20.sp) },
                singleLine = true,
                textStyle = TextStyle(fontSize = 20.sp, color = Color.White),
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = PinColors.TextSecondary) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { ctl.search(query) }),
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PinColors.Accent,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                    focusedContainerColor = PinColors.Surface,
                    unfocusedContainerColor = PinColors.Surface,
                    cursorColor = PinColors.Accent,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                ),
                modifier = Modifier.weight(1f).focusRequester(fieldFocus),
            )
            TvButton("Voice", Icons.Rounded.Mic) {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_PROMPT, "Search pins")
                try {
                    voice.launch(intent)
                } catch (e: ActivityNotFoundException) {
                    ctl.toast("Voice search isn't available on this TV")
                }
            }
            TvButton("Search", Icons.Rounded.Search, primary = true) { ctl.search(query) }
        }

        Spacer(Modifier.height(34.dp))
        Text("Popular ideas", color = PinColors.TextSecondary, fontSize = 18.sp)
        Spacer(Modifier.height(14.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SUGGESTIONS.forEach { s -> TvButton(s, null) { ctl.search(s) } }
        }
    }
}
