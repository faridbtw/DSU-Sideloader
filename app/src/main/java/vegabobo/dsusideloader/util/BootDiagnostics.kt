package vegabobo.dsusideloader.util

import android.util.Log
import com.topjohnwu.superuser.Shell
import java.time.Instant

internal object BootDiagnostics {
    enum class Status { COLLECTED, ROOT_REQUIRED, NO_RECORDS, FAILED }

    data class Result(val status: Status, val report: String? = null)

    // Keep the newest 128 KiB per file, with room for multiple pstore records.
    private val readPreviousBoot = $$"""
        (
            count=0
            for source in /sys/fs/pstore/console-ramoops /sys/fs/pstore/console-ramoops-* /sys/fs/pstore/dmesg-* /proc/last_kmsg; do
                case "$source" in
                    *.z|*.gz) continue ;;
                esac
                [ -f "$source" ] || continue
                record=$(tail -c 131072 < "$source") || continue
                [ -n "$record" ] || continue
                printf '\n--- %s (last 128 KiB) ---\n%s\n' "$source" "$record"
                count=$((count + 1))
                [ "$count" -lt 6 ] || break
            done
            [ "$count" -gt 0 ] || exit 3
        )
    """.trimIndent()

    fun collect(): Result = try {
        val shell = Shell.getShell()
        if (!shell.isRoot) {
            Result(Status.ROOT_REQUIRED)
        } else {
            val output = mutableListOf<String>()
            val result = shell.newJob().add(readPreviousBoot).to(output, mutableListOf()).exec()
            when {
                result.code == 3 -> Result(Status.NO_RECORDS)
                !result.isSuccess -> Result(Status.FAILED)
                else -> Result(Status.COLLECTED, "${Instant.now()} [Retained boot logs]\n" + output.joinToString("\n"))
            }
        }
    } catch (error: Exception) {
        Log.w("BootDiagnostics", "Unable to read retained boot logs", error)
        Result(Status.FAILED)
    }
}
