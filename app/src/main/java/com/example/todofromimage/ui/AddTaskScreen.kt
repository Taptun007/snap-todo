@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.todofromimage.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.todofromimage.ai.TaskDraft
import com.example.todofromimage.theme.Palette
import java.io.File

@Composable
fun AddTaskScreen(vm: TodoViewModel, palette: Palette, onBack: () -> Unit) {
    val state = vm.addState
    val context = LocalContext.current
    var captureUri by remember { mutableStateOf<Uri?>(null) }

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(vm::analyzeUri)
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) captureUri?.let(vm::analyzeUri)
    }

    fun startCamera() {
        val dir = File(context.cacheDir, "captures").apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        captureUri = uri
        camera.launch(uri)
    }

    fun close() {
        vm.resetAdd()
        onBack()
    }

    BackHandler { close() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        TopBar(title = "New list from image", palette = palette, onBack = ::close)

        when {
            state.analyzing -> Analyzing(palette)
            state.drafts.isNotEmpty() -> DraftList(state.drafts, palette, vm, onSave = { vm.saveDrafts(onBack) })
            else -> PickPanel(
                palette = palette,
                error = state.error,
                onCamera = ::startCamera,
                onGallery = {
                    gallery.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onRetry = if (state.error != null) vm::retry else null
            )
        }
    }
}

@Composable
private fun Analyzing(palette: Palette) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 80.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        CircularProgressIndicator(color = palette.primary)
        Text(
            text = "Reading your image…",
            color = palette.onBg,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp
        )
        Text(
            text = "The AI is picking out the important tasks and dates.",
            color = palette.onBg.copy(alpha = 0.55f),
            fontSize = 12.sp
        )
    }
}

@Composable
private fun PickPanel(
    palette: Palette,
    error: String?,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onRetry: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(palette.surface)
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                Icons.Rounded.PhotoCamera,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = "What should I plan?",
                color = palette.onBg,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp
            )
            Text(
                text = "Snap a whiteboard, schedule, note, receipt or screenshot. I'll turn it into a to-do list with dates and reminders.",
                color = palette.onBg.copy(alpha = 0.55f),
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }

        ActionButton("Take a photo", Icons.Rounded.PhotoCamera, palette, onCamera)
        ActionButton("Choose from gallery", Icons.Rounded.PhotoLibrary, palette, onGallery)

        if (error != null) {
            Text(
                text = error,
                color = palette.tertiary,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
            if (onRetry != null) {
                ActionButton("Try again", Icons.Rounded.Refresh, palette, onRetry)
            }
        }
    }
}

@Composable
private fun ActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    palette: Palette,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.primary,
            contentColor = palette.onAccent
        )
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(text = label, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
}

@Composable
private fun DraftList(
    drafts: List<TaskDraft>,
    palette: Palette,
    vm: TodoViewModel,
    onSave: () -> Unit
) {
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = palette.onBg,
        unfocusedTextColor = palette.onBg,
        focusedBorderColor = palette.primary,
        unfocusedBorderColor = palette.surfaceAlt,
        cursorColor = palette.primary
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "${drafts.size} task${if (drafts.size == 1) "" else "s"} found — edit anything before saving. Tasks with a date or time get a notification.",
            color = palette.onBg.copy(alpha = 0.55f),
            fontSize = 12.sp
        )

        drafts.forEachIndexed { index, draft ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.surface)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draft.title,
                        onValueChange = { value -> vm.updateDraft(index) { it.copy(title = value) } },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 14.sp),
                        colors = fieldColors
                    )
                    IconButton(onClick = { vm.removeDraft(index) }) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Remove",
                            tint = palette.onBg.copy(alpha = 0.4f)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft.date.orEmpty(),
                        onValueChange = { value -> vm.updateDraft(index) { it.copy(date = value.ifBlank { null }) } },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        placeholder = { Text("Date (YYYY-MM-DD)", fontSize = 11.sp, color = palette.onBg.copy(alpha = 0.35f)) },
                        textStyle = TextStyle(fontSize = 13.sp),
                        colors = fieldColors
                    )
                    OutlinedTextField(
                        value = draft.time.orEmpty(),
                        onValueChange = { value -> vm.updateDraft(index) { it.copy(time = value.ifBlank { null }) } },
                        modifier = Modifier.width(96.dp),
                        singleLine = true,
                        placeholder = { Text("HH:mm", fontSize = 11.sp, color = palette.onBg.copy(alpha = 0.35f)) },
                        textStyle = TextStyle(fontSize = 13.sp),
                        colors = fieldColors
                    )
                }
            }
        }

        Button(
            onClick = onSave,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(top = 4.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.primary,
                contentColor = palette.onAccent
            )
        ) {
            Text(
                text = "Save ${drafts.size} task${if (drafts.size == 1) "" else "s"}",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }

        Spacer(Modifier.height(16.dp))
    }
}