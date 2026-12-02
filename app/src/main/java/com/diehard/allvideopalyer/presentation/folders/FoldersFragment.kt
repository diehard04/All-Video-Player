package com.diehard.allvideopalyer.presentation.folders

import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.diehard.allvideopalyer.R
import com.diehard.allvideopalyer.databinding.FragmentFoldersBinding
import com.diehard.allvideopalyer.util.VideoPermissionAccess
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class FoldersFragment : Fragment(R.layout.fragment_folders) {
    private val viewModel: FoldersViewModel by viewModels()
    private var _binding: FragmentFoldersBinding? = null
    private val binding get() = _binding!!
    private val adapter by lazy {
        FoldersAdapter { folder ->
            val args = Bundle().apply {
                putString("folderId", folder.id)
                putString("folderName", folder.name)
            }
            findNavController().navigate(R.id.action_nav_folders_to_video_list, args)
        }
    }
    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (VideoPermissionAccess.hasAnyVideoAccess(requireContext())) viewModel.refresh()
        else VideoPermissionAccess.showAccessRequired(this, ::requestAccess)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _binding = FragmentFoldersBinding.bind(view)
        binding.folderList.layoutManager = LinearLayoutManager(requireContext())
        binding.folderList.adapter = adapter
        binding.refreshButton.setOnClickListener { requestOrRefresh() }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.folders.collect { adapter.submitList(it) }
            }
        }
        if (VideoPermissionAccess.hasAnyVideoAccess(requireContext())) viewModel.refresh()
        else requestAccess()
    }

    private fun requestOrRefresh() {
        if (VideoPermissionAccess.hasAnyVideoAccess(requireContext())) viewModel.refresh()
        else requestAccess()
    }

    private fun requestAccess() {
        permissionLauncher.launch(VideoPermissionAccess.permissionsToRequest())
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null && VideoPermissionAccess.hasAnyVideoAccess(requireContext())) viewModel.refresh()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
