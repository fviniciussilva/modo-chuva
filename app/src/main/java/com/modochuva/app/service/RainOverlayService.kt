package com.modochuva.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.modochuva.app.MainActivity
import com.modochuva.app.R
import kotlin.math.abs

class RainOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private var bubbleView: View? = null
    private var lockView: View? = null
    private var isLocked = false

    override fun onCreate() {
        super.onCreate()
        isServiceRunning = true
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
        showBubble()
        RainTileService.requestTileUpdate(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_SERVICE -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_UNLOCK_RAIN_MODE -> {
                if (isLocked) {
                    deactivateRainLock()
                    Toast.makeText(this, "Modo Chuva desativado!", Toast.LENGTH_SHORT).show()
                }
            }
            ACTION_TOGGLE_LOCK -> {
                if (isLocked) {
                    deactivateRainLock()
                    Toast.makeText(this, "Modo Chuva desativado!", Toast.LENGTH_SHORT).show()
                } else {
                    activateRainLock()
                }
            }
        }
        return START_STICKY
    }

    private fun showBubble() {
        if (bubbleView != null) return
        val view = LayoutInflater.from(this).inflate(R.layout.overlay_bubble, null)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 320
        }

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var moved = false

        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (abs(dx) > 10 || abs(dy) > 10) moved = true
                    params.x = initialX + dx
                    params.y = initialY + dy
                    windowManager.updateViewLayout(view, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        activateRainLock()
                    }
                    true
                }
                else -> false
            }
        }

        windowManager.addView(view, params)
        bubbleView = view
    }

    private fun activateRainLock() {
        if (isLocked) return
        val view = LayoutInflater.from(this).inflate(R.layout.overlay_rain_lock, null)

        // Sem FLAG_NOT_TOUCHABLE: intercepta e congela TODOS os toques na tela,
        // mantendo o Waze visível por baixo. FLAG_KEEP_SCREEN_ON evita apagar o GPS.
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.TRANSLUCENT
        )

        // Consome todo toque (pingos de chuva não chegam no Waze)
        view.setOnTouchListener { _, _ -> true }

        bubbleView?.visibility = View.GONE
        windowManager.addView(view, params)
        lockView = view
        isLocked = true
        isRainLocked = true
        updateNotification()
        RainTileService.requestTileUpdate(this)
    }

    private fun deactivateRainLock() {
        lockView?.let {
            if (it.isAttachedToWindow) windowManager.removeView(it)
        }
        lockView = null
        isLocked = false
        isRainLocked = false
        bubbleView?.visibility = View.VISIBLE
        updateNotification()
        RainTileService.requestTileUpdate(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        isLocked = false
        isRainLocked = false
        isServiceRunning = false
        lockView?.let { if (it.isAttachedToWindow) windowManager.removeView(it) }
        bubbleView?.let { if (it.isAttachedToWindow) windowManager.removeView(it) }
        RainTileService.requestTileUpdate(this)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Modo Chuva Ativo",
            NotificationManager.IMPORTANCE_LOW
        )
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    private fun updateNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        val toggleIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, RainOverlayService::class.java).apply {
                action = if (isLocked) ACTION_UNLOCK_RAIN_MODE else ACTION_TOGGLE_LOCK
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, RainOverlayService::class.java).apply {
                action = ACTION_STOP_SERVICE
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isLocked) "Modo Chuva ATIVO (Tela travada)" else "Modo Chuva disponível"
        val text = if (isLocked) {
            "Toque em 'Destravar tela' ou na Central de Controle."
        } else {
            "Toque na bolinha ou em 'Travar tela' para bloquear pingos."
        }
        val toggleLabel = if (isLocked) "Destravar tela" else "Travar tela"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .addAction(0, toggleLabel, toggleIntent)
            .addAction(0, "Desativar", stopIntent)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "modo_chuva_channel"
        const val NOTIFICATION_ID = 101
        const val ACTION_UNLOCK_RAIN_MODE = "com.modochuva.app.UNLOCK_RAIN_MODE"
        const val ACTION_TOGGLE_LOCK = "com.modochuva.app.TOGGLE_LOCK"
        const val ACTION_STOP_SERVICE = "com.modochuva.app.STOP_SERVICE"

        @Volatile
        var isServiceRunning: Boolean = false
            private set

        @Volatile
        var isRainLocked: Boolean = false
            private set
    }
}
