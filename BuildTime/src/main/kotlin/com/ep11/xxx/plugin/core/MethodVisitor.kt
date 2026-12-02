package com.ep11.xxx.plugin.core

import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.Opcodes
import org.objectweb.asm.Type
import org.objectweb.asm.tree.InsnList
import org.objectweb.asm.tree.InsnNode
import org.objectweb.asm.tree.InvokeDynamicInsnNode
import org.objectweb.asm.tree.LdcInsnNode
import org.objectweb.asm.tree.MethodInsnNode
import org.objectweb.asm.tree.MethodNode
import org.objectweb.asm.tree.TypeInsnNode
import org.objectweb.asm.tree.VarInsnNode

class StringFogMethodVisitor(
    api: Int,
    access: Int,
    name: String?,
    descriptor: String?,
    signature: String?,
    exceptions: Array<String?>?,
    private val nextVisitor: MethodVisitor?,
    private val emitter: FogInsnEmitter,
    private val className: String,
    private val prependInsns: InsnList? = null
) : MethodNode(api, access, name, descriptor, signature, exceptions) {

    private val methodName: String = name ?: "?"

    override fun visitEnd() {
        try {
            transformLdcConstants()
            transformStringConcatIndy()
            prependInsns?.let { if (it.size() > 0) instructions.insert(it) }
        } finally {
            nextVisitor?.let { accept(it) }
        }
    }

    private fun transformLdcConstants() {
        for (insn in instructions.toArray()) {
            if (insn is LdcInsnNode && insn.cst is String) {
                val value = insn.cst as String
                val encrypted = emitter.buildEncryptInsns(value, className, methodName) ?: continue
                instructions.insertBefore(insn, encrypted)
                instructions.remove(insn)
            }
        }
    }

    private fun transformStringConcatIndy() {
        for (insn in instructions.toArray()) {
            if (insn is InvokeDynamicInsnNode && isMakeConcatWithConstants(insn)) {
                val desugared = buildConcatDesugar(insn) ?: continue
                instructions.insertBefore(insn, desugared)
                instructions.remove(insn)
            }
        }
    }

    private fun isMakeConcatWithConstants(indy: InvokeDynamicInsnNode): Boolean {
        val bsm = indy.bsm ?: return false
        return bsm.owner == STRING_CONCAT_FACTORY && bsm.name == MAKE_CONCAT_WITH_CONSTANTS
    }

    private fun buildConcatDesugar(indy: InvokeDynamicInsnNode): InsnList? {
        val bsmArgs = indy.bsmArgs
        if (bsmArgs.isEmpty() || bsmArgs[0] !is String) return null
        val recipe = bsmArgs[0] as String
        val argTypes = Type.getArgumentTypes(indy.desc)

        val chunks = ArrayList<ConcatChunk>()
        val literal = StringBuilder()
        var argCursor = 0
        var constCursor = 1
        for (ch in recipe) {
            when (ch) {
                TAG_ARG -> {
                    flushLiteral(literal, chunks)
                    if (argCursor >= argTypes.size) return null
                    chunks.add(ConcatChunk.Arg(argCursor))
                    argCursor++
                }
                TAG_CONST -> {
                    if (constCursor >= bsmArgs.size) return null
                    val folded = foldConstantOrNull(bsmArgs[constCursor]) ?: return null
                    literal.append(folded)
                    constCursor++
                }
                else -> literal.append(ch)
            }
        }
        flushLiteral(literal, chunks)

        if (argCursor != argTypes.size) return null

        val hasEncryptable = chunks.any { it is ConcatChunk.Literal && emitter.qualifiesForFog(it.text) }
        if (!hasEncryptable) return null

        val base = maxLocals
        val slots = IntArray(argTypes.size)
        var slotCursor = base
        for (i in argTypes.indices) {
            slots[i] = slotCursor
            slotCursor += argTypes[i].size
        }
        if (slotCursor > maxLocals) maxLocals = slotCursor

        val out = InsnList()
        for (i in argTypes.indices.reversed()) {
            out.add(VarInsnNode(argTypes[i].getOpcode(Opcodes.ISTORE), slots[i]))
        }

        out.add(TypeInsnNode(Opcodes.NEW, STRING_BUILDER))
        out.add(InsnNode(Opcodes.DUP))
        out.add(MethodInsnNode(Opcodes.INVOKESPECIAL, STRING_BUILDER, "<init>", "()V", false))
        for (chunk in chunks) {
            when (chunk) {
                is ConcatChunk.Literal -> {
                    val enc = emitter.buildEncryptInsns(chunk.text, className, methodName)
                    if (enc != null) {
                        out.add(enc)
                    } else {
                        out.add(LdcInsnNode(chunk.text))
                    }
                    appendOfType(out, TYPE_STRING)
                }
                is ConcatChunk.Arg -> {
                    val t = argTypes[chunk.index]
                    out.add(VarInsnNode(t.getOpcode(Opcodes.ILOAD), slots[chunk.index]))
                    appendOfType(out, t)
                }
            }
        }
        out.add(MethodInsnNode(Opcodes.INVOKEVIRTUAL, STRING_BUILDER, "toString", "()Ljava/lang/String;", false))
        return out
    }

    private fun flushLiteral(literal: StringBuilder, chunks: MutableList<ConcatChunk>) {
        if (literal.isNotEmpty()) {
            chunks.add(ConcatChunk.Literal(literal.toString()))
            literal.setLength(0)
        }
    }

    private fun foldConstantOrNull(c: Any?): String? = when (c) {
        is String -> c
        is Int, is Long, is Float, is Double, is Boolean, is Char, is Short, is Byte -> c.toString()
        else -> null
    }

    private fun appendOfType(out: InsnList, t: Type) {
        val desc = when (t.sort) {
            Type.BOOLEAN -> "(Z)L$STRING_BUILDER;"
            Type.CHAR -> "(C)L$STRING_BUILDER;"
            Type.BYTE, Type.SHORT, Type.INT -> "(I)L$STRING_BUILDER;"
            Type.LONG -> "(J)L$STRING_BUILDER;"
            Type.FLOAT -> "(F)L$STRING_BUILDER;"
            Type.DOUBLE -> "(D)L$STRING_BUILDER;"
            else ->
                if (t.descriptor == "L$STRING_TYPE;") "(L$STRING_TYPE;)L$STRING_BUILDER;"
                else "(L$OBJECT_TYPE;)L$STRING_BUILDER;"
        }
        out.add(MethodInsnNode(Opcodes.INVOKEVIRTUAL, STRING_BUILDER, "append", desc, false))
    }

    private sealed class ConcatChunk {
        class Literal(val text: String) : ConcatChunk()
        class Arg(val index: Int) : ConcatChunk()
    }

    companion object {
        private const val STRING_CONCAT_FACTORY = "java/lang/invoke/StringConcatFactory"
        private const val MAKE_CONCAT_WITH_CONSTANTS = "makeConcatWithConstants"
        private const val STRING_BUILDER = "java/lang/StringBuilder"
        private const val STRING_TYPE = "java/lang/String"
        private const val OBJECT_TYPE = "java/lang/Object"

        private const val TAG_ARG = '\u0001'
        private const val TAG_CONST = '\u0002'

        private val TYPE_STRING: Type = Type.getObjectType(STRING_TYPE)
    }
}