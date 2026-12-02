package com.diehard.allvideopalyer.presentation.folders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.diehard.allvideopalyer.domain.model.VideoFolder
import com.diehard.allvideopalyer.domain.usecase.GetVideoFoldersUseCase
import com.diehard.allvideopalyer.domain.usecase.RefreshLibraryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class FoldersViewModel @Inject constructor(
    private val refreshLibrary: RefreshLibraryUseCase,
    private val getVideoFolders: GetVideoFoldersUseCase
) : ViewModel() {
    private val _folders = MutableStateFlow<List<VideoFolder>>(emptyList())
    val folders: StateFlow<List<VideoFolder>> = _folders

    fun refresh() = viewModelScope.launch {
        refreshLibrary()
        _folders.value = getVideoFolders()
    }
}
