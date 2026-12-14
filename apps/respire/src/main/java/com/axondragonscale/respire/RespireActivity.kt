package com.axondragonscale.respire

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.axondragonscale.respire.ui.RespireApp
import com.axondragonscale.respire.ui.theme.RespireTheme

class RespireActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            RespireTheme {
                RespireApp()
            }
        }
    }
}
