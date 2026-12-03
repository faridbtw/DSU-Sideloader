package vegabobo.dsusideloader.ui.screen.logs

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vegabobo.dsusideloader.R
import vegabobo.dsusideloader.ui.components.ApplicationScreen
import vegabobo.dsusideloader.ui.components.CardBox
import vegabobo.dsusideloader.ui.components.TopBar
import vegabobo.dsusideloader.ui.components.buttons.PrimaryButton
import vegabobo.dsusideloader.ui.components.buttons.SecondaryButton
import vegabobo.dsusideloader.util.AppLogger
import vegabobo.dsusideloader.util.BootDiagnostics
import vegabobo.dsusideloader.util.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppLogsScreen(onBack: () -> Unit) {
    val entries by AppLogger.entries.collectAsStateWithLifecycle()
    val bootLogs by AppLogger.bootLogs.collectAsStateWithLifecycle()
    var collectingBootLogs by remember { mutableStateOf(false) }
    var bootStatus by remember { mutableStateOf<BootDiagnostics.Status?>(null) }
    val hasLogs = entries.isNotEmpty() || bootLogs != null
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val savedMessage = stringResource(R.string.saved_logs)
    val failedMessage = stringResource(R.string.app_logs_save_failed)
    val saveLogs = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) {
            val content = (listOfNotNull(AppLogger.bootLogs.value) + AppLogger.entries.value)
                .joinToString("\n\n", postfix = "\n")
            scope.launch {
                val message = try {
                    withContext(Dispatchers.IO) {
                        val stream = context.contentResolver.openOutputStream(uri, "wt")
                            ?: throw IOException("No output stream")
                        stream.bufferedWriter().use { it.write(content) }
                    }
                    savedMessage
                } catch (_: IOException) {
                    failedMessage
                } catch (_: SecurityException) {
                    failedMessage
                }
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    ApplicationScreen(
        enableDefaultScrollBehavior = false,
        columnContent = false,
        topBar = {
            TopBar(barTitle = stringResource(R.string.app_logs), scrollBehavior = it, onClickBackButton = onBack)
        },
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(stringResource(R.string.app_logs_summary), style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton(
                        text = stringResource(R.string.save_logs), isEnabled = hasLogs && !collectingBootLogs,
                        onClick = { saveLogs.launch("dsu-sideloader-logs.txt") },
                    )
                    SecondaryButton(
                        text = stringResource(R.string.clear), isEnabled = hasLogs && !collectingBootLogs,
                        onClick = {
                            AppLogger.clear()
                            bootStatus = null
                        },
                    )
                }
            }
            item {
                CardBox {
                    val status = when {
                        collectingBootLogs -> R.string.boot_logs_collecting
                        bootStatus == BootDiagnostics.Status.ROOT_REQUIRED -> R.string.boot_logs_root_required
                        bootStatus == BootDiagnostics.Status.NO_RECORDS -> R.string.boot_logs_no_records
                        bootStatus == BootDiagnostics.Status.FAILED -> R.string.boot_logs_failed
                        bootLogs != null -> R.string.boot_logs_collected
                        else -> R.string.boot_logs_summary
                    }
                    Text(stringResource(status), style = MaterialTheme.typography.bodyMedium)
                    SecondaryButton(
                        text = stringResource(R.string.boot_logs_collect),
                        isEnabled = !collectingBootLogs,
                        onClick = {
                            collectingBootLogs = true
                            scope.launch {
                                try {
                                    val result = withContext(Dispatchers.IO) { BootDiagnostics.collect() }
                                    result.report?.let(AppLogger::setBootLogs)
                                    bootStatus = result.status
                                } finally {
                                    collectingBootLogs = false
                                }
                            }
                        },
                    )
                }
            }
            if (!hasLogs) item { Text(stringResource(R.string.app_logs_empty)) }
            items(entries.asReversed()) { entry ->
                CardBox {
                    SelectionContainer {
                        Text(entry, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}
