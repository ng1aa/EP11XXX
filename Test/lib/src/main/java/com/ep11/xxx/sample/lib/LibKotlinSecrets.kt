package com.ep11.xxx.sample.lib

object LibKotlinSecrets {

    const val LIB_CONST_TOKEN = "LIB_KOTLIN_CONST_SECRET_TOKEN_2026"

    fun libApiBaseUrl(): String = "https://lib.ep11.io.vn/aar/kotlin"

    fun libApiToken(): String = "sk-LIB-KOTLIN-PLAINTEXT-aar-987654321fedcba"

    fun libWelcome(): String = "Lib_AAR_Chuỗi_Bảo_Mật_Kotlin"

    fun libDynamicPath(segment: String): String = "/secure/$segment/endpoint"
}