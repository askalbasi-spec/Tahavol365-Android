package ir.enginplus.tahavol365

import android.app.Application
import com.adivery.sdk.Adivery

/**
 * Initializes Adivery once for the application process.
 * Ad placements are configured separately and are not displayed until the
 * lifetime ad-removal purchase and restore flow is integrated.
 */
class TahavolApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Adivery.setLoggingEnabled(BuildConfig.DEBUG)
        Adivery.configure(this, AdiveryConfig.APP_ID)
    }
}

internal object AdiveryConfig {
    const val APP_ID = "e266ff7e-811a-4b8a-a180-86e2610f51ea"
    const val BANNER_PLACEMENT_ID = "63b75bee-fbd8-46ab-8daa-b10dab8c3cdd"
    const val REWARDED_PLACEMENT_ID = "cf951461-eb39-42da-b6d6-cebb87a969a4"
}
