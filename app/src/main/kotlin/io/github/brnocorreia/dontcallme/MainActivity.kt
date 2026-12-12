package io.github.brnocorreia.dontcallme

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.brnocorreia.dontcallme.ui.DontCallMeApp
import io.github.brnocorreia.dontcallme.ui.DontCallMeTheme
import io.github.brnocorreia.dontcallme.ui.Screen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        ProtectionCheckService.schedule(this)
        setContent {
            DontCallMeTheme {
                DontCallMeApp(start = if (intent.action == ACTION_OPEN_HISTORY) Screen.History else Screen.Home)
            }
        }
    }

    companion object {
        const val ACTION_OPEN_HISTORY = "io.github.brnocorreia.dontcallme.OPEN_HISTORY"
    }
}
