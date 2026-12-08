package com.example.dual.frontback.mulitphotospeedcamera

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.google.android.material.switchmaterial.SwitchMaterial

class CameraSettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_camera_settings)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material)
        toolbar.setNavigationOnClickListener { finish() }

        val sharedPrefs = getSharedPreferences("CameraSettings", MODE_PRIVATE)
        
        val switchShutterSound = findViewById<SwitchMaterial>(R.id.switchShutterSound)
        val switchGridLines = findViewById<SwitchMaterial>(R.id.switchGridLines)
        val switchLocationTags = findViewById<SwitchMaterial>(R.id.switchLocationTags)

        // Load existing state
        switchShutterSound.isChecked = sharedPrefs.getBoolean("PREF_SHUTTER_SOUND", true)
        switchGridLines.isChecked = sharedPrefs.getBoolean("PREF_GRID_LINES", false)
        switchLocationTags.isChecked = sharedPrefs.getBoolean("PREF_LOCATION_TAGS", false)

        // Save state on change
        switchShutterSound.setOnCheckedChangeListener { _, isChecked ->
            sharedPrefs.edit().putBoolean("PREF_SHUTTER_SOUND", isChecked).apply()
        }
        
        switchGridLines.setOnCheckedChangeListener { _, isChecked ->
            sharedPrefs.edit().putBoolean("PREF_GRID_LINES", isChecked).apply()
        }
        
        switchLocationTags.setOnCheckedChangeListener { _, isChecked ->
            sharedPrefs.edit().putBoolean("PREF_LOCATION_TAGS", isChecked).apply()
        }
    }
}