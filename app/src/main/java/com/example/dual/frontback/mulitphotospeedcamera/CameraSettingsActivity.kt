package com.example.dual.frontback.mulitphotospeedcamera

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.Spinner
import com.google.android.material.switchmaterial.SwitchMaterial

class CameraSettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_camera_settings)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material)
        toolbar.setNavigationOnClickListener { finish() }

        val sharedPrefs = getSharedPreferences("CameraSettings", MODE_PRIVATE)
        
        val switchMotionTrigger = findViewById<SwitchMaterial>(R.id.switchMotionTrigger)
        val motionSettingsLayout = findViewById<LinearLayout>(R.id.motionSettingsLayout)
        val spinnerSensitivity = findViewById<Spinner>(R.id.spinnerSensitivity)
        val spinnerMotionBurstCount = findViewById<Spinner>(R.id.spinnerMotionBurstCount)
        val switchContinuousDetection = findViewById<SwitchMaterial>(R.id.switchContinuousDetection)
        val switchAutoRearm = findViewById<SwitchMaterial>(R.id.switchAutoRearm)
        
        val switchShutterSound = findViewById<SwitchMaterial>(R.id.switchShutterSound)
        val switchGridLines = findViewById<SwitchMaterial>(R.id.switchGridLines)
        val switchLocationTags = findViewById<SwitchMaterial>(R.id.switchLocationTags)

        // Load existing state
        switchMotionTrigger.isChecked = sharedPrefs.getBoolean("PREF_MOTION_TRIGGER", false)
        motionSettingsLayout.visibility = if (switchMotionTrigger.isChecked) View.VISIBLE else View.GONE
        switchContinuousDetection.isChecked = sharedPrefs.getBoolean("PREF_CONTINUOUS_DETECTION", false)
        switchAutoRearm.isChecked = sharedPrefs.getBoolean("PREF_AUTO_REARM", false)
        
        switchShutterSound.isChecked = sharedPrefs.getBoolean("PREF_SHUTTER_SOUND", true)
        switchGridLines.isChecked = sharedPrefs.getBoolean("PREF_GRID_LINES", false)
        switchLocationTags.isChecked = sharedPrefs.getBoolean("PREF_LOCATION_TAGS", false)

        // Save state on change
        switchMotionTrigger.setOnCheckedChangeListener { _, isChecked ->
            sharedPrefs.edit().putBoolean("PREF_MOTION_TRIGGER", isChecked).apply()
            motionSettingsLayout.visibility = if (isChecked) View.VISIBLE else View.GONE
        }
        
        switchContinuousDetection.setOnCheckedChangeListener { _, isChecked ->
            sharedPrefs.edit().putBoolean("PREF_CONTINUOUS_DETECTION", isChecked).apply()
        }

        switchAutoRearm.setOnCheckedChangeListener { _, isChecked ->
            sharedPrefs.edit().putBoolean("PREF_AUTO_REARM", isChecked).apply()
        }

        // Setup Spinners
        val sensitivityOptions = arrayOf("Low", "Medium", "High")
        val sensitivityAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, sensitivityOptions)
        spinnerSensitivity.adapter = sensitivityAdapter
        spinnerSensitivity.setSelection(sharedPrefs.getInt("PREF_MOTION_SENSITIVITY", 1)) // Default: Medium
        
        spinnerSensitivity.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                sharedPrefs.edit().putInt("PREF_MOTION_SENSITIVITY", position).apply()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        val burstCountOptions = arrayOf("20 photos", "30 photos", "50 photos")
        val burstCountAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, burstCountOptions)
        spinnerMotionBurstCount.adapter = burstCountAdapter
        spinnerMotionBurstCount.setSelection(sharedPrefs.getInt("PREF_MOTION_BURST_COUNT_INDEX", 0)) // Default: 20
        
        spinnerMotionBurstCount.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                sharedPrefs.edit().putInt("PREF_MOTION_BURST_COUNT_INDEX", position).apply()
                val count = when (position) {
                    0 -> 20
                    1 -> 30
                    else -> 50
                }
                sharedPrefs.edit().putInt("PREF_MOTION_BURST_COUNT", count).apply()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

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