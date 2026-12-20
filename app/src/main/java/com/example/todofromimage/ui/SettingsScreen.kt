@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.todofromimage.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.todofromimage.ai.ORModel
import com.example.todofromimage.theme.Palette
import com.example.todofromimage.theme.Palettes
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(vm: TodoViewModel, palette: Palette, onBack: () -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var key by remember(settings.apiKey) { mutableStateOf(settings.apiKey) }
    var models by remember { mutableStateOf<List<ORModel>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    BackHandler { onBack() }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = palette.onBg,
        unfocusedTextColor = palette.onBg,
        focusedBorderColor = palette.primary,
        unfocusedBorderColor = palette.surfaceAlt,
        cursorColor = palette.primary
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TopBar(title = "Settings", palette = palette, onBack = onBack)

        SectionLabel("OpenRouter API key", palette)
        OutlinedTextField(
            value = key,
            onValueChange = { key = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("sk-or-v1-…", color = palette.onBg.copy(alpha = 0.35f)) },
            visualTransformation = PasswordVisualTransformation(),
            colors = fieldColors
        )
        Button(
            onClick = { vm.setApiKey(key) },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.primary,
                contentColor = palette.onAccent
            )
        ) {
            Text("Save key", fontWeight = FontWeight.SemiBold)
        }
        Text(
            text = "Free key at openrouter.ai/keys — no card needed.",
            color = palette.onBg.copy(alpha = 0.5f),
            fontSize = 11.sp
        )

        Spacer(Modifier.height(8.dp))
        SectionLabel("Model", palette)
        Text(
            text = "Only free, vision-capable models are listed. Free models change and are rate-limited often — Snap Todo falls back to the free router automatically.",
            color = palette.onBg.copy(alpha = 0.5f),
            fontSize = 11.sp
        )
        OutlinedButton(
            onClick = {
                scope.launch {
                    loading = true
                    error = null
                    runCatching { vm.loadFreeModels() }
                        .onSuccess { models = it }
                        .onFailure { error = it.message ?: "Could not load models" }
                    loading = false
                }
            },
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(
                text = if (loading) "Loading…" else "Load free models",
                color = palette.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
        if (loading) {
            CircularProgressIndicator(
                color = palette.primary,
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp
            )
        }

        models.forEach { model ->
            ModelRow(
                model = model,
                selected = settings.model == model.id,
                palette = palette,
                onClick = { vm.setModel(model.id) }
            )
        }

        if (error != null) {
            Text(text = error!!, color = palette.tertiary, fontSize = 12.sp)
        }

        Spacer(Modifier.height(8.dp))
        SectionLabel("Theme", palette)
        Text(
            text = "Applies to the app and the widgets.",
            color = palette.onBg.copy(alpha = 0.5f),
            fontSize = 11.sp
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Palettes.all.forEach { item ->
                ThemeSwatch(
                    item = item,
                    selected = item.id == settings.themeId,
                    onClick = { vm.setTheme(item.id) }
                )
            }
        }

        Text(
            text = "Current model: ${settings.model}",
            color = palette.onBg.copy(alpha = 0.4f),
            fontSize = 10.sp,
            modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
        )
    }
}

@Composable
private fun ModelRow(
    model: ORModel,
    selected: Boolean,
    palette: Palette,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) palette.surfaceAlt else palette.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .border(2.dp, if (selected) palette.primary else palette.onBg.copy(alpha = 0.25f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = model.name.ifBlank { model.id },
                color = palette.onBg,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
            Text(
                text = model.id,
                color = palette.onBg.copy(alpha = 0.45f),
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun ThemeSwatch(item: Palette, selected: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(58.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(item.bg)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) item.primary else item.onBg.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(14.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                listOf(item.primary, item.secondary, item.tertiary).forEach { color ->
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                }
            }
        }
        Text(
            text = item.name,
            color = if (selected) item.onBg else item.onBg.copy(alpha = 0.5f),
            fontSize = 9.sp,
            maxLines = 1
        )
    }
}