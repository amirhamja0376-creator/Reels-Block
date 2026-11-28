package com.example.service

import com.example.ReelsBlockApp
import com.example.util.ProtectionNotificationManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class ReelsBlockMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        runCatching {
            FirebaseDatabase.getInstance(ReelsBlockApp.FIREBASE_RTDB_URL)
                .getReference("users")
                .child(uid)
                .child("fcmToken")
                .setValue(token)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title
            ?: message.data["title"]
            ?: "Reels Block Update"
        val body = message.notification?.body
            ?: message.data["body"]
            ?: "Your study schedule or restriction policy has been updated."
        ProtectionNotificationManager.notifyRemoteMessage(applicationContext, title, body)
    }
}
