package com.rahim.paperlauncher

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import org.junit.Assert.*
import org.junit.Test

class LauncherBackupIoTest {
    @Test fun persianBackupRoundTripsByBytes() {
        val text="{\"name\":\"پوشهٔ کار\"}"
        val output=ByteArrayOutputStream()
        LauncherBackupIo.write(text,output)
        assertEquals(text,LauncherBackupIo.read(ByteArrayInputStream(output.toByteArray())))
    }
    @Test fun exactBudgetIsAccepted() {
        val text="a".repeat(LauncherBackupIo.MAX_BYTES)
        assertEquals(text,LauncherBackupIo.read(ByteArrayInputStream(text.toByteArray())))
    }
    @Test(expected=IllegalArgumentException::class) fun oversizeReadIsRejected() {
        LauncherBackupIo.read(ByteArrayInputStream(ByteArray(LauncherBackupIo.MAX_BYTES+1)))
    }
    @Test fun oversizeWriteCannotProduceAPartialBackup() {
        val output=ByteArrayOutputStream()
        try {LauncherBackupIo.write("ی".repeat(LauncherBackupIo.MAX_BYTES),output);fail("Expected byte limit")}
        catch(_:IllegalArgumentException) {assertEquals(0,output.size())}
    }
}
