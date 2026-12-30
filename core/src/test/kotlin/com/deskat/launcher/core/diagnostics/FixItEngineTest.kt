package com.deskat.launcher.core.diagnostics
import com.deskat.launcher.core.mods.ModLoader
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
class FixItEngineTest{@Test fun disablesCorruptJarAndPreservesWorldData(){val root=Files.createTempDirectory("deskat-fix");val mods=Files.createDirectory(root.resolve("mods"));val saves=Files.createDirectory(root.resolve("saves"));val world=saves.resolve("marker");Files.writeString(world,"keep");Files.writeString(mods.resolve("broken.jar"),"bad archive");val r=FixItEngine().repairMods(mods,ModLoader.FABRIC);assertEquals(FixStatus.FIXED,r.status);assertEquals(1,r.automaticallyFixed);assertTrue(Files.exists(world))}}
