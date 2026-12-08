package com.example.dual.frontback.mulitphotospeedcamera

import android.Manifest
import android.annotation.SuppressLint
import android.content.SharedPreferences
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.view.MotionEvent
import android.view.View
import androidx.camera.core.CameraControl
import androidx.camera.core.FocusMeteringAction
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.AspectRatio
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.camera.core.UseCaseGroup
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.dual.frontback.mulitphotospeedcamera.utils.FaceDetectionOverlayView
import com.google.android.material.card.MaterialCardView
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class BurstCameraActivity : AppCompatActivity() {

    private lateinit var btnFlash: TextView
    private lateinit var btnTimer: TextView
    private lateinit var btnAspectRatio: TextView
    private lateinit var btnFaceDetection: TextView
    private lateinit var btnSettings: TextView

    private lateinit var settingsPanel: MaterialCardView
    private lateinit var spinnerRepeatCount: Spinner
    private lateinit var tvIntervalValue: TextView
    private lateinit var seekBarInterval: SeekBar

    private lateinit var btnRepeatSettings: ImageView
    private lateinit var btnCapture: ImageView
    private lateinit var btnSwitchCamera: ImageView
    private lateinit var viewFinder: PreviewView
    private lateinit var tvCountdown: TextView
    private lateinit var faceOverlay: FaceDetectionOverlayView
    private lateinit var ivFocusRing: ImageView

    private var imageCapture: ImageCapture? = null
    private var imageAnalysis: ImageAnalysis? = null
    private var cameraControl: CameraControl? = null
    private var cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
    private lateinit var cameraExecutor: ExecutorService

    // ML Kit Face Detector
    private lateinit var faceDetector: FaceDetector
    private lateinit var sharedPrefs: SharedPreferences

    // State Variables
    private var flashMode = 0 // 0: Auto, 1: On, 2: Off
    private var timerMode = 0 // 0: Off, 1: 3s, 2: 5s, 3: 10s
    private var aspectRatio = 1 // 0: 4:3, 1: 16:9, 2: 1:1, 3: Full
    private var isFaceDetectionEnabled = false
    
    // Motion Trigger Variables
    private var isMotionTriggerEnabled = false
    private var motionSensitivity = 1 // 0: Low, 1: Med, 2: High
    private var motionBurstCount = 20
    private var continuousMotionDetection = false
    private var autoRearmMotion = false
    private var isMotionDetectionArmed = true
    private var isCapturingMotionBurst = false

    private val requestCameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            startCamera()
        } else {
            Toast.makeText(this, "Camera permission is required", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_burst_camera)

        cameraExecutor = Executors.newSingleThreadExecutor()
        
        // Initialize high-speed ML Kit Face Detector
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setContourMode(FaceDetectorOptions.CONTOUR_MODE_NONE)
            .build()
        faceDetector = FaceDetection.getClient(options)
        sharedPrefs = getSharedPreferences("CameraSettings", MODE_PRIVATE)

        initViews()
        setupSpinners()
        setupClickListeners()

        if (allPermissionsGranted()) {
            startCamera()
        } else {
            requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    override fun onResume() {
        super.onResume()
        restoreSettings()
        // If the user changed face detection or motion detection settings, we may need to restart the camera
        if (allPermissionsGranted()) {
            startCamera()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
        faceDetector.close()
    }

    private fun allPermissionsGranted() = ContextCompat.checkSelfPermission(
        this, Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED

    private fun initViews() {
        viewFinder = findViewById(R.id.viewFinder)
        faceOverlay = findViewById(R.id.faceOverlay)
        ivFocusRing = findViewById(R.id.ivFocusRing)
        tvCountdown = findViewById(R.id.tvCountdown)
        btnFlash = findViewById(R.id.btnFlash)
        btnTimer = findViewById(R.id.btnTimer)
        btnAspectRatio = findViewById(R.id.btnAspectRatio)
        btnFaceDetection = findViewById(R.id.btnFaceDetection)
        btnSettings = findViewById(R.id.btnSettings)

        settingsPanel = findViewById(R.id.settingsPanel)
        spinnerRepeatCount = findViewById(R.id.spinnerRepeatCount)
        tvIntervalValue = findViewById(R.id.tvIntervalValue)
        seekBarInterval = findViewById(R.id.seekBarInterval)

        btnRepeatSettings = findViewById(R.id.btnRepeatSettings)
        btnCapture = findViewById(R.id.btnCapture)
        btnSwitchCamera = findViewById(R.id.btnSwitchCamera)
    }

    private fun restoreSettings() {
        flashMode = sharedPrefs.getInt("PREF_FLASH_MODE", 0)
        timerMode = sharedPrefs.getInt("PREF_TIMER_MODE", 0)
        aspectRatio = sharedPrefs.getInt("PREF_ASPECT_RATIO", 1)
        isFaceDetectionEnabled = sharedPrefs.getBoolean("PREF_FACE_DETECTION", false)
        
        isMotionTriggerEnabled = sharedPrefs.getBoolean("PREF_MOTION_TRIGGER", false)
        motionSensitivity = sharedPrefs.getInt("PREF_MOTION_SENSITIVITY", 1)
        motionBurstCount = sharedPrefs.getInt("PREF_MOTION_BURST_COUNT", 20)
        continuousMotionDetection = sharedPrefs.getBoolean("PREF_CONTINUOUS_DETECTION", false)
        autoRearmMotion = sharedPrefs.getBoolean("PREF_AUTO_REARM", false)
        
        // Ensure armed initially
        isMotionDetectionArmed = true
        isCapturingMotionBurst = false
        
        val spinnerIndex = sharedPrefs.getInt("PREF_REPEAT_COUNT_INDEX", 0)
        spinnerRepeatCount.setSelection(spinnerIndex)
        
        val sliderProgress = sharedPrefs.getInt("PREF_INTERVAL_PROGRESS", 9)
        seekBarInterval.progress = sliderProgress
        
        updateFlashUI()
        updateTimerUI()
        updateRatioUI()
        updateFaceDetectionUI()
    }

    private fun updateFlashUI() {
        val text = when (flashMode) {
            0 -> "Flash\nAUTO"
            1 -> "Flash\nON"
            else -> "Flash\nOFF"
        }
        btnFlash.text = text
    }

    private fun updateTimerUI() {
        val text = when (timerMode) {
            0 -> "Timer\nOFF"
            1 -> "Timer\n3s"
            2 -> "Timer\n5s"
            else -> "Timer\n10s"
        }
        btnTimer.text = text
    }

    private fun updateRatioUI() {
        val text = when (aspectRatio) {
            0 -> "Ratio\n4:3"
            1 -> "Ratio\n16:9"
            2 -> "Ratio\n1:1"
            else -> "Ratio\nFull"
        }
        btnAspectRatio.text = text
    }

    private fun updateFaceDetectionUI() {
        btnFaceDetection.text = if (isFaceDetectionEnabled) "Face Det.\nON" else "Face Det.\nOFF"
        faceOverlay.visibility = if (isFaceDetectionEnabled) View.VISIBLE else View.GONE
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider: ProcessCameraProvider = cameraProviderFuture.get()

            val targetAspectRatio = if (aspectRatio == 1 || aspectRatio == 3) {
                AspectRatio.RATIO_16_9
            } else {
                AspectRatio.RATIO_4_3
            }

            val preview = Preview.Builder()
                .setTargetAspectRatio(targetAspectRatio)
                .build()
                .also {
                    it.setSurfaceProvider(viewFinder.surfaceProvider)
                }

            imageCapture = ImageCapture.Builder()
                .setTargetAspectRatio(targetAspectRatio)
                .setFlashMode(getFlashModeForCamera())
                .build()

            imageAnalysis = ImageAnalysis.Builder()
                .setTargetAspectRatio(targetAspectRatio)
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also {
                    it.setAnalyzer(cameraExecutor, FaceAnalyzer())
                }

            val viewPort = viewFinder.viewPort

            val useCaseGroupBuilder = UseCaseGroup.Builder()
                .addUseCase(preview)
                .addUseCase(imageCapture!!)

            if (imageAnalysis != null && (isFaceDetectionEnabled || isMotionTriggerEnabled)) {
                useCaseGroupBuilder.addUseCase(imageAnalysis!!)
            }

            if (viewPort != null) {
                useCaseGroupBuilder.setViewPort(viewPort)
            }

            try {
                cameraProvider.unbindAll()
                val camera = cameraProvider.bindToLifecycle(
                    this, cameraSelector, useCaseGroupBuilder.build()
                )
                cameraControl = camera.cameraControl
            } catch (exc: Exception) {
                Log.e("BurstCameraActivity", "Use case binding failed", exc)
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private inner class FaceAnalyzer : ImageAnalysis.Analyzer {
        private var previousYData: ByteArray? = null
        
        @SuppressLint("UnsafeOptInUsageError")
        override fun analyze(imageProxy: ImageProxy) {
            val mediaImage = imageProxy.image
            if (mediaImage != null) {
                // 1. Motion Detection Logic
                if (isMotionTriggerEnabled && isMotionDetectionArmed && !isCapturingMotionBurst) {
                    val yBuffer = imageProxy.planes[0].buffer
                    val yData = ByteArray(yBuffer.remaining())
                    yBuffer.get(yData)
                    
                    if (previousYData != null && previousYData!!.size == yData.size) {
                        val step = 4 // sample every 4th pixel for speed
                        var changedPixels = 0
                        val totalPixels = yData.size / step
                        
                        val pixelDiffThreshold = when (motionSensitivity) {
                            0 -> 60  // Low sensitivity
                            1 -> 40  // Med
                            else -> 25 // High
                        }
                        
                        val areaThresholdRatio = when(motionSensitivity) {
                            0 -> 0.08f // 8% area
                            1 -> 0.04f // 4% area
                            else -> 0.015f // 1.5% area
                        }
                        
                        for (i in yData.indices step step) {
                            val p1 = yData[i].toInt() and 0xFF
                            val p2 = previousYData!![i].toInt() and 0xFF
                            if (Math.abs(p1 - p2) > pixelDiffThreshold) {
                                changedPixels++
                            }
                        }
                        
                        if (changedPixels.toFloat() / totalPixels > areaThresholdRatio) {
                            // Motion detected!
                            Log.d("BurstCameraActivity", "Motion detected! Triggering burst...")
                            previousYData = null // Reset baseline
                            runOnUiThread {
                                triggerMotionBurst()
                            }
                        }
                    }
                    
                    // Only update baseline if we haven't triggered a burst
                    if (!isCapturingMotionBurst) {
                        previousYData = yData.clone() // Clone because buffer is reused
                    }
                }

                // 2. Face Detection Logic
                if (isFaceDetectionEnabled) {
                    val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                    
                    faceDetector.process(image)
                        .addOnSuccessListener { faces ->
                            val faceRects = faces.map { it.boundingBox }
                            val isFront = cameraSelector == CameraSelector.DEFAULT_FRONT_CAMERA
                            
                            val imgW = if (imageProxy.imageInfo.rotationDegrees % 180 == 90) imageProxy.height else imageProxy.width
                            val imgH = if (imageProxy.imageInfo.rotationDegrees % 180 == 90) imageProxy.width else imageProxy.height
                            
                            faceOverlay.setFaces(faceRects, imgW, imgH, isFront)
                        }
                        .addOnFailureListener { e ->
                            Log.e("BurstCameraActivity", "Face detection failed", e)
                        }
                        .addOnCompleteListener {
                            imageProxy.close()
                        }
                } else {
                    imageProxy.close()
                }
            } else {
                imageProxy.close()
            }
        }
    }

    private fun getFlashModeForCamera(): Int {
        return when (flashMode) {
            1 -> ImageCapture.FLASH_MODE_ON
            2 -> ImageCapture.FLASH_MODE_OFF
            else -> ImageCapture.FLASH_MODE_AUTO
        }
    }

    private var selectedIntervalMillis = 1000L

    private fun setupSpinners() {
        val countOptions = arrayOf("1", "2", "3", "5", "10","20","40","50","Custom")
        val countAdapter =
            ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, countOptions)
        spinnerRepeatCount.adapter = countAdapter
        
        spinnerRepeatCount.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                sharedPrefs.edit().putInt("PREF_REPEAT_COUNT_INDEX", position).apply()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        seekBarInterval.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                // Map progress (0-50) to 0.1s - 5.1s
                val intervalSeconds = (progress + 1) / 10f
                selectedIntervalMillis = (intervalSeconds * 1000).toLong()
                tvIntervalValue.text = String.format(Locale.US, "%.1fs", intervalSeconds)
                sharedPrefs.edit().putInt("PREF_INTERVAL_PROGRESS", progress).apply()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
    }

    private fun setupClickListeners() {
        btnFlash.setOnClickListener {
            flashMode = (flashMode + 1) % 3
            updateFlashUI()
            sharedPrefs.edit().putInt("PREF_FLASH_MODE", flashMode).apply()
            imageCapture?.flashMode = getFlashModeForCamera()
        }

        btnTimer.setOnClickListener {
            timerMode = (timerMode + 1) % 4
            updateTimerUI()
            sharedPrefs.edit().putInt("PREF_TIMER_MODE", timerMode).apply()
        }

        btnAspectRatio.setOnClickListener {
            aspectRatio = (aspectRatio + 1) % 4
            updateRatioUI()
            sharedPrefs.edit().putInt("PREF_ASPECT_RATIO", aspectRatio).apply()
            updatePreviewRatio()
        }

        btnFaceDetection.setOnClickListener {
            isFaceDetectionEnabled = !isFaceDetectionEnabled
            updateFaceDetectionUI()
            sharedPrefs.edit().putBoolean("PREF_FACE_DETECTION", isFaceDetectionEnabled).apply()
            
            if (!isFaceDetectionEnabled) {
                faceOverlay.clear()
            }
            startCamera() // Rebind with/without ImageAnalysis
        }
        
        btnSettings.setOnClickListener {
            val intent = Intent(this, CameraSettingsActivity::class.java)
            startActivity(intent)
        }

        btnRepeatSettings.setOnClickListener {
            settingsPanel.visibility = if (settingsPanel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }

        btnSwitchCamera.setOnClickListener {
            cameraSelector = if (cameraSelector == CameraSelector.DEFAULT_BACK_CAMERA) {
                CameraSelector.DEFAULT_FRONT_CAMERA
            } else {
                CameraSelector.DEFAULT_BACK_CAMERA
            }
            faceOverlay.clear()
            startCamera()
        }

        btnCapture.setOnClickListener {
            startCaptureSequence()
        }
        
        setupTouchFocusListener()
    }
    
    @SuppressLint("ClickableViewAccessibility")
    private fun setupTouchFocusListener() {
        viewFinder.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_DOWN) {
                focusOnPoint(event.x, event.y)
                true
            } else {
                false
            }
        }
    }

    private fun focusOnPoint(x: Float, y: Float) {
        val factory = viewFinder.meteringPointFactory
        val point = factory.createPoint(x, y)
        val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF)
            .setAutoCancelDuration(3, TimeUnit.SECONDS)
            .build()

        cameraControl?.startFocusAndMetering(action)

        // Show UI focus ring animation
        showFocusRing(x, y)
    }

    private fun showFocusRing(x: Float, y: Float) {
        val ringWidth = ivFocusRing.width
        val offset = if (ringWidth > 0) ringWidth / 2f else 100f // fallback offset

        ivFocusRing.x = x - offset
        ivFocusRing.y = y - offset
        ivFocusRing.visibility = View.VISIBLE
        ivFocusRing.alpha = 1f
        ivFocusRing.scaleX = 1.5f
        ivFocusRing.scaleY = 1.5f

        ivFocusRing.animate()
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(200)
            .withEndAction {
                ivFocusRing.postDelayed({
                    ivFocusRing.animate().alpha(0f).setDuration(200).withEndAction {
                        ivFocusRing.visibility = View.GONE
                    }
                }, 1000)
            }
    }

    private fun updatePreviewRatio() {
        val layoutParams = viewFinder.layoutParams as ConstraintLayout.LayoutParams
        when (aspectRatio) {
            0 -> { // 4:3
                layoutParams.width = 0
                layoutParams.height = 0
                layoutParams.dimensionRatio = "H,3:4"
            }
            1 -> { // 16:9
                layoutParams.width = 0
                layoutParams.height = 0
                layoutParams.dimensionRatio = "H,9:16"
            }
            2 -> { // 1:1
                layoutParams.width = 0
                layoutParams.height = 0
                layoutParams.dimensionRatio = "H,1:1"
            }
            3 -> { // Full
                layoutParams.width = ConstraintLayout.LayoutParams.MATCH_PARENT
                layoutParams.height = ConstraintLayout.LayoutParams.MATCH_PARENT
                layoutParams.dimensionRatio = null
            }
        }
        viewFinder.layoutParams = layoutParams

        // Wait for the layout to resize, then rebind the camera so it captures the new ViewPort
        viewFinder.post {
            startCamera()
        }
    }

    private fun triggerMotionBurst() {
        if (!isMotionDetectionArmed || isCapturingMotionBurst) return
        isCapturingMotionBurst = true
        isMotionDetectionArmed = false
        
        Toast.makeText(this, "Motion Detected! Capturing $motionBurstCount photos...", Toast.LENGTH_SHORT).show()
        startCaptureSequence(isMotionBurst = true)
    }

    private fun startCaptureSequence(isMotionBurst: Boolean = false) {
        lifecycleScope.launch {
            btnCapture.isEnabled = false
            btnCapture.alpha = 0.5f

            // 1. Handle Timer (skip timer for motion burst)
            val timerSeconds = if (isMotionBurst) 0 else when (timerMode) {
                1 -> 3
                2 -> 5
                3 -> 10
                else -> 0
            }

            if (timerSeconds > 0) {
                tvCountdown.visibility = View.VISIBLE
                for (i in timerSeconds downTo 1) {
                    tvCountdown.text = i.toString()
                    delay(1000)
                }
                tvCountdown.visibility = View.GONE
            }

            // 2. Handle Burst/Repeat Captures
            val repeatCount = if (isMotionBurst) {
                motionBurstCount
            } else {
                val countString = spinnerRepeatCount.selectedItem.toString()
                if (countString == "Custom") 1 else countString.toIntOrNull() ?: 1
            }

            for (i in 1..repeatCount) {
                takePhoto()
                if (i < repeatCount) {
                    delay(selectedIntervalMillis) // Assuming we use the same selectedIntervalMillis or a fast one for motion
                }
            }

            btnCapture.isEnabled = true
            btnCapture.alpha = 1.0f
            
            // 3. Post-capture motion rearming
            if (isMotionBurst) {
                isCapturingMotionBurst = false
                if (autoRearmMotion || continuousMotionDetection) {
                    delay(1000) // Cooldown before re-arming
                    isMotionDetectionArmed = true
                    Toast.makeText(this@BurstCameraActivity, "Motion detection re-armed", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@BurstCameraActivity, "Motion detection paused. Toggle in settings to rearm.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun takePhoto() {
        val imageCapture = imageCapture ?: return

        // Create time stamped name
        val name = "MultiPhotoSpeedCamera_" + SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(System.currentTimeMillis()) + ".jpg"
        
        // Save to internal app-specific storage (no permissions required)
        val photoFile = File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), name)

        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onError(exc: ImageCaptureException) {
                    Log.e("BurstCameraActivity", "Photo capture failed: ${exc.message}", exc)
                    Toast.makeText(baseContext, "Capture failed", Toast.LENGTH_SHORT).show()
                }

                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    val msg = "Photo capture succeeded"
                    Toast.makeText(baseContext, msg, Toast.LENGTH_SHORT).show()
                    Log.d("BurstCameraActivity", "$msg: ${photoFile.absolutePath}")
                }
            }
        )
    }
}