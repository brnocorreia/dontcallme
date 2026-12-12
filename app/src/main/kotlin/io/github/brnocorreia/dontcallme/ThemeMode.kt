package io.github.brnocorreia.dontcallme

import android.app.UiModeManager
import android.content.Context

/** Tema escolhido para o app. [nightMode] é o valor equivalente no Android. */
enum class ThemeMode(val nightMode: Int) {
    System(UiModeManager.MODE_NIGHT_AUTO),
    Light(UiModeManager.MODE_NIGHT_NO),
    Dark(UiModeManager.MODE_NIGHT_YES),
    ;

    companion object {
        fun fromNightMode(nightMode: Int): ThemeMode = entries.find { it.nightMode == nightMode } ?: System
    }
}

/** O Android guarda a escolha, recria a tela e já abre o app no tema certo. */
fun applyTheme(context: Context, mode: ThemeMode) {
    context.getSystemService(UiModeManager::class.java).setApplicationNightMode(mode.nightMode)
}
