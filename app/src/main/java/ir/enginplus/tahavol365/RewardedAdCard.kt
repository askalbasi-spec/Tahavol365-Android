package ir.enginplus.tahavol365

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.adivery.sdk.Adivery
import com.adivery.sdk.AdiveryListener

/**
 * Rewarded video: one locally stored point is granted only when Adivery confirms
 * that the user earned the reward. This composable is kept behind the ads
 * rollout flag until the lifetime ad-removal purchase and restore flow is ready.
 */
@Composable
internal fun RewardedAdCard(prefs: android.content.SharedPreferences) {
    val context = LocalContext.current
    val placementId = AdiveryConfig.REWARDED_PLACEMENT_ID
    var points by remember { mutableIntStateOf(prefs.getInt("reward_points", 0)) }
    var adLoaded by remember { mutableIntStateOf(if (Adivery.isLoaded(placementId)) 1 else 0) }
    var status by remember { mutableIntStateOf(0) }
    val currentOnReward = rememberUpdatedState<(Int) -> Unit> { earned ->
        points += earned
        prefs.edit().putInt("reward_points", points).apply()
        status = 1
    }

    DisposableEffect(placementId) {
        val listener = object : AdiveryListener() {
            override fun onRewardedAdLoaded(id: String) {
                adLoaded = 1
                status = 0
            }

            override fun onRewardedAdShown(id: String) {
                adLoaded = 0
                status = 2
            }

            override fun onRewardedAdClosed(id: String, isRewarded: Boolean) {
                if (isRewarded) currentOnReward.value(1)
                else status = 3
                Adivery.prepareRewardedAd(context, placementId)
            }

            override fun log(id: String, message: String) {
                // SDK diagnostics are intentionally not shown to the user.
            }
        }
        Adivery.addPlacementListener(placementId, listener)
        Adivery.prepareRewardedAd(context, placementId)
        onDispose { Adivery.removePlacementListener(placementId) }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("امتیازهای تشویقی", style = MaterialTheme.typography.titleMedium)
            Text("موجودی امتیاز: $points", style = MaterialTheme.typography.headlineSmall)
            Text("با تماشای کامل ویدئوی تبلیغاتی، یک امتیاز دریافت کنید.")
            Button(
                onClick = {
                    if (Adivery.isLoaded(placementId)) {
                        Adivery.showAd(placementId)
                    } else {
                        status = 4
                        Adivery.prepareRewardedAd(context, placementId)
                    }
                },
                enabled = adLoaded == 1
            ) {
                Text(if (adLoaded == 1) "تماشای ویدئو و دریافت امتیاز" else "در حال آماده‌سازی ویدئو…")
            }
            when (status) {
                1 -> Text("یک امتیاز به حساب شما اضافه شد.", color = MaterialTheme.colorScheme.primary)
                3 -> Text("ویدئو کامل تماشا نشد؛ امتیازی ثبت نشد.")
                4 -> Text("ویدئو در حال بارگذاری است.")
            }
        }
    }
}
