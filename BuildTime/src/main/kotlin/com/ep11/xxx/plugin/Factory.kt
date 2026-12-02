package com.ep11.xxx.plugin

import com.android.build.api.instrumentation.AsmClassVisitorFactory
import com.android.build.api.instrumentation.ClassContext
import com.android.build.api.instrumentation.ClassData
import com.ep11.xxx.plugin.core.CoreClassVisitor
import com.ep11.xxx.plugin.core.FogConfig
import com.ep11.xxx.plugin.core.FogConfigResolver
import com.ep11.xxx.plugin.core.MappingWriter
import com.ep11.xxx.plugin.core.PackageFilter
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import org.objectweb.asm.ClassVisitor

abstract class Factory : AsmClassVisitorFactory<Params> {

    override fun createClassVisitor(
        classContext: ClassContext,
        nextClassVisitor: ClassVisitor
    ): ClassVisitor {
        val api = instrumentationContext.apiVersion.get()
        return CoreClassVisitor(api, nextClassVisitor, resolveConfig())
    }

    private fun resolveConfig(): FogConfig {
        val p = parameters.get()
        val algorithm = p.algorithm.get()
        val key = p.key.get()
        val minLength = p.minLength.get()
        val bytesMode = p.bytesMode.get()
        val packedMode = p.packedMode.get()
        val perStringSeed = p.perStringSeed.get()
        val polymorphicDispatch = p.polymorphicDispatch.get()
        val buildSalt = p.buildSalt.get()
        val randomKeyPerString = p.randomKeyPerString.get()
        val randomKeyLength = p.randomKeyLength.get()
        val mappingPath = p.mappingFilePath.getOrElse("")

        val cacheKey = buildString {
            append(algorithm).append('|')
            append(key).append('|')
            append(minLength).append('|')
            append(bytesMode).append('|')
            append(packedMode).append('|')
            append(perStringSeed).append('|')
            append(polymorphicDispatch).append('|')
            append(buildSalt).append('|')
            append(randomKeyPerString).append('|')
            append(randomKeyLength).append('|')
            append(mappingPath)
        }

        return CONFIG_CACHE.getOrPut(cacheKey) {
            val mappingWriter = if (mappingPath.isNotEmpty()) {
                MAPPING_WRITERS.getOrPut(mappingPath) { MappingWriter(File(mappingPath)) }
            } else {
                null
            }
            FogConfigResolver.resolve(
                algorithm = algorithm,
                key = key,
                minLength = minLength,
                bytesMode = bytesMode,
                packedMode = packedMode,
                perStringSeed = perStringSeed,
                polymorphicDispatch = polymorphicDispatch,
                buildSalt = buildSalt,
                randomKeyPerString = randomKeyPerString,
                randomKeyLength = randomKeyLength,
                mappingWriter = mappingWriter,
                classLoader = javaClass.classLoader
            )
        }
    }

    override fun isInstrumentable(classData: ClassData): Boolean {
        val p = parameters.get()
        return PackageFilter.shouldInstrument(
            className = classData.className,
            fogPackages = p.fogPackages.get(),
            excludePackages = p.excludePackages.get()
        )
    }

    companion object {
        private val CONFIG_CACHE = ConcurrentHashMap<String, FogConfig>()
        private val MAPPING_WRITERS = ConcurrentHashMap<String, MappingWriter>()
    }
}