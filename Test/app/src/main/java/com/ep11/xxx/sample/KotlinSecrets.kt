package com.ep11.xxx.sample

object KotlinSecrets {

    // 1. Hằng biên dịch const val (gỡ ConstantValue và chuyển vào <clinit>)
    const val CONST_ENDPOINT = "https://const.ep11.io.vn/v1/kotlin"

    // 2. Hằng chuỗi LDC trong thân hàm
    fun apiBaseUrl(): String = "https://api.ep11.io.vn/v1/kotlin"

    fun apiToken(): String = "sk-KOTLIN-PLAINTEXT-abcdef0123456789"

    // 3. Chuỗi đa byte UTF-8
    fun welcome(): String = "Kotlin_Chuỗi_Bảo_Mật_EP11_2026"

    // 4. String template (invokedynamic makeConcatWithConstants)
    fun formatSession(token: String): String = "SessionPrefix_${token}_SessionSuffix"
}