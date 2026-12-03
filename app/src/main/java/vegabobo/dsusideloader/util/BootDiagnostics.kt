package vegabobo.dsusideloader.util

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.util.Log
import com.topjohnwu.superuser.Shell
import java.time.Instant
import java.util.concurrent.TimeUnit

internal object BootDiagnostics {
    enum class Status { COLLECTED, ROOT_REQUIRED, REPORT_ONLY }

    data class Result(val status: Status, val report: String)

    private const val BOOT_ATTEMPT = "last_boot_attempt"
    private val dropBoxEntryHeader = Regex("""^\d{4}-\d{2}-\d{2} .* SYSTEM_LAST_KMSG \((?:compressed )?text, .+\)$""")
    private val logcatLine = Regex("""^[VDIWEFA]/""")

    // Bound each kernel record before it reaches the app.
    private val readKernelRecords = $$"""
        (
            count=0
            for source in /sys/fs/pstore/console-ramoops /sys/fs/pstore/console-ramoops-* /sys/fs/pstore/dmesg-* /proc/last_kmsg; do
                case "$source" in
                    *.z|*.gz) continue ;;
                esac
                [ -f "$source" ] || continue
                record=$(tail -c 131072 2>/dev/null < "$source") || continue
                [ -n "$record" ] || continue
                printf '\n--- %s (last 128 KiB) ---\n%s\n' "$source" "$record"
                count=$((count + 1))
                [ "$count" -lt 6 ] || break
            done
        )
    """.trimIndent()

    private fun preferences(context: Context) =
        context.getSharedPreferences("boot_diagnostics", Context.MODE_PRIVATE)

    fun rememberBootAttempt(context: Context, operationMode: OperationMode, imageName: String) {
        val details = buildString {
            appendLine("Requested at: ${Instant.now()}")
            appendLine("Mode: $operationMode")
            append("Image: ${imageName.take(256).ifBlank { "Unknown" }}")
        }
        // The process can be terminated immediately after this call.
        if (!preferences(context).edit().putString(BOOT_ATTEMPT, details).commit()) {
            Log.w("BootDiagnostics", "Unable to save DSU boot attempt")
        }
    }

    fun clearBootAttempt(context: Context) {
        preferences(context).edit().remove(BOOT_ATTEMPT).apply()
    }

    fun collect(context: Context): Result {
        val shell = runCatching { Shell.getShell() }.getOrNull()
        val root = shell?.takeIf { it.isRoot }
        val kernel = root?.read(readKernelRecords).orEmpty()
        val archive = if (kernel.isEmpty()) {
            root?.read("dumpsys -t 4 dropbox --print SYSTEM_LAST_KMSG 2>/dev/null | tail -c 262144")
                ?.let(::latestArchivedKernelRecord).orEmpty()
        } else {
            ""
        }
        val previousLogcat = root?.read(
            "timeout 5 logcat -L -d -v brief -b system -b crash " +
                "init:V gsid:V fs_mgr:V vold:W AndroidRuntime:V DEBUG:V libc:W '*:S' 2>/dev/null | tail -c 65536",
        ).orEmpty().filterLogcat()
        val currentLogcat = root?.read(
            "timeout 5 logcat -d -v brief -b system -b main " +
                "gsid:V DynamicSystemService:V DynamicSystemInstallationService:V DynamicSystemClient:V fs_mgr:W '*:S' " +
                "2>/dev/null | tail -c 32768",
        ).orEmpty().filterLogcat()
        val retainedLogs = kernel.isNotEmpty() || archive.isNotEmpty() || previousLogcat.isNotEmpty()
        val report = buildString {
            appendLine("${Instant.now()} [DSU boot diagnostics]")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Current uptime: ${TimeUnit.MILLISECONDS.toSeconds(SystemClock.elapsedRealtime())} seconds")
            appendLine("Root access: ${if (root != null) "available" else "unavailable"}")
            appendLine("Bootloader reason: ${shell?.read("getprop ro.boot.bootreason 2>/dev/null").orEmpty().ifBlank { "unavailable" }}")
            appendLine("Android boot reason: ${shell?.read("getprop sys.boot.reason 2>/dev/null").orEmpty().ifBlank { "unavailable" }}")
            root?.read("timeout 3 gsi_tool status 2>/dev/null")?.takeIf(String::isNotBlank)?.let {
                appendLine("Current DSU state: $it")
            }
            preferences(context).getString(BOOT_ATTEMPT, null)?.let {
                appendLine("\n--- Last reboot requested from DSU Sideloader ---")
                appendLine(it)
            }
            if (!retainedLogs) {
                appendLine("\nNo readable previous-boot records were found. A restart before Android starts may leave no retained log.")
            }
            if (kernel.isNotEmpty()) appendLine("\n$kernel")
            if (archive.isNotEmpty()) appendLine("\n--- Android DropBox SYSTEM_LAST_KMSG (check entry timestamp) ---\n$archive")
            if (previousLogcat.isNotEmpty()) appendLine("\n--- Retained Android logcat ---\n$previousLogcat")
            if (currentLogcat.isNotEmpty()) appendLine("\n--- DSU messages from the current boot ---\n$currentLogcat")
        }
        val status = when {
            retainedLogs -> Status.COLLECTED
            root == null -> Status.ROOT_REQUIRED
            else -> Status.REPORT_ONLY
        }
        return Result(status, report)
    }

    private fun Shell.read(command: String): String {
        val stdout = mutableListOf<String>()
        return try {
            val result = newJob().add(command).to(stdout, mutableListOf()).exec()
            if (result.isSuccess) stdout.joinToString("\n").trim() else ""
        } catch (error: Exception) {
            Log.w("BootDiagnostics", "Boot diagnostics command failed", error)
            ""
        }
    }

    private fun String.filterLogcat(): String =
        lineSequence().filter { logcatLine.containsMatchIn(it) }.joinToString("\n")

    internal fun latestArchivedKernelRecord(output: String): String {
        val lines = output.lines()
        val start = lines.indexOfLast { dropBoxEntryHeader.matches(it) }
        if (start == -1) return ""
        val body = lines.asSequence().drop(start + 1)
            .takeWhile { !it.startsWith("========================================") }
            .joinToString("\n").trim()
        return if (body.isBlank() || body.startsWith("*** ")) "" else "${lines[start]}\n$body"
    }
}
