package com.boardinghousefinder.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.ui.Modifier
import com.boardinghousefinder.app.ui.App
import com.boardinghousefinder.app.ui.theme.BoardingHouseFinderTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Container.init(applicationContext)
        readNotificationTap(intent)
        enableEdgeToEdge()
        setContent {
            BoardingHouseFinderTheme {
                Box(Modifier.fillMaxSize().safeDrawingPadding()) { App() }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        readNotificationTap(intent)
    }

    private fun readNotificationTap(intent: android.content.Intent?) {
        intent?.getStringExtra("listingId")?.let { Container.pendingListingId.value = it }
    }
}
