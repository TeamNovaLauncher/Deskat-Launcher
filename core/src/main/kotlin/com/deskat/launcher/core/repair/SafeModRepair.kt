package com.deskat.launcher.core.repair

import com.deskat.launcher.core.mods.ModIssue
import com.deskat.launcher.core.mods.ModIssueCode
import com.deskat.launcher.core.mods.ModScanResult
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.Instant

data class DisableModAction(val file: Path, val reason: String)
data class RepairPlan(val actions: List<DisableModAction>)
data class RepairResult(val disabledFiles: List<Path>, val backupDirectory: Path?)

class SafeModRepair {
    fun plan(scan: ModScanResult): RepairPlan {
        val actions = linkedMapOf<Path, DisableModAction>()
        for (issue in scan.issues) {
            when (issue.code) {
                ModIssueCode.CORRUPT_JAR -> actions.putIfAbsent(issue.file, DisableModAction(issue.file, "Unreadable mod archive"))
                ModIssueCode.EXACT_DUPLICATE -> actions.putIfAbsent(issue.file, DisableModAction(issue.file, "Byte-identical duplicate"))
                else -> Unit
            }
        }
        return RepairPlan(actions.values.toList())
    }

    /** Only disables JARs directly inside the selected mods folder. It never deletes data. */
    fun apply(modsDirectory: Path, plan: RepairPlan): RepairResult {
        val modsRoot = modsDirectory.toAbsolutePath().normalize()
        require(Files.isDirectory(modsRoot)) { "Mods directory does not exist." }
        if (plan.actions.isEmpty()) return RepairResult(emptyList(), null)

        val stamp = Instant.now().toEpochMilli().toString()
        val backupRoot = modsRoot.parent.resolve(".deskat-backups").resolve(stamp)
        val disabledRoot = modsRoot.resolve(".deskat-disabled")
        Files.createDirectories(backupRoot)
        Files.createDirectories(disabledRoot)

        val disabled = mutableListOf<Path>()
        for (action in plan.actions) {
            val source = action.file.toAbsolutePath().normalize()
            require(source.parent == modsRoot) { "Refusing to modify a file outside the selected mods directory." }
            require(source.fileName.toString().endsWith(".jar", true)) { "Only JAR files can be disabled." }
            require(!Files.isSymbolicLink(source) && Files.isRegularFile(source)) { "Target is not a regular file." }

            val backup = backupRoot.resolve(source.fileName.toString())
            Files.copy(source, backup, StandardCopyOption.COPY_ATTRIBUTES)
            var destination = disabledRoot.resolve(source.fileName.toString())
            if (Files.exists(destination)) destination = disabledRoot.resolve("${stamp}-${source.fileName}")
            try {
                Files.move(source, destination, StandardCopyOption.ATOMIC_MOVE)
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(source, destination)
            }
            disabled += destination
        }
        return RepairResult(disabled, backupRoot)
    }
}
