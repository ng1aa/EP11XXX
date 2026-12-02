package com.ep11.xxx.plugin.core

import com.ep11.xxx.Byte as Ep11Byte
import com.ep11.xxx.Encryption
import com.ep11.xxx.Generator
import com.ep11.xxx.Random
import com.ep11.xxx.Runtime

object FogConfigResolver {

    const val DEFAULT_ALGORITHM: String = Runtime.ALGORITHM_DEFAULT
    const val DEFAULT_KEY_SENTINEL: String = "__EP11_DEFAULT_KEY__"

    private const val BUILTIN_CUSTOM_KEY: String = "ep11-custom-default-key"

    private const val MAX_UTF8_BASE64_MODE: Int = 45000
    private const val MAX_UTF8_BYTES_MODE: Int = 8000
    private const val MAX_UTF8_PACKED_MODE: Int = 32000

    fun resolve(
        algorithm: String,
        key: String,
        minLength: Int,
        bytesMode: Boolean,
        packedMode: Boolean,
        perStringSeed: Boolean,
        polymorphicDispatch: Boolean,
        buildSalt: Long,
        randomKeyPerString: Boolean,
        randomKeyLength: Int,
        mappingWriter: MappingWriter?,
        classLoader: ClassLoader
    ): FogConfig {
        require(minLength >= 0) { "[EP11] minLength must not be negative, got=$minLength" }

        val userSetKey = key != DEFAULT_KEY_SENTINEL && key.isNotEmpty()
        val maxUtf8 = when {
            packedMode -> MAX_UTF8_PACKED_MODE
            bytesMode -> MAX_UTF8_BYTES_MODE
            else -> MAX_UTF8_BASE64_MODE
        }

        val fog: Ep11Byte
        val algorithmId: String
        val builtinKey: String?
        when (algorithm) {
            Runtime.ALGORITHM_DEFAULT -> {
                fog = Encryption()
                algorithmId = Runtime.ALGORITHM_DEFAULT
                builtinKey = null
            }
            else -> {
                fog = loadCustom(algorithm, classLoader)
                algorithmId = algorithm
                builtinKey = BUILTIN_CUSTOM_KEY
            }
        }

        val useSeed = perStringSeed
        val useRandomStringKey = !useSeed && randomKeyPerString
        val keyGenerator: Generator? = if (useRandomStringKey) Random(randomKeyLength) else null

        val isDefaultAlgAndKey = algorithm == Runtime.ALGORITHM_DEFAULT && !userSetKey
        val legacy = isDefaultAlgAndKey && !useSeed && !useRandomStringKey

        val keyLiteral: String? = when {
            isDefaultAlgAndKey -> null
            useRandomStringKey -> null
            userSetKey -> key
            else -> builtinKey
        }

        val keyBytes: ByteArray = when {
            isDefaultAlgAndKey -> Runtime.defaultKey()
            useRandomStringKey -> ByteArray(0)
            else -> (keyLiteral ?: "").toByteArray(Charsets.UTF_8)
        }

        return FogConfig(
            fog = fog,
            keyBytes = keyBytes,
            legacy = legacy,
            keyLiteral = keyLiteral,
            algorithmId = algorithmId,
            minLength = minLength,
            maxUtf8Bytes = maxUtf8,
            bytesMode = bytesMode,
            packedMode = packedMode,
            perStringSeed = useSeed,
            polymorphicDispatch = polymorphicDispatch,
            buildSalt = buildSalt,
            keyGenerator = keyGenerator,
            mappingWriter = mappingWriter
        )
    }

    private fun loadCustom(fqcn: String, classLoader: ClassLoader): Ep11Byte {
        try {
            val clazz = Class.forName(fqcn, true, classLoader)
            val instance = clazz.getDeclaredConstructor().newInstance()
            return instance as? Ep11Byte
                ?: throw IllegalArgumentException("[EP11] algorithm=$fqcn must implement com.ep11.xxx.Byte")
        } catch (e: ClassNotFoundException) {
            throw IllegalArgumentException(
                "[EP11] Custom algorithm class $fqcn not found on buildscript classpath", e
            )
        } catch (e: ReflectiveOperationException) {
            throw IllegalArgumentException(
                "[EP11] Custom algorithm $fqcn requires a public no-arg constructor", e
            )
        }
    }
}