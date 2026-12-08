package com.example.dual.frontback.mulitphotospeedcamera.utils

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.util.AttributeSet
import android.view.View

class FaceDetectionOverlayView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val faces = mutableListOf<Rect>()
    private var imageWidth: Int = 1
    private var imageHeight: Int = 1
    private var isFrontFacing: Boolean = false

    private val paint = Paint().apply {
        color = Color.parseColor("#FFFFFF") // App color
        style = Paint.Style.STROKE
        strokeWidth = 8f
    }

    fun setFaces(faceRects: List<Rect>, imgW: Int, imgH: Int, frontFacing: Boolean) {
        faces.clear()
        faces.addAll(faceRects)
        imageWidth = imgW
        imageHeight = imgH
        isFrontFacing = frontFacing
        invalidate()
    }
    
    fun clear() {
        faces.clear()
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (faces.isEmpty()) return

        val viewWidth = width.toFloat()
        val viewHeight = height.toFloat()

        // Calculate scaling factors
        val scaleX = viewWidth / imageWidth.toFloat()
        val scaleY = viewHeight / imageHeight.toFloat()
        val scale = scaleX.coerceAtLeast(scaleY)

        // Calculate offsets to center the crop
        val offsetX = (viewWidth - imageWidth * scale) / 2f
        val offsetY = (viewHeight - imageHeight * scale) / 2f

        for (face in faces) {
            // Scale coordinates
            var left = face.left * scale + offsetX
            var right = face.right * scale + offsetX
            val top = face.top * scale + offsetY
            val bottom = face.bottom * scale + offsetY

            // Mirror X coordinates for front camera
            if (isFrontFacing) {
                val tempLeft = left
                left = viewWidth - right
                right = viewWidth - tempLeft
            }

            canvas.drawRect(left, top, right, bottom, paint)
        }
    }
}