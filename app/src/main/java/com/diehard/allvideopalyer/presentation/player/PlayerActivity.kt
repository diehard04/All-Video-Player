package com.diehard.allvideopalyer.presentation.player

import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.diehard.allvideopalyer.R
import com.diehard.allvideopalyer.databinding.ActivityPlayerBinding
import com.diehard.allvideopalyer.util.TimeFormatter
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.roundToInt

@UnstableApi
@AndroidEntryPoint
class PlayerActivity : AppCompatActivity() {
    @Inject lateinit var playerBuilder: ExoPlayer.Builder
    private val playerViewModel: PlayerViewModel by viewModels()

    private lateinit var binding: ActivityPlayerBinding
    private lateinit var player: ExoPlayer
    private val handler = Handler(Looper.getMainLooper())
    private var videoId = -1L
    private var videoUri: Uri? = null
    private var videoTitle = ""
    private var controlsLocked = false
    private var longPressActive = false
    private var rewindActive = false
    private var downX = 0f
    private var downY = 0f
    private var initialBrightness = 0.5f
    private var initialVolume = 0
    private var controlsSeekInProgress = false
    private var resumeAfterLifecyclePause = false
    private val hideControls = Runnable { binding.playerControls.controlsRoot.visibility = View.GONE }
    private val rewindTick = object : Runnable {
        override fun run() {
            if (rewindActive) {
                player.seekTo((player.currentPosition - 2_000L).coerceAtLeast(0L))
                handler.postDelayed(this, 1_000L)
            }
        }
    }
    private val longPress = Runnable {
        longPressActive = true
        if (downX > binding.playerView.width / 2f) {
            player.setPlaybackParameters(PlaybackParameters(2f))
            showGesture(getString(R.string.speed_two), autoHide = false)
        } else {
            rewindActive = true
            showGesture(getString(R.string.rewind_two), autoHide = false)
            rewindTick.run()
        }
    }
    private val subtitlePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) attachExternalSubtitle(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPlayerBinding.inflate(layoutInflater)
        setContentView(binding.root)
        hideSystemBars()
        videoId = intent.getLongExtra(EXTRA_ID, -1L)
        videoUri = intent.getStringExtra(EXTRA_URI)?.let(Uri::parse)
        videoTitle = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        if (videoUri == null) {
            finish()
            return
        }

        player = playerBuilder.build()
        player.setAudioAttributes(
            androidx.media3.common.AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            true
        )
        binding.playerView.useController = false
        binding.playerView.player = player
        binding.playerControls.playerTitle.text = videoTitle
        player.setMediaItem(MediaItem.fromUri(videoUri!!))
        val startAt = intent.getLongExtra(EXTRA_START_POSITION, 0L)
        player.prepare()
        if (startAt > 0) player.seekTo(startAt)
        player.playWhenReady = true

        setupControls()
        setupGestures()
        player.addListener(object : androidx.media3.common.Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                updatePlayButton()
                if (isPlaying) {
                    scheduleHide()
                    handler.removeCallbacks(progressSave)
                    handler.postDelayed(progressSave, 3_000L)
                } else {
                    handler.removeCallbacks(hideControls)
                    handler.removeCallbacks(progressSave)
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                updateTimes()
                if (playbackState == androidx.media3.common.Player.STATE_ENDED) saveProgress()
            }
        })
        handler.post(progressUpdate)
        handler.postDelayed(progressSave, 3_000L)
        scheduleHide()
    }

    private fun setupControls() {
        val controls = binding.playerControls
        controls.playerBack.setOnClickListener { finish() }
        controls.playPauseButton.setOnClickListener {
            if (player.isPlaying) player.pause() else player.play()
            scheduleHide()
        }
        controls.rewindButton.setOnClickListener { player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L)); scheduleHide() }
        controls.forwardButton.setOnClickListener { player.seekTo((player.currentPosition + 10_000L).coerceAtMost(player.duration.coerceAtLeast(0L))); scheduleHide() }
        controls.lockButton.setOnClickListener {
            controlsLocked = !controlsLocked
            listOf(
                controls.playerBack, controls.resizeButton, controls.rewindButton,
                controls.playPauseButton, controls.forwardButton, controls.seekBar,
                controls.audioTracks, controls.videoQuality, controls.subtitleTracks
            ).forEach { it.isEnabled = !controlsLocked }
            controls.lockButton.setImageResource(
                if (controlsLocked) android.R.drawable.ic_lock_lock else android.R.drawable.ic_lock_idle_lock
            )
            showGesture(getString(if (controlsLocked) R.string.locked else R.string.unlocked))
            scheduleHide()
        }
        controls.resizeButton.setOnClickListener {
            binding.playerView.resizeMode = when (binding.playerView.resizeMode) {
                AspectRatioFrameLayout.RESIZE_MODE_FIT -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                AspectRatioFrameLayout.RESIZE_MODE_FILL -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
            }
            scheduleHide()
        }
        controls.audioTracks.setOnClickListener { showTracks(C.TRACK_TYPE_AUDIO) }
        controls.videoQuality.setOnClickListener { showTracks(C.TRACK_TYPE_VIDEO) }
        controls.subtitleTracks.setOnClickListener { showSubtitleOptions() }
        controls.seekBar.setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: android.widget.SeekBar, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    val duration = player.duration
                    if (duration > 0) controls.currentTime.text = TimeFormatter.format(duration * progress / 1000L)
                }
            }
            override fun onStartTrackingTouch(seekBar: android.widget.SeekBar) {
                controlsSeekInProgress = true
                handler.removeCallbacks(hideControls)
            }
            override fun onStopTrackingTouch(seekBar: android.widget.SeekBar) {
                val duration = player.duration
                if (duration > 0) player.seekTo(duration * seekBar.progress / 1000L)
                controlsSeekInProgress = false
                scheduleHide()
            }
        })
    }

    private fun setupGestures() {
        val detector = android.view.GestureDetector(this, object : android.view.GestureDetector.SimpleOnGestureListener() {
            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                val controls = binding.playerControls.controlsRoot
                if (controls.visibility == View.VISIBLE) controls.visibility = View.GONE
                else {
                    controls.visibility = View.VISIBLE
                    scheduleHide()
                }
                return true
            }

            override fun onDoubleTap(e: MotionEvent): Boolean {
                if (controlsLocked) return true
                val forward = e.x >= binding.playerView.width / 2f
                val delta = if (forward) 10_000L else -10_000L
                player.seekTo((player.currentPosition + delta).coerceAtLeast(0L))
                showGesture(if (forward) "+10s" else "-10s")
                return true
            }
        })
        binding.playerView.setOnTouchListener { _, event ->
            detector.onTouchEvent(event)
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.x
                    downY = event.y
                    longPressActive = false
                    if (!controlsLocked) handler.postDelayed(longPress, ViewConfiguration.getLongPressTimeout().toLong())
                    val params = window.attributes
                    initialBrightness = if (params.screenBrightness < 0f) 0.5f else params.screenBrightness
                    initialVolume = (getSystemService(Context.AUDIO_SERVICE) as AudioManager)
                        .getStreamVolume(AudioManager.STREAM_MUSIC)
                }
                MotionEvent.ACTION_MOVE -> {
                    if (!controlsLocked && !longPressActive && abs(event.y - downY) > 40f &&
                        abs(event.y - downY) > abs(event.x - downX) * 1.2f
                    ) {
                        handler.removeCallbacks(longPress)
                        val fraction = ((downY - event.y) / binding.playerView.height).coerceIn(-1f, 1f)
                        if (downX < binding.playerView.width / 2f) {
                            val brightness = (initialBrightness + fraction).coerceIn(0.01f, 1f)
                            window.attributes = window.attributes.apply { screenBrightness = brightness }
                            showGesture("${(brightness * 100).roundToInt()}%")
                        } else {
                            val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                            val maximum = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                            val level = (initialVolume + fraction * maximum).roundToInt().coerceIn(0, maximum)
                            audio.setStreamVolume(AudioManager.STREAM_MUSIC, level, 0)
                            showGesture("${if (maximum > 0) level * 100 / maximum else 0}%")
                        }
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    handler.removeCallbacks(longPress)
                    if (longPressActive) {
                        rewindActive = false
                        handler.removeCallbacks(rewindTick)
                        player.setPlaybackParameters(PlaybackParameters(1f))
                        hideGesture()
                        scheduleHide()
                    } else if (abs(event.y - downY) > 40f) {
                        handler.removeCallbacks(hideGestureRunnable)
                        handler.postDelayed(hideGestureRunnable, 900L)
                    }
                }
            }
            true
        }
    }

    private fun showTracks(trackType: Int) {
        val tracks = player.currentTracks
        val options = mutableListOf<Pair<String, TrackSelectionOverride?>>()
        options += getString(R.string.automatic) to null
        tracks.groups.forEach { group ->
            if (group.type == trackType) {
                for (index in 0 until group.length) {
                    if (!group.isTrackSupported(index)) continue
                    val format = group.getTrackFormat(index)
                    val label = when (trackType) {
                        C.TRACK_TYPE_VIDEO -> "${format.height}p${format.bitrate.takeIf { it > 0 }?.let { " · ${it / 1000} kbps" }.orEmpty()}"
                        else -> format.label ?: format.language ?: "Track ${index + 1}"
                    }
                    options += label to TrackSelectionOverride(group.mediaTrackGroup, listOf(index))
                }
            }
        }
        if (options.size == 1) {
            MaterialAlertDialogBuilder(this).setMessage(R.string.no_tracks_available).setPositiveButton(android.R.string.ok, null).show()
            return
        }
        MaterialAlertDialogBuilder(this).setTitle(if (trackType == C.TRACK_TYPE_AUDIO) R.string.audio else R.string.quality)
            .setItems(options.map { it.first }.toTypedArray()) { _, which ->
                val builder = player.trackSelectionParameters.buildUpon().clearOverridesOfType(trackType)
                options[which].second?.let(builder::addOverride)
                player.trackSelectionParameters = builder.build()
            }.show()
    }

    private fun showSubtitleOptions() {
        data class SubtitleOption(val title: String, val action: Int, val override: TrackSelectionOverride? = null)
        val options = mutableListOf(
            SubtitleOption(getString(R.string.disable), 0),
            SubtitleOption(getString(R.string.automatic), 1)
        )
        player.currentTracks.groups.forEach { group ->
            if (group.type == C.TRACK_TYPE_TEXT) {
                for (index in 0 until group.length) {
                    if (!group.isTrackSupported(index)) continue
                    val format = group.getTrackFormat(index)
                    val label = format.label ?: format.language ?: getString(R.string.subtitle_track, index + 1)
                    options += SubtitleOption(
                        label, 2, TrackSelectionOverride(group.mediaTrackGroup, listOf(index))
                    )
                }
            }
        }
        options += SubtitleOption(getString(R.string.external_subtitle), 3)
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.subtitles)
            .setItems(options.map { it.title }.toTypedArray()) { _, choice ->
                val option = options[choice]
                when (option.action) {
                    0 -> player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                        .clearOverridesOfType(C.TRACK_TYPE_TEXT).build()
                    1 -> player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                        .clearOverridesOfType(C.TRACK_TYPE_TEXT).build()
                    2 -> player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                        .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                        .addOverride(option.override!!).build()
                    else -> subtitlePicker.launch(arrayOf("application/x-subrip", "text/vtt", "text/*"))
                }
            }.show()
    }

    private fun attachExternalSubtitle(uri: Uri) {
        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: SecurityException) {
            // The picker may return a transient grant; the media item is opened immediately below.
        }
        val type = when (contentResolver.getType(uri)) {
            "text/vtt" -> MimeTypes.TEXT_VTT
            else -> MimeTypes.APPLICATION_SUBRIP
        }
        val config = MediaItem.SubtitleConfiguration.Builder(uri)
            .setMimeType(type)
            .setLanguage("und")
            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
            .build()
        val current = player.currentPosition
        val item = MediaItem.Builder().setUri(videoUri!!).setSubtitleConfigurations(listOf(config)).build()
        player.setMediaItem(item, current)
        player.prepare()
        player.play()
    }

    private val progressUpdate = object : Runnable {
        override fun run() {
            updateTimes()
            if (::player.isInitialized) handler.postDelayed(this, 1_000L)
        }
    }
    private val progressSave = object : Runnable {
        override fun run() {
            saveProgress()
            if (::player.isInitialized && player.isPlaying) handler.postDelayed(this, 3_000L)
        }
    }

    private fun updateTimes() {
        if (!::player.isInitialized) return
        val duration = player.duration.coerceAtLeast(0L)
        binding.playerControls.currentTime.text = TimeFormatter.format(player.currentPosition)
        binding.playerControls.totalTime.text = TimeFormatter.format(duration)
        if (!controlsSeekInProgress) {
            binding.playerControls.seekBar.progress =
                if (duration > 0) (player.currentPosition * 1000L / duration).toInt().coerceIn(0, 1000) else 0
        }
    }

    private fun updatePlayButton() {
        binding.playerControls.playPauseButton.setImageResource(
            if (player.isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        )
    }

    private fun scheduleHide() {
        handler.removeCallbacks(hideControls)
        if (!controlsSeekInProgress) handler.postDelayed(hideControls, 3_500L)
    }

    private val hideGestureRunnable = Runnable { binding.gestureBadge.visibility = View.GONE }
    private fun showGesture(text: String, autoHide: Boolean = true) {
        binding.gestureBadge.text = text
        binding.gestureBadge.visibility = View.VISIBLE
        handler.removeCallbacks(hideGestureRunnable)
        if (autoHide) handler.postDelayed(hideGestureRunnable, 1_000L)
    }
    private fun hideGesture() {
        handler.removeCallbacks(hideGestureRunnable)
        binding.gestureBadge.visibility = View.GONE
    }

    private fun saveProgress() {
        if (videoId >= 0L && ::player.isInitialized) {
            val position = if (player.playbackState == androidx.media3.common.Player.STATE_ENDED) player.duration else player.currentPosition
            playerViewModel.saveProgress(videoId, position.coerceAtLeast(0L))
        }
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, binding.root).let { controller ->
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && ::player.isInitialized && player.isPlaying) {
            enterPictureInPictureMode(PictureInPictureParams.Builder().build())
        }
    }

    override fun onPause() {
        saveProgress()
        resumeAfterLifecyclePause = ::player.isInitialized && player.isPlaying
        if (::player.isInitialized &&
            (Build.VERSION.SDK_INT < Build.VERSION_CODES.N || !isInPictureInPictureMode)
        ) player.pause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        if (::player.isInitialized &&
            (Build.VERSION.SDK_INT < Build.VERSION_CODES.N || !isInPictureInPictureMode)
        ) {
            if (resumeAfterLifecyclePause) player.play()
            resumeAfterLifecyclePause = false
            hideSystemBars()
        }
    }

    override fun onStop() {
        saveProgress()
        super.onStop()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        if (::player.isInitialized) {
            binding.playerView.player = null
            player.release()
        }
        super.onDestroy()
    }

    companion object {
        const val EXTRA_URI = "video_uri"
        const val EXTRA_ID = "video_id"
        const val EXTRA_TITLE = "video_title"
        const val EXTRA_START_POSITION = "start_position_ms"
    }
}
