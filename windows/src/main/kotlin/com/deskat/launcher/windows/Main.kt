package com.deskat.launcher.windows
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.exitApplication
import com.deskat.launcher.core.boost.*
import com.deskat.launcher.core.cases.RewardTrack
import com.deskat.launcher.core.diagnostics.FixItEngine
import com.deskat.launcher.core.mods.*
import java.nio.file.Paths
private val bg=Color(0xFF090713)
private val panel=Color(0xFF171326)
private val purple=Color(0xFF8B35FF)
fun main()=application {
 Window(onCloseRequest=::exitApplication,title="Deskat Launcher",resizable=true) {
  MaterialTheme(colorScheme=darkColorScheme(primary=purple,background=bg,surface=panel)) { App() }
 }
}
@Composable private fun App() {
 var page by remember { mutableStateOf("PLAY") }
 var directory by remember { mutableStateOf(System.getProperty("user.home")+"\\.minecraft") }
 var java by remember { mutableStateOf("java") }
 var mainClass by remember { mutableStateOf("net.minecraft.client.main.Main") }
 var classpath by remember { mutableStateOf("") }
 var jvm by remember { mutableStateOf("-Xmx3G") }
 var gameArgs by remember { mutableStateOf("") }
 var status by remember { mutableStateOf("Ready") }
 var report by remember { mutableStateOf("") }
 var coins by remember { mutableIntStateOf(0) }
 val root=remember(directory){Paths.get(directory)}
 val rewards=remember(root){RewardTrack(root.resolve("deskat-wallet.dat"))}
 LaunchedEffect(root){coins=runCatching{rewards.balance()}.getOrDefault(0)}
 Row(Modifier.fillMaxSize().background(bg)) {
  Column(Modifier.width(180.dp).fillMaxHeight().padding(14.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
   Text("DESKAT",style=MaterialTheme.typography.headlineMedium,color=Color.White)
   Text("LAUNCHER",color=purple)
   listOf("PLAY","BOOST","FIX IT","CASES","SETTINGS").forEach { item ->
    NavigationDrawerItem(label={Text(item)},selected=page==item,onClick={page=item},modifier=Modifier.fillMaxWidth())
   }
   Spacer(Modifier.weight(1f)); Text("Minecraft Java Edition",color=Color.LightGray)
  }
  Column(Modifier.weight(1f).fillMaxHeight().padding(24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
    Text(page,style=MaterialTheme.typography.headlineLarge,color=Color.White); Text(coins.toString()+" coins",color=purple)
   }
   when(page) {
    "PLAY" -> {
     OutlinedTextField(directory,{directory=it},label={Text("Minecraft directory")},modifier=Modifier.fillMaxWidth())
     OutlinedTextField(java,{java=it},label={Text("Java executable")},modifier=Modifier.fillMaxWidth())
     OutlinedTextField(mainClass,{mainClass=it},label={Text("Minecraft main class")},modifier=Modifier.fillMaxWidth())
     OutlinedTextField(classpath,{classpath=it},label={Text("Resolved Minecraft classpath")},modifier=Modifier.fillMaxWidth())
     OutlinedTextField(jvm,{jvm=it},label={Text("JVM arguments")},modifier=Modifier.fillMaxWidth())
     OutlinedTextField(gameArgs,{gameArgs=it},label={Text("Resolved game arguments")},modifier=Modifier.fillMaxWidth())
     Button(enabled=classpath.isNotBlank(),onClick={
      status="Starting Minecraft…"
      Thread { val result=runCatching {
       WindowsGameProcess.launch(WindowsLaunchSpec(java,root,mainClass,classpath,splitArgs(jvm),splitArgs(gameArgs))).waitFor()
      }
      status=result.fold({ "Minecraft exited with code "+it },{ "Launch failed: "+it.message }) }.start()
     }){Text("PLAY")}
     Text(status,color=Color.LightGray)
     Text("The adapter launches a prepared profile. Version downloads, metadata resolution and argument templating are separate unfinished integration work.",color=Color(0xFFFFD18A))
    }
    "BOOST" -> {
     Button(onClick={
      report=runCatching {
       val scan=ModScanner().scan(root.resolve("mods"),ModLoader.FABRIC)
       val plan=BoostPlanner().createPlan(GameEnvironment("1.20.1",ModLoader.FABRIC,17,4096,scan.mods))
       "Installed: "+scan.mods.size+"\nRecommended: "+plan.recommended.joinToString { it.displayName }+"\nSuggested heap: "+plan.suggestedHeapMb+" MB"
      }.getOrElse{"Scan failed: "+it.message}
     }){Text("SCAN & PLAN")}
     Text(report,color=Color.LightGray)
    }
    "FIX IT" -> {
     Button(onClick={
      report=runCatching {
       val r=FixItEngine().repairMods(root.resolve("mods"),ModLoader.FABRIC)
       r.status.toString()+"\nDetected: "+r.detectedIssues+"\nFixed: "+r.automaticallyFixed+"\n"+r.notes.joinToString("\n")
      }.getOrElse{"Repair failed: "+it.message}
     }){Text("DIAGNOSE & SAFE REPAIR")}
     Text(report,color=Color.LightGray)
    }
    "CASES" -> {
     Text("Free reward track. No paid random drops.")
     listOf("welcome-01" to "Starter coins", "welcome-02" to "Purple profile frame", "welcome-03" to "Winter background").forEach { pair ->
      val claimed=rewards.claimedRewards().contains(pair.first)
      Row(Modifier.fillMaxWidth().background(panel,RoundedCornerShape(12.dp)).padding(12.dp),horizontalArrangement=Arrangement.SpaceBetween) {
       Text(pair.second,color=Color.White)
       Button(enabled=!claimed,onClick={runCatching{rewards.claim(pair.first)}.onSuccess{coins=it.balance}}){Text(if(claimed)"CLAIMED" else "CLAIM")}
      }
     }
    }
    else -> {
     OutlinedTextField(directory,{directory=it},label={Text("Minecraft directory")},modifier=Modifier.fillMaxWidth())
     OutlinedTextField(java,{java=it},label={Text("Java executable")},modifier=Modifier.fillMaxWidth())
     Text("Windows desktop settings",color=Color.LightGray)
    }
   }
  }
 }
}
private fun splitArgs(s:String):List<String> = Regex("""(?:[^\s"]+|"[^"]*")+""").findAll(s).map{it.value.trim('"')}.toList()
