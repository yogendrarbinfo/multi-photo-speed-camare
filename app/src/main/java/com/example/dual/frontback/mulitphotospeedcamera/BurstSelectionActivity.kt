package com.example.dual.frontback.mulitphotospeedcamera

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.dual.frontback.mulitphotospeedcamera.adapters.BurstSelectionAdapter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class BurstSelectionActivity : AppCompatActivity() {

    private lateinit var rvPhotos: RecyclerView
    private lateinit var tvEmpty: TextView
    private lateinit var btnNext: Button
    private lateinit var toolbar: Toolbar
    
    private val photosList = mutableListOf<Uri>()
    private lateinit var adapter: BurstSelectionAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_burst_selection)

        toolbar = findViewById(R.id.toolbar)
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material)
        toolbar.setNavigationOnClickListener { finish() }

        rvPhotos = findViewById(R.id.rvPhotos)
        tvEmpty = findViewById(R.id.tvEmpty)
        btnNext = findViewById(R.id.btnNext)

        rvPhotos.layoutManager = GridLayoutManager(this, 3)
        btnNext.isEnabled = false
        btnNext.alpha = 0.5f

        btnNext.setOnClickListener {
            val selectedUris = adapter.selectedPhotos.toList()
            if (selectedUris.size >= 2) {
                val intent = Intent(this, ManageTrimActivity::class.java)
                val uriStrings = ArrayList(selectedUris.map { it.toString() })
                intent.putStringArrayListExtra("selected_uris", uriStrings)
                startActivity(intent)
            } else {
                Toast.makeText(this, "Please select at least 2 photos", Toast.LENGTH_SHORT).show()
            }
        }

        loadPhotos()
    }

    private fun loadPhotos() {
        CoroutineScope(Dispatchers.IO).launch {
            val uris = fetchPhotosFromInternalStorage()
            withContext(Dispatchers.Main) {
                photosList.clear()
                photosList.addAll(uris)
                if (photosList.isEmpty()) {
                    tvEmpty.visibility = View.VISIBLE
                    rvPhotos.visibility = View.GONE
                } else {
                    tvEmpty.visibility = View.GONE
                    rvPhotos.visibility = View.VISIBLE
                    
                    adapter = BurstSelectionAdapter(photosList) { selectedCount ->
                        updateSelectionState(selectedCount)
                    }
                    rvPhotos.adapter = adapter
                }
            }
        }
    }
    
    private fun updateSelectionState(count: Int) {
        toolbar.title = "Select Burst ($count)"
        if (count >= 2) {
            btnNext.isEnabled = true
            btnNext.alpha = 1.0f
        } else {
            btnNext.isEnabled = false
            btnNext.alpha = 0.5f
        }
    }

    private fun fetchPhotosFromInternalStorage(): List<Uri> {
        val directory = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        return directory?.listFiles { file -> file.isFile && file.name.endsWith(".jpg") }
            ?.sortedByDescending { it.lastModified() }
            ?.map { Uri.fromFile(it) } ?: emptyList()
    }
}