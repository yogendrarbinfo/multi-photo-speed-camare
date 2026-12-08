package com.example.dual.frontback.mulitphotospeedcamera

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PreviewAdjustActivity : AppCompatActivity() {

    private lateinit var ivPreview: ImageView
    private lateinit var tvPlayPause: TextView
    private lateinit var btnForward: Button
    private lateinit var btnReverse: Button
    private lateinit var btnLoop: Button
    private lateinit var speedSlider: SeekBar
    private lateinit var btnGif: Button
    private lateinit var btnMp4: Button
    private lateinit var btnNext: Button

    private val frames = mutableListOf<Uri>()

    private var isPlaying = true
    private var playbackMode = 0 // 0: Forward, 1: Reverse, 2: Loop(Boomerang)
    private var speedDelay = 200L
    private var isMp4 = true

    private var currentFrameIndex = 0
    private var playbackJob: Job? = null
    private var isBoomerangForward = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_preview_adjust)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        initViews()

        val uriStrings = intent.getStringArrayListExtra("selected_uris")
        if (!uriStrings.isNullOrEmpty()) {
            frames.addAll(uriStrings.map { Uri.parse(it) })
            btnNext.isEnabled = true
            startPlaybackLoop()
        } else {
            btnNext.isEnabled = false
            isPlaying = false
            tvPlayPause.text = "▶ Play"
        }

        setupClickListeners()
    }

    private fun initViews() {
        ivPreview = findViewById(R.id.ivPreview)
        tvPlayPause = findViewById(R.id.tvPlayPause)
        btnForward = findViewById(R.id.btnForward)
        btnReverse = findViewById(R.id.btnReverse)
        btnLoop = findViewById(R.id.btnLoop)
        speedSlider = findViewById(R.id.speedSlider)
        btnGif = findViewById(R.id.btnGif)
        btnMp4 = findViewById(R.id.btnMp4)
        btnNext = findViewById(R.id.btnNext)

        tvPlayPause.text = if (isPlaying) "⏸ Pause" else "▶ Play"
        updateFormatUI()
        updateModeUI()
    }

    private fun startPlaybackLoop() {
        playbackJob?.cancel()
        if (frames.isEmpty()) return

        playbackJob = lifecycleScope.launch {
            while (isActive) {
                if (isPlaying && !isFinishing && !isDestroyed) {
                    val safeIndex = currentFrameIndex.coerceIn(0, frames.lastIndex)
                    Glide.with(this@PreviewAdjustActivity)
                        .load(frames[safeIndex])
                        .diskCacheStrategy(DiskCacheStrategy.AUTOMATIC)
                        .dontAnimate()
                        .into(ivPreview)

                    calculateNextFrame()
                    delay(speedDelay)
                } else {
                    delay(100)
                }
            }
        }
    }

    private fun calculateNextFrame() {
        if (frames.size <= 1) {
            currentFrameIndex = 0
            return
        }
        when (playbackMode) {
            0 -> { // Forward
                currentFrameIndex = (currentFrameIndex + 1) % frames.size
            }
            1 -> { // Reverse
                currentFrameIndex = if (currentFrameIndex - 1 < 0) frames.size - 1 else currentFrameIndex - 1
            }
            2 -> { // Boomerang (Loop)
                if (isBoomerangForward) {
                    currentFrameIndex++
                    if (currentFrameIndex >= frames.size - 1) {
                        currentFrameIndex = frames.size - 1
                        isBoomerangForward = false
                    }
                } else {
                    currentFrameIndex--
                    if (currentFrameIndex <= 0) {
                        currentFrameIndex = 0
                        isBoomerangForward = true
                    }
                }
            }
        }
    }

    private fun setupClickListeners() {
        tvPlayPause.setOnClickListener {
            if (frames.isEmpty()) return@setOnClickListener
            isPlaying = !isPlaying
            tvPlayPause.text = if (isPlaying) "⏸ Pause" else "▶ Play"
        }

        btnForward.setOnClickListener {
            playbackMode = 0
            updateModeUI()
        }

        btnReverse.setOnClickListener {
            playbackMode = 1
            updateModeUI()
        }

        btnLoop.setOnClickListener {
            playbackMode = 2
            isBoomerangForward = true
            updateModeUI()
        }

        btnGif.setOnClickListener {
            isMp4 = false
            updateFormatUI()
        }

        btnMp4.setOnClickListener {
            isMp4 = true
            updateFormatUI()
        }

        speedSlider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val clamped = progress.coerceIn(0, 100)
                speedDelay = (100 - clamped) * 10L + 50L
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        btnNext.setOnClickListener {
            if (frames.isEmpty()) return@setOnClickListener

            val exportFrames = mutableListOf<Uri>()
            when (playbackMode) {
                0 -> exportFrames.addAll(frames)
                1 -> exportFrames.addAll(frames.reversed())
                2 -> {
                    exportFrames.addAll(frames)
                    if (frames.size > 2) {
                        exportFrames.addAll(frames.reversed().drop(1).dropLast(1))
                    }
                }
            }

            val nextIntent = Intent(this, ExportShareActivity::class.java).apply {
                putStringArrayListExtra("selected_uris", ArrayList(exportFrames.map { it.toString() }))
                putExtra("is_mp4", isMp4)
            }
            startActivity(nextIntent)
        }
    }

    private fun updateModeUI() {
        btnForward.setBackgroundColor(
            getColor(if (playbackMode == 0) R.color.app_color else android.R.color.transparent)
        )
        btnReverse.setBackgroundColor(
            getColor(if (playbackMode == 1) R.color.app_color else android.R.color.transparent)
        )
        btnLoop.setBackgroundColor(
            getColor(if (playbackMode == 2) R.color.app_color else android.R.color.transparent)
        )
    }

    private fun updateFormatUI() {
        btnGif.setBackgroundColor(
            getColor(if (!isMp4) R.color.app_color else android.R.color.transparent)
        )
        btnMp4.setBackgroundColor(
            getColor(if (isMp4) R.color.app_color else android.R.color.transparent)
        )
    }

    override fun onDestroy() {
        playbackJob?.cancel()
        super.onDestroy()
    }
}