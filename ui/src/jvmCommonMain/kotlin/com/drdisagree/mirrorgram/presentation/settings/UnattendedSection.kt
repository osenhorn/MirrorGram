package com.drdisagree.MirrorGram.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.MirrorGram.core.service.UnattendedServiceManager
import com.drdisagree.MirrorGram.presentation.components.GroupedList
import com.drdisagree.MirrorGram.domain.model.UnattendedMode
import com.drdisagree.MirrorGram.resources.Res
import com.drdisagree.MirrorGram.resources.settings_section_unattended_title
import com.drdisagree.MirrorGram.resources.settings_unattended_account
import com.drdisagree.MirrorGram.resources.settings_unattended_data_dir
import com.drdisagree.MirrorGram.resources.settings_unattended_elevated_label
import com.drdisagree.MirrorGram.resources.settings_unattended_hint
import com.drdisagree.MirrorGram.resources.settings_unattended_install
import com.drdisagree.MirrorGram.resources.settings_unattended_installed
import com.drdisagree.MirrorGram.resources.settings_unattended_mode_desktop
import com.drdisagree.MirrorGram.resources.settings_unattended_mode_service
import com.drdisagree.MirrorGram.resources.settings_unattended_mode_title
import com.drdisagree.MirrorGram.resources.settings_unattended_not_elevated
import com.drdisagree.MirrorGram.resources.settings_unattended_not_installed
import com.drdisagree.MirrorGram.resources.settings_unattended_not_supported
import com.drdisagree.MirrorGram.resources.settings_unattended_open_scripts
import com.drdisagree.MirrorGram.resources.settings_unattended_password
import com.drdisagree.MirrorGram.resources.settings_unattended_signin
import com.drdisagree.MirrorGram.resources.settings_unattended_spool
import com.drdisagree.MirrorGram.resources.settings_unattended_start
import com.drdisagree.MirrorGram.resources.settings_unattended_status
import com.drdisagree.MirrorGram.resources.settings_unattended_stop
import com.drdisagree.MirrorGram.resources.settings_unattended_stopped
import com.drdisagree.MirrorGram.resources.settings_unattended_uninstall
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun UnattendedSection(state: SettingsUiState, viewModel: SettingsViewModel) {
    val status by viewModel.serviceStatus.collectAsStateWithLifecycle(null)

    if (status?.supported == false) {
        Text(
            stringResource(Res.string.settings_unattended_not_supported),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(16.dp)
        )
        return
    }

    val prefs = state.preferences
    var account by remember { mutableStateOf(UnattendedServiceManager.DEFAULT_ACCOUNT) }
    var password by remember { mutableStateOf("") }
    var spool by remember { mutableStateOf(UnattendedServiceManager.DEFAULT_SPOOL) }
    var dataDir by remember { mutableStateOf(UnattendedServiceManager.DEFAULT_DATA_DIR) }

    Column(Modifier.padding(horizontal = 16.dp)) {
        Text(
            stringResource(Res.string.settings_unattended_mode_title),
            style = MaterialTheme.typography.titleSmall
        )
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ModeOption(
                label = stringResource(Res.string.settings_unattended_mode_desktop),
                selected = prefs.unattendedMode == UnattendedMode.DESKTOP
            ) { viewModel.setUnattendedMode(UnattendedMode.DESKTOP) }
            ModeOption(
                label = stringResource(Res.string.settings_unattended_mode_service),
                selected = prefs.unattendedMode == UnattendedMode.SERVICE
            ) { viewModel.setUnattendedMode(UnattendedMode.SERVICE) }
        }

        Spacer(Modifier.height(16.dp))
        GroupedList(horizontalPadding = 0.dp) {
            add {
                SettingsClickRow(
                    title = stringResource(Res.string.settings_unattended_status),
                    subtitle = when {
                        status?.running == true ->
                            stringResource(Res.string.settings_unattended_installed)
                        status?.installed == true ->
                            stringResource(Res.string.settings_unattended_stopped)
                        else -> stringResource(Res.string.settings_unattended_not_installed)
                    },
                    onClick = { viewModel.refreshServiceStatus() }
                )
            }
            add {
                SettingsClickRow(
                    title = stringResource(Res.string.settings_unattended_open_scripts),
                    subtitle = status?.scriptsPath,
                    onClick = { viewModel.openScriptsFolder() }
                )
            }
            add {
                SettingsClickRow(
                    title = if (status?.elevated == true) {
                        stringResource(Res.string.settings_unattended_elevated_label)
                    } else {
                        stringResource(Res.string.settings_unattended_not_elevated)
                    },
                    subtitle = stringResource(Res.string.settings_unattended_status),
                    onClick = { viewModel.refreshServiceStatus() }
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(Res.string.settings_unattended_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = spool,
            onValueChange = { spool = it },
            label = { Text(stringResource(Res.string.settings_unattended_spool)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = account,
            onValueChange = { account = it },
            label = { Text(stringResource(Res.string.settings_unattended_account)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text(stringResource(Res.string.settings_unattended_password)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = dataDir,
            onValueChange = { dataDir = it },
            label = { Text(stringResource(Res.string.settings_unattended_data_dir)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(Modifier.height(16.dp))

        Button(
            onClick = { viewModel.installService(account, password.toCharArray(), spool, dataDir) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(Res.string.settings_unattended_install))
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { viewModel.configureServiceSignIn(password.toCharArray()) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(Res.string.settings_unattended_signin))
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { viewModel.startService() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(Res.string.settings_unattended_start))
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { viewModel.stopService() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(Res.string.settings_unattended_stop))
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { viewModel.uninstallService() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(Res.string.settings_unattended_uninstall))
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ModeOption(label: String, selected: Boolean, onClick: () -> Unit) {
    SettingsClickRow(
        title = label,
        onClick = onClick,
        trailing = {
            Text(
                if (selected) "●" else "○",
                color = MaterialTheme.colorScheme.primary
            )
        }
    )
}
