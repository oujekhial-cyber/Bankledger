package com.rahim.paperlauncher

import android.content.Context
import android.content.Intent
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RemainingProgramAndroidTest {
    @get:Rule val compose=createEmptyComposeRule()
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    @Before fun emulatorOnly() {
        assumeTrue(android.os.Build.HARDWARE.contains("ranchu") || android.os.Build.HARDWARE.contains("goldfish") || android.os.Build.MODEL.contains("sdk"))
        listOf("workspace","launcher_settings","workspace_transfer_journal","widgets","online_weather").forEach {context.getSharedPreferences(it,Context.MODE_PRIVATE).edit().clear().commit()}
    }
    @Test fun searchOpensRealSettingsDestination() {
        var section=-1
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {
            scenario.onActivity {it.setContent {MaterialTheme {SmartSearch(emptyList(),LauncherSettings(),{},{section=it},{},{})}}}
            compose.onNodeWithTag("smart-search-query").performTextInput("forecast")
            compose.onNodeWithTag("smart-settings-4").performClick()
            compose.runOnIdle {assertEquals(4,section)}
        } finally {scenario.close()}
    }
    @Test fun personalNotesAreNotSearchedUntilExplicitOptIn() {
        val s=LauncherSettings(notes=HomeNotes(listOf(HomeNote("personal",title="Private",text="secretword"))))
        var opened=""
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {
            scenario.onActivity {it.setContent {MaterialTheme {SmartSearch(emptyList(),s,{},{},{opened=it},{})}}}
            compose.onNodeWithTag("smart-search-query").performTextInput("secretword")
            compose.onNodeWithTag("smart-note-personal").assertDoesNotExist()
            compose.onNodeWithTag("smart-search-notes").performClick()
            compose.onNodeWithTag("smart-note-personal").performClick()
            compose.runOnIdle {assertEquals("personal",opened)}
        } finally {scenario.close()}
    }
    @Test fun passwordDialogRequiresMatchingLongPasswordAndSubmitsOnlyOnAction() {
        var submitted=0;var captured=""
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {
            scenario.onActivity {it.setContent {MaterialTheme {BackupPasswordDialog(false,false,{chars ->submitted++;captured=String(chars);chars.fill('\u0000')},{})}}}
            compose.onNodeWithTag("backup-password-submit").assertIsNotEnabled()
            compose.onNodeWithTag("backup-password").performTextInput("a private test phrase")
            compose.onNodeWithTag("backup-password-repeat").performTextInput("not matching at all")
            compose.onNodeWithTag("backup-password-submit").assertIsNotEnabled()
            compose.onNodeWithTag("backup-password-repeat").performTextReplacement("a private test phrase")
            compose.runOnIdle {assertEquals(0,submitted)}
            compose.onNodeWithTag("backup-password-submit").performClick()
            compose.runOnIdle {assertEquals(1,submitted);assertEquals("a private test phrase",captured)}
        } finally {scenario.close()}
    }
    @Test fun platformBackupRoundTripPreservesValidatedWorkspaceAndNotes()=runBlocking {
        withContext(Dispatchers.Default) {
            val s=LauncherSettings(smartPanel=true,notes=HomeNotes(listOf(HomeNote("n",text="یادداشت"))))
            val w=WorkspaceSnapshot(pages=2,assignments=mapOf("app" to 1))
            val source=org.json.JSONObject(LauncherSettingsStore.encode(s)).put("workspace",WorkspaceCodec.encode(w)).toString()
            val password="a platform test phrase".toCharArray()
            try {
                val encrypted=PrivateBackup.encrypt(source,password)
                val plain=PrivateBackup.decrypt(encrypted,password)
                assertEquals(s,LauncherSettingsStore.decode(plain))
                assertEquals(w,WorkspaceCodec.decode(org.json.JSONObject(plain).getJSONObject("workspace")))
            } finally {password.fill('\u0000')}
        }
    }
}
