package com.example.ui.components

import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

private const val AD_TAG = "NourishAd"

@Composable
fun SimpleBannerAd(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bannerUnitId = remember(context) {
        runCatching { context.getString(R.string.admob_banner_unit_id) }.getOrDefault("")
    }
    if (bannerUnitId.isBlank()) return

    var isAdLoaded by remember { mutableStateOf(false) }
    var hasFailed by remember { mutableStateOf(false) }

    if (hasFailed) return

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .testTag("simple_ad_banner_container"),
        contentAlignment = Alignment.Center
    ) {
        val widthDp = maxWidth.value.toInt().coerceIn(300, 728)
        val adView = remember(bannerUnitId, widthDp) {
            AdView(context).apply {
                adUnitId = bannerUnitId
                setAdSize(
                    AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp)
                )
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        isAdLoaded = true
                        hasFailed = false
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        Log.d(AD_TAG, "Banner ad skipped: ${error.message}")
                        isAdLoaded = false
                        hasFailed = true
                    }
                }
                try {
                    loadAd(AdRequest.Builder().build())
                } catch (e: Exception) {
                    Log.w(AD_TAG, "AdRequest failed cleanly", e)
                    hasFailed = true
                }
            }
        }

        DisposableEffect(adView) {
            onDispose {
                runCatching { adView.destroy() }
            }
        }

        AnimatedVisibility(
            visible = isAdLoaded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(16.dp),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AndroidView(
                        factory = { adView },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
