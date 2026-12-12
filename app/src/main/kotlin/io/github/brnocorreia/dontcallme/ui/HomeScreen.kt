package io.github.brnocorreia.dontcallme.ui

import android.app.Activity
import android.app.role.RoleManager
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.brnocorreia.dontcallme.R

@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val roleManager = remember(context) { context.getSystemService(RoleManager::class.java) }
    var active by remember {
        mutableStateOf(roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING))
    }
    var requestDenied by rememberSaveable { mutableStateOf(false) }

    // O filtro pode ser trocado fora do app, então o estado é relido a cada volta.
    LifecycleResumeEffect(roleManager) {
        active = roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
        onPauseOrDispose {}
    }

    val requestRole = rememberLauncherForActivityResult(StartActivityForResult()) { result ->
        requestDenied = result.resultCode != Activity.RESULT_OK
    }

    ProtectionStatus(
        active = active,
        showDefaultApps = requestDenied,
        onActivate = {
            requestRole.launch(
                roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING),
            )
        },
        onOpenDefaultApps = {
            context.startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
        },
        modifier = modifier,
    )
}

@Composable
private fun ProtectionStatus(
    active: Boolean,
    showDefaultApps: Boolean,
    onActivate: () -> Unit,
    onOpenDefaultApps: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(
                if (active) R.string.protection_active else R.string.protection_inactive,
            ),
            style = MaterialTheme.typography.headlineSmall,
            color = if (active) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.error
            },
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(
                if (active) {
                    R.string.protection_active_description
                } else {
                    R.string.protection_inactive_description
                },
            ),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (!active) {
            Button(onClick = onActivate) { Text(stringResource(R.string.protection_activate)) }
            // Depois de recusas repetidas, o Android deixa de mostrar o pedido.
            if (showDefaultApps) {
                TextButton(onClick = onOpenDefaultApps) {
                    Text(stringResource(R.string.protection_open_default_apps))
                }
            }
        }
    }
}
