package com.ep11.xxx.plugin.core

import com.ep11.xxx.Byte as Ep11Byte
import com.ep11.xxx.Generator

data class FogConfig(
    val fog: Ep11Byte,
    val keyBytes: ByteArray,
    val legacy: Boolean,
    val keyLiteral: String?,
    val algorithmId: String,
    val minLength: Int,
    val maxUtf8Bytes: Int,
    val bytesMode: Boolean,
    val packedMode: Boolean,
    val perStringSeed: Boolean,
    val polymorphicDispatch: Boolean,
    val buildSalt: Long,
    val keyGenerator: Generator?,
    val mappingWriter: MappingWriter?
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is FogConfig) return false
        return legacy == other.legacy &&
                keyLiteral == other.keyLiteral &&
                algorithmId == other.algorithmId &&
                minLength == other.minLength &&
                maxUtf8Bytes == other.maxUtf8Bytes &&
                bytesMode == other.bytesMode &&
                packedMode == other.packedMode &&
                perStringSeed == other.perStringSeed &&
                polymorphicDispatch == other.polymorphicDispatch &&
                buildSalt == other.buildSalt &&
                keyBytes.contentEquals(other.keyBytes) &&
                fog === other.fog &&
                keyGenerator === other.keyGenerator &&
                mappingWriter === other.mappingWriter
    }

    override fun hashCode(): Int {
        var result = fog.hashCode()
        result = 31 * result + keyBytes.contentHashCode()
        result = 31 * result + legacy.hashCode()
        result = 31 * result + (keyLiteral?.hashCode() ?: 0)
        result = 31 * result + algorithmId.hashCode()
        result = 31 * result + minLength
        result = 31 * result + maxUtf8Bytes
        result = 31 * result + bytesMode.hashCode()
        result = 31 * result + packedMode.hashCode()
        result = 31 * result + perStringSeed.hashCode()
        result = 31 * result + polymorphicDispatch.hashCode()
        result = 31 * result + buildSalt.hashCode()
        result = 31 * result + (keyGenerator?.hashCode() ?: 0)
        result = 31 * result + (mappingWriter?.hashCode() ?: 0)
        return result
    }
}