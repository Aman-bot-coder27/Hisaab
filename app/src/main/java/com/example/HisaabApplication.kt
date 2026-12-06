package com.example

import android.app.Application
import android.util.Log
import com.example.data.configureAppCheck
import com.google.firebase.FirebaseApp

class HisaabApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
            configureAppCheck(this, null)
        } catch (t: Throwable) {
            Log.e("HisaabApplication", "Safe fallback: Firebase initialization or AppCheck failed on application startup", t)
        }
    }
}
