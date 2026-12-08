package com.example.dual.frontback.mulitphotospeedcamera

import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.View
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.dual.frontback.mulitphotospeedcamera.adapters.PhotosAdapter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class SavedPhotosActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var tvEmpty: TextView
    private val photosList = mutableListOf<Uri>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_saved_photos)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.recyclerView)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        recyclerView = findViewById(R.id.recyclerView)
        tvEmpty = findViewById(R.id.tvEmpty)

        recyclerView.layoutManager = GridLayoutManager(this, 3)
        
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
                    recyclerView.visibility = View.GONE
                } else {
                    tvEmpty.visibility = View.GONE
                    recyclerView.visibility = View.VISIBLE
                    recyclerView.adapter = PhotosAdapter(photosList)
                }
            }
        }
    }

    private fun fetchPhotosFromInternalStorage(): List<Uri> {
        val picsDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        val moviesDir = getExternalFilesDir(Environment.DIRECTORY_MOVIES)
        
        val pics = picsDir?.listFiles { file -> file.isFile && file.name.endsWith(".jpg") }?.toList() ?: emptyList()
        val vids = moviesDir?.listFiles { file -> file.isFile && file.name.endsWith(".mp4") }?.toList() ?: emptyList()
        
        return (pics + vids)
            .sortedByDescending { it.lastModified() }
            .map { Uri.fromFile(it) }
    }
}