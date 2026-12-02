package com.diehard.allvideopalyer.presentation.folders

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.diehard.allvideopalyer.databinding.ItemFolderBinding
import com.diehard.allvideopalyer.domain.model.VideoFolder

class FoldersAdapter(private val onClick: (VideoFolder) -> Unit) :
    ListAdapter<VideoFolder, FoldersAdapter.FolderViewHolder>(Diff) {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = FolderViewHolder(
        ItemFolderBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: FolderViewHolder, position: Int) =
        holder.bind(getItem(position), onClick)

    class FolderViewHolder(private val binding: ItemFolderBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(item: VideoFolder, onClick: (VideoFolder) -> Unit) {
            binding.folderName.text = item.name
            binding.videoCount.text = itemView.resources.getQuantityString(
                com.diehard.allvideopalyer.R.plurals.video_count, item.videoCount, item.videoCount
            )
            binding.newBadge.text = itemView.resources.getQuantityString(
                com.diehard.allvideopalyer.R.plurals.new_video_count, item.newVideoCount, item.newVideoCount
            )
            binding.newBadge.visibility = if (item.newVideoCount > 0) android.view.View.VISIBLE else android.view.View.GONE
            itemView.setOnClickListener { onClick(item) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<VideoFolder>() {
        override fun areItemsTheSame(old: VideoFolder, new: VideoFolder) = old.id == new.id
        override fun areContentsTheSame(old: VideoFolder, new: VideoFolder) = old == new
    }
}
