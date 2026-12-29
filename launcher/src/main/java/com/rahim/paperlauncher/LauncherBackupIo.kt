package com.rahim.paperlauncher

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream

/** Symmetric byte budget for folder-rich backups. Never stream an unbounded URI into memory. */
internal object LauncherBackupIo {
    const val MAX_BYTES=1024*1024
    fun read(input:InputStream):String {
        val output=ByteArrayOutputStream()
        val buffer=ByteArray(4096)
        while(true) {
            val count=input.read(buffer)
            if(count<0)break
            require(output.size()+count<=MAX_BYTES) {"Backup exceeds 1 MiB"}
            output.write(buffer,0,count)
        }
        return output.toByteArray().toString(Charsets.UTF_8)
    }
    fun write(text:String,output:OutputStream) {
        val bytes=text.toByteArray(Charsets.UTF_8)
        require(bytes.size<=MAX_BYTES) {"Backup exceeds 1 MiB"}
        output.write(bytes)
    }
}
