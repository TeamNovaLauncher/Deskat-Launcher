package com.deskat.launcher.core.repair

import com.deskat.launcher.core.mods.ModLoader
import com.deskat.launcher.core.mods.ModScanner
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SafeModRepairTest {
    @Test
    fun corruptJarIsBackedUpDisabledAndCanBeRestored() {
        val root = Files.createTempDirectory("deskat-repair")
        val mods = Files.createDirectory(root.resolve("mods"))
        val worlds = Files.createDirectory(root.resolve("saves"))
        val worldMarker = worlds.resolve("keep.txt")
        Files.writeString(worldMarker, "world data stays untouched")
        val brokenJar = mods.resolve("broken.jar")
        Files.writeString(brokenJar, "not a zip archive")

        val scan = ModScanner().scan(mods, ModLoader.FABRIC)
        val repair = SafeModRepair()
        val plan = repair.plan(scan)
        assertEquals(1, plan.actions.size)

        val result = repair.apply(mods, plan)
        assertFalse(Files.exists(brokenJar))
        assertTrue(result.backupDirectory != null)
        assertTrue(Files.exists(result.backupDirectory!!.resolve("broken.jar")))
        assertTrue(Files.exists(result.disabledFiles.single()))
        assertEquals("world data stays untouched", Files.readString(worldMarker))

        val restored = repair.restore(mods, result.disabledFiles)
        assertEquals(brokenJar, restored.single())
        assertTrue(Files.exists(brokenJar))
        assertEquals("world data stays untouched", Files.readString(worldMarker))
    }
}
