package com.ravlal.monkeypop.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import com.ravlal.monkeypop.services.ads.AdManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView

@Composable
fun BannerAd(@StringRes unit: Int, modifier: Modifier = Modifier) {
    if (!AdManager.ADS_ENABLED) return
    val adUnit = stringResource(unit)
    Box(modifier.fillMaxWidth().height(50.dp).background(Color(0xFF263238)),
        contentAlignment = Alignment.Center) {
        if (LocalInspectionMode.current) {
            Text("Ad Banner", color = Color.White)
        } else {
            AndroidView(factory = { context ->
                AdView(context).apply {
                    setAdSize(AdSize.BANNER)
                    adUnitId = adUnit
                    loadAd(AdRequest.Builder().build())
                }
            }, onRelease = { it.destroy() })
        }
    }
}
