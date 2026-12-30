package com.deskat.launcher.windows
import java.nio.file.Files
import java.nio.file.Path
data class WindowsLaunchSpec(val javaExecutable:String,val gameDirectory:Path,val mainClass:String,val classpath:String,val jvmArguments:List<String>,val gameArguments:List<String>)
object WindowsGameProcess {
 fun launch(s:WindowsLaunchSpec):Process {
  require(s.mainClass.isNotBlank()) { "Minecraft main class is missing." }
  require(s.classpath.isNotBlank()) { "Minecraft classpath is missing." }
  require(Files.isDirectory(s.gameDirectory)) { "Minecraft directory does not exist." }
  val command=buildList {
   add(s.javaExecutable); addAll(s.jvmArguments); add("-Djava.awt.headless=false")
   add("-Duser.dir="+s.gameDirectory.toAbsolutePath()); add("-cp"); add(s.classpath)
   add(s.mainClass); addAll(s.gameArguments)
  }
  return ProcessBuilder(command).directory(s.gameDirectory.toFile())
   .redirectErrorStream(true)
   .redirectOutput(ProcessBuilder.Redirect.appendTo(s.gameDirectory.resolve("deskat-launch.log").toFile()))
   .start()
 }
}
