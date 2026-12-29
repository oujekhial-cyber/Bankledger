package com.rahim.paperlauncher

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class WorkspaceCodecTest {
    @Test fun defaultsRoundTrip() {
        assertEquals(WorkspaceSnapshot(),WorkspaceCodec.decode(WorkspaceCodec.encode(WorkspaceSnapshot())))
    }
    @Test fun legacyDocumentKeepsPagesFoldersAndWidgets() {
        val legacy=JSONObject("""{"pages":3,"assignments":{"pkg/.A":2,"widget:12":1},"folders":[{"id":"folder","name":"کار","page":2,"members":["pkg/.A"]}]}""")
        val snapshot=WorkspaceCodec.decode(legacy)
        assertEquals(3,snapshot.pages)
        assertEquals(1,snapshot.assignments["widget:12"])
        assertEquals(listOf("pkg/.A"),snapshot.folders.single().members)
        assertEquals(snapshot,WorkspaceCodec.decode(WorkspaceCodec.encode(snapshot)))
    }
    @Test fun portableBackupOmitsWidgetAssignmentsWithoutMutatingSource() {
        val snapshot=WorkspaceSnapshot(2,mapOf("widget:12" to 1,"pkg/.A" to 1))
        val portable=WorkspaceCodec.decode(WorkspaceCodec.encode(snapshot,includeWidgets=false))
        assertFalse(portable.assignments.containsKey("widget:12"))
        assertEquals(1,portable.assignments["pkg/.A"])
        assertEquals(1,snapshot.assignments["widget:12"])
    }
    @Test(expected=IllegalArgumentException::class) fun rejectsFutureVersion() {
        WorkspaceCodec.decode(JSONObject("""{"version":999,"pages":5}"""))
    }
    @Test(expected=IllegalArgumentException::class) fun rejectsMalformedVersion() {
        WorkspaceCodec.decode(JSONObject("""{"version":"1"}"""))
    }
    @Test fun clampsPagesAndAssignments() {
        val snapshot=WorkspaceCodec.decode(JSONObject("""{"pages":999,"assignments":{"a":999,"b":-2,"":2}}"""))
        assertEquals(5,snapshot.pages)
        assertEquals(mapOf("a" to 4,"b" to 0),snapshot.assignments)
    }
    @Test fun discardedDuplicateFolderDoesNotConsumeOtherFolderMembership() {
        val snapshot=WorkspaceCodec.decode(JSONObject("""{"folders":[
            {"id":"one","members":["a","a"]},
            {"id":"one","members":["b"]},
            {"id":"two","members":["a","b","",23]}
        ]}"""))
        assertEquals(2,snapshot.folders.size)
        assertEquals(listOf("a"),snapshot.folders[0].members)
        assertEquals(listOf("b"),snapshot.folders[1].members)
    }
    @Test fun missingFolderIdsAreStableAndNamesBounded() {
        val json=JSONObject("""{"folders":[{"name":"   "},{"name":"second"}]}""")
        assertEquals(WorkspaceCodec.decode(json),WorkspaceCodec.decode(json))
        val folders=WorkspaceCodec.decode(json).folders
        assertEquals(2,folders.map {it.id}.distinct().size)
        assertEquals("پوشه",folders.first().name)
    }
    @Test fun untrustedListsRemainBounded() {
        val assignments=JSONObject()
        repeat(600) {assignments.put("app$it",0)}
        val snapshot=WorkspaceCodec.decode(JSONObject().put("assignments",assignments))
        assertEquals(500,snapshot.assignments.size)
    }
}
