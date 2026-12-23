package com.supercalc.app.core.engine

enum class NumberBase(val radix: Int, val label: String) {
    HEX(16, "HEX"),
    DEC(10, "DEC"),
    OCT(8, "OCT"),
    BIN(2, "BIN"),
}

enum class IntBitWidth(val bits: Int, val label: String) {
    BYTE(8, "8-bit"),
    WORD(16, "16-bit"),
    DWORD(32, "32-bit"),
    QWORD(64, "64-bit"),
}

object ProgrammerEngine {

    fun maskFor(width: IntBitWidth): Long = when (width) {
        IntBitWidth.BYTE -> 0xFFL
        IntBitWidth.WORD -> 0xFFFFL
        IntBitWidth.DWORD -> 0xFFFFFFFFL
        IntBitWidth.QWORD -> -1L
    }

    fun applyMask(value: Long, width: IntBitWidth): Long = value and maskFor(width)

    fun toSigned(value: Long, width: IntBitWidth): Long {
        val masked = applyMask(value, width)
        return when (width) {
            IntBitWidth.BYTE -> masked.toByte().toLong()
            IntBitWidth.WORD -> masked.toShort().toLong()
            IntBitWidth.DWORD -> masked.toInt().toLong()
            IntBitWidth.QWORD -> masked
        }
    }

    fun formatInBase(value: Long, base: NumberBase, width: IntBitWidth, signed: Boolean): String {
        val masked = applyMask(value, width)
        return when (base) {
            NumberBase.DEC -> if (signed) toSigned(masked, width).toString()
            else java.lang.Long.toUnsignedString(masked, 10)
            NumberBase.HEX -> java.lang.Long.toUnsignedString(masked, 16).uppercase()
            NumberBase.OCT -> java.lang.Long.toUnsignedString(masked, 8)
            NumberBase.BIN -> java.lang.Long.toUnsignedString(masked, 2)
                .padStart(width.bits.coerceAtMost(64), '0')
                .reversed().chunked(4).joinToString(" ").reversed()
        }
    }

    fun parseInBase(text: String, base: NumberBase, width: IntBitWidth): Long? {
        val clean = text.trim().replace(" ", "").replace("_", "")
        if (clean.isEmpty()) return 0L
        return try {
            val raw = if (clean.startsWith("-") && base == NumberBase.DEC) {
                clean.toLong(10)
            } else {
                java.lang.Long.parseUnsignedLong(clean, base.radix)
            }
            applyMask(raw, width)
        } catch (_: Throwable) {
            null
        }
    }

    fun toggleBit(value: Long, bitIndex: Int, width: IntBitWidth): Long {
        if (bitIndex < 0 || bitIndex >= width.bits) return value
        return applyMask(value xor (1L shl bitIndex), width)
    }

    fun bitwiseOp(a: Long, b: Long, op: String, width: IntBitWidth): Long {
        val ma = applyMask(a, width)
        val mb = applyMask(b, width)
        val raw = when (op) {
            "AND" -> ma and mb
            "OR" -> ma or mb
            "XOR" -> ma xor mb
            "NOT" -> ma.inv()
            "SHL" -> ma shl (mb.toInt().coerceIn(0, 63))
            "SHR" -> ma ushr (mb.toInt().coerceIn(0, 63))
            "ADD" -> ma + mb
            "SUB" -> ma - mb
            "MUL" -> ma * mb
            "DIV" -> if (mb != 0L) java.lang.Long.divideUnsigned(ma, mb) else ma
            else -> ma
        }
        return applyMask(raw, width)
    }
}
