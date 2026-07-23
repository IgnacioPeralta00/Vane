package com.pdm0126.overload

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.pdm0126.overload.ui.navigation.OverloadApp
import com.pdm0126.overload.ui.theme.VaneTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VaneTheme {
                OverloadApp()
            }
        }
    }
}