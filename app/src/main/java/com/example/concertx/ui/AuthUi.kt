package com.example.concertx.ui

import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.view.View
import android.view.Window
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.WindowInsetsCompat
import com.example.concertx.R
import com.example.concertx.utils.ThemeManager

object AuthUi {
    fun configureEdgeToEdge(window: Window, root: View, header: View, headerTopPaddingDp: Int) {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false
        val isDark = ThemeManager.isDarkMode(root.context)
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightNavigationBars = !isDark
        applyRootBottomInset(root)
        applyHeaderTopInset(header, headerTopPaddingDp)
    }

    fun configureMainEdgeToEdge(window: Window, root: View) {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        val isDark = ThemeManager.isDarkMode(root.context)
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = !isDark
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightNavigationBars = !isDark
        applyRootBottomInset(root)
    }

    fun setLightStatusBar(window: Window, lightStatusBar: Boolean) {
        val isDark = ThemeManager.isDarkMode(window.context)
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars =
            if (isDark) false else lightStatusBar
    }

    fun applyHeaderTopInset(header: View, headerTopPaddingDp: Int) {
        val baseTopPadding = (headerTopPaddingDp * header.resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(header) { view, insets ->
            val statusBarTop = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
            view.setPadding(view.paddingLeft, baseTopPadding + statusBarTop, view.paddingRight, view.paddingBottom)
            insets
        }
        ViewCompat.requestApplyInsets(header)
    }

    fun setPrompt(
        textView: TextView,
        fullText: String,
        linkedText: String,
        onClick: () -> Unit,
    ) {
        val start = fullText.lastIndexOf(linkedText)
        val end = start + linkedText.length
        val prompt = SpannableString(fullText)
        if (start >= 0) {
            prompt.setSpan(object : ClickableSpan() {
                override fun onClick(widget: View) = onClick()

                override fun updateDrawState(drawState: android.text.TextPaint) {
                    drawState.color = ContextCompat.getColor(textView.context, R.color.accent_blue)
                    drawState.isUnderlineText = false
                    drawState.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                }
            }, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            prompt.setSpan(
                ForegroundColorSpan(ContextCompat.getColor(textView.context, R.color.accent_blue)),
                start,
                end,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
            prompt.setSpan(StyleSpan(Typeface.BOLD), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        textView.text = prompt
        textView.movementMethod = LinkMovementMethod.getInstance()
        textView.highlightColor = android.graphics.Color.TRANSPARENT
    }

    private fun applyRootBottomInset(root: View) {
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bottomInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom
            view.setPadding(view.paddingLeft, view.paddingTop, view.paddingRight, bottomInset)
            insets
        }
        ViewCompat.requestApplyInsets(root)
    }
}
