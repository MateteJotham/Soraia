package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.notifications.LimitNotificationHelper
import com.example.ui.BrightGuideApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        LimitNotificationHelper.ensureChannel(this)
        setContent {
            BrightGuideApp()
        }
    }
}
