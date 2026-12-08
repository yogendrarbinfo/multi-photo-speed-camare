package com.example.dual.frontback.mulitphotospeedcamera

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.MediaController
import android.widget.VideoView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.bumptech.glide.Glide

class MediaPreviewActivity : AppCompatActivity() {

    private lateinit var ivFullscreen: ImageView
    private lateinit var vvFullscreen: VideoView
    private var isVideo = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_media_preview)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        ivFullscreen = findViewById(R.id.ivFullscreen)
        vvFullscreen = findViewById(R.id.vvFullscreen)

        val uriString = intent.getStringExtra("media_uri")
        if (!uriString.isNullOrBlank()) {
            val uri = Uri.parse(uriString)
            val mimeType = contentResolver.getType(uri)
            isVideo = intent.getBooleanExtra("is_video", false) ||
                    mimeType?.startsWith("video/") == true ||
                    uriString.lowercase().endsWith(".mp4")

            toolbar.title = if (isVideo) "Video Preview" else "Photo Preview"

            if (isVideo) {
                ivFullscreen.visibility = View.GONE
                vvFullscreen.visibility = View.VISIBLE

                val mediaController = MediaController(this)
                mediaController.setAnchorView(vvFullscreen)
                vvFullscreen.setMediaController(mediaController)
                vvFullscreen.setVideoURI(uri)
                vvFullscreen.setOnPreparedListener { mp ->
                    mp.isLooping = true
                    vvFullscreen.start()
                }
            } else {
                vvFullscreen.visibility = View.GONE
                ivFullscreen.visibility = View.VISIBLE
                Glide.with(this)
                    .load(uri)
                    .into(ivFullscreen)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        if (isVideo && vvFullscreen.isPlaying) {
            vvFullscreen.pause()
        }
    }

    override fun onDestroy() {
        if (isVideo) {
            vvFullscreen.stopPlayback()
        }
        super.onDestroy()
    }
}