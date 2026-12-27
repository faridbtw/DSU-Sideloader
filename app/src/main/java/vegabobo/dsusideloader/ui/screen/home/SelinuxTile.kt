package vegabobo.dsusideloader.ui.screen.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import vegabobo.dsusideloader.R
import vegabobo.dsusideloader.ui.components.AppAlertDialog
import vegabobo.dsusideloader.util.SelinuxMode
import vegabobo.dsusideloader.util.SelinuxState

@Composable
fun SelinuxTile(modifier: Modifier, state: SelinuxState, onCheck: () -> Unit) {
    var showLogs by rememberSaveable { mutableStateOf(false) }
    val status = when {
        state.checking -> R.string.selinux_checking
        else -> when (state.mode) {
            SelinuxMode.NOT_CHECKED -> R.string.selinux_not_checked
            SelinuxMode.ENFORCING -> R.string.selinux_enforcing
            SelinuxMode.PERMISSIVE -> R.string.selinux_permissive
            SelinuxMode.DISABLED -> R.string.selinux_disabled
            SelinuxMode.ROOT_UNAVAILABLE -> R.string.selinux_no_root
            SelinuxMode.UNAVAILABLE -> R.string.selinux_unavailable
        }
    }
    DashboardTile(
        modifier = modifier,
        icon = Icons.Outlined.Security,
        title = stringResource(R.string.selinux_title),
        detail = stringResource(status),
        onClick = if (state.checking) null else onCheck,
    ) {
        if (state.checking) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
        } else if (state.logs.isNotEmpty()) {
            IconButton(onClick = { showLogs = true }) {
                Icon(Icons.Outlined.Description, stringResource(R.string.selinux_view_logs), Modifier.size(19.dp))
            }
        } else {
            Icon(Icons.Outlined.Refresh, stringResource(R.string.selinux_check_root), Modifier.size(19.dp))
        }
    }
    if (showLogs && state.logs.isNotEmpty()) {
        AppAlertDialog(
            onDismissRequest = { showLogs = false },
            title = { Text(stringResource(R.string.selinux_logs_title)) },
            text = {
                Column(Modifier.fillMaxWidth().heightIn(max = 280.dp).verticalScroll(rememberScrollState())) {
                    SelectionContainer {
                        Text(state.logs, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLogs = false }) { Text(stringResource(R.string.close)) }
            },
        )
    }
}
