package com.ravlal.monkeypop.ui.components

import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.layout.fillMaxWidth
import com.ravlal.monkeypop.services.ads.AdManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView
import com.ravlal.monkeypop.R
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun ShopNativeAd(modifier: Modifier = Modifier) {
    if (!AdManager.ADS_ENABLED) return
    if (LocalInspectionMode.current) return
    val active = remember { AtomicBoolean(true) }
    val currentAd = remember { arrayOfNulls<NativeAd>(1) }
    AndroidView(modifier = modifier.fillMaxWidth(), factory = { context ->
        val density = context.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()
        NativeAdView(context).apply {
            visibility = View.GONE
            val content = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(8), dp(8), dp(8), dp(8))
                setBackgroundColor(Color.rgb(255, 244, 214))
            }
            val label = TextView(context).apply {
                text = "Ad"; textSize = 12f; setTextColor(Color.BLACK)
                minWidth = dp(18); minHeight = dp(18)
            }
            val headline = TextView(context).apply {
                textSize = 15f; setTextColor(Color.BLACK); maxLines = 2
            }
            val media = MediaView(context)
            val action = Button(context).apply { isAllCaps = false }
            content.addView(label)
            content.addView(headline)
            content.addView(media, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(120)))
            content.addView(action, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            addView(content)
            headlineView = headline
            mediaView = media
            callToActionView = action
            AdLoader.Builder(context, context.getString(R.string.ad_shop_native))
                .forNativeAd { ad ->
                    if (!active.get()) { ad.destroy(); return@forNativeAd }
                    currentAd[0]?.destroy()
                    currentAd[0] = ad
                    headline.text = ad.headline
                    media.mediaContent = ad.mediaContent
                    action.text = ad.callToAction
                    action.visibility = if (ad.callToAction == null) View.GONE else View.VISIBLE
                    setNativeAd(ad)
                    visibility = View.VISIBLE
                }.build().loadAd(AdRequest.Builder().build())
        }
    }, onRelease = {
        active.set(false)
        currentAd[0]?.destroy()
        currentAd[0] = null
    })
}
