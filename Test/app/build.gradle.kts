plugins {
    id("com.android.application") version "9.2.1"
    id("com.ep11.xxx") version "1.0.0"
}

android {
    namespace = "com.ep11.xxx.sample"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.ep11.xxx.sample"
        minSdk = 28
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("com.ep11.xxx:RunTime:1.0.0")
}

fun prop(name: String, default: String): String =
    project.findProperty(name)?.toString() ?: default

fun boolProp(name: String, default: Boolean): Boolean =
    project.findProperty(name)?.toString()?.toBooleanStrictOrNull() ?: default

ep11xxx {
    enabled.set(boolProp("ep11.enabled", true))
    algorithm.set(prop("ep11.algo", "ep11"))
    project.findProperty("ep11.key")?.toString()?.let { key.set(it) }
    minLength.set(prop("ep11.minLength", "1").toInt())
    packedMode.set(boolProp("ep11.packed", true))
    bytesMode.set(boolProp("ep11.bytes", true))
    perStringSeed.set(boolProp("ep11.seed", true))
    polymorphicDispatch.set(boolProp("ep11.poly", true))
    randomKeyPerString.set(boolProp("ep11.randomKey", false))
    mappingEnabled.set(boolProp("ep11.mapping", true))
}