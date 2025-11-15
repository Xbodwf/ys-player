package com.fizzd.ysplayer

import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.SeekBar
import androidx.appcompat.app.AppCompatActivity
import com.fizzd.ysplayer.databinding.ActivityVideoPlayerBinding
import com.fizzd.ysplayer.model.VideoItem
import tv.danmaku.ijk.media.player.IjkMediaPlayer
import tv.danmaku.ijk.media.player.IjkTimedText
import java.io.File

class VideoPlayerActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_VIDEO = "extra_video"
        private const val UPDATE_PROGRESS_INTERVAL = 1000L
    }

    private lateinit var binding: ActivityVideoPlayerBinding
    private var mediaPlayer: IjkMediaPlayer? = null
    private var videoItem: VideoItem? = null
    private var isControlsVisible = true
    private var isSeeking = false
    
    private val hideControlsRunnable = Runnable {
        hideControls()
    }
    
    private val progressUpdateHandler = Handler(Looper.getMainLooper())
    private val progressUpdateRunnable = object : Runnable {
        override fun run() {
            updateProgress()
            progressUpdateHandler.postDelayed(this, UPDATE_PROGRESS_INTERVAL)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityVideoPlayerBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        videoItem = intent.getParcelableExtra(EXTRA_VIDEO)
        if (videoItem == null) {
            finish()
            return
        }
        
        setupPlayer()
        setupControls()
        
        // Load the video
        loadVideo()
    }
    
    private fun setupPlayer() {
        // Initialize IJKPlayer
        IjkMediaPlayer.loadLibrariesOnce(null)
        IjkMediaPlayer.native_profileBegin("libijkplayer.so")
        
        mediaPlayer = IjkMediaPlayer().apply {
            // Enable hardware acceleration
            setOption(IjkMediaPlayer.OPT_CATEGORY_PLAYER, "mediacodec", 1)
            setOption(IjkMediaPlayer.OPT_CATEGORY_PLAYER, "mediacodec-auto-rotate", 1)
            setOption(IjkMediaPlayer.OPT_CATEGORY_PLAYER, "mediacodec-handle-resolution-change", 1)
            
            // Set timeout
            setOption(IjkMediaPlayer.OPT_CATEGORY_FORMAT, "timeout", 10000000)
            setOption(IjkMediaPlayer.OPT_CATEGORY_FORMAT, "reconnect", 1)
            
            // Set buffer size
            setOption(IjkMediaPlayer.OPT_CATEGORY_PLAYER, "max-buffer-size", 10 * 1024 * 1024)
            
            // Support for .ass subtitles
            setOption(IjkMediaPlayer.OPT_CATEGORY_PLAYER, "subtitle", 1)
            setOption(IjkMediaPlayer.OPT_CATEGORY_FORMAT, "enable-subtitle", 1)
            
            // Set listeners
            setOnPreparedListener {
                binding.progressLoading.visibility = View.GONE
                it.start()
                
                // Restore last position if available
                if (videoItem?.lastPosition ?: 0 > 0) {
                    it.seekTo(videoItem?.lastPosition ?: 0)
                }
                
                updateDuration()
                progressUpdateHandler.post(progressUpdateRunnable)
            }
            
            setOnErrorListener { _, what, extra ->
                binding.progressLoading.visibility = View.GONE
                // Handle error
                true
            }
            
            setOnCompletionListener {
                // Handle completion
            }
            
            setOnTimedTextListener { _, text ->
                binding.textSubtitle.text = text.text
            }
        }
        
        binding.videoView.setMediaPlayer(mediaPlayer)
    }
    
    private fun setupControls() {
        binding.videoView.setOnClickListener {
            toggleControls()
        }
        
        binding.btnPlay.setOnClickListener {
            togglePlayPause()
        }
        
        binding.btnFullscreen.setOnClickListener {
            toggleFullscreen()
        }
        
        binding.seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    binding.textCurrentTime.text = formatTime(progress.toLong())
                }
            }
            
            override fun onStartTrackingTouch(seekBar: SeekBar?) {
                isSeeking = true
                progressUpdateHandler.removeCallbacks(progressUpdateRunnable)
            }
            
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                isSeeking = false
                mediaPlayer?.seekTo(seekBar?.progress?.toLong() ?: 0)
                progressUpdateHandler.post(progressUpdateRunnable)
            }
        })
        
        // Schedule hiding controls
        scheduleHideControls()
    }
    
    private fun loadVideo() {
        binding.progressLoading.visibility = View.VISIBLE
        
        val videoPath = videoItem?.videoPath ?: return
        val subtitlePath = videoItem?.subtitlePath
        
        try {
            // Set video source
            if (videoPath.startsWith("http")) {
                mediaPlayer?.dataSource = videoPath
            } else {
                val videoFile = File(videoPath)
                if (videoFile.exists()) {
                    mediaPlayer?.dataSource = videoFile.absolutePath
                } else {
                    // Handle file not found
                    finish()
                    return
                }
            }
            
            // Set subtitle if available
            if (!subtitlePath.isNullOrEmpty()) {
                val subtitleFile = File(subtitlePath)
                if (subtitleFile.exists()) {
                    mediaPlayer?.setOption(IjkMediaPlayer.OPT_CATEGORY_PLAYER, "sub_file", subtitleFile.absolutePath)
                }
            }
            
            // Prepare and start
            mediaPlayer?.prepareAsync()
        } catch (e: Exception) {
            e.printStackTrace()
            // Handle error
            finish()
        }
    }
    
    private fun togglePlayPause() {
        mediaPlayer?.let {
            if (it.isPlaying) {
                it.pause()
                binding.btnPlay.setImageResource(R.drawable.ic_play)
            } else {
                it.start()
                binding.btnPlay.setImageResource(R.drawable.ic_pause)
                scheduleHideControls()
            }
        }
    }
    
    private fun toggleFullscreen() {
        requestedOrientation = if (requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE) {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }
    }
    
    private fun toggleControls() {
        if (isControlsVisible) {
            hideControls()
        } else {
            showControls()
        }
    }
    
    private fun showControls() {
        binding.controlsContainer.visibility = View.VISIBLE
        isControlsVisible = true
        scheduleHideControls()
    }
    
    private fun hideControls() {
        binding.controlsContainer.visibility = View.GONE
        isControlsVisible = false
    }
    
    private fun scheduleHideControls() {
        binding.root.removeCallbacks(hideControlsRunnable)
        binding.root.postDelayed(hideControlsRunnable, 5000)
    }
    
    private fun updateProgress() {
        if (isSeeking) return
        
        mediaPlayer?.let {
            val currentPosition = it.currentPosition
            val duration = it.duration
            
            if (duration > 0) {
                binding.seekBar.max = duration.toInt()
                binding.seekBar.progress = currentPosition.toInt()
                binding.textCurrentTime.text = formatTime(currentPosition)
            }
        }
    }
    
    private fun updateDuration() {
        mediaPlayer?.let {
            val duration = it.duration
            binding.textDuration.text = formatTime(duration)
        }
    }
    
    private fun formatTime(timeMs: Long): String {
        val totalSeconds = timeMs / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format("%02d:%02d", minutes, seconds)
    }
    
    override fun onPause() {
        super.onPause()
        mediaPlayer?.let {
            if (it.isPlaying) {
                it.pause()
            }
            // Save current position
            videoItem?.lastPosition = it.currentPosition
        }
        progressUpdateHandler.removeCallbacks(progressUpdateRunnable)
    }
    
    override fun onResume() {
        super.onResume()
        mediaPlayer?.let {
            if (!it.isPlaying) {
                // Don't auto-resume, let user press play
            }
        }
        progressUpdateHandler.post(progressUpdateRunnable)
    }
    
    override fun onDestroy() {
        super.onDestroy()
        progressUpdateHandler.removeCallbacks(progressUpdateRunnable)
        mediaPlayer?.let {
            it.stop()
            it.release()
        }
        mediaPlayer = null
        IjkMediaPlayer.native_profileEnd()
    }
}

