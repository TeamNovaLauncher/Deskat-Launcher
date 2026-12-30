package com.deskat.launcher.core.diagnostics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CrashLogAnalyzerTest {
    @Test
    fun detectsMixinFailureFromEvidence() {
        val result = CrashLogAnalyzer().analyze("""
            [main/ERROR]: Mixin apply failed mixins.example.json:ExampleMixin
            org.spongepowered.asm.mixin.injection.throwables.InvalidInjectionException
        """.trimIndent())
        assertEquals(FailureKind.MIXIN_CONFLICT, result.primaryFinding?.kind)
        assertTrue(result.primaryFinding!!.evidence.isNotEmpty())
    }

    @Test
    fun detectsJavaRuntimeMismatch() {
        val result = CrashLogAnalyzer().analyze("java.lang.UnsupportedClassVersionError: class version 65.0")
        assertEquals(FailureKind.JAVA_VERSION_MISMATCH, result.primaryFinding?.kind)
    }
}
