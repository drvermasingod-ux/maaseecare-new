package com.example.core

import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLang(
    val code: String,
    val shortLabel: String,
    val ttsTag: String,
    val nativeName: String
) {
    EN("en", "EN", "en-IN", "English"),
    HI("hi", "हिंदी", "hi-IN", "हिंदी"),
    HINGLISH("hinglish", "Hinglish", "en-IN", "Hinglish"),
    MR("mr", "मराठी", "mr-IN", "मराठी"),
    BN("bn", "বাংলা", "bn-IN", "বাংলা"),
    TA("ta", "தமிழ்", "ta-IN", "தமிழ்");

    companion object {
        fun fromCode(code: String?): AppLang {
            val clean = code?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull { it.code == clean } ?: EN
        }
    }
}

val LocalAppLang = staticCompositionLocalOf { AppLang.EN }

fun tr(
    lang: AppLang,
    en: String,
    hi: String,
    hinglish: String = "",
    mr: String = "",
    bn: String = "",
    ta: String = ""
): String = when (lang) {
    AppLang.EN -> en
    AppLang.HI -> hi
    AppLang.HINGLISH -> hinglish.ifBlank { en }
    AppLang.MR -> mr.ifBlank { hi }
    AppLang.BN -> bn.ifBlank { en }
    AppLang.TA -> ta.ifBlank { en }
}
