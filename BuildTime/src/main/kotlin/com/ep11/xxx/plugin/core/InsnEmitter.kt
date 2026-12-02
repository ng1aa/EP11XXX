package com.ep11.xxx.plugin.core

import java.security.SecureRandom
import java.util.Base64
import org.objectweb.asm.Opcodes
import org.objectweb.asm.tree.InsnList
import org.objectweb.asm.tree.InsnNode
import org.objectweb.asm.tree.IntInsnNode
import org.objectweb.asm.tree.LdcInsnNode
import org.objectweb.asm.tree.MethodInsnNode

class FogInsnEmitter(private val config: FogConfig) {

    fun buildEncryptInsns(value: String, className: String, location: String): InsnList? {
        val utf8 = value.toByteArray(Charsets.UTF_8)
        if (!shouldFog(value, utf8.size)) return null

        val keyLiteral: String?
        val effectiveKeyBytes: ByteArray
        val effectiveSeed: Long

        if (config.perStringSeed) {
            val rawSeed = SECURE_RANDOM.nextLong()
            effectiveSeed = rawSeed xor config.buildSalt
            keyLiteral = config.keyLiteral
            effectiveKeyBytes = deriveSeedKey(config.keyBytes, effectiveSeed)
        } else {
            effectiveSeed = 0L
            val keyGen = config.keyGenerator
            if (keyGen != null) {
                val generated = keyGen.generateKey(value)
                keyLiteral = generated
                effectiveKeyBytes = generated.toByteArray(Charsets.UTF_8)
            } else {
                keyLiteral = config.keyLiteral
                effectiveKeyBytes = config.keyBytes
            }
        }

        val cipherBytes = config.fog.encrypt(utf8, effectiveKeyBytes)
        val cipherBase64 = Base64.getEncoder().encodeToString(cipherBytes)
        config.mappingWriter?.record(className, location, value, cipherBase64, config.algorithmId)

        val out = InsnList()
        when {
            config.packedMode -> {
                emitLongArrayLiteral(out, packToLongs(cipherBytes))
                emitCallTail(out, effectiveSeed, keyLiteral, DESC_1ARG_PACKED, DESC_2ARG_PACKED, DESC_3ARG_PACKED, DESC_4ARG_PACKED)
            }
            config.bytesMode -> {
                emitByteArrayLiteral(out, cipherBytes)
                emitCallTail(out, effectiveSeed, keyLiteral, DESC_1ARG_BYTES, DESC_2ARG_BYTES, DESC_3ARG_BYTES, DESC_4ARG_BYTES)
            }
            else -> {
                out.add(LdcInsnNode(cipherBase64))
                emitCallTail(out, effectiveSeed, keyLiteral, DESC_1ARG_STRING, DESC_2ARG_STRING, DESC_3ARG_STRING, DESC_4ARG_STRING)
            }
        }
        return out
    }

    private fun emitCallTail(
        out: InsnList,
        seed: Long,
        keyLiteral: String?,
        desc1Arg: String,
        desc2Arg: String,
        desc3Arg: String,
        desc4Arg: String
    ) {
        if (config.perStringSeed) {
            pushLong(out, seed)
            if (keyLiteral == null) {
                invokeRuntime(out, desc2Arg)
            } else {
                out.add(LdcInsnNode(keyLiteral))
                out.add(LdcInsnNode(config.algorithmId))
                invokeRuntime(out, desc4Arg)
            }
        } else {
            if (config.legacy) {
                invokeRuntime(out, desc1Arg)
            } else {
                out.add(LdcInsnNode(requireNotNull(keyLiteral) { "keyLiteral must not be null for 3-arg path" }))
                out.add(LdcInsnNode(config.algorithmId))
                invokeRuntime(out, desc3Arg)
            }
        }
    }

    fun qualifiesForFog(value: String): Boolean =
        shouldFog(value, value.toByteArray(Charsets.UTF_8).size)

    private fun invokeRuntime(out: InsnList, descriptor: String) {
        val methodName = if (config.polymorphicDispatch) {
            POLY_METHODS[SECURE_RANDOM.nextInt(POLY_METHODS.size)]
        } else {
            DEFAULT_METHOD
        }
        out.add(MethodInsnNode(Opcodes.INVOKESTATIC, RUNTIME_OWNER, methodName, descriptor, false))
    }

    private fun packToLongs(data: ByteArray): LongArray {
        val totalBytes = 4 + data.size
        val count = (totalBytes + 7) ushr 3
        val longs = LongArray(count)
        for (i in 0 until 4) {
            val b = (data.size ushr (i * 8)) and 0xFF
            longs[0] = longs[0] or (b.toLong() shl (i * 8))
        }
        for (i in data.indices) {
            val pos = 4 + i
            val idx = pos ushr 3
            val shift = (pos and 7) shl 3
            val b = data[i].toLong() and 0xFFL
            longs[idx] = longs[idx] or (b shl shift)
        }
        return longs
    }

