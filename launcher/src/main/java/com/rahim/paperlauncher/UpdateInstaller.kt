package com.rahim.paperlauncher

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

/** User-initiated local APK update through Android's installer. No silent installs or trust bypass. */
internal class UpdateInstaller(private val activity:ComponentActivity) {
    var message by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false);private set
    private var pending:File?=null
    private val unknownSources=activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if(Build.VERSION.SDK_INT<26 || activity.packageManager.canRequestPackageInstalls()) install()
        else {pending=null;message="اجازهٔ نصب داده نشد؛ تغییری در لانچر ایجاد نشد."}
    }
    private val picker=activity.registerForActivityResult(ActivityResultContracts.OpenDocument()) {uri->
        if(uri!=null) activity.lifecycleScope.launch {
            busy=true
            try {
                val file=withContext(Dispatchers.IO) {copyAndValidate(uri)}
                pending=file
                if(Build.VERSION.SDK_INT>=26 && !activity.packageManager.canRequestPackageInstalls()) {
                    unknownSources.launch(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+activity.packageName)))
                } else install()
            } catch(e:kotlinx.coroutines.CancellationException) {throw e}
            catch(e:Exception) {pending=null;message=e.message ?: "فایل آپدیت معتبر نیست"}
            finally {busy=false}
        }
    }
    fun pick() {picker.launch(arrayOf("application/vnd.android.package-archive","application/octet-stream"))}
    @Suppress("DEPRECATION")
    private fun copyAndValidate(uri:Uri):File {
        val directory=File(activity.cacheDir,"updates").apply {mkdirs()}
        val file=File(directory,"launcher-update.apk")
        try {
            activity.contentResolver.openInputStream(uri).use {input->
                requireNotNull(input) {"فایل قابل خواندن نیست"}
                file.outputStream().use {output->
                    val buffer=ByteArray(8192);var total=0L
                    while(true) {val n=input.read(buffer);if(n<0)break;total+=n;require(total<=80L*1024*1024){"حجم APK بیش از ۸۰ مگابایت است"};output.write(buffer,0,n)}
                }
            }
            val flags=if(Build.VERSION.SDK_INT>=28)PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
            val pm=activity.packageManager
            val incoming=requireNotNull(pm.getPackageArchiveInfo(file.path,flags)){"این فایل APK قابل شناسایی نیست"}
            val current=pm.getPackageInfo(activity.packageName,flags)
            val incomingCode=if(Build.VERSION.SDK_INT>=28)incoming.longVersionCode else incoming.versionCode.toLong()
            val currentCode=if(Build.VERSION.SDK_INT>=28)current.longVersionCode else current.versionCode.toLong()
            fun certificates(info:android.content.pm.PackageInfo):Set<String> {
                val signatures=if(Build.VERSION.SDK_INT>=28)info.signingInfo?.apkContentsSigners else info.signatures
                return signatures.orEmpty().map {signature->
                    MessageDigest.getInstance("SHA-256").digest(signature.toByteArray()).joinToString(""){"%02x".format(it.toInt() and 255)}
                }.toSet()
            }
            requireCompatibleUpdate(AppIdentity(activity.packageName,currentCode,certificates(current)),
                AppIdentity(incoming.packageName,incomingCode,certificates(incoming)))
            return file
        } catch(e:Exception) {file.delete();throw e}
    }
    private fun install() {
        val file=pending ?: return
        try {
            val uri=FileProvider.getUriForFile(activity,activity.packageName+".updates",file)
            activity.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
        } catch(_:RuntimeException) {message="نصب‌کنندهٔ اندروید در دسترس نیست"}
        pending=null
    }
}
