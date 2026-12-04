package com.example.mtsaol

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.mtsaol.ui.navigation.AppNavHost
import com.example.mtsaol.ui.theme.LoopyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LoopyTheme {
                AppNavHost()
            }
        }
    }
}
