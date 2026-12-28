package com.StaticBreaker.StaticBreak

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView

class BlockOverlayWindow(private val context: Context) {

    private val windowManager: WindowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var overlayView: View? = null

    fun show() {
        if (overlayView != null) return // Already showing

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            // LAYOUT_IN_SCREEN ensures it draws completely over everything, even the status bar
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or 
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        )

        layoutParams.gravity = Gravity.CENTER

        // Construct a completely black screen programmatically
        val container = FrameLayout(context)
        container.setBackgroundColor(Color.BLACK)

        val textView = TextView(context)
        textView.text = "You're taking a Static break.\nUnlocks in a bit."
        textView.setTextColor(Color.WHITE)
        textView.textSize = 28f // Made the text slightly bigger for impact
        textView.gravity = Gravity.CENTER
        textView.textAlignment = View.TEXT_ALIGNMENT_CENTER // Ensures the second line is centered under the first
        
        // Block all touches from reaching the app underneath
        container.setOnTouchListener { _, _ -> true }

        val textParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        )
        textParams.gravity = Gravity.CENTER
        container.addView(textView, textParams)

        overlayView = container
        windowManager.addView(overlayView, layoutParams)
    }

    fun hide() {
        overlayView?.let {
            windowManager.removeView(it)
            overlayView = null
        }
    }
}
