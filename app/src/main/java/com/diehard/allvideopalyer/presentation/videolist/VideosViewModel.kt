package com.diehard.allvideopalyer.presentation.videolist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.diehard.allvideopalyer.domain.model.VideoItem
import com.diehard.allvideopalyer.domain.usecase.DeleteVideoUseCase
import com.diehard.allvideopalyer.domain.usecase.GetVideosByFolderUseCase
import com.diehard.allvideopalyer.domain.usecase.MarkFolderSeenUseCase
import com.diehard.allvideopalyer.domain.usecase.RefreshLibraryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class VideosViewModel @Inject constructor(
    private val refreshLibrary: RefreshLibraryUseCase,
    private val getVideos: GetVideosByFolderUseCase,
    private val markFolderSeen: MarkFolderSeenUseCase,
    private val deleteVideo: DeleteVideoUseCase
) : ViewModel() {
    private val _videos = MutableStateFlow<List<VideoItem>>(emptyList())
    val videos: StateFlow<List<VideoItem>> = _videos
    private var currentFolder: String? = null

    fun load(folderId: String? = currentFolder) {
        currentFolder = folderId
        viewModelScope.launch {
            refreshLibrary()
            if (folderId != null) markFolderSeen(folderId)
            _videos.value = getVideos(folderId)
        }
    }

    fun deleteRecord(id: Long) = viewModelScope.launch {
        deleteVideo(id)
        load(currentFolder)
    }
}
