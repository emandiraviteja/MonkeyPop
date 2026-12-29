package com.ravlal.monkeypop.ui.components

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.AdChoicesView
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView
import android.os.Handler
import android.os.Looper
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.services.ads.AdManager
import com.ravlal.monkeypop.services.ads.AdRetryPolicy
import com.ravlal.monkeypop.services.ads.ConsentManager
import com.ravlal.monkeypop.services.analytics.AnalyticsTracker
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Event
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Parameter
import java.util.concurrent.atomic.AtomicBoolean

private const val NATIVE_AD_TAG = "ShopNativeAd"

@Composable
fun ShopNativeAd(modifier: Modifier = Modifier) {
    if (!AdManager.ADS_ENABLED) return
    if (LocalInspectionMode.current) return
    val canRequestAds by ConsentManager.adsConsentGranted.collectAsState()
    if (!canRequestAds) return
    val active = remember { AtomicBoolean(true) }
    val currentAd = remember { arrayOfNulls<NativeAd>(1) }
    val retryHandler = remember { Handler(Looper.getMainLooper()) }
    val pendingRetry = remember { arrayOfNulls<Runnable>(1) }

    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { context ->
            val density = context.resources.displayMetrics.density
            fun dp(value: Int) = (value * density).toInt()

            NativeAdView(context).apply {
                visibility = View.GONE

                val cardBg = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(12).toFloat()
                    setColor(Color.rgb(255, 244, 214))
                    setStroke(dp(1), Color.rgb(181, 102, 32))
                }
                val badgeBg = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(4).toFloat()
                    setColor(Color.rgb(223, 148, 62))
                }
                val ctaBg = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(10).toFloat()
                    setColor(Color.rgb(57, 173, 23))
                }

                val content = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(10), dp(10), dp(10), dp(10))
                    background = cardBg
                }

                // Header row: "Ad" attribution badge on left, spacer, AdChoices anchored right
                val badgeRow = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                val adBadge = TextView(context).apply {
                    text = "Ad"
                    textSize = 11f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.WHITE)
                    background = badgeBg
                    setPadding(dp(6), dp(2), dp(6), dp(2))
                }
                val advertiser = TextView(context).apply {
                    textSize = 11f
                    setTextColor(Color.rgb(110, 50, 9))
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    setPadding(dp(6), 0, dp(6), 0)
                }
                val choices = AdChoicesView(context)
                badgeRow.addView(adBadge)
                badgeRow.addView(
                    advertiser,
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f),
                )
                badgeRow.addView(choices)

                // Title row: optional app icon + headline
                val headerRow = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dp(6), 0, dp(6))
                }
                val icon = ImageView(context).apply {
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    visibility = View.GONE
                }
                val headline = TextView(context).apply {
                    textSize = 14f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.rgb(62, 27, 6))
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                }
                headerRow.addView(
                    icon,
                    LinearLayout.LayoutParams(dp(36), dp(36)).apply { marginEnd = dp(8) },
                )
                headerRow.addView(
                    headline,
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f),
                )

                val media = MediaView(context)
                val action = Button(context).apply {
                    isAllCaps = false
                    textSize = 13f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.WHITE)
                    background = ctaBg
                    minHeight = dp(38)
                }

                content.addView(badgeRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                content.addView(headerRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                content.addView(
                    media,
                    LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(120)).apply { bottomMargin = dp(8) },
                )
                content.addView(action, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                addView(content)

                adChoicesView = choices
                advertiserView = advertiser
                iconView = icon
                headlineView = headline
                mediaView = media
                callToActionView = action

                var retryAttempt = 0
                lateinit var loader: AdLoader
                loader = AdLoader.Builder(context, context.getString(R.string.ad_shop_native))
                    .forNativeAd { ad ->
                        if (!active.get()) {
                            ad.destroy()
                            return@forNativeAd
                        }
                        retryAttempt = 0
                        pendingRetry[0]?.let(retryHandler::removeCallbacks)
                        pendingRetry[0] = null
                        currentAd[0]?.destroy()
                        currentAd[0] = ad
                        headline.text = ad.headline
                        advertiser.text = ad.advertiser.orEmpty()
                        advertiser.visibility = if (ad.advertiser.isNullOrBlank()) View.GONE else View.VISIBLE
                        val iconDrawable = ad.icon?.drawable
                        if (iconDrawable != null) {
                            icon.setImageDrawable(iconDrawable)
                            icon.visibility = View.VISIBLE
                        } else {
                            icon.visibility = View.GONE
                        }
                        media.mediaContent = ad.mediaContent
                        action.text = ad.callToAction
                        action.visibility = if (ad.callToAction.isNullOrBlank()) View.GONE else View.VISIBLE
                        setNativeAd(ad)
                        visibility = View.VISIBLE
                    }
                    .withAdListener(
                        object : AdListener() {
                            override fun onAdImpression() {
                                AnalyticsTracker.log(
                                    Event.AD_IMPRESSION,
                                    mapOf(Parameter.AD_FORMAT to "native", Parameter.AD_PLACEMENT to "shop")
                                )
                            }

                            override fun onAdClicked() {
                                AnalyticsTracker.log(
                                    Event.AD_CLICKED,
                                    mapOf(Parameter.AD_FORMAT to "native", Parameter.AD_PLACEMENT to "shop")
                                )
                            }

                            override fun onAdFailedToLoad(error: LoadAdError) {
                                Log.w(NATIVE_AD_TAG, "Native ad failed: code=${error.code} msg=${error.message}")
                                AnalyticsTracker.log(
                                    Event.AD_LOAD_FAILED,
                                    mapOf(
                                        Parameter.AD_FORMAT to "native",
                                        Parameter.AD_PLACEMENT to "shop",
                                        Parameter.ERROR_CODE to error.code,
                                    )
                                )
                                visibility = View.GONE
                                if (!active.get()) return
                                retryAttempt += 1
                                val delayMs = AdRetryPolicy.nextDelayMs(retryAttempt) ?: return
                                val runnable = Runnable {
                                    pendingRetry[0] = null
                                    if (active.get() && currentAd[0] == null) {
                                        AnalyticsTracker.log(
                                            Event.AD_REQUESTED,
                                            mapOf(Parameter.AD_FORMAT to "native", Parameter.AD_PLACEMENT to "shop")
                                        )
                                        loader.loadAd(AdRequest.Builder().build())
                                    }
                                }
                                pendingRetry[0]?.let(retryHandler::removeCallbacks)
                                pendingRetry[0] = runnable
                                retryHandler.postDelayed(runnable, delayMs)
                            }
                        },
                    )
                    .build()

                AnalyticsTracker.log(
                    Event.AD_REQUESTED,
                    mapOf(Parameter.AD_FORMAT to "native", Parameter.AD_PLACEMENT to "shop")
                )
                loader.loadAd(AdRequest.Builder().build())
            }
        },
        onRelease = {
            active.set(false)
            pendingRetry[0]?.let(retryHandler::removeCallbacks)
            pendingRetry[0] = null
            currentAd[0]?.destroy()
            currentAd[0] = null
        },
    )
}