    private fun emitLongArrayLiteral(out: InsnList, longs: LongArray) {
        pushInt(out, longs.size)
        out.add(IntInsnNode(Opcodes.NEWARRAY, Opcodes.T_LONG))
        for (i in longs.indices) {
            out.add(InsnNode(Opcodes.DUP))
            pushInt(out, i)
            pushLong(out, longs[i])
            out.add(InsnNode(Opcodes.LASTORE))
        }
    }

    private fun emitByteArrayLiteral(out: InsnList, bytes: ByteArray) {
        pushInt(out, bytes.size)
        out.add(IntInsnNode(Opcodes.NEWARRAY, Opcodes.T_BYTE))
        for (i in bytes.indices) {
            out.add(InsnNode(Opcodes.DUP))
            pushInt(out, i)
            pushInt(out, bytes[i].toInt())
            out.add(InsnNode(Opcodes.BASTORE))
        }
    }

    private fun pushInt(out: InsnList, v: Int) {
        when {
            v == -1 -> out.add(InsnNode(Opcodes.ICONST_M1))
            v in 0..5 -> out.add(InsnNode(Opcodes.ICONST_0 + v))
            v in Byte.MIN_VALUE.toInt()..Byte.MAX_VALUE.toInt() -> out.add(IntInsnNode(Opcodes.BIPUSH, v))
            v in Short.MIN_VALUE.toInt()..Short.MAX_VALUE.toInt() -> out.add(IntInsnNode(Opcodes.SIPUSH, v))
            else -> out.add(LdcInsnNode(v))
        }
    }

    private fun pushLong(out: InsnList, v: Long) {
        when (v) {
            0L -> out.add(InsnNode(Opcodes.LCONST_0))
            1L -> out.add(InsnNode(Opcodes.LCONST_1))
            else -> out.add(LdcInsnNode(v))
        }
    }

    private fun deriveSeedKey(baseKey: ByteArray, seed: Long): ByteArray {
        var h1 = seed xor -0x61c8864680b583ebL // 0x9E3779B97F4A7C15L
        var h2 = java.lang.Long.rotateLeft(seed, 31) xor -0x40a7b892e31b1a47L // 0xBF58476D1CE4E5B9L
        for (i in baseKey.indices) {
            val b = (baseKey[i].toLong() and 0xFFL) + -0x61c8864680b583ebL
            h1 = h1 xor (b + (h1 shl 6) + (h1 ushr 2))
            h2 = java.lang.Long.rotateLeft(h2 xor (b * -0x6b2fb644ecceee15L), 27) + h1 // 0x94D049BB133111EBL
        }
        h1 = mix64(h1)
        h2 = mix64(h2 xor h1)
        val out = ByteArray(16)
        for (i in 0 until 8) {
            out[i] = (h1 ushr (i * 8)).toByte()
            out[8 + i] = (h2 ushr (i * 8)).toByte()
        }
        return out
    }

    private fun mix64(z0: Long): Long {
        var z = z0
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31)
    }

    private fun shouldFog(value: String, utf8Size: Int): Boolean {
        if (value.isEmpty()) return false
        if (value.length < config.minLength) return false
        if (utf8Size > config.maxUtf8Bytes) return false
        return config.fog.shouldFog(value)
    }

    companion object {
        private val SECURE_RANDOM = SecureRandom()

        private const val RUNTIME_OWNER = "com/ep11/xxx/Runtime"
        private const val DEFAULT_METHOD = "decrypt"
        private val POLY_METHODS = arrayOf("decrypt", "decode", "resolve", "read", "fetch", "get")

        private const val DESC_1ARG_PACKED = "([J)Ljava/lang/String;"
        private const val DESC_2ARG_PACKED = "([JJ)Ljava/lang/String;"
        private const val DESC_3ARG_PACKED = "([JLjava/lang/String;Ljava/lang/String;)Ljava/lang/String;"
        private const val DESC_4ARG_PACKED = "([JJLjava/lang/String;Ljava/lang/String;)Ljava/lang/String;"

        private const val DESC_1ARG_BYTES = "([B)Ljava/lang/String;"
        private const val DESC_2ARG_BYTES = "([BJ)Ljava/lang/String;"
        private const val DESC_3ARG_BYTES = "([BLjava/lang/String;Ljava/lang/String;)Ljava/lang/String;"
        private const val DESC_4ARG_BYTES = "([BJLjava/lang/String;Ljava/lang/String;)Ljava/lang/String;"

        private const val DESC_1ARG_STRING = "(Ljava/lang/String;)Ljava/lang/String;"
        private const val DESC_2ARG_STRING = "(Ljava/lang/String;J)Ljava/lang/String;"
        private const val DESC_3ARG_STRING = "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;"
        private const val DESC_4ARG_STRING = "(Ljava/lang/String;JLjava/lang/String;Ljava/lang/String;)Ljava/lang/String;"
    }
}