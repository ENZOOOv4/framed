package com.example.ui.library

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BorderStyle
import com.example.data.PhotoRecord
import com.example.data.PhotoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LibraryFilter(val label: String) {
    ALL("All"),
    FAVORITES("Favorites"),
    RAW("RAW"),
    EDITED("Edited"),
    SPECS("Specs")
}

data class LibraryUiState(
    val photos: List<PhotoRecord> = emptyList(),
    val activeFilter: LibraryFilter = LibraryFilter.ALL,
    val totalCount: Int = 0
)

class LibraryViewModel(
    private val repository: PhotoRepository
) : ViewModel() {

    private val activeFilter = MutableStateFlow(LibraryFilter.ALL)

    val uiState: StateFlow<LibraryUiState> = combine(
        repository.photos,
        activeFilter
    ) { allPhotos, filter ->
        val filtered = when (filter) {
            LibraryFilter.ALL -> allPhotos
            LibraryFilter.FAVORITES -> allPhotos.filter { it.isFavorite }
            LibraryFilter.RAW -> allPhotos.filter { it.isRaw }
            LibraryFilter.EDITED -> allPhotos.filter { it.hasEdits }
            LibraryFilter.SPECS -> allPhotos.filter { it.recipe.borderStyle == BorderStyle.SPECS }
        }
        LibraryUiState(
            photos = filtered,
            activeFilter = filter,
            totalCount = allPhotos.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LibraryUiState())

    fun setFilter(filter: LibraryFilter) {
        activeFilter.value = filter
    }

    fun importPhoto(uri: Uri, onImported: (Long) -> Unit) {
        viewModelScope.launch {
            val id = repository.importFromUri(uri)
            if (id != null) {
                onImported(id)
            }
        }
    }

    fun toggleFavorite(record: PhotoRecord) {
        viewModelScope.launch {
            repository.updatePhoto(record.copy(isFavorite = !record.isFavorite))
        }
    }

    fun deletePhoto(record: PhotoRecord) {
        viewModelScope.launch {
            repository.deletePhoto(record)
        }
    }
}
