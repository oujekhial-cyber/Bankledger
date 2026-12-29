package com.rahim.paperlauncher

import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Portable authenticated user backup, independent of the release signing identity. */
internal object PrivateBackup {
    const val FORMAT="fasa-encrypted-backup"
    const val MAX_BYTES=LauncherBackupIo.MAX_BYTES*2+4096
    private const val ITERATIONS=600_000
    private val aad="FasaLauncher user backup v1;PBKDF2-HMAC-SHA256;600000".toByteArray(Charsets.UTF_8)
    fun protected(text:String):Boolean=runCatching {JSONObject(text).optString("format")==FORMAT}.getOrDefault(false)
    private fun hex(bytes:ByteArray)=buildString(bytes.size*2) {
        val digits="0123456789abcdef"
        bytes.forEach {b ->val n=b.toInt() and 255;append(digits[n ushr 4]);append(digits[n and 15])}
    }
    private fun unhex(text:String,size:Int?=null):ByteArray {
        require(text.length%2==0 && (size==null || text.length==size*2) && text.length<=2*(LauncherBackupIo.MAX_BYTES+16))
        require(text.all {it in '0'..'9' || it in 'a'..'f'})
        return ByteArray(text.length/2) {((text[it*2].digitToInt(16) shl 4) or text[it*2+1].digitToInt(16)).toByte()}
    }
    private fun key(password:CharArray,salt:ByteArray):ByteArray {
        require(password.size in 12..256)
        val spec=PBEKeySpec(password,salt,ITERATIONS,256)
        return try {SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded} finally {spec.clearPassword()}
    }
    fun encrypt(text:String,password:CharArray):String {
        val plain=text.toByteArray(Charsets.UTF_8)
        require(plain.size<=LauncherBackupIo.MAX_BYTES)
        val random=SecureRandom();val salt=ByteArray(16).also(random::nextBytes);val nonce=ByteArray(12).also(random::nextBytes)
        val derived=key(password,salt)
        try {
            val cipher=Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE,SecretKeySpec(derived,"AES"),GCMParameterSpec(128,nonce));cipher.updateAAD(aad)
            return JSONObject().put("format",FORMAT).put("version",1).put("iterations",ITERATIONS).put("salt",hex(salt)).put("nonce",hex(nonce)).put("data",hex(cipher.doFinal(plain))).toString()
                .also {require(it.toByteArray(Charsets.UTF_8).size<=MAX_BYTES)}
        } finally {derived.fill(0);plain.fill(0)}
    }
    fun decrypt(text:String,password:CharArray):String {
        require(text.toByteArray(Charsets.UTF_8).size<=MAX_BYTES)
        val j=JSONObject(text)
        require(j.getString("format")==FORMAT && j.getInt("version")==1 && j.getInt("iterations")==ITERATIONS)
        val salt=unhex(j.getString("salt"),16);val nonce=unhex(j.getString("nonce"),12)
        val data=unhex(j.getString("data"));require(data.size in 16..LauncherBackupIo.MAX_BYTES+16)
        val derived=key(password,salt)
        try {
            val cipher=Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE,SecretKeySpec(derived,"AES"),GCMParameterSpec(128,nonce));cipher.updateAAD(aad)
            val plain=cipher.doFinal(data)
            return try {plain.toString(Charsets.UTF_8)} finally {plain.fill(0)}
        } finally {derived.fill(0)}
    }
    fun read(input:java.io.InputStream):String {
        val out=java.io.ByteArrayOutputStream();val b=ByteArray(4096)
        while(true) {val n=input.read(b);if(n<0)break;require(out.size()+n<=MAX_BYTES);out.write(b,0,n)}
        return out.toByteArray().toString(Charsets.UTF_8)
    }
}
