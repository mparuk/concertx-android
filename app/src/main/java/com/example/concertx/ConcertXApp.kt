package com.example.concertx

import android.app.Application
import com.example.concertx.utils.ThemeManager

class ConcertXApp : Application() {
    override fun onCreate() {
        ThemeManager.applyTheme(this)
        super.onCreate()
    }
}
