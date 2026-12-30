package com.deskat.launcher.core.boost
import com.deskat.launcher.core.mods.ModLoader
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
class BoostPlannerTest {
 @Test fun filtersByLoaderAndVersion() {
  val e=GameEnvironment("1.20.1",ModLoader.FABRIC,17,4096,emptyList())
  val p=BoostPlanner().createPlan(e)
  assertTrue(p.recommended.any{it.id=="sodium"})
  assertTrue(p.suggestedHeapMb in 768..6144)
  val f=BoostPlanner().createPlan(e.copy(loader=ModLoader.FORGE))
  assertFalse(f.recommended.any{it.id=="sodium"})
  assertTrue(f.recommended.any{it.id=="ferritecore"})
 }
}
