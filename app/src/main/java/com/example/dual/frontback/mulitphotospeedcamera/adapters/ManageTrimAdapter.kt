package com.example.dual.frontback.mulitphotospeedcamera.adapters

import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.dual.frontback.mulitphotospeedcamera.R
import com.google.android.material.card.MaterialCardView

class ManageTrimAdapter(
    private val frames: MutableList<Uri>,
    private val onFrameSelected: (Uri, Int) -> Unit
) : RecyclerView.Adapter<ManageTrimAdapter.FrameViewHolder>() {

    var selectedIndex = 0

    class FrameViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val cardView: MaterialCardView = view.findViewById(R.id.cardView)
        val ivThumbnail: ImageView = view.findViewById(R.id.ivThumbnail)
        val selectionOverlay: View = view.findViewById(R.id.selectionOverlay)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FrameViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_frame, parent, false)
        return FrameViewHolder(view)
    }

    override fun onBindViewHolder(holder: FrameViewHolder, position: Int) {
        val uri = frames[position]
        Glide.with(holder.itemView.context).load(uri).into(holder.ivThumbnail)

        // Highlight selected item and dim unselected items
        if (position == selectedIndex) {
            holder.selectionOverlay.visibility = View.GONE
            holder.cardView.strokeWidth = 6
            holder.cardView.strokeColor = holder.itemView.context.getColor(R.color.app_color)
        } else {
            holder.selectionOverlay.visibility = View.VISIBLE
            holder.cardView.strokeWidth = 0
        }

        holder.itemView.setOnClickListener {
            if (selectedIndex != holder.adapterPosition) {
                val previousIndex = selectedIndex
                selectedIndex = holder.adapterPosition
                notifyItemChanged(previousIndex)
                notifyItemChanged(selectedIndex)
                onFrameSelected(uri, selectedIndex)
            }
        }
    }

    override fun getItemCount() = frames.size

    fun removeFrame(position: Int) {
        frames.removeAt(position)
        notifyItemRemoved(position)
        notifyItemRangeChanged(position, frames.size)
    }
}