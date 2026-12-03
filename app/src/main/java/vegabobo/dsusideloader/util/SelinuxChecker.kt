package vegabobo.dsusideloader.util

import com.topjohnwu.superuser.Shell
import java.time.Instant
import java.util.Locale

// Only observes SELinux; this checker never changes the enforcement policy.
enum class SelinuxMode { NOT_CHECKED, ENFORCING, PERMISSIVE, DISABLED, ROOT_UNAVAILABLE, UNAVAILABLE }

data class SelinuxState(
    val mode: SelinuxMode = SelinuxMode.NOT_CHECKED,
    val checking: Boolean = false,
    val logs: String = "",
)

fun parseGetenforce(output: String, exitCode: Int): SelinuxMode {
    if (exitCode != 0) return SelinuxMode.UNAVAILABLE
    return when (output.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.lastOrNull()?.lowercase(Locale.ROOT)) {
        "enforcing" -> SelinuxMode.ENFORCING
        "permissive" -> SelinuxMode.PERMISSIVE
        "disabled" -> SelinuxMode.DISABLED
        else -> SelinuxMode.UNAVAILABLE
    }
}

object SelinuxChecker {
    fun checkWithRoot(): SelinuxState {
        val logs = StringBuilder("SELinux check at ${Instant.now()}\n")
        val mode = try {
            checkShell(logs)
        } catch (error: Exception) {
            logs.appendLine("${error.javaClass.simpleName}: ${error.message.orEmpty().take(1000)}")
            SelinuxMode.UNAVAILABLE
        }
        logs.appendLine("Result: $mode")
        return SelinuxState(mode = mode, logs = logs.toString())
    }

    private fun checkShell(logs: StringBuilder): SelinuxMode {
        val shell = Shell.getShell()
        if (!shell.isRoot) {
            logs.appendLine("The su shell did not grant root access.")
            return SelinuxMode.ROOT_UNAVAILABLE
        }
        logs.appendLine("Root shell available.")
        for (command in listOf("/system/bin/getenforce", "getenforce")) {
            val stdout = mutableListOf<String>()
            val stderr = mutableListOf<String>()
            // Shell.newJob() only captures output when destinations are supplied.
            val result = shell.newJob().add(command).to(stdout, stderr).exec()
            val output = stdout.joinToString("\n")
            logs.appendLine("$command (exit ${result.code})")
            logs.appendLine("stdout: ${output.take(1000).ifBlank { "(empty)" }}")
            if (stderr.isNotEmpty()) logs.appendLine("stderr: ${stderr.joinToString("\n").take(1000)}")
            val mode = parseGetenforce(output, result.code)
            if (mode != SelinuxMode.UNAVAILABLE) return mode
        }
        return SelinuxMode.UNAVAILABLE
    }
}
