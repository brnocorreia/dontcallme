package io.github.brnocorreia.dontcallme.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import io.github.brnocorreia.dontcallme.R

private enum class Screen(@StringRes val title: Int, @DrawableRes val icon: Int) {
    Home(R.string.home_title, R.drawable.ic_home),
    Allowed(R.string.allowed_title, R.drawable.ic_allowed),
    Settings(R.string.settings_title, R.drawable.ic_settings),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DontCallMeApp() {
    var current by rememberSaveable { mutableStateOf(Screen.Home) }

    // Voltar leva ao Início; no Início, sai do app.
    BackHandler(enabled = current != Screen.Home) { current = Screen.Home }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(current.title)) }) },
        bottomBar = {
            NavigationBar {
                Screen.entries.forEach { screen ->
                    NavigationBarItem(
                        selected = screen == current,
                        onClick = { current = screen },
                        icon = { Icon(painterResource(screen.icon), contentDescription = null) },
                        label = { Text(stringResource(screen.title)) },
                    )
                }
            }
        },
    ) { innerPadding ->
        val modifier = Modifier.padding(innerPadding)
        when (current) {
            Screen.Home -> HomeScreen(modifier)
            Screen.Allowed -> AllowedScreen(modifier)
            Screen.Settings -> SettingsScreen(modifier)
        }
    }
}
