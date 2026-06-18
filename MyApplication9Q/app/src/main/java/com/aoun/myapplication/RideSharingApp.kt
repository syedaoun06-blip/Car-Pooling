package com.aoun.myapplication

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate

class RideSharingApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Globally force Light Mode for this application to avoid layout/text inversion bugs
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
    }
}
