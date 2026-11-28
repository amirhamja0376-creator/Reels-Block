package com.example.admin

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.database.FirebaseDatabase

class AdminApp : Application() {
    override fun onCreate() {
        super.onCreate()
        isFirebaseConfigured = runCatching {
            FirebaseApp.getApps(this).isNotEmpty() || FirebaseApp.initializeApp(this) != null
        }.getOrDefault(false)

        if (isFirebaseConfigured) {
            runCatching {
                FirebaseDatabase.getInstance(FIREBASE_RTDB_URL).setPersistenceEnabled(true)
            }
        }
    }

    companion object {
        const val FIREBASE_PROJECT_ID = "guidebookbd"
        const val FIREBASE_RTDB_URL = "https://guidebookbd-default-rtdb.firebaseio.com"
        const val AUTHORIZED_ADMIN_EMAIL = "amirhamja901397@gmail.com"

        @Volatile
        var isFirebaseConfigured: Boolean = false
            private set
    }
}
