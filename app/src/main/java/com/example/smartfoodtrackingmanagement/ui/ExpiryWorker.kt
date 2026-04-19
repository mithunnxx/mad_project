package com.example.smartfoodtrackingmanagement.ui

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.google.firebase.firestore.FirebaseFirestore

class ExpiryWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    override fun doWork(): Result {
        val db = FirebaseFirestore.getInstance()
        val current = System.currentTimeMillis()

        db.collection("foods")
            .get()
            .addOnSuccessListener { result ->
                for (doc in result) {
                    val name = doc.getString("name") ?: "Food"
                    val expiry = doc.getLong("expiryTime") ?: 0

                    if (expiry > 0 && expiry < current) {
                        sendNotification(name)
                    }
                }
            }

        return Result.success()
    }

    private fun sendNotification(foodName: String) {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "expiry_channel"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Food Expiry Alerts", NotificationManager.IMPORTANCE_DEFAULT)
            manager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setContentTitle("Food Expired!")
            .setContentText("$foodName has expired. Please check your fridge.")
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        manager.notify(foodName.hashCode(), notification)
    }
}