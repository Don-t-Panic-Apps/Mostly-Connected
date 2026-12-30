package com.dontpanicapps.mostlyconnected

import android.app.Application
import com.dontpanicapps.mostlyconnected.ads.AdsGateway
import com.dontpanicapps.mostlyconnected.ads.NoAds
import com.dontpanicapps.mostlyconnected.audio.DeviceFeedback
import com.dontpanicapps.mostlyconnected.audio.Feedback
import com.dontpanicapps.mostlyconnected.data.DeviceStore
import com.dontpanicapps.mostlyconnected.data.Store
import com.dontpanicapps.mostlyconnected.online.Leaderboards
import com.dontpanicapps.mostlyconnected.online.NoLeaderboards
import com.dontpanicapps.mostlyconnected.online.PlayLeaderboards

class MostlyConnectedApp : Application() {
    val store: Store by lazy { DeviceStore(this) }
    val feedback: Feedback by lazy { DeviceFeedback(this) }

    /** Spente finché play_games.xml non contiene gli identificativi: vedi docs/CLASSIFICHE.md. */
    val leaderboards: Leaderboards by lazy { if (PlayLeaderboards.configured(this)) PlayLeaderboards(this) else NoLeaderboards }

    /** Quando esisterà un'implementazione vera, andrà scelta qui in base a BuildConfig.ADS_ENABLED. */
    val ads: AdsGateway = NoAds
}
