package com.ep11.xxx.plugin

import com.android.build.api.instrumentation.FramesComputationMode
import com.android.build.api.instrumentation.InstrumentationScope
import com.android.build.api.variant.AndroidComponentsExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import com.android.build.api.variant.LibraryAndroidComponentsExtension
import com.android.build.api.variant.Variant
import com.ep11.xxx.plugin.core.FogConfigResolver
import java.security.SecureRandom
import org.gradle.api.Plugin
import org.gradle.api.Project

class BuildTime : Plugin<Project> {

    override fun apply(project: Project) {
        val ext = project.extensions.create("ep11xxx", Extension::class.java)
        ext.enabled.convention(true)
        ext.algorithm.convention(FogConfigResolver.DEFAULT_ALGORITHM)
        ext.key.convention(FogConfigResolver.DEFAULT_KEY_SENTINEL)
        ext.minLength.convention(1)
        ext.bytesMode.convention(true)
        ext.packedMode.convention(true)
        ext.perStringSeed.convention(true)
        ext.polymorphicDispatch.convention(true)
        ext.buildSalt.convention(project.provider { SecureRandom().nextLong() })
        ext.randomKeyPerString.convention(false)
        ext.randomKeyLength.convention(16)
        ext.mappingEnabled.convention(false)

        val cliEnabled = project.findProperty("ep11.xxx.enabled")
            ?.toString()
            ?.lowercase()
            ?.toBooleanStrictOrNull()
            ?: true

        project.plugins.withId("com.android.application") {
            val components = project.extensions
                .getByType(ApplicationAndroidComponentsExtension::class.java)
            register(project, components, ext, cliEnabled)
        }

        project.plugins.withId("com.android.library") {
            val components = project.extensions
                .getByType(LibraryAndroidComponentsExtension::class.java)
            register(project, components, ext, cliEnabled)
        }
    }

    private fun register(
        project: Project,
        components: AndroidComponentsExtension<*, *, *>,
        ext: Extension,
        cliEnabled: Boolean
    ) {
        components.onVariants(components.selector().withBuildType("release")) { variant ->
            registerTransform(project, variant, ext, cliEnabled)
        }
    }

    private fun registerTransform(
        project: Project,
        variant: Variant,
        ext: Extension,
        cliEnabled: Boolean
    ) {
        if (!cliEnabled || !ext.enabled.get()) {
            project.logger.lifecycle("[EP11] Variant ${variant.name} skipped (disabled via DSL or -Pep11.xxx.enabled=false)")
            return
        }

        validateConfig(project, ext)

        val mappingPath = if (ext.mappingEnabled.get()) {
            project.layout.buildDirectory
                .file("outputs/ep11xxx/mapping-${variant.name}.txt")
                .get().asFile.absolutePath
        } else {
            ""
        }

        variant.instrumentation.transformClassesWith(
            Factory::class.java,
            InstrumentationScope.PROJECT
        ) { params ->
            params.algorithm.set(ext.algorithm)
            params.key.set(ext.key)
            params.fogPackages.set(ext.fogPackages)
            params.excludePackages.set(ext.excludePackages)
            params.minLength.set(ext.minLength)
            params.bytesMode.set(ext.bytesMode)
            params.packedMode.set(ext.packedMode)
            params.perStringSeed.set(ext.perStringSeed)
            params.polymorphicDispatch.set(ext.polymorphicDispatch)
            params.buildSalt.set(ext.buildSalt)
            params.randomKeyPerString.set(ext.randomKeyPerString)
            params.randomKeyLength.set(ext.randomKeyLength)
            params.mappingFilePath.set(mappingPath)
        }

        variant.instrumentation.setAsmFramesComputationMode(
            FramesComputationMode.COMPUTE_FRAMES_FOR_INSTRUMENTED_CLASSES
        )

        project.logger.lifecycle(
            "[EP11] Variant ${variant.name} active: algorithm=${ext.algorithm.get()}, " +
                    "packed=${ext.packedMode.get()}, perStringSeed=${ext.perStringSeed.get()}, " +
                    "poly=${ext.polymorphicDispatch.get()}, minLength=${ext.minLength.get()}" +
                    if (mappingPath.isNotEmpty()) ", mapping=$mappingPath" else ""
        )
    }

    private fun validateConfig(project: Project, ext: Extension) {
        val minLength = ext.minLength.get()
        require(minLength >= 0) { "[EP11] minLength must not be negative, got=$minLength" }

        val algorithm = ext.algorithm.get()
        require(algorithm.isNotBlank()) { "[EP11] algorithm must not be blank" }

        val randomKeyLength = ext.randomKeyLength.get()
        require(randomKeyLength > 0) { "[EP11] randomKeyLength must be positive, got=$randomKeyLength" }

        val fog = ext.fogPackages.get().toSet()
        val exclude = ext.excludePackages.get().toSet()
        val overlap = fog.intersect(exclude)
        if (overlap.isNotEmpty()) {
            project.logger.warn(
                "[EP11] fogPackages and excludePackages overlap on $overlap; " +
                        "excludePackages takes precedence."
            )
        }

        if (ext.perStringSeed.get() && ext.randomKeyPerString.get()) {
            project.logger.warn(
                "[EP11] Both perStringSeed and randomKeyPerString are enabled; " +
                        "perStringSeed (64-bit register key) takes precedence."
            )
        }
    }
}