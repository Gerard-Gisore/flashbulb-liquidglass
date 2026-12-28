package com.flashbulb.liquidglass

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import com.flashbulb.liquidglass.data.PrintStore
import com.flashbulb.liquidglass.ui.BoothScreen
import com.flashbulb.liquidglass.ui.theme.FlashbulbLiquidGlassTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val store = remember { PrintStore(applicationContext) }
            FlashbulbLiquidGlassTheme {
                BoothScreen(store = store)
            }
        }
    }
}
