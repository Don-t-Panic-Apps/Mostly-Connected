package com.dontpanicapps.graphsudoku

import android.app.Application
import com.dontpanicapps.graphsudoku.ads.AdsGateway
import com.dontpanicapps.graphsudoku.ads.NoAds
import com.dontpanicapps.graphsudoku.audio.DeviceFeedback
import com.dontpanicapps.graphsudoku.audio.Feedback
import com.dontpanicapps.graphsudoku.data.DeviceStore
import com.dontpanicapps.graphsudoku.data.Store

class GraphSudokuApp : Application() {
    val store: Store by lazy { DeviceStore(this) }
    val feedback: Feedback by lazy { DeviceFeedback(this) }

    /** Quando esisterà un'implementazione vera, andrà scelta qui in base a BuildConfig.ADS_ENABLED. */
    val ads: AdsGateway = NoAds
}
