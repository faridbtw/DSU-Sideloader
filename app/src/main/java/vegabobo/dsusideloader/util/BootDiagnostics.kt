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

    data class Result(val status: Status, val report: String, val summary: String)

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

    // Ports may write their own early-init diagnostics on the shared metadata partition.
    private val readPortLogs = $$"""
        (
            count=0
            for f in /metadata/gsi/*boot*.log /metadata/gsi/*report*.txt /metadata/gsi/*dmesg*.txt /metadata/gsi/*logcat*.txt; do
                [ -f "$f" ] && [ ! -L "$f" ] && [ -r "$f" ] || continue
                body=$(tail -c 98304 < "$f" 2>/dev/null)
                [ -n "$body" ] || continue
                printf '\n--- Port file: %s ---\n' "$f"
                stat -c 'File modified: %y' "$f" 2>/dev/null
                printf '%s\n' "$body"
                count=$((count + 1))
                [ "$count" -lt 12 ] || break
            done
        )
    """.trimIndent()

    // A selected slot can outlive its installed images. Report the markers independently.
    private val readSlot = $$"""
        (
            cd /metadata/gsi/dsu || exit 1
            slot=$(cat active) || exit 1
            case "$slot" in ""|.|..|*[!a-zA-Z0-9._-]*) exit 1 ;; esac
            printf 'Selected DSU slot: %s\n' "$slot"
            if [ -f install_status ]; then
                printf 'DSU boot flag: '
                head -c 100 install_status
                printf '\n'
            else
                printf 'DSU boot flag missing: Android has no registered DSU installation.\n'
            fi
            if [ "$(head -c 16 "./$slot/complete" 2>/dev/null)" = OK ]; then
                printf 'Slot installation: marked complete\n'
            else
                printf 'Slot installation: completion unconfirmed\n'
            fi
        ) 2>/dev/null
    """.trimIndent()

    private val bootFailure = Regex(
        "kernel panic|critical process.*(?:exited|crashed)|reboot_on_failure|init:.*rebooting.*(?:failed|fatal)|" +
            "cannot link executable|failed to mount.*(?:/data|/system|/vendor)|userdata.*mount err|dm-verity.*corrupt",
        RegexOption.IGNORE_CASE,
    )

    internal fun failureEvidence(portLogs: String, kernel: String, previousLogcat: String, archive: String): List<String> {
        val findings = linkedSetOf<String>()
        fun inspect(text: String, initialSource: String) {
            var source = initialSource
            for (line in text.lineSequence()) {
                if (line.startsWith("--- Port file: ") && line.endsWith(" ---")) {
                    source = line.removePrefix("--- Port file: ").removeSuffix(" ---").substringAfterLast('/')
                } else if (bootFailure.containsMatchIn(line)) {
                    findings.add("$source: ${line.trim().take(260)}")
                    if (findings.size >= 8) return
                }
            }
        }
        for ((text, label) in listOf(portLogs to "Port", kernel to "Retained kernel", previousLogcat to "Previous logcat", archive to "DropBox archive")) {
            if (findings.size >= 8) break
            inspect(text, label)
        }
        return findings.toList()
    }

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
        val portLogs = root?.read(readPortLogs).orEmpty()
        val running = when (shell?.read("getprop ro.gsid.image_running")) {
            "1", "true" -> "second OS (DSU)"
            "0", "false" -> "host Android"
            else -> "unknown"
        }
        val findings = failureEvidence(portLogs, kernel, previousLogcat, archive)
        val summary = buildString {
            appendLine("Running now: $running")
            val installed = when (shell?.read("getprop gsid.image_installed")) {
                "1", "true" -> "installed"
                "0", "false" -> "no installed image"
                else -> "unknown"
            }
            appendLine("Android DSU registration: $installed")
            appendLine(root?.read(readSlot).orEmpty().ifBlank { "DSU slot metadata unavailable" })
            preferences(context).getString(BOOT_ATTEMPT, null)?.let { appendLine("Last app boot request:\n$it") }
            appendLine()
            if (findings.isEmpty()) {
                append("Cause undetermined. No matching fatal or mount error was found in the available boot records.")
            } else {
                appendLine("Possible boot failures in saved logs (check the source and attempt):")
                append(findings.joinToString("\n"))
            }
        }.trimEnd()
        val retainedLogs = portLogs.isNotEmpty() || kernel.isNotEmpty() || archive.isNotEmpty() || previousLogcat.isNotEmpty()
        val report = buildString {
            appendLine("${Instant.now()} [DSU boot diagnostics]")
            appendLine(summary)
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Current uptime: ${TimeUnit.MILLISECONDS.toSeconds(SystemClock.elapsedRealtime())} seconds")
            appendLine("Root access: ${if (root != null) "available" else "unavailable"}")
            appendLine("Bootloader reason: ${shell?.read("getprop ro.boot.bootreason 2>/dev/null").orEmpty().ifBlank { "unavailable" }}")
            appendLine("Android boot reason: ${shell?.read("getprop sys.boot.reason 2>/dev/null").orEmpty().ifBlank { "unavailable" }}")
            root?.read("timeout 3 gsi_tool status 2>/dev/null")?.takeIf(String::isNotBlank)?.let {
                appendLine("Current DSU state: $it")
            }
            if (portLogs.isNotEmpty()) appendLine("\n--- Port-written diagnostics (may span earlier attempts) ---\n$portLogs")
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
        return Result(status, report, summary)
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
