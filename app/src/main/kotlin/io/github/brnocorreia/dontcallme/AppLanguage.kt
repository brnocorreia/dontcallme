package io.github.brnocorreia.dontcallme

import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList

/** Idiomas com tradução em res/values-*. [tag] é nulo para seguir o do aparelho. */
enum class AppLanguage(val tag: String?) {
    System(null),
    Portuguese("pt"),
    English("en"),
    Spanish("es"),
}

/** Quem guarda a escolha é o Android, que também permite trocá-la nas configurações dele. */
var Context.appLanguage: AppLanguage
    get() {
        val locales = getSystemService(LocaleManager::class.java).applicationLocales
        if (locales.isEmpty) return AppLanguage.System
        // A escolha pode incluir a região, como pt-BR.
        return AppLanguage.entries.find { it.tag == locales[0].language } ?: AppLanguage.System
    }
    set(value) {
        getSystemService(LocaleManager::class.java).applicationLocales =
            value.tag?.let(LocaleList::forLanguageTags) ?: LocaleList.getEmptyLocaleList()
    }
