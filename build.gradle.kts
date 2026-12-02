val ep11xxxVersion: String = (findProperty("ep11xxxVersion") as String?) ?: "1.0.0"

allprojects {
    group = "com.github.ng1aa.EP11XXX"
    version = ep11xxxVersion
}