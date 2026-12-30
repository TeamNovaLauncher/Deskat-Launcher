package com.deskat.launcher.core.diagnostics

enum class FailureKind {
    MEMORY_EXHAUSTED,
    MISSING_CLASS_OR_DEPENDENCY,
    BINARY_INCOMPATIBILITY,
    JAVA_VERSION_MISMATCH,
    MOD_INITIALIZATION,
    MIXIN_CONFLICT,
    MOD_RESOLUTION,
    GRAPHICS_INITIALIZATION,
    UNKNOWN
}

data class CrashFinding(
    val kind: FailureKind,
    val summary: String,
    val evidence: List<String>,
    val suspectedModId: String? = null
)

data class CrashAnalysis(
    val findings: List<CrashFinding>,
    val primaryFinding: CrashFinding?
)

class CrashLogAnalyzer {
    private data class Rule(
        val kind: FailureKind,
        val summary: String,
        val pattern: Regex
    )

    private val rules = listOf(
        Rule(FailureKind.MEMORY_EXHAUSTED, "The JVM could not allocate the requested memory.", Regex("OutOfMemoryError|Could not reserve enough space for object heap")),
        Rule(FailureKind.JAVA_VERSION_MISMATCH, "A class was compiled for a newer Java runtime than the selected runtime.", Regex("UnsupportedClassVersionError")),
        Rule(FailureKind.MISSING_CLASS_OR_DEPENDENCY, "A required class or library is missing from the runtime classpath.", Regex("NoClassDefFoundError|ClassNotFoundException")),
        Rule(FailureKind.BINARY_INCOMPATIBILITY, "A mod or library called a method that is not present in the loaded version.", Regex("NoSuchMethodError|NoSuchFieldError|AbstractMethodError")),
        Rule(FailureKind.MIXIN_CONFLICT, "A mixin transformation failed; this commonly indicates a mod/version conflict.", Regex("Mixin apply failed|InvalidInjectionException|InjectionError")),
        Rule(FailureKind.MOD_RESOLUTION, "The mod loader could not resolve the installed mod set or its required dependencies.", Regex("Mod resolution failed|Missing or unsupported mandatory dependencies|requires.*to be installed")),
        Rule(FailureKind.MOD_INITIALIZATION, "A mod failed while being initialized by the mod loader.", Regex("ModLoadingException|Exception during mod initialization|EntrypointException")),
        Rule(FailureKind.GRAPHICS_INITIALIZATION, "The graphics/windowing layer failed to initialize.", Regex("GLFW error|Failed to create.*(context|OpenGL)|Unable to create OpenGL"))
    )

    fun analyze(log: String): CrashAnalysis {
        if (log.isBlank()) return CrashAnalysis(emptyList(), null)
        val lines = log.lineSequence().toList()
        val findings = rules.mapNotNull { rule ->
            val hits = lines.withIndex().filter { rule.pattern.containsMatchIn(it.value) }
            if (hits.isEmpty()) null else {
                val evidence = hits.take(3).map { it.value.trim().take(400) }
                val context = hits.first().index
                val contextLines = lines.subList(maxOf(0, context - 2), minOf(lines.size, context + 3))
                val allEvidence = (evidence + contextLines.map(String::trim)).distinct().take(6)
                val modId = Regex("""(?:from mod|mod id|mod)\s+['"]?([a-zA-Z0-9_.-]+)""", RegexOption.IGNORE_CASE)
                    .find(allEvidence.joinToString(" "))?.groupValues?.get(1)
                CrashFinding(rule.kind, rule.summary, allEvidence, modId)
            }
        }.distinctBy { it.kind }
        return CrashAnalysis(findings, findings.firstOrNull())
    }
}
