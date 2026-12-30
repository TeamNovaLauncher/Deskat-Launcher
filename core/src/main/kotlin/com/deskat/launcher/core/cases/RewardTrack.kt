package com.deskat.launcher.core.cases
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.UUID
data class Reward(val id:String,val title:String,val coins:Int,val cosmeticId:String?=null)
data class ClaimResult(val reward:Reward,val balance:Int,val duplicate:Boolean)
class RewardTrack(private val saveFile:Path) {
 private val rewards=listOf(Reward("welcome-01","Starter coins",100),Reward("welcome-02","Purple pixel frame",50,"frame-purple-pixel"),Reward("welcome-03","Winter background",75,"background-winter"))
 @Synchronized fun claim(rewardId:String):ClaimResult {
  val state=load(); val reward=rewards.firstOrNull{it.id==rewardId}?:error("Unknown reward")
  if(rewardId in state.second)return ClaimResult(reward,state.first,true)
  val updated=state.first+reward.coins; val ids=state.second+rewardId; save(updated,ids)
  return ClaimResult(reward,updated,false)
 }
 @Synchronized fun balance()=load().first
 @Synchronized fun claimedRewards()=load().second
 private fun load():Pair<Int,Set<String>> {
  if(!Files.isRegularFile(saveFile))return 0 to emptySet()
  val lines=Files.readAllLines(saveFile); return (lines.firstOrNull()?.toIntOrNull()?.coerceAtLeast(0)?:0) to lines.drop(1).filter{it.isNotBlank()}.toSet()
 }
 private fun save(coins:Int,ids:Set<String>) {
  Files.createDirectories(saveFile.toAbsolutePath().parent)
  val tmp=saveFile.resolveSibling(saveFile.fileName.toString()+"."+UUID.randomUUID()+".tmp")
  Files.writeString(tmp,(listOf(coins.toString())+ids.sorted()).joinToString("\n"))
  try{Files.move(tmp,saveFile,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING)}
  catch(_:Exception){Files.move(tmp,saveFile,StandardCopyOption.REPLACE_EXISTING)}
 }
}
