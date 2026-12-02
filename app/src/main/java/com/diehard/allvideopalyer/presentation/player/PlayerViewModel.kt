package com.diehard.allvideopalyer.presentation.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.diehard.allvideopalyer.domain.usecase.SavePlaybackProgressUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

@HiltViewModel
class PlayerViewModel @Inject constructor(private val savePlaybackProgress: SavePlaybackProgressUseCase) : ViewModel() {
    fun saveProgress(id: Long, positionMs: Long) {
        viewModelScope.launch { savePlaybackProgress(id, positionMs) }
    }
}
