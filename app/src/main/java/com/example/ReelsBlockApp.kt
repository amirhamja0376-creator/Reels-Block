package com.example

import android.app.Application
import android.os.Build
import com.example.util.ProtectionNotificationManager
import com.example.worker.LimitSyncWorker
import com.google.firebase.FirebaseApp
import com.google.firebase.database.FirebaseDatabase

class ReelsBlockApp : Application() {

    override fun onCreate() {
        super.onCreate()
        val isRobolectricTest = "robolectric".equals(Build.FINGERPRINT, ignoreCase = true)
        if (!isRobolectricTest) {
            runCatching {
                if (FirebaseApp.getApps(this).isNotEmpty() || FirebaseApp.initializeApp(this) != null) {
                    val db = FirebaseDatabase.getInstance(FIREBASE_RTDB_URL)
                    db.setPersistenceEnabled(true)
                }
            }
        }
        ProtectionNotificationManager.ensureChannels(this)
        if (!isRobolectricTest) {
            runCatching {
                LimitSyncWorker.schedulePeriodic(this)
            }
        }
    }

    companion object {
        const val FIREBASE_RTDB_URL = "https://guidebookbd-default-rtdb.firebaseio.com"
        const val FIREBASE_STORAGE_BUCKET = "gs://guidebookbd.firebasestorage.app"
        const val AUTHORIZED_ADMIN_EMAIL = "amirhamja901397@gmail.com"
    }
}
