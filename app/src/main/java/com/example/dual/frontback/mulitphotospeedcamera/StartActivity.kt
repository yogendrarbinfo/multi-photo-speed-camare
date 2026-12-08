package com.example.dual.frontback.mulitphotospeedcamera

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class StartActivity : AppCompatActivity() {

    private val requestCameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            startCameraActivity()
        } else {
            Toast.makeText(this, "Camera permission is required to use this feature", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_start)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val btnTimerCamera = findViewById<Button>(R.id.btnTimerCamera)
        val btnSavedPhotos = findViewById<Button>(R.id.btnSavedPhotos)
        val btnBurstToVideo = findViewById<Button>(R.id.btnBurstToVideo)

        btnTimerCamera.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                startCameraActivity()
            } else {
                requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }

        btnSavedPhotos.setOnClickListener {
            val intent = Intent(this, SavedPhotosActivity::class.java)
            startActivity(intent)
        }

        btnBurstToVideo.setOnClickListener {
            val intent = Intent(this, BurstSelectionActivity::class.java)
            startActivity(intent)
        }
    }

    private fun startCameraActivity() {
        val intent = Intent(this, BurstCameraActivity::class.java)
        startActivity(intent)
    }
}