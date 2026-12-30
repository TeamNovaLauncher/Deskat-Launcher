package com.deskat.launcher.core.mods

import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.Test
import kotlin.test.assertTrue

class ModScannerTest {
    @Test
    fun reportsMissingRequiredDependency() {
        val root = Files.createTempDirectory("deskat-mod-scan")
        val mods = Files.createDirectory(root.resolve("mods"))
        createMod(mods.resolve("sample.jar"), """{"schemaVersion":1,"id":"sample","version":"1.0","depends":{"fabricloader":"*","missing-lib":"*"}}""")
        val result = ModScanner().scan(mods, ModLoader.FABRIC)
        assertTrue(result.issues.any { it.code == ModIssueCode.MISSING_DEPENDENCY && it.detail.contains("missing-lib") })
    }

    private fun createMod(path: java.nio.file.Path, metadata: String) {
        ZipOutputStream(Files.newOutputStream(path)).use { zip ->
            zip.putNextEntry(ZipEntry("fabric.mod.json"))
            zip.write(metadata.toByteArray())
            zip.closeEntry()
        }
    }
}
