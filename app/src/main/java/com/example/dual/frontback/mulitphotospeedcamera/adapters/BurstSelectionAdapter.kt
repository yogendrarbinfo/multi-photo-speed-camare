package com.example.dual.frontback.mulitphotospeedcamera.adapters

import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.dual.frontback.mulitphotospeedcamera.R
import com.google.android.material.card.MaterialCardView

class BurstSelectionAdapter(
    private val photos: List<Uri>,
    private val onSelectionChanged: (Int) -> Unit
) : RecyclerView.Adapter<BurstSelectionAdapter.BurstViewHolder>() {

    val selectedPhotos = mutableSetOf<Uri>()

    class BurstViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val cardView: MaterialCardView = view.findViewById(R.id.cardView)
        val ivPhoto: ImageView = view.findViewById(R.id.ivPhoto)
        val selectionOverlay: View = view.findViewById(R.id.selectionOverlay)
        val ivCheck: ImageView = view.findViewById(R.id.ivCheck)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BurstViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_burst_photo, parent, false)
        return BurstViewHolder(view)
    }

    override fun onBindViewHolder(holder: BurstViewHolder, position: Int) {
        val uri = photos[position]
        holder.ivPhoto.load(uri) {
            crossfade(true)
        }

        val isSelected = selectedPhotos.contains(uri)
        updateSelectionUI(holder, isSelected)

        holder.cardView.setOnClickListener {
            if (selectedPhotos.contains(uri)) {
                selectedPhotos.remove(uri)
                updateSelectionUI(holder, false)
            } else {
                selectedPhotos.add(uri)
                updateSelectionUI(holder, true)
            }
            onSelectionChanged(selectedPhotos.size)
        }
    }

    private fun updateSelectionUI(holder: BurstViewHolder, isSelected: Boolean) {
        if (isSelected) {
            holder.selectionOverlay.visibility = View.VISIBLE
            holder.ivCheck.visibility = View.VISIBLE
            holder.cardView.strokeWidth = 6
            holder.cardView.strokeColor = holder.itemView.context.getColor(R.color.app_color)
        } else {
            holder.selectionOverlay.visibility = View.GONE
            holder.ivCheck.visibility = View.GONE
            holder.cardView.strokeWidth = 0
        }
    }

    override fun getItemCount() = photos.size
}