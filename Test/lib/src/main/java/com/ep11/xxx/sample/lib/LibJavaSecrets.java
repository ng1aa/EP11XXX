package com.ep11.xxx.sample.lib;

public final class LibJavaSecrets {

    public static final String LIB_CONST_KEY = "LIB_JAVA_CONST_SECRET_KEY_2026";

    private LibJavaSecrets() {
    }

    public static String libApiBaseUrl() {
        return "https://lib.ep11.io.vn/aar/java";
    }

    public static String libApiToken() {
        return "sk-LIB-JAVA-PLAINTEXT-aar-abcdef123456";
    }

    public static String libSecret() {
        return "Lib_AAR_Bảo_Mật_Java_Secret!";
    }

    public static String libDynamicTag(int code) {
        return "LibTag[" + code + "]_Protected";
    }
}