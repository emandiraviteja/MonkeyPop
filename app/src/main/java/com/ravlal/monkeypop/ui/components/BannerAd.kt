package com.ravlal.monkeypop.ui.components

import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.ravlal.monkeypop.services.ads.AdManager
import com.ravlal.monkeypop.services.ads.AdRetryPolicy
import com.ravlal.monkeypop.services.ads.ConsentManager
import com.ravlal.monkeypop.services.analytics.AnalyticsTracker
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Event
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Parameter

private const val BANNER_TAG = "BannerAd"
private const val MIN_BANNER_WIDTH_DP = 180

/** Returns the adaptive banner width to request, or null when the viewport is too narrow. */
internal fun resolveBannerWidthDp(availableWidthDp: Int): Int? =
    if (availableWidthDp < MIN_BANNER_WIDTH_DP) null else availableWidthDp

@Composable
fun BannerAd(
    @StringRes unit: Int,
    modifier: Modifier = Modifier,
    reserveSpace: Boolean = false,
) {
    if (!AdManager.ADS_ENABLED) return
    val canRequestAds by ConsentManager.adsConsentGranted.collectAsState()
    if (!canRequestAds && !LocalInspectionMode.current) return
    val adUnit = stringResource(unit)

    if (LocalInspectionMode.current) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(50.dp)
                .background(Color(0xFF263238)),
            contentAlignment = Alignment.Center,
        ) {
            Text("Ad Banner", color = Color.White)
        }
        return
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isLoaded by remember(adUnit) { mutableStateOf(false) }
    var retryAttempt by remember(adUnit) { mutableIntStateOf(0) }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val widthDp = resolveBannerWidthDp(maxWidth.value.toInt()) ?: return@BoxWithConstraints
        val adSize = remember(context, widthDp) {
            AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp)
        }
        val adView = remember(context, adUnit, adSize) {
            AdView(context).apply {
                setAdSize(adSize)
                adUnitId = adUnit
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        isLoaded = true
                        retryAttempt = 0
                    }

                    override fun onAdImpression() {
                        AnalyticsTracker.log(
                            Event.AD_IMPRESSION,
                            mapOf(Parameter.AD_FORMAT to "banner", Parameter.AD_PLACEMENT to "banner")
                        )
                    }

                    override fun onAdClicked() {
                        AnalyticsTracker.log(
                            Event.AD_CLICKED,
                            mapOf(Parameter.AD_FORMAT to "banner", Parameter.AD_PLACEMENT to "banner")
                        )
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isLoaded = false
                        Log.w(BANNER_TAG, "Banner failed ($adUnit): code=${error.code} msg=${error.message}")
                        AnalyticsTracker.log(
                            Event.AD_LOAD_FAILED,
                            mapOf(
                                Parameter.AD_FORMAT to "banner",
                                Parameter.AD_PLACEMENT to "banner",
                                Parameter.ERROR_CODE to error.code,
                            )
                        )
                        if (retryAttempt < AdRetryPolicy.MAX_RETRY_ATTEMPTS) {
                            retryAttempt += 1
                        }
                    }
                }
                AnalyticsTracker.log(
                    Event.AD_REQUESTED,
                    mapOf(Parameter.AD_FORMAT to "banner", Parameter.AD_PLACEMENT to "banner")
                )
                loadAd(AdRequest.Builder().build())
            }
        }

        LaunchedEffect(adView, retryAttempt) {
            if (retryAttempt <= 0 || isLoaded) return@LaunchedEffect
            val delayMs = AdRetryPolicy.nextDelayMs(retryAttempt) ?: return@LaunchedEffect
            delay(delayMs)
            if (!isLoaded) {
                AnalyticsTracker.log(
                    Event.AD_REQUESTED,
                    mapOf(Parameter.AD_FORMAT to "banner", Parameter.AD_PLACEMENT to "banner")
                )
                adView.loadAd(AdRequest.Builder().build())
            }
        }

        DisposableEffect(lifecycleOwner, adView) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> adView.resume()
                    Lifecycle.Event.ON_PAUSE -> adView.pause()
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                adView.destroy()
            }
        }

        val reservedHeight = if (isLoaded || reserveSpace) adSize.height.dp else 0.dp
        if (isLoaded || reserveSpace) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(reservedHeight)
                    .background(Color(0xFF263238)),
                contentAlignment = Alignment.Center,
            ) {
                AndroidView(factory = { adView })
            }
        } else {
            // Keep the AdView attached at 0dp so AdMob completes loading cleanly without reserving dead space.
            AndroidView(
                factory = { adView },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.dp),
            )
        }
    }
}
