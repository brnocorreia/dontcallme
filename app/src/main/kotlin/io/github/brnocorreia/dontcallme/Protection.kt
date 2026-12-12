package io.github.brnocorreia.dontcallme

import android.app.role.RoleManager
import android.content.Context

/** A proteção está ativa quando o app é o filtro de chamadas padrão do Android. */
fun isProtectionActive(context: Context): Boolean =
    context.getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
