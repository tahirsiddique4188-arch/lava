package com.titanforge.lava

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.titanforge.lava.theme.LavaTheme
import com.titanforge.lava.ui.LiveVoiceScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LavaTheme {
                LiveVoiceScreen(modifier = Modifier.fillMaxSize())
            }
        }
    }
}
