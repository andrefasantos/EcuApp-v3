package br.com.andre.ecucontrol

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Observer

/**
 * Servico em primeiro plano que mantem a conexao MQTT viva com o app
 * minimizado. Exibe uma notificacao persistente com o status atual.
 */
class MqttService : Service() {

    private val statusObserver = Observer<String> { text -> updateNotification(text) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        MqttController.init(applicationContext)
        createChannel()
        MqttController.status.observeForever(statusObserver)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startInForeground(MqttController.status.value ?: "conectando...")

        val wantConnect = intent?.action == ACTION_CONNECT || Prefs(applicationContext).autoConnect
        if (wantConnect && !MqttController.isConnected) {
            MqttController.connect()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        MqttController.status.removeObserver(statusObserver)
        super.onDestroy()
    }

    private fun startInForeground(status: String) {
        val notif = buildNotification(status)
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIF_ID, notif)
        }
    }

    private fun buildNotification(status: String): Notification {
        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("ECU Control")
            .setContentText("MQTT: $status")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .setContentIntent(open)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun updateNotification(status: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID, buildNotification(status))
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Conexao MQTT",
                NotificationManager.IMPORTANCE_LOW
            ).apply { description = "Mantem a conexao MQTT em segundo plano" }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(ch)
        }
    }

    companion object {
        const val CHANNEL_ID = "mqtt_service"
        const val NOTIF_ID = 1
        const val ACTION_CONNECT = "br.com.andre.ecucontrol.CONNECT"

        fun start(ctx: Context) {
            val i = Intent(ctx, MqttService::class.java).setAction(ACTION_CONNECT)
            ContextCompat.startForegroundService(ctx, i)
        }

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, MqttService::class.java))
        }
    }
}
