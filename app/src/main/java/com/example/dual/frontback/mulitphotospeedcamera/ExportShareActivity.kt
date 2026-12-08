package com.example.dual.frontback.mulitphotospeedcamera

import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.widget.Button
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jcodec.api.android.AndroidSequenceEncoder
import org.jcodec.common.io.NIOUtils
import org.jcodec.common.model.Rational
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

class ExportShareActivity : AppCompatActivity() {

    private lateinit var tvExporting: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var ivFinalPreview: ImageView
    private lateinit var btnSave: Button

    private lateinit var btnResStandard: Button
    private lateinit var btnResHigh: Button
    private lateinit var btnResMax: Button

    private var selectedResolution = 1 // 0: 480p, 1: 720p, 2: 1080p
    private var frames = listOf<String>()
    private var isMp4 = true
    private var isExporting = false

    private val burstFps = 10

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_export_share)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener {
            if (!isExporting) finish()
        }

        initViews()

        frames = intent.getStringArrayListExtra("selected_uris").orEmpty()
        isMp4 = intent.getBooleanExtra("is_mp4", true)

        if (frames.isNotEmpty()) {
            Glide.with(this)
                .load(Uri.parse(frames.first()))
                .into(ivFinalPreview)
            btnSave.isEnabled = true
        } else {
            Toast.makeText(this, "No burst frames selected.", Toast.LENGTH_SHORT).show()
            btnSave.isEnabled = false
        }

        setupClickListeners()
        tvExporting.text = "Ready to Export (${frames.size} frames)"
        progressBar.max = 100
        progressBar.progress = 0
    }

    private fun initViews() {
        tvExporting = findViewById(R.id.tvExporting)
        progressBar = findViewById(R.id.progressBar)
        ivFinalPreview = findViewById(R.id.ivFinalPreview)
        btnSave = findViewById(R.id.btnSave)

        btnResStandard = findViewById(R.id.btnResStandard)
        btnResHigh = findViewById(R.id.btnResHigh)
        btnResMax = findViewById(R.id.btnResMax)

        updateResolutionUI()
    }

    private fun setupClickListeners() {
        btnResStandard.setOnClickListener {
            if (!isExporting) {
                selectedResolution = 0
                updateResolutionUI()
            }
        }
        btnResHigh.setOnClickListener {
            if (!isExporting) {
                selectedResolution = 1
                updateResolutionUI()
            }
        }
        btnResMax.setOnClickListener {
            if (!isExporting) {
                selectedResolution = 2
                updateResolutionUI()
            }
        }

        btnSave.setOnClickListener {
            if (isExporting || frames.isEmpty()) return@setOnClickListener
            if (!isMp4) {
                Toast.makeText(
                    this,
                    "Exporting burst sequence as MP4 video.",
                    Toast.LENGTH_SHORT
                ).show()
            }
            startExportProcess()
        }
    }

    private fun updateResolutionUI() {
        btnResStandard.setBackgroundColor(
            getColor(if (selectedResolution == 0) R.color.app_color else android.R.color.transparent)
        )
        btnResHigh.setBackgroundColor(
            getColor(if (selectedResolution == 1) R.color.app_color else android.R.color.transparent)
        )
        btnResMax.setBackgroundColor(
            getColor(if (selectedResolution == 2) R.color.app_color else android.R.color.transparent)
        )
    }

    private fun startExportProcess() {
        isExporting = true
        setControlsEnabled(false)
        progressBar.progress = 0
        tvExporting.text = "Preparing video..."

        lifecycleScope.launch(Dispatchers.IO) {
            val tempDir = File(cacheDir, "burst_export").apply { if (!exists()) mkdirs() }
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(System.currentTimeMillis())
            val filename = "MultiPhotoSpeedCamera_$timestamp.mp4"
            val tempVideoFile = File(tempDir, filename)

            var outChannel: org.jcodec.common.io.SeekableByteChannel? = null
            var encoder: AndroidSequenceEncoder? = null

            try {
                val maxDimension = when (selectedResolution) {
                    0 -> 480
                    1 -> 720
                    else -> 1080
                }

                val firstBitmap = decodeOrientedBitmap(Uri.parse(frames.first()), maxDimension)
                    ?: throw IllegalStateException("Unable to decode first burst image.")

                val (videoWidth, videoHeight) = computeEvenVideoSize(
                    srcWidth = firstBitmap.width,
                    srcHeight = firstBitmap.height,
                    maxDimension = maxDimension
                )

                outChannel = NIOUtils.writableFileChannel(tempVideoFile.absolutePath)
                encoder = AndroidSequenceEncoder(outChannel, Rational.R(burstFps, 1))

                var encodedCount = 0
                val total = frames.size

                for (i in 0 until total) {
                    val bitmap = if (i == 0) {
                        firstBitmap
                    } else {
                        decodeOrientedBitmap(Uri.parse(frames[i]), maxDimension)
                    }

                    if (bitmap != null) {
                        val frameBitmap = ensureExactSize(bitmap, videoWidth, videoHeight)
                        if (frameBitmap != bitmap) {
                            bitmap.recycle()
                        }
                        encoder.encodeImage(frameBitmap)
                        frameBitmap.recycle()
                        encodedCount++
                    }

                    val progress = (((i + 1).toFloat() / total) * 100f).roundToInt().coerceIn(0, 100)
                    withContext(Dispatchers.Main) {
                        progressBar.progress = progress
                        tvExporting.text = "Encoding burst: $progress%"
                    }
                }

                require(encodedCount > 0) { "No valid frames could be encoded into video." }

                encoder.finish()
                encoder = null
                NIOUtils.closeQuietly(outChannel)
                outChannel = null

                withContext(Dispatchers.Main) {
                    tvExporting.text = "Saving to Gallery..."
                }

                val savedUri = saveVideoToGallery(tempVideoFile, filename)
                    ?: throw IllegalStateException("Failed to save video to MediaStore.")

                withContext(Dispatchers.Main) {
                    progressBar.progress = 100
                    tvExporting.text = "Export Complete!"
                    Toast.makeText(
                        this@ExportShareActivity,
                        "Burst video saved to Movies/MultiPhotoSpeedCamera",
                        Toast.LENGTH_LONG
                    ).show()

                    val homeIntent = Intent(this@ExportShareActivity, StartActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
                        putExtra("exported_video_uri", savedUri.toString())
                    }
                    startActivity(homeIntent)
                    finish()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    isExporting = false
                    setControlsEnabled(true)
                    tvExporting.text = "Export Failed"
                    Toast.makeText(
                        this@ExportShareActivity,
                        "Could not create video: ${e.localizedMessage ?: "Unknown error"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } finally {
                try {
                    encoder?.finish()
                } catch (_: Exception) {
                }
                NIOUtils.closeQuietly(outChannel)
                if (tempVideoFile.exists()) {
                    tempVideoFile.delete()
                }
            }
        }
    }

    private fun setControlsEnabled(enabled: Boolean) {
        btnSave.isEnabled = enabled
        btnResStandard.isEnabled = enabled
        btnResHigh.isEnabled = enabled
        btnResMax.isEnabled = enabled
    }

    private fun computeEvenVideoSize(
        srcWidth: Int,
        srcHeight: Int,
        maxDimension: Int
    ): Pair<Int, Int> {
        val safeSrcW = max(2, srcWidth)
        val safeSrcH = max(2, srcHeight)
        val scale = maxDimension.toFloat() / max(safeSrcW, safeSrcH).toFloat()

        val rawW = (safeSrcW * scale).roundToInt().coerceAtLeast(2)
        val rawH = (safeSrcH * scale).roundToInt().coerceAtLeast(2)

        val evenW = (rawW - (rawW % 2)).coerceAtLeast(2)
        val evenH = (rawH - (rawH % 2)).coerceAtLeast(2)
        return Pair(evenW, evenH)
    }

    private fun ensureExactSize(source: Bitmap, targetW: Int, targetH: Int): Bitmap {
        if (source.width == targetW && source.height == targetH) {
            return source
        }
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }

    private fun decodeOrientedBitmap(uri: Uri, maxReqSize: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            val longestSide = max(bounds.outWidth, bounds.outHeight)
            while (longestSide / (sampleSize * 2) >= maxReqSize) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }

            val decoded = contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return null

            val orientation = getExifOrientation(uri)
            val rotated = applyExifRotation(decoded, orientation)
            if (rotated != decoded) {
                decoded.recycle()
            }
            rotated
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun getExifOrientation(uri: Uri): Int {
        return try {
            contentResolver.openInputStream(uri)?.use { input ->
                ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
    }

    private fun applyExifRotation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun saveVideoToGallery(sourceFile: File, displayName: String): Uri? {
        val relativePath = Environment.DIRECTORY_MOVIES + "/MultiPhotoSpeedCamera"
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, relativePath)
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }

        val itemUri = contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            ?: return null

        contentResolver.openOutputStream(itemUri)?.use { out ->
            sourceFile.inputStream().use { input ->
                input.copyTo(out)
            }
        } ?: run {
            contentResolver.delete(itemUri, null, null)
            return null
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            contentResolver.update(itemUri, values, null, null)
        }

        return itemUri
    }
}