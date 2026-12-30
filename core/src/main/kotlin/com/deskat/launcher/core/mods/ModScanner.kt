package com.deskat.launcher.core.mods

import com.google.gson.JsonElement
import com.google.gson.JsonParser
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import java.util.zip.ZipFile

enum class ModLoader { FABRIC, QUILT, FORGE, NEOFORGE, UNKNOWN }

data class ModDependency(val id: String, val required: Boolean = true)

data class ModArtifact(
    val file: Path,
    val sha256: String,
    val id: String?,
    val version: String?,
    val loader: ModLoader,
    val dependencies: List<ModDependency>
)

enum class ModIssueCode {
    CORRUPT_JAR,
    UNRECOGNIZED_MOD,
    EXACT_DUPLICATE,
    DUPLICATE_MOD_ID,
    MISSING_DEPENDENCY,
    LOADER_MISMATCH
}

data class ModIssue(
    val code: ModIssueCode,
    val file: Path,
    val relatedFile: Path? = null,
    val detail: String
)

data class ModScanResult(
    val mods: List<ModArtifact>,
    val issues: List<ModIssue>
)

class ModScanner {
    private val builtInIds = setOf("minecraft", "java", "fabricloader", "quilt_loader", "forge", "neoforge")

    fun scan(modsDirectory: Path, expectedLoader: ModLoader? = null): ModScanResult {
        if (!Files.isDirectory(modsDirectory)) return ModScanResult(emptyList(), emptyList())

        val files = Files.list(modsDirectory).use { stream ->
            stream.filter { Files.isRegularFile(it) && it.fileName.toString().endsWith(".jar", true) }
                .sorted()
                .toList()
        }

        val mods = mutableListOf<ModArtifact>()
        val issues = mutableListOf<ModIssue>()

        for (file in files) {
            val hash = sha256(file)
            try {
                val artifact = ZipFile(file.toFile()).use { zip ->
                    val fabric = zip.getEntry("fabric.mod.json")?.let { readEntry(zip, it) }
                    val quilt = zip.getEntry("quilt.mod.json")?.let { readEntry(zip, it) }
                    val neoForge = zip.getEntry("META-INF/neoforge.mods.toml")?.let { readEntry(zip, it) }
                    val forge = zip.getEntry("META-INF/mods.toml")?.let { readEntry(zip, it) }

                    when {
                        fabric != null -> parseFabric(file, hash, fabric, ModLoader.FABRIC)
                        quilt != null -> parseQuilt(file, hash, quilt)
                        neoForge != null -> parseToml(file, hash, neoForge, ModLoader.NEOFORGE)
                        forge != null -> parseToml(file, hash, forge, ModLoader.FORGE)
                        else -> null
                    }
                }

                if (artifact == null) {
                    issues += ModIssue(ModIssueCode.UNRECOGNIZED_MOD, file, detail = "JAR is readable but contains no supported mod metadata.")
                } else {
                    mods += artifact
                    if (expectedLoader != null && artifact.loader != ModLoader.UNKNOWN &&
                        artifact.loader != expectedLoader && !(expectedLoader == ModLoader.QUILT && artifact.loader == ModLoader.FABRIC)
                    ) {
                        issues += ModIssue(ModIssueCode.LOADER_MISMATCH, file, detail = "Detected ${artifact.loader}; selected profile uses $expectedLoader.")
                    }
                }
            } catch (e: Exception) {
                issues += ModIssue(ModIssueCode.CORRUPT_JAR, file, detail = e.message ?: "JAR could not be read.")
            }
        }

        val byHash = mutableMapOf<String, Path>()
        val byId = mutableMapOf<String, ModArtifact>()
        for (mod in mods) {
            val previousHash = byHash.putIfAbsent(mod.sha256, mod.file)
            if (previousHash != null) {
                issues += ModIssue(ModIssueCode.EXACT_DUPLICATE, mod.file, previousHash, "Identical JAR content is present more than once.")
            }
            val id = mod.id ?: continue
            val previousId = byId.putIfAbsent(id, mod)
            if (previousId != null && previousId.sha256 != mod.sha256) {
                issues += ModIssue(ModIssueCode.DUPLICATE_MOD_ID, mod.file, previousId.file, "Two different JAR files declare mod id '$id'.")
            }
        }

        val knownIds = mods.mapNotNull { it.id }.toSet()
        for (mod in mods) {
            for (dependency in mod.dependencies) {
                if (dependency.required && dependency.id !in builtInIds && dependency.id !in knownIds) {
                    issues += ModIssue(ModIssueCode.MISSING_DEPENDENCY, mod.file, detail = "Required dependency '${dependency.id}' is not installed.")
                }
            }
        }
        return ModScanResult(mods, issues)
    }

    private fun parseFabric(file: Path, hash: String, raw: String, loader: ModLoader): ModArtifact {
        val root = JsonParser.parseString(raw).asJsonObject
        val dependencies = mutableListOf<ModDependency>()
        root.getAsJsonObject("depends")?.entrySet()?.forEach { (id, value) ->
            dependencies += ModDependency(id, true)
        }
        root.getAsJsonObject("recommends")?.keySet()?.forEach { id ->
            dependencies += ModDependency(id, false)
        }
        return ModArtifact(file, hash, root.get("id")?.asString, root.get("version")?.asString, loader, dependencies)
    }

    private fun parseQuilt(file: Path, hash: String, raw: String): ModArtifact {
        val root = JsonParser.parseString(raw).asJsonObject
        val quilt = root.getAsJsonObject("quilt_loader") ?: root
        val dependencies = mutableListOf<ModDependency>()
        quilt.getAsJsonArray("depends")?.forEach { item ->
            val obj = item.asJsonObject
            val id = obj.get("id")?.asString
            if (!id.isNullOrBlank()) dependencies += ModDependency(id, true)
        }
        return ModArtifact(file, hash, quilt.get("id")?.asString, quilt.get("version")?.asString, ModLoader.QUILT, dependencies)
    }

    private fun parseToml(file: Path, hash: String, raw: String, loader: ModLoader): ModArtifact {
        val id = Regex("""(?m)^\s*modId\s*=\s*["']([^"']+)["']""").find(raw)?.groupValues?.get(1)
        val version = Regex("""(?m)^\s*version\s*=\s*["']([^"']+)["']""").find(raw)?.groupValues?.get(1)
        val dependencies = Regex("""(?m)^\s*modId\s*=\s*["']([^"']+)["']""")
            .findAll(raw.substringAfter("[[dependencies.", ""))
            .map { ModDependency(it.groupValues[1], true) }
            .toList()
        return ModArtifact(file, hash, id, version, loader, dependencies)
    }

    private fun readEntry(zip: ZipFile, entry: java.util.zip.ZipEntry): String =
        zip.getInputStream(entry).bufferedReader(Charsets.UTF_8).use { it.readText() }

    private fun sha256(file: Path): String {
        val digest = MessageDigest.getInstance("SHA-256")
        Files.newInputStream(file).use { input ->
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
