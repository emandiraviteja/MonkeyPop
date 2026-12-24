package com.ravlal.monkeypop.ui.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.Calendar

internal fun isNightHour(hour: Int): Boolean = hour < 6 || hour >= 18

@Composable
fun rememberIsNight(): Boolean {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val preview = LocalInspectionMode.current
    fun currentNight() = isNightHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
    var night by remember { mutableStateOf(currentNight()) }

    DisposableEffect(context, lifecycle, preview) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) { night = currentNight() }
        }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) night = currentNight()
        }
        if (!preview) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_TIME_TICK)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            }
            ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            lifecycle.addObserver(observer)
            night = currentNight()
        }
        onDispose {
            if (!preview) {
                context.unregisterReceiver(receiver)
                lifecycle.removeObserver(observer)
            }
        }
    }
    return night
}
