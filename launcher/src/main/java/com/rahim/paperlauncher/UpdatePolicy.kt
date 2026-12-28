package com.rahim.paperlauncher

internal data class AppIdentity(val packageName:String,val version:Long,val certificates:Set<String>)
/** Fixed-key update policy; Android's installer performs the final APK signature verification. */
internal fun requireCompatibleUpdate(current:AppIdentity,incoming:AppIdentity) {
    require(incoming.packageName==current.packageName){"این APK متعلق به Paper Launcher نیست"}
    require(incoming.version>current.version){"نسخهٔ انتخاب‌شده جدیدتر از نسخهٔ نصب‌شده نیست"}
    require(current.certificates.isNotEmpty() && incoming.certificates==current.certificates){
        "امضای این APK با نسخهٔ نصب‌شده متفاوت است. آپدیت بدون حذف نیازمند همان کلید امضاست؛ نصب متوقف شد."
    }
}
