package com.diehard.allvideopalyer.presentation.videolist

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.diehard.allvideopalyer.databinding.ItemVideoBinding
import com.diehard.allvideopalyer.domain.model.VideoItem
import com.diehard.allvideopalyer.util.TimeFormatter

class VideosAdapter(
    private val onClick: (VideoItem) -> Unit,
    private val onDelete: (VideoItem) -> Unit
) : ListAdapter<VideoItem, VideosAdapter.VideoViewHolder>(Diff) {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = VideoViewHolder(
        ItemVideoBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: VideoViewHolder, position: Int) =
        holder.bind(getItem(position), onClick, onDelete)

    class VideoViewHolder(private val binding: ItemVideoBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: VideoItem, onClick: (VideoItem) -> Unit, onDelete: (VideoItem) -> Unit) {
            binding.videoCard.strokeWidth = if (item.isWatched) 2 else 0
            binding.videoCard.strokeColor = itemView.context.getColor(
                if (item.isWatched) com.diehard.allvideopalyer.R.color.purple_500
                else android.R.color.transparent
            )
            binding.videoTitle.text = item.title
            binding.videoSize.text = TimeFormatter.fileSize(item.sizeBytes)
            binding.videoDuration.text = TimeFormatter.format(item.durationMs)
            binding.watchedBadge.visibility = if (item.isWatched) View.VISIBLE else View.GONE
            val progress = if (item.durationMs > 0L)
                (item.lastPlayedPositionMs * 100 / item.durationMs).toInt().coerceIn(0, 100) else 0
            binding.playbackProgress.progress = progress
            binding.playbackProgress.visibility =
                if (progress in 1..99 && !item.isWatched) View.VISIBLE else View.GONE
            Glide.with(binding.thumbnail).load(item.uri)
                .centerCrop().placeholder(android.R.drawable.ic_media_play)
                .into(binding.thumbnail)
            binding.root.setOnClickListener { onClick(item) }
            binding.deleteVideo.setOnClickListener { onDelete(item) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<VideoItem>() {
        override fun areItemsTheSame(old: VideoItem, new: VideoItem) = old.id == new.id
        override fun areContentsTheSame(old: VideoItem, new: VideoItem) = old == new
    }
}
