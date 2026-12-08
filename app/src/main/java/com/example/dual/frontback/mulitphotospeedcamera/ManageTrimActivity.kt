package com.example.dual.frontback.mulitphotospeedcamera

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.dual.frontback.mulitphotospeedcamera.adapters.ManageTrimAdapter

class ManageTrimActivity : AppCompatActivity() {
    
    private lateinit var rvFrames: RecyclerView
    private lateinit var ivMainPreview: ImageView
    private lateinit var btnDelete: ImageView
    private lateinit var btnNext: Button
    
    private val frames = mutableListOf<Uri>()
    private lateinit var adapter: ManageTrimAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_manage_trim)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material)
        toolbar.setNavigationOnClickListener { finish() }

        rvFrames = findViewById(R.id.rvFrames)
        ivMainPreview = findViewById(R.id.ivMainPreview)
        btnDelete = findViewById(R.id.btnDelete)
        btnNext = findViewById(R.id.btnNext)

        // Retrieve passed selected URIs
        val uriStrings = intent.getStringArrayListExtra("selected_uris")
        if (uriStrings != null) {
            frames.addAll(uriStrings.map { Uri.parse(it) })
        }

        // Setup horizontal RecyclerView
        rvFrames.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        adapter = ManageTrimAdapter(frames) { uri, _ ->
            updateMainPreview(uri)
        }
        rvFrames.adapter = adapter

        // Load initial preview
        if (frames.isNotEmpty()) {
            updateMainPreview(frames[0])
        }

        btnDelete.setOnClickListener {
            if (frames.size > 2) {
                val posToRemove = adapter.selectedIndex
                adapter.removeFrame(posToRemove)
                
                // Adjust selection index bounds
                if (adapter.selectedIndex >= frames.size) {
                    adapter.selectedIndex = frames.size - 1
                }
                
                // Highlight the new selection and update preview
                adapter.notifyItemChanged(adapter.selectedIndex)
                updateMainPreview(frames[adapter.selectedIndex])
            } else {
                Toast.makeText(this, "Minimum 2 frames required for a video sequence", Toast.LENGTH_SHORT).show()
            }
        }

        btnNext.setOnClickListener {
            val intent = Intent(this, PreviewAdjustActivity::class.java)
            // Pass the surviving frames forward
            val outUriStrings = ArrayList(frames.map { it.toString() })
            intent.putStringArrayListExtra("selected_uris", outUriStrings)
            startActivity(intent)
        }
    }
    
    private fun updateMainPreview(uri: Uri) {
        Glide.with(this).load(uri).into(ivMainPreview)
    }
}