val stringfogVersion: String = (findProperty("stringfogVersion") as String?) ?: "1.0.0"

allprojects {
    group = "com.github.ng1aa.EP11XXX"
    version = stringfogVersion
}