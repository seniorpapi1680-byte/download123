package com.ytfeedmanager.app

import android.app.Application
import com.ytfeedmanager.app.data.local.AppDatabase

class YouTubeFeedManagerApp : Application() {
    val database: AppDatabase by lazy {
        AppDatabase.getInstance(this)
    }
}
