package com.example.util

/**
 * Compact pure-Kotlin QR Code encoder (Version 3-L, 29x29 modules, byte mode up to 53 bytes).
 * Produces standard ISO/IEC 18004 scannable QR matrices with Reed-Solomon ECC and zero dependencies.
 */
object QrCodeGenerator {
    private const val SIZE = 29
    private const val DATA_CODEWORDS = 55
    private const val ECC_CODEWORDS = 15
    private const val TOTAL_CODEWORDS = DATA_CODEWORDS + ECC_CODEWORDS

    // Precomputed GF(256) tables with primitive polynomial 0x11D
    private val expTable = IntArray(512).also { exp ->
        var x = 1
        for (i in 0 until 255) {
            exp[i] = x
            x = x shl 1
            if (x >= 256) x = x xor 0x11D
        }
        for (i in 255 until 512) {
            exp[i] = exp[i - 255]
        }
    }

    private val logTable = IntArray(256).also { log ->
        for (i in 0 until 255) {
            log[expTable[i]] = i
        }
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return expTable[logTable[a] + logTable[b]]
    }

    private fun computeGeneratorPoly(degree: Int): IntArray {
        var g = intArrayOf(1)
        for (i in 0 until degree) {
            val next = IntArray(g.size + 1)
            val root = expTable[i]
            for (j in g.indices) {
                next[j] = next[j] xor g[j]
                next[j + 1] = next[j + 1] xor gfMul(g[j], root)
            }
            g = next
        }
        return g
    }

    private fun computeEcc(data: ByteArray, eccLen: Int): ByteArray {
        val gen = computeGeneratorPoly(eccLen)
        val rem = IntArray(eccLen)
        for (b in data) {
            val factor = (b.toInt() and 0xFF) xor rem[0]
            System.arraycopy(rem, 1, rem, 0, eccLen - 1)
            rem[eccLen - 1] = 0
            for (j in 0 until eccLen) {
                rem[j] = rem[j] xor gfMul(gen[j + 1], factor)
            }
        }
        return ByteArray(eccLen) { rem[it].toByte() }
    }

    fun encode(content: String): Array<BooleanArray> {
        val rawBytes = content.toByteArray(Charsets.UTF_8)
        val payload = if (rawBytes.size > 53) rawBytes.copyOf(53) else rawBytes

        val bits = ArrayList<Boolean>(DATA_CODEWORDS * 8)
        fun appendBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) {
                bits.add(((value shr i) and 1) == 1)
            }
        }

        // Byte mode indicator (0100) + 8-bit length
        appendBits(0b0100, 4)
        appendBits(payload.size, 8)
        for (b in payload) appendBits(b.toInt() and 0xFF, 8)

        // Terminator up to 4 bits
        val maxDataBits = DATA_CODEWORDS * 8
        val terminator = minOf(4, maxDataBits - bits.size)
        repeat(terminator) { bits.add(false) }

        // Pad to byte boundary
        while (bits.size % 8 != 0) bits.add(false)

        // Convert to codewords and pad with 0xEC / 0x11
        val dataCw = ByteArray(DATA_CODEWORDS)
        var idx = 0
        var i = 0
        while (i < bits.size && idx < DATA_CODEWORDS) {
            var v = 0
            for (k in 0 until 8) {
                v = (v shl 1) or (if (bits[i + k]) 1 else 0)
            }
            dataCw[idx++] = v.toByte()
            i += 8
        }
        val padBytes = byteArrayOf(0xEC.toByte(), 0x11.toByte())
        var p = 0
        while (idx < DATA_CODEWORDS) {
            dataCw[idx++] = padBytes[p % 2]
            p++
        }

        val eccCw = computeEcc(dataCw, ECC_CODEWORDS)
        val allCw = ByteArray(TOTAL_CODEWORDS)
        System.arraycopy(dataCw, 0, allCw, 0, DATA_CODEWORDS)
        System.arraycopy(eccCw, 0, allCw, DATA_CODEWORDS, ECC_CODEWORDS)

        val modules = Array(SIZE) { BooleanArray(SIZE) }
        val isFunction = Array(SIZE) { BooleanArray(SIZE) }

        fun setFunc(r: Int, c: Int, dark: Boolean) {
            modules[r][c] = dark
            isFunction[r][c] = true
        }

        // Finder patterns + separators
        fun drawFinder(top: Int, left: Int) {
            for (r in -1..7) {
                for (c in -1..7) {
                    val rr = top + r
                    val cc = left + c
                    if (rr !in 0 until SIZE || cc !in 0 until SIZE) continue
                    val dark = r in 0..6 && c in 0..6 && (
                        r == 0 || r == 6 || c == 0 || c == 6 || (r in 2..4 && c in 2..4)
                        )
                    setFunc(rr, cc, dark)
                }
            }
        }
        drawFinder(0, 0)
        drawFinder(0, SIZE - 7)
        drawFinder(SIZE - 7, 0)

        // Timing patterns
        for (k in 8 until SIZE - 8) {
            val dark = (k % 2) == 0
            if (!isFunction[6][k]) setFunc(6, k, dark)
            if (!isFunction[k][6]) setFunc(k, 6, dark)
        }

        // Alignment pattern for Version 3 at (22, 22)
        for (r in -2..2) {
            for (c in -2..2) {
                val dark = maxOf(kotlin.math.abs(r), kotlin.math.abs(c)) != 1
                setFunc(22 + r, 22 + c, dark)
            }
        }

        // Dark module
        setFunc(4 * 3 + 9, 8, true)

        // Reserve format info bits (ECL L = 01, Mask 0 = 000 -> BCH 0x77C4)
        val formatBits = 0x77C4
        for (k in 0 until 6) setFunc(k, 8, ((formatBits shr k) and 1) == 1)
        setFunc(7, 8, ((formatBits shr 6) and 1) == 1)
        setFunc(8, 8, ((formatBits shr 7) and 1) == 1)
        setFunc(8, 7, ((formatBits shr 8) and 1) == 1)
        for (k in 9 until 15) setFunc(8, 14 - k, ((formatBits shr k) and 1) == 1)

        for (k in 0 until 8) setFunc(8, SIZE - 1 - k, ((formatBits shr k) and 1) == 1)
        for (k in 8 until 15) setFunc(SIZE - 15 + k, 8, ((formatBits shr k) and 1) == 1)

        // Place data + ECC bits using zig-zag order and mask 0: (r + c) % 2 == 0
        var bitIndex = 0
        val totalBits = allCw.size * 8
        var rightCol = SIZE - 1
        while (rightCol >= 1) {
            if (rightCol == 6) rightCol = 5
            for (vert in 0 until SIZE) {
                for (j in 0 until 2) {
                    val col = rightCol - j
                    val upward = ((rightCol + 1) and 2) == 0
                    val row = if (upward) SIZE - 1 - vert else vert
                    if (!isFunction[row][col]) {
                        val rawBit = if (bitIndex < totalBits) {
                            val cw = allCw[bitIndex ushr 3].toInt() and 0xFF
                            ((cw shr (7 - (bitIndex and 7))) and 1) == 1
                        } else {
                            false
                        }
                        val masked = if (((row + col) and 1) == 0) !rawBit else rawBit
                        modules[row][col] = masked
                        bitIndex++
                    }
                }
            }
            rightCol -= 2
        }

        return modules
    }
}
