package com.standby.ios.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.standby.ios.data.preferences.StandByPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PowerConnectionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = StandByPreferencesRepository(context.applicationContext)
                if (!repo.isAutoLaunchEnabled()) {
                    context.stopService(Intent(context, ChargingMonitorService::class.java))
                    return@launch
                }
                when (action) {
                    Intent.ACTION_POWER_CONNECTED -> {
                        val svcIntent = Intent(context, ChargingMonitorService::class.java)
                        runCatching { ContextCompat.startForegroundService(context, svcIntent) }
                    }
                    Intent.ACTION_POWER_DISCONNECTED -> {
                        context.stopService(Intent(context, ChargingMonitorService::class.java))
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}
