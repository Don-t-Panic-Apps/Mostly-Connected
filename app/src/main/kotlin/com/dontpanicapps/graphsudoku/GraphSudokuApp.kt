package com.dontpanicapps.graphsudoku

import android.app.Application
import com.dontpanicapps.graphsudoku.ads.AdsGateway
import com.dontpanicapps.graphsudoku.ads.NoAds
import com.dontpanicapps.graphsudoku.audio.DeviceFeedback
import com.dontpanicapps.graphsudoku.audio.Feedback
import com.dontpanicapps.graphsudoku.data.DeviceStore
import com.dontpanicapps.graphsudoku.data.Store
import com.dontpanicapps.graphsudoku.online.Leaderboards
import com.dontpanicapps.graphsudoku.online.NoLeaderboards
import com.dontpanicapps.graphsudoku.online.PlayLeaderboards

class GraphSudokuApp : Application() {
    val store: Store by lazy { DeviceStore(this) }
    val feedback: Feedback by lazy { DeviceFeedback(this) }

    /** Spente finché play_games.xml non contiene gli identificativi: vedi docs/CLASSIFICHE.md. */
    val leaderboards: Leaderboards by lazy { if (PlayLeaderboards.configured(this)) PlayLeaderboards(this) else NoLeaderboards }

    /** Quando esisterà un'implementazione vera, andrà scelta qui in base a BuildConfig.ADS_ENABLED. */
    val ads: AdsGateway = NoAds
}
