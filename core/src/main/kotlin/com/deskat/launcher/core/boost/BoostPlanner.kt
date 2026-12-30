package com.deskat.launcher.core.boost
import com.deskat.launcher.core.mods.ModArtifact
import com.deskat.launcher.core.mods.ModLoader
data class GameEnvironment(val minecraftVersion:String,val loader:ModLoader,val javaMajor:Int,val availableRamMb:Int,val installedMods:List<ModArtifact>)
data class OptimizationMod(val id:String,val displayName:String,val supportedLoaders:Set<ModLoader>,val minecraftVersions:Set<String>,val minimumJava:Int,val note:String)
data class BoostPlan(val recommended:List<OptimizationMod>,val alreadyInstalled:List<String>,val skipped:Map<String,String>,val suggestedHeapMb:Int)
class BoostPlanner(private val catalog:List<OptimizationMod> = defaultCatalog()) {
 fun createPlan(environment:GameEnvironment):BoostPlan {
  require(environment.minecraftVersion.isNotBlank()); require(environment.availableRamMb>=512)
  val installed=environment.installedMods.mapNotNull{it.id}.toSet()
  val recommended=mutableListOf<OptimizationMod>(); val already=mutableListOf<String>(); val skipped=linkedMapOf<String,String>()
  for(mod in catalog) when {
   mod.id in installed -> already+=mod.id
   environment.loader !in mod.supportedLoaders -> skipped[mod.id]="Unsupported loader: "+environment.loader
   environment.minecraftVersion !in mod.minecraftVersions -> skipped[mod.id]="No verified compatibility for "+environment.minecraftVersion
   environment.javaMajor<mod.minimumJava -> skipped[mod.id]="Requires Java "+mod.minimumJava
   else -> recommended+=mod
  }
  return BoostPlan(recommended,already,skipped,(environment.availableRamMb*.55).toInt().coerceIn(768,6144))
 }
 companion object {
  fun defaultCatalog():List<OptimizationMod> {
   val versions=setOf("1.16.5","1.18.2","1.19.2","1.20.1","1.20.4","1.21.1","1.21.4")
   return listOf(
    OptimizationMod("sodium","Sodium",setOf(ModLoader.FABRIC,ModLoader.QUILT),versions,17,"Rendering optimization"),
    OptimizationMod("lithium","Lithium",setOf(ModLoader.FABRIC,ModLoader.QUILT),versions,17,"Game logic optimization"),
    OptimizationMod("ferritecore","FerriteCore",setOf(ModLoader.FABRIC,ModLoader.QUILT,ModLoader.FORGE,ModLoader.NEOFORGE),versions,17,"Memory optimization"),
    OptimizationMod("entityculling","Entity Culling",setOf(ModLoader.FABRIC,ModLoader.QUILT),versions,17,"Cull hidden entities"),
    OptimizationMod("immediatelyfast","ImmediatelyFast",setOf(ModLoader.FABRIC,ModLoader.QUILT),versions,17,"Rendering optimization"))
  }
 }
}
