package vegabobo.dsusideloader.util

import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Recent DSU diagnostics kept in memory for the current app session. */
object AppLogger {
    private const val MAX_ENTRIES = 200
    private val recentEntries = MutableStateFlow<List<String>>(emptyList())
    val entries = recentEntries.asStateFlow()
    private val retainedBootLogs = MutableStateFlow<BootDiagnostics.Result?>(null)
    internal val bootLogs = retainedBootLogs.asStateFlow()

    fun record(category: String, message: String) {
        val entry = "${Instant.now()} [$category]\n${message.take(4000).trimEnd()}"
        recentEntries.update { entries ->
            entries.takeLast(MAX_ENTRIES - 1) + entry
        }
    }

    fun clear() {
        recentEntries.value = emptyList()
        retainedBootLogs.value = null
    }

    internal fun setBootLogs(result: BootDiagnostics.Result) {
        retainedBootLogs.value = result
    }
}
