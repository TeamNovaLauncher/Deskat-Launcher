package com.deskat.launcher.core.cases
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
class RewardTrackTest{@Test fun claimIsPersistentAndIdempotent(){val file=Files.createTempDirectory("deskat-rewards").resolve("wallet.dat");val first=RewardTrack(file).claim("welcome-01");val second=RewardTrack(file).claim("welcome-01");assertFalse(first.duplicate);assertTrue(second.duplicate);assertEquals(100,second.balance)}}
