plugins {
    `kotlin-dsl`
    `maven-publish`
}

dependencies {
    implementation(project(":RunTime"))

    compileOnly("com.android.tools.build:gradle-api:9.2.1")
    compileOnly("org.ow2.asm:asm:9.9")

    compileOnly("org.ow2.asm:asm-tree:9.9")

    testImplementation("org.ow2.asm:asm:9.9")
    testImplementation("org.ow2.asm:asm-tree:9.9")
    testImplementation("org.ow2.asm:asm-util:9.9")
    testImplementation(platform("org.junit:junit-bom:5.10.2"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}

gradlePlugin {
    plugins {
        register("RunTime") {
            id = "com.ep11.xxx"
            implementationClass = "com.ep11.xxx.plugin.BuildTime"
            displayName = "BuildTime"
            description = "Release 字符串字面量加密（AGP 9.x AsmClassVisitorFactory）：XOR/AES/可扩展算法 + 细粒度配置"
        }
    }
}
