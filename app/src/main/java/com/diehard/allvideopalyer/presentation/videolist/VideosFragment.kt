package com.diehard.allvideopalyer.presentation.videolist

import android.os.Bundle
import android.content.ContentUris
import android.os.Build
import android.provider.MediaStore
import android.view.View
import android.widget.PopupMenu
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.diehard.allvideopalyer.R
import com.diehard.allvideopalyer.databinding.FragmentVideosBinding
import com.diehard.allvideopalyer.domain.model.VideoItem
import com.diehard.allvideopalyer.util.VideoPermissionAccess
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class VideosFragment : Fragment(R.layout.fragment_videos) {
    private val viewModel: VideosViewModel by viewModels()
    private var _binding: FragmentVideosBinding? = null
    private val binding get() = _binding!!
    private var allVideos: List<VideoItem> = emptyList()
    private var pendingDelete: VideoItem? = null
    private var permissionRequestInFlight = false
    private var hasRequestedAccess = false
    private var query = ""
    private var sortBy = Sort.NAME
    private val adapter = VideosAdapter(::playVideo) { video -> confirmDelete(video) }
    private val deleteRequest = registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        val video = pendingDelete
        if (result.resultCode == android.app.Activity.RESULT_OK && video != null) {
            viewModel.deleteRecord(video.id)
            _binding?.let { com.google.android.material.snackbar.Snackbar.make(it.root, R.string.video_deleted, com.google.android.material.snackbar.Snackbar.LENGTH_SHORT).show() }
        }
        pendingDelete = null
    }
    private val videoPermission = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        permissionRequestInFlight = false
        if (VideoPermissionAccess.hasAnyVideoAccess(requireContext())) viewModel.load(null)
        else VideoPermissionAccess.showAccessRequired(this, ::requestVideoAccess)
    }
    private enum class Sort { NAME, SIZE, DATE, DURATION }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _binding = FragmentVideosBinding.bind(view)
        binding.videoList.layoutManager = LinearLayoutManager(requireContext())
        binding.videoList.adapter = adapter
        binding.searchVideos.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?) = true
            override fun onQueryTextChange(newText: String?): Boolean {
                query = newText.orEmpty()
                render()
                return true
            }
        })
        binding.sortButton.setOnClickListener { showSortMenu() }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.videos.collect { allVideos = it; render() }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) loadLibrary()
    }

    private fun loadLibrary() {
        if (VideoPermissionAccess.hasAnyVideoAccess(requireContext())) {
            viewModel.load(null)
        } else if (!permissionRequestInFlight && !hasRequestedAccess) {
            permissionRequestInFlight = true
            requestVideoAccess()
        }
    }

    private fun requestVideoAccess() {
        permissionRequestInFlight = true
        hasRequestedAccess = true
        videoPermission.launch(VideoPermissionAccess.permissionsToRequest())
    }

    private fun render() {
        val filtered = allVideos.filter { it.title.contains(query, ignoreCase = true) }
        val sorted = when (sortBy) {
            Sort.NAME -> filtered.sortedBy { it.title.lowercase() }
            Sort.SIZE -> filtered.sortedByDescending { it.sizeBytes }
            Sort.DATE -> filtered.sortedByDescending { it.dateAddedSeconds }
            Sort.DURATION -> filtered.sortedByDescending { it.durationMs }
        }
        adapter.submitList(sorted)
        binding.emptyMessage.visibility = if (sorted.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showSortMenu() {
        PopupMenu(requireContext(), binding.sortButton).apply {
            menu.add(R.string.sort_name).setOnMenuItemClickListener { sortBy = Sort.NAME; render(); true }
            menu.add(R.string.sort_size).setOnMenuItemClickListener { sortBy = Sort.SIZE; render(); true }
            menu.add(R.string.sort_date).setOnMenuItemClickListener { sortBy = Sort.DATE; render(); true }
            menu.add(R.string.sort_duration).setOnMenuItemClickListener { sortBy = Sort.DURATION; render(); true }
            show()
        }
    }

    private fun playVideo(video: VideoItem) = launchVideo(video, requireContext())

    private fun confirmDelete(video: VideoItem) {
        com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setMessage(R.string.confirm_delete_video)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ -> deleteVideo(video) }.show()
    }

    private fun deleteVideo(video: VideoItem) {
        val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, video.id)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                pendingDelete = video
                val request = MediaStore.createDeleteRequest(requireContext().contentResolver, listOf(uri))
                deleteRequest.launch(IntentSenderRequest.Builder(request.intentSender).build())
            } catch (error: SecurityException) {
                pendingDelete = null
                com.google.android.material.snackbar.Snackbar.make(binding.root, R.string.delete_permission_failed, com.google.android.material.snackbar.Snackbar.LENGTH_LONG).show()
            } catch (error: IllegalArgumentException) {
                pendingDelete = null
                com.google.android.material.snackbar.Snackbar.make(binding.root, getString(R.string.delete_failed, error.localizedMessage.orEmpty()), com.google.android.material.snackbar.Snackbar.LENGTH_LONG).show()
            }
        } else {
            try {
                val deleted = requireContext().contentResolver.delete(uri, null, null)
                if (deleted > 0) viewModel.deleteRecord(video.id)
                else com.google.android.material.snackbar.Snackbar.make(binding.root, R.string.delete_failed_generic, com.google.android.material.snackbar.Snackbar.LENGTH_LONG).show()
            } catch (_: SecurityException) {
                com.google.android.material.snackbar.Snackbar.make(binding.root, R.string.delete_permission_failed, com.google.android.material.snackbar.Snackbar.LENGTH_LONG).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

internal fun launchVideo(video: VideoItem, context: android.content.Context) {
    val open = {
        val intent = android.content.Intent(context, com.diehard.allvideopalyer.presentation.player.PlayerActivity::class.java)
            .putExtra(com.diehard.allvideopalyer.presentation.player.PlayerActivity.EXTRA_URI, video.uri)
            .putExtra(com.diehard.allvideopalyer.presentation.player.PlayerActivity.EXTRA_ID, video.id)
            .putExtra(com.diehard.allvideopalyer.presentation.player.PlayerActivity.EXTRA_TITLE, video.title)
        context.startActivity(intent)
    }
    if (video.lastPlayedPositionMs > 5_000L && !video.isWatched) {
        val time = com.diehard.allvideopalyer.util.TimeFormatter.format(video.lastPlayedPositionMs)
        com.google.android.material.dialog.MaterialAlertDialogBuilder(context)
            .setTitle(video.title)
            .setItems(arrayOf("Resume from $time", context.getString(R.string.start_from_beginning))) { _, choice ->
                if (choice == 0) {
                    val intent = android.content.Intent(context, com.diehard.allvideopalyer.presentation.player.PlayerActivity::class.java)
                        .putExtra(com.diehard.allvideopalyer.presentation.player.PlayerActivity.EXTRA_URI, video.uri)
                        .putExtra(com.diehard.allvideopalyer.presentation.player.PlayerActivity.EXTRA_ID, video.id)
                        .putExtra(com.diehard.allvideopalyer.presentation.player.PlayerActivity.EXTRA_TITLE, video.title)
                        .putExtra(com.diehard.allvideopalyer.presentation.player.PlayerActivity.EXTRA_START_POSITION, video.lastPlayedPositionMs)
                    context.startActivity(intent)
                } else open()
            }.show()
    } else open()
}
