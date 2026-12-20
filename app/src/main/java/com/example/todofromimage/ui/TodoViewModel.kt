package com.example.todofromimage.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.todofromimage.TodoApp
import com.example.todofromimage.ai.OpenRouter
import com.example.todofromimage.ai.ORModel
import com.example.todofromimage.ai.TaskDraft
import com.example.todofromimage.data.Settings
import com.example.todofromimage.data.TodoEntity
import com.example.todofromimage.update.UpdateChecker
import com.example.todofromimage.update.UpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

data class AddUiState(
    val drafts: List<TaskDraft> = emptyList(),
    val analyzing: Boolean = false,
    val error: String? = null
)

class TodoViewModel(app: Application) : AndroidViewModel(app) {
    private val todoApp = app as TodoApp
    private val repo = todoApp.repo
    private val settingsRepo = todoApp.settings

    val tasks = repo.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val settings = settingsRepo.flow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Settings())

    var addState by mutableStateOf(AddUiState())
        private set

    var update by mutableStateOf<UpdateInfo?>(null)
        private set

    private var lastUri: Uri? = null

    init {
        viewModelScope.launch { update = UpdateChecker.check(getApplication<Application>()) }
    }

    fun analyzeUri(uri: Uri) {
        val context = getApplication<Application>()
        lastUri = uri
        viewModelScope.launch {
            addState = AddUiState(analyzing = true)
            runCatching {
                val bitmap = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                        ?: error("Could not read that image.")
                }
                val base64 = withContext(Dispatchers.Default) { bitmap.toBase64Jpeg() }
                val current = settingsRepo.current()
                if (current.apiKey.isBlank()) {
                    error("Add your OpenRouter API key in Settings first.")
                }
                OpenRouter(current.apiKey).extractWithFallback(base64, current.model) to current.model
            }.onSuccess { (result, preferredModel) ->
                // Remember the model that actually worked, so a retired model self-heals.
                if (result.model != preferredModel) settingsRepo.setModel(result.model)
                addState = if (result.drafts.isEmpty()) {
                    AddUiState(error = "No actionable tasks found in that image.")
                } else {
                    AddUiState(drafts = result.drafts)
                }
            }.onFailure { e ->
                addState = AddUiState(error = e.message ?: "Something went wrong.")
            }
        }
    }

    fun updateDraft(index: Int, transform: (TaskDraft) -> TaskDraft) {
        addState = addState.copy(
            drafts = addState.drafts.mapIndexed { i, draft -> if (i == index) transform(draft) else draft }
        )
    }

    fun removeDraft(index: Int) {
        addState = addState.copy(drafts = addState.drafts.filterIndexed { i, _ -> i != index })
    }

    fun saveDrafts(onSaved: () -> Unit = {}) {
        val drafts = addState.drafts
        if (drafts.isEmpty()) return
        viewModelScope.launch {
            repo.insert(drafts)
            lastUri = null
            addState = AddUiState()
            onSaved()
        }
    }

    fun resetAdd() {
        lastUri = null
        addState = AddUiState()
    }

    /** Re-runs the last picked image after a provider/rate-limit failure. */
    fun retry() {
        lastUri?.let(::analyzeUri)
    }

    fun toggle(task: TodoEntity) = viewModelScope.launch { repo.toggle(task) }

    fun delete(task: TodoEntity) = viewModelScope.launch { repo.delete(task) }

    fun setApiKey(key: String) = viewModelScope.launch { settingsRepo.setApiKey(key) }

    fun setModel(model: String) = viewModelScope.launch { settingsRepo.setModel(model) }

    fun setTheme(id: String) = viewModelScope.launch {
        settingsRepo.setTheme(id)
        repo.refreshWidgets()
    }

    suspend fun loadFreeModels(): List<ORModel> {
        val current = settingsRepo.current()
        require(current.apiKey.isNotBlank()) { "Save your API key first." }
        return OpenRouter(current.apiKey).freeVisionModels()
    }
}

private fun Bitmap.toBase64Jpeg(maxDim: Int = 1024): String {
    val largest = max(width, height)
    val scaled = if (largest > maxDim) {
        Bitmap.createScaledBitmap(this, width * maxDim / largest, height * maxDim / largest, true)
    } else {
        this
    }
    val out = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, 80, out)
    return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}