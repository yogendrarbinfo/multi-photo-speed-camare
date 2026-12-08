package com.example.dual.frontback.mulitphotospeedcamera.adapters

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.dual.frontback.mulitphotospeedcamera.MediaPreviewActivity
import com.example.dual.frontback.mulitphotospeedcamera.R

class PhotosAdapter(private val photos: List<Uri>) : RecyclerView.Adapter<PhotosAdapter.PhotoViewHolder>() {

    class PhotoViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivPhoto: ImageView = view.findViewById(R.id.ivPhoto)
        val ivPlayIcon: ImageView = view.findViewById(R.id.ivPlayIcon)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PhotoViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_photo, parent, false)
        return PhotoViewHolder(view)
    }

    override fun onBindViewHolder(holder: PhotoViewHolder, position: Int) {
        val uri = photos[position]
        
        // Glide natively extracts thumbnail frames from MP4 videos!
        Glide.with(holder.itemView.context)
             .load(uri)
             .centerCrop()
             .into(holder.ivPhoto)

        // Show a play button overlay if it's a video file
        if (uri.toString().endsWith(".mp4")) {
            holder.ivPlayIcon.visibility = View.VISIBLE
        } else {
            holder.ivPlayIcon.visibility = View.GONE
        }

        holder.itemView.setOnClickListener {
            val intent = Intent(holder.itemView.context, MediaPreviewActivity::class.java)
            intent.putExtra("media_uri", uri.toString())
            holder.itemView.context.startActivity(intent)
        }
    }

    override fun getItemCount() = photos.size
}