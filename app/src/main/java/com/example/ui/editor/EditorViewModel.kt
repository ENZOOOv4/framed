package com.example.ui.editor

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AspectRatioOption
import com.example.data.BorderStyle
import com.example.data.DateStampStyle
import com.example.data.EditRecipe
import com.example.data.FilmLook
import com.example.data.LightLeakStyle
import com.example.data.PhotoRecord
import com.example.data.PhotoRepository
import com.example.data.SplitTonePreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class EditorTab(val label: String) {
    LOOKS("Looks"),
    COLOR("Light & Color"),
    FX("Analog FX"),
    FINISH("Finish")
}

data class EditorUiState(
    val photo: PhotoRecord? = null,
    val draftRecipe: EditRecipe = EditRecipe(),
    val activeTab: EditorTab = EditorTab.LOOKS,
    val isLoading: Boolean = true,
    val isWorking: Boolean = false,
    val isComparingOriginal: Boolean = false,
    val feedbackMessage: String? = null,
    val hasUnsavedChanges: Boolean = false
)

class EditorViewModel(
    private val repository: PhotoRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    fun loadPhoto(photoId: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val record = repository.getPhoto(photoId)
            _uiState.update {
                it.copy(
                    photo = record,
                    draftRecipe = record?.recipe ?: EditRecipe(),
                    isLoading = false,
                    hasUnsavedChanges = false
                )
            }
        }
    }

    fun setTab(tab: EditorTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun setComparingOriginal(comparing: Boolean) {
        _uiState.update { it.copy(isComparingOriginal = comparing) }
    }

    fun updateRecipe(transform: (EditRecipe) -> EditRecipe) {
        _uiState.update { state ->
            val updated = transform(state.draftRecipe)
            state.copy(
                draftRecipe = updated,
                hasUnsavedChanges = updated != state.photo?.recipe
            )
        }
    }

    fun selectLook(look: FilmLook) = updateRecipe { it.copy(filmLook = look, lookIntensity = 1.0f) }
    fun setLookIntensity(v: Float) = updateRecipe { it.copy(lookIntensity = v) }
    fun setExposure(v: Float) = updateRecipe { it.copy(exposure = v) }
    fun setContrast(v: Float) = updateRecipe { it.copy(contrast = v) }
    fun setHighlights(v: Float) = updateRecipe { it.copy(highlights = v) }
    fun setShadows(v: Float) = updateRecipe { it.copy(shadows = v) }
    fun setFade(v: Float) = updateRecipe { it.copy(fade = v) }
    fun setSaturation(v: Float) = updateRecipe { it.copy(saturation = v) }
    fun setWarmth(v: Float) = updateRecipe { it.copy(warmth = v) }
    fun setTint(v: Float) = updateRecipe { it.copy(tint = v) }
    fun setSplitTone(preset: SplitTonePreset) = updateRecipe { it.copy(splitTonePreset = preset) }
    fun setSplitToneStrength(v: Float) = updateRecipe { it.copy(splitToneStrength = v) }
    fun setGrain(v: Float) = updateRecipe { it.copy(grain = v) }
    fun setHalation(v: Float) = updateRecipe { it.copy(halation = v) }
    fun setGlow(v: Float) = updateRecipe { it.copy(glow = v) }
    fun setVignette(v: Float) = updateRecipe { it.copy(vignette = v) }
    fun setDustScratches(v: Float) = updateRecipe { it.copy(dustScratches = v) }
    fun setLightLeak(style: LightLeakStyle) = updateRecipe { it.copy(lightLeakStyle = style) }
    fun setBorder(style: BorderStyle) = updateRecipe { it.copy(borderStyle = style) }
    fun setDateStamp(style: DateStampStyle) = updateRecipe { it.copy(dateStampStyle = style) }
    fun setCropAspect(aspect: AspectRatioOption) = updateRecipe { it.copy(cropAspect = aspect) }
    fun setSpecsCaption(caption: String) = updateRecipe { it.copy(specsCaption = caption.take(36)) }

    fun resetEdits() {
        updateRecipe {
            EditRecipe(cropAspect = it.cropAspect)
        }
        _uiState.update { it.copy(feedbackMessage = "Reset to original") }
    }

    fun toggleFavorite() {
        val current = _uiState.value.photo ?: return
        val updated = current.copy(isFavorite = !current.isFavorite)
        viewModelScope.launch {
            repository.updatePhoto(updated)
            _uiState.update { it.copy(photo = updated) }
        }
    }

    fun saveEdits() {
        val current = _uiState.value.photo ?: return
        val recipe = _uiState.value.draftRecipe
        val updated = current.copy(recipe = recipe)
        viewModelScope.launch {
            repository.updatePhoto(updated)
            _uiState.update {
                it.copy(
                    photo = updated,
                    hasUnsavedChanges = false,
                    feedbackMessage = "Saved non-destructively"
                )
            }
        }
    }

    fun exportToGallery() {
        val current = _uiState.value.photo ?: return
        val recipe = _uiState.value.draftRecipe
        viewModelScope.launch {
            _uiState.update { it.copy(isWorking = true) }
            // Also persist recipe automatically on export
            val updated = current.copy(recipe = recipe)
            repository.updatePhoto(updated)

            val res = repository.exportToGallery(updated, recipe)
            res.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            photo = updated,
                            isWorking = false,
                            hasUnsavedChanges = false,
                            feedbackMessage = "Exported to Pictures/Framed"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isWorking = false,
                            feedbackMessage = err.localizedMessage ?: "Export failed"
                        )
                    }
                }
            )
        }
    }

    fun sharePhoto(context: Context) {
        val current = _uiState.value.photo ?: return
        val recipe = _uiState.value.draftRecipe
        viewModelScope.launch {
            _uiState.update { it.copy(isWorking = true) }
            val res = repository.prepareShareUri(current, recipe)
            _uiState.update { it.copy(isWorking = false) }
            res.fold(
                onSuccess = { uri ->
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/jpeg"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share Framed photo"))
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(feedbackMessage = err.localizedMessage ?: "Share failed")
                    }
                }
            )
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }
}
