package io.github.brnocorreia.dontcallme.ui

import android.Manifest
import android.app.Activity
import android.app.role.RoleManager
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.brnocorreia.dontcallme.AllowedPattern
import io.github.brnocorreia.dontcallme.ProtectionAlert
import io.github.brnocorreia.dontcallme.R
import io.github.brnocorreia.dontcallme.data.AllowedEntry
import io.github.brnocorreia.dontcallme.data.AppDatabase
import io.github.brnocorreia.dontcallme.data.Preferences
import io.github.brnocorreia.dontcallme.deleteExpired
import io.github.brnocorreia.dontcallme.isPaused
import io.github.brnocorreia.dontcallme.isProtectionActive
import java.time.Instant
import java.time.ZonedDateTime
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val roleManager = remember(context) { context.getSystemService(RoleManager::class.java) }
    val preferences = remember(context) { Preferences(context) }
    var active by remember { mutableStateOf(isProtectionActive(context)) }
    val pausedUntil by remember(preferences) { preferences.activePause }
        .collectAsStateWithLifecycle(
            preferences.pausedUntil?.takeIf { isPaused(it, Instant.now()) },
        )
    val database = remember(context) { AppDatabase.get(context) }
    val scope = rememberCoroutineScope()
    // Nulos enquanto o banco é lido, para não piscar a lista vazia nem o botão de liberar.
    val blockedCalls by remember(database) { database.blockedCallDao().observeAll() }
        .collectAsStateWithLifecycle(null)
    val allowed by remember(database) { database.allowedDao().observeAll() }
        .collectAsStateWithLifecycle(null)
    var requestDenied by rememberSaveable { mutableStateOf(false) }

    // O filtro pode ser trocado fora do app, então o estado é relido a cada volta.
    LifecycleResumeEffect(context) {
        active = isProtectionActive(context)
        if (active) ProtectionAlert.cancel(context)
        onPauseOrDispose {}
    }

    // O filtro também apaga os vencidos, mas só quando bloqueia uma ligação.
    LaunchedEffect(database) { database.blockedCallDao().deleteExpired(Instant.now()) }

    val requestRole = rememberLauncherForActivityResult(StartActivityForResult()) { result ->
        requestDenied = result.resultCode != Activity.RESULT_OK
    }

    fun activate() {
        requestRole.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
    }

    // O Android concede as notificações junto com o papel de filtro e as retira quando o app o
    // perde, justo na hora do aviso. Só continuam se o usuário as permitir antes de ativar.
    // Se ele recusar, a ativação segue igual.
    val requestNotifications = rememberLauncherForActivityResult(RequestPermission()) { activate() }

    LazyColumn(modifier.fillMaxSize()) {
        item(key = "status") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Sem proteção, tudo já toca e não há o que pausar.
                if (!active) {
                    InactiveProtection(
                        showDefaultApps = requestDenied,
                        onActivate = {
                            requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                        },
                        onOpenDefaultApps = {
                            context.startActivity(
                                Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
                            )
                        },
                    )
                } else {
                    ActiveProtection(paused = pausedUntil != null)
                    PauseSection(
                        pausedUntil = pausedUntil,
                        onPause = { preferences.pauseUntil(it.endFrom(ZonedDateTime.now())) },
                        onEndPause = preferences::endPause,
                    )
                }
            }
        }
        val calls = blockedCalls
        val patterns = allowed?.map { AllowedPattern.fromStored(it.pattern) }
        if (calls != null && patterns != null) {
            blockHistory(
                calls = calls,
                allowed = patterns,
                onAllow = { pattern ->
                    scope.launch {
                        database.allowedDao()
                            .insert(AllowedEntry(pattern = pattern.value, nickname = null))
                    }
                },
            )
        }
    }
}

@Composable
private fun ActiveProtection(paused: Boolean) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(
                if (paused) R.string.protection_paused else R.string.protection_active,
            ),
            style = MaterialTheme.typography.headlineSmall,
            color = if (paused) {
                MaterialTheme.colorScheme.tertiary
            } else {
                MaterialTheme.colorScheme.primary
            },
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(
                if (paused) {
                    R.string.protection_paused_description
                } else {
                    R.string.protection_active_description
                },
            ),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun InactiveProtection(
    showDefaultApps: Boolean,
    onActivate: () -> Unit,
    onOpenDefaultApps: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.protection_inactive),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.protection_inactive_description),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
            Button(
                onClick = onActivate,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) {
                Text(stringResource(R.string.protection_activate))
            }
            // Depois de recusas repetidas, o Android deixa de mostrar o pedido.
            if (showDefaultApps) {
                TextButton(
                    onClick = onOpenDefaultApps,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                ) {
                    Text(stringResource(R.string.protection_open_default_apps))
                }
            }
        }
    }
}
