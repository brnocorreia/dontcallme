package io.github.brnocorreia.dontcallme

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.brnocorreia.dontcallme.ui.DontCallMeApp
import io.github.brnocorreia.dontcallme.ui.DontCallMeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        ProtectionCheckService.schedule(this)
        setContent {
            DontCallMeTheme {
                DontCallMeApp()
            }
        }
    }
}
