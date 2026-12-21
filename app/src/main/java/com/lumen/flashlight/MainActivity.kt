package com.lumen.flashlight

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.lumen.flashlight.presentation.LumenApp
import com.lumen.flashlight.presentation.LumenViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: LumenViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LumenApp(
                viewModel = viewModel,
                activity = this,
                isFirstLaunch = savedInstanceState == null,
            )
        }
    }
}
