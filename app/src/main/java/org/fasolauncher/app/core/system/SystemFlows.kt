package org.fasolauncher.app.core.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

/**
 * Flux système pilotés par diffusion : aucun sondage périodique. Les récepteurs ne sont enregistrés
 * que pendant la collecte (écran visible, via collectAsStateWithLifecycle).
 */
object SystemFlows {

    /** Émet l'heure courante à chaque minute (ACTION_TIME_TICK) et lors d'un changement d'heure/fuseau. */
    fun minuteTicks(context: Context): Flow<Long> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) {
                trySend(System.currentTimeMillis())
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        trySend(System.currentTimeMillis())
        awaitClose { context.unregisterReceiver(receiver) }
    }.conflate()

    data class Battery(val percent: Int, val charging: Boolean)

    /** Niveau de batterie (diffusion « collante » ACTION_BATTERY_CHANGED, sans permission). */
    fun battery(context: Context): Flow<Battery> = callbackFlow {
        fun parse(intent: Intent?): Battery? {
            intent ?: return null
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            if (level < 0 || scale <= 0) return null
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
            return Battery((level * 100f / scale).toInt().coerceIn(0, 100), charging)
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) {
                parse(i)?.let { trySend(it) }
            }
        }
        val sticky = ContextCompat.registerReceiver(
            context, receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        parse(sticky)?.let { trySend(it) }
        awaitClose { context.unregisterReceiver(receiver) }
    }.conflate()
}
