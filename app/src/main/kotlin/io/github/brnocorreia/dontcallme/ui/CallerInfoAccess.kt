package io.github.brnocorreia.dontcallme.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.brnocorreia.dontcallme.CallerInfo
import io.github.brnocorreia.dontcallme.data.Preferences

/** Permissão, opcional, para ler o nome e a cidade de quem ligou. */
class CallerInfoAccess(
    val granted: Boolean,
    /** Falso depois de uma recusa. Daí em diante, só em Configurações. */
    val shouldOffer: Boolean,
    val request: () -> Unit,
    /** O Android não deixa o app abrir mão da permissão na hora. */
    val openAppSettings: () -> Unit,
)

@Composable
fun rememberCallerInfoAccess(): CallerInfoAccess {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val preferences = remember(context) { Preferences(context) }
    var granted by remember(context) { mutableStateOf(CallerInfo.canRead(context)) }
    var declined by remember(preferences) { mutableStateOf(preferences.callerInfoDeclined) }
    var couldExplain by remember { mutableStateOf(false) }

    LifecycleResumeEffect(context) {
        granted = CallerInfo.canRead(context)
        declined = preferences.callerInfoDeclined
        onPauseOrDispose {}
    }

    fun canExplain() = activity?.shouldShowRequestPermissionRationale(Manifest.permission.READ_CALL_LOG) == true

    fun openAppSettings() = context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
    )

    val launcher = rememberLauncherForActivityResult(RequestPermission()) { result ->
        // Depois de recusas repetidas, o Android deixa de mostrar o pedido.
        val blocked = !result && declined && !couldExplain && !canExplain()
        granted = result
        declined = !result
        preferences.callerInfoDeclined = !result
        if (blocked) openAppSettings()
    }

    return CallerInfoAccess(
        granted = granted,
        shouldOffer = !granted && !declined,
        request = {
            couldExplain = canExplain()
            launcher.launch(Manifest.permission.READ_CALL_LOG)
        },
        openAppSettings = ::openAppSettings,
    )
}
