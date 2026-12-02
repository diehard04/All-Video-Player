package com.diehard.allvideopalyer.presentation.videolist

import android.content.ContentUris
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.diehard.allvideopalyer.R
import com.diehard.allvideopalyer.databinding.FragmentVideoListBinding
import com.diehard.allvideopalyer.domain.model.VideoItem
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class VideoListFragment : Fragment(R.layout.fragment_video_list) {
    private val viewModel: VideosViewModel by viewModels()
    private var _binding: FragmentVideoListBinding? = null
    private val binding get() = _binding!!
    private var pendingDelete: VideoItem? = null
    private val adapter = VideosAdapter(::playVideo, ::confirmDelete)
    private val deleteRequest = registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        val video = pendingDelete
        if (result.resultCode == android.app.Activity.RESULT_OK && video != null) {
            viewModel.deleteRecord(video.id)
            _binding?.let { Snackbar.make(it.root, R.string.video_deleted, Snackbar.LENGTH_SHORT).show() }
        }
        pendingDelete = null
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _binding = FragmentVideoListBinding.bind(view)
        val folderId = requireArguments().getString("folderId") ?: return
        binding.folderTitle.text = requireArguments().getString("folderName").orEmpty()
        binding.videoList.layoutManager = LinearLayoutManager(requireContext())
        binding.videoList.adapter = adapter
        binding.backButton.setOnClickListener { findNavController().navigateUp() }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.videos.collect { videos ->
                    adapter.submitList(videos)
                    binding.emptyMessage.visibility = if (videos.isEmpty()) View.VISIBLE else View.GONE
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) viewModel.load(requireArguments().getString("folderId"))
    }

    private fun playVideo(video: VideoItem) = launchVideo(video, requireContext())

    private fun confirmDelete(video: VideoItem) {
        MaterialAlertDialogBuilder(requireContext())
            .setMessage(R.string.confirm_delete_video)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ -> deleteVideo(video) }
            .show()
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
                Snackbar.make(binding.root, R.string.delete_permission_failed, Snackbar.LENGTH_LONG).show()
            } catch (error: IllegalArgumentException) {
                pendingDelete = null
                Snackbar.make(binding.root, getString(R.string.delete_failed, error.localizedMessage.orEmpty()), Snackbar.LENGTH_LONG).show()
            }
        } else {
            try {
                val deleted = requireContext().contentResolver.delete(uri, null, null)
                if (deleted > 0) viewModel.deleteRecord(video.id)
                else Snackbar.make(binding.root, R.string.delete_failed_generic, Snackbar.LENGTH_LONG).show()
            } catch (error: SecurityException) {
                Snackbar.make(binding.root, R.string.delete_permission_failed, Snackbar.LENGTH_LONG).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
