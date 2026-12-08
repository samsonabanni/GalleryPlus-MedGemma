package com.google.ai.edge.gallery

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log

/**
 * Gallery+ addition: while the model is answering, run a foreground service with a CPU wake lock so
 * Android does not kill the app for "excessive CPU" when a call or another app covers the screen.
 */
object AnswerKeepAlive {
  @Volatile private var appContext: Context? = null
  @Volatile private var running = false

  fun init(context: Context) {
    appContext = context.applicationContext
  }

  fun set(inProgress: Boolean) {
    val ctx = appContext ?: return
    if (inProgress == running) return
    running = inProgress
    val intent = Intent(ctx, AnswerKeepAliveService::class.java)
    try {
      if (inProgress) ctx.startForegroundService(intent) else ctx.stopService(intent)
    } catch (e: Exception) {
      Log.w("AnswerKeepAlive", "could not change keep-alive service", e)
    }
  }
}

class AnswerKeepAliveService : Service() {
  private var wakeLock: PowerManager.WakeLock? = null

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    val nm = getSystemService(NotificationManager::class.java)
    nm.createNotificationChannel(
      NotificationChannel(CHANNEL, "Model answering", NotificationManager.IMPORTANCE_LOW)
    )
    val notification =
      Notification.Builder(this, CHANNEL)
        .setContentTitle("MedGemma is answering")
        .setContentText("Keeps running if you switch apps or take a call")
        .setSmallIcon(android.R.drawable.stat_sys_download)
        .setOngoing(true)
        .build()
    if (Build.VERSION.SDK_INT >= 29) {
      startForeground(ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
    } else {
      startForeground(ID, notification)
    }
    if (wakeLock == null) {
      wakeLock =
        getSystemService(PowerManager::class.java)
          .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "GalleryPlus:answer")
          .apply { acquire(60 * 60 * 1000L) }
    }
    return START_NOT_STICKY
  }

  override fun onDestroy() {
    wakeLock?.let { if (it.isHeld) it.release() }
    wakeLock = null
    super.onDestroy()
  }

  companion object {
    private const val CHANNEL = "answer_keep_alive"
    private const val ID = 4711
  }
}
