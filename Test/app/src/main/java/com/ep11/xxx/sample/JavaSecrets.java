package com.ep11.xxx.sample;

public final class JavaSecrets {

    // 1. Trường hằng số ConstantValue (gỡ hằng gốc và chuyển khởi tạo vào <clinit>)
    public static final String CONST_API_HOST = "https://const.ep11.io.vn/v1/java";

    private JavaSecrets() {
    }

    // 2. Hằng chuỗi LDC trong thân phương thức
    public static String apiBaseUrl() {
        return "https://api.ep11.io.vn/v1/java";
    }

    public static String apiToken() {
        return "sk-JAVA-PLAINTEXT-1234567890abcdef";
    }

    // 3. Chuỗi đa byte UTF-8
    public static String dbPassword() {
        return "Java_Siêu_Bảo_Mật_DB_Pass_2026!";
    }

    // 4. Nối chuỗi động invokedynamic (makeConcatWithConstants)
    public static String buildAuthHeader(String userId) {
        return "Bearer_EP11_" + userId + "_TailSecret";
    }
}