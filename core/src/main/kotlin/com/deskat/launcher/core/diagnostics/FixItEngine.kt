package com.deskat.launcher.core.diagnostics
import com.deskat.launcher.core.mods.ModLoader
import com.deskat.launcher.core.mods.ModScanner
import com.deskat.launcher.core.repair.SafeModRepair
import java.nio.file.Path
enum class FixStatus{HEALTHY,FIXED,PARTIALLY_FIXED,FAILED}
data class FixReport(val status:FixStatus,val detectedIssues:Int,val automaticallyFixed:Int,val disabledMods:List<Path>,val findings:List<CrashFinding>,val notes:List<String>)
class FixItEngine(private val scanner:ModScanner=ModScanner(),private val repair:SafeModRepair=SafeModRepair(),private val analyzer:CrashLogAnalyzer=CrashLogAnalyzer()) {
 fun repairMods(modsDirectory:Path,loader:ModLoader,latestLog:String=""):FixReport=try {
  val scan=scanner.scan(modsDirectory,loader); val analysis=analyzer.analyze(latestLog); val plan=repair.plan(scan); val result=repair.apply(modsDirectory,plan); val remaining=scanner.scan(modsDirectory,loader)
  val fixed=result.disabledFiles.size; val unresolved=remaining.issues.size
  val status=when{scan.issues.isEmpty()&&analysis.findings.isEmpty()->FixStatus.HEALTHY;unresolved==0&&fixed>0->FixStatus.FIXED;else->FixStatus.PARTIALLY_FIXED}
  FixReport(status,scan.issues.size+analysis.findings.size,fixed,result.disabledFiles,analysis.findings,buildList {
   if(fixed>0)add("Problematic JARs were disabled reversibly; backups were created.")
   if(unresolved>0)add(unresolved.toString()+" mod issue(s) remain and need a compatible dependency or manual choice.")
   if(analysis.findings.isNotEmpty())add("Crash log analysis found "+analysis.findings.size+" failure category(s).")
   if(scan.issues.isEmpty()&&analysis.findings.isEmpty())add("No known mod or crash-log problems were detected.")
  })
 }catch(failure:Exception){FixReport(FixStatus.FAILED,0,0,emptyList(),emptyList(),listOf(failure.message?:"Repair failed."))}
}
