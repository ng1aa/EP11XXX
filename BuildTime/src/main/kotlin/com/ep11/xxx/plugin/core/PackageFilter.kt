package com.ep11.xxx.plugin.core

object PackageFilter {

    val RUNTIME_CLASSES: Set<String> = setOf(
        "com.ep11.xxx.Runtime",
        "com.ep11.xxx.Encryption",
        "com.ep11.xxx.Byte",
        "com.ep11.xxx.Generator",
        "com.ep11.xxx.Random"
    )

    fun shouldInstrument(
        className: String,
        fogPackages: List<String>,
        excludePackages: List<String>
    ): Boolean {
        if (className in RUNTIME_CLASSES) return false
        if (excludePackages.isNotEmpty() && excludePackages.any { className.startsWith(it) }) return false
        if (fogPackages.isNotEmpty() && fogPackages.none { className.startsWith(it) }) return false
        return true
    }
}