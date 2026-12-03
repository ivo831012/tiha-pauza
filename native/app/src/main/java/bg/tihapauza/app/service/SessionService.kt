package bg.tihapauza.app.service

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
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import bg.tihapauza.app.MainActivity
import bg.tihapauza.app.R

/**
 * Докато тече практика: известие на заключения екран с бутон „Спри“ и частичен wake lock,
 * за да продължат гласът, звукът и таймерите при заключен телефон.
 */
class SessionService : Service() {
    private var wake: PowerManager.WakeLock? = null

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) { onStop?.invoke(); stopSelf(); return START_NOT_STICKY }
        val title = intent?.getStringExtra("title") ?: "Тиха пауза"
        val text = intent?.getStringExtra("text") ?: ""
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Практика в ход", NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false); lockscreenVisibility = Notification.VISIBILITY_PUBLIC })
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val stop = PendingIntent.getService(this, 1, Intent(this, SessionService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_icon).setContentTitle(title).setContentText(text)
            .setOngoing(true).setSilent(true).setOnlyAlertOnce(true).setContentIntent(open)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC).setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(0, "Спри", stop).build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK) else startForeground(ID, n)
        if (wake == null) wake = (getSystemService(Context.POWER_SERVICE) as PowerManager).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "tihapauza:session").apply { setReferenceCounted(false); acquire(3 * 60 * 60 * 1000L) }
        return START_NOT_STICKY
    }

    override fun onDestroy() { wake?.let { if (it.isHeld) it.release() }; wake = null; super.onDestroy() }

    companion object {
        const val CHANNEL = "session"; const val ACTION_STOP = "bg.tihapauza.STOP"; const val ID = 77
        /** Извиква се, когато човекът натисне „Спри“ в известието. */
        var onStop: (() -> Unit)? = null
        fun start(c: Context, title: String, text: String = "Продължава и при заключен екран") =
            runCatching { ContextCompat.startForegroundService(c, Intent(c, SessionService::class.java).putExtra("title", title).putExtra("text", text)) }
        fun stop(c: Context) = runCatching { c.stopService(Intent(c, SessionService::class.java)) }
    }
}
