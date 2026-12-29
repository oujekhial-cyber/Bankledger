package com.rahim.paperlauncher

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class PrivateBackupTest {
    @Test fun authenticatedBackupRoundTripsUnicodeAndRejectsWrongPasswordAndChangedData() {
        val pass="a long private phrase".toCharArray()
        val text=LauncherSettingsStore.encode(LauncherSettings(notes=HomeNotes(listOf(HomeNote("n",text="یادداشت خصوصی")))))
        val encoded=PrivateBackup.encrypt(text,pass)
        assertTrue(PrivateBackup.protected(encoded));assertFalse(encoded.contains("یادداشت خصوصی"))
        assertEquals(text,PrivateBackup.decrypt(encoded,pass))
        assertTrue(runCatching {PrivateBackup.decrypt(encoded,"another wrong phrase".toCharArray())}.isFailure)
        val changed=JSONObject(encoded);val data=changed.getString("data")
        changed.put("data",(if(data[0]=='0')"1" else "0")+data.drop(1))
        assertTrue(runCatching {PrivateBackup.decrypt(changed.toString(),pass)}.isFailure)
        pass.fill('\u0000')
    }
    @Test fun freshSaltAndNonceGiveDifferentFilesAndMetadataIsStrictlyBounded() {
        val p="another long phrase".toCharArray();val a=PrivateBackup.encrypt("{}",p);val b=PrivateBackup.encrypt("{}",p)
        assertNotEquals(a,b)
        val changed=JSONObject(a).put("iterations",1)
        assertTrue(runCatching {PrivateBackup.decrypt(changed.toString(),p)}.isFailure)
        assertTrue(runCatching {PrivateBackup.encrypt("{}","short".toCharArray())}.isFailure)
        assertTrue(runCatching {PrivateBackup.encrypt("x".repeat(LauncherBackupIo.MAX_BYTES+1),p)}.isFailure)
        p.fill('\u0000')
    }
    @Test fun importReadHasFiniteBudgetAndLegacyPlaintextIsNotAnEnvelope() {
        assertFalse(PrivateBackup.protected("{\"version\":1}"))
        assertEquals("{}",PrivateBackup.read("{}".byteInputStream()))
        assertTrue(runCatching {PrivateBackup.read(ByteArray(PrivateBackup.MAX_BYTES+1).inputStream())}.isFailure)
    }
}
