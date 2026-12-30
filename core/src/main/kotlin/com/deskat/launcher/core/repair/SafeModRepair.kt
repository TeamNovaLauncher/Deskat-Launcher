package com.deskat.launcher.core.repair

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

        // Validate the complete plan before touching any file.
        val sources = plan.actions.map { action ->
            val source = action.file.toAbsolutePath().normalize()
            require(source.parent == modsRoot) { "Refusing to modify a file outside the selected mods directory." }
            require(source.fileName.toString().endsWith(".jar", true)) { "Only JAR files can be disabled." }
            require(!Files.isSymbolicLink(source) && Files.isRegularFile(source)) { "Target is not a regular file." }
            source
        }
        require(sources.distinct().size == sources.size) { "Repair plan contains duplicate targets." }

        val stamp = Instant.now().toEpochMilli().toString()
        val backupRoot = requireNotNull(modsRoot.parent).resolve(".deskat-backups").resolve(stamp)
        val disabledRoot = modsRoot.resolve(".deskat-disabled")
        Files.createDirectories(backupRoot)
        Files.createDirectories(disabledRoot)

        // Complete all backups before moving anything out of the active mods folder.
        val backups = sources.map { source ->
            val backup = backupRoot.resolve(source.fileName.toString())
            Files.copy(source, backup, StandardCopyOption.COPY_ATTRIBUTES)
            source to backup
        }

        val moved = mutableListOf<Pair<Path, Path>>()
        try {
            for ((source, _) in backups) {
                var destination = disabledRoot.resolve(source.fileName.toString())
                if (Files.exists(destination)) destination = disabledRoot.resolve("$stamp-${source.fileName}")
                require(!Files.exists(destination)) { "A disabled file with the same name already exists." }
                moveSafely(source, destination)
                moved.add(source to destination)
            }
        } catch (failure: Exception) {
            // Roll back earlier moves if a later move fails.
            for ((source, destination) in moved.asReversed()) {
                try {
                    if (Files.exists(destination) && !Files.exists(source)) moveSafely(destination, source)
                } catch (rollbackFailure: Exception) {
                    failure.addSuppressed(rollbackFailure)
                }
            }
            throw failure
        }

        return RepairResult(moved.map { it.second }, backupRoot)
    }

    /** Restore previously disabled JARs. Existing files are never overwritten. */
    fun restore(modsDirectory: Path, disabledFiles: List<Path>): List<Path> {
        val modsRoot = modsDirectory.toAbsolutePath().normalize()
        val disabledRoot = modsRoot.resolve(".deskat-disabled")
        val restored = mutableListOf<Path>()
        for (file in disabledFiles) {
            val source = file.toAbsolutePath().normalize()
            require(source.parent == disabledRoot) { "Refusing to restore a file outside the disabled-mods folder." }
            require(source.fileName.toString().endsWith(".jar", true) && Files.isRegularFile(source)) {
                "Restore target is not a regular JAR file."
            }
            val destination = modsRoot.resolve(source.fileName.toString())
            require(!Files.exists(destination)) { "A mod with this filename already exists; nothing was overwritten." }
            moveSafely(source, destination)
            restored.add(destination)
        }
        return restored
    }

    private fun moveSafely(source: Path, destination: Path) {
        try {
            Files.move(source, destination, StandardCopyOption.ATOMIC_MOVE)
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(source, destination)
        }
    }
}
