package com.superreader.app.data

import android.content.Context

/** 只在本机保存“FeliCa IDm → 用户补录的八达通卡面号码”的映射，不上传。 */
class OctopusNumberStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("octopus_card_numbers", Context.MODE_PRIVATE)

    fun get(idm: String): String? =
        prefs.getString(idm.trim().uppercase(), null)?.takeIf { it.isNotBlank() }

    fun save(idm: String, number: String) {
        prefs.edit().putString(idm.trim().uppercase(), number).apply()
    }
}
