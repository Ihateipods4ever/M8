package ai.venice.m8sunshine

import java.io.RandomAccessFile
import java.util.zip.CRC32

data class Candidate(val off: Long, val score: Int, val reasons: List<String>)

object Secureflag {
    private const val TAIL = 0x2000
    private const val CONTEXT = 0x40

    fun dev() = Partitions.hboot()

    fun size(): Long = Native.nativeBlkSize(dev())

    fun read(off: Long, len: Int): ByteArray {
        RandomAccessFile(dev(), "r").use {
            it.seek(off)
            return ByteArray(len).also { b -> it.readFully(b) }
        }
    }

    fun tailStart(): Long = (size() - TAIL).coerceAtLeast(0)

    private fun u32(b: ByteArray, o: Int): Long =
        (b[o].toLong() and 0xFF) or ((b[o+1].toLong() and 0xFF) shl 8) or
        ((b[o+2].toLong() and 0xFF) shl 16) or ((b[o+3].toLong() and 0xFF) shl 24)

    private fun crc(b: ByteArray, from: Int, to: Int): Long {
        val c = CRC32(); c.update(b, from, to - from); return c.value
    }

    /** Rank every plausible secureflag byte in the partition tail. */
    fun candidates(): List<Candidate> {
        val start = tailStart()
        val buf = read(start, (size() - start).toInt())
        val out = ArrayList<Candidate>()

        for (i in 0 until buf.size) {
            val v = buf[i].toInt() and 0xFF
            if (v != 0x01 && v != 0x00) continue
            val abs = start + i
            var score = 0
            val why = ArrayList<String>()

            val left  = if (i > 0) buf[i-1].toInt() and 0xFF else -1
            val right = if (i + 1 < buf.size) buf[i+1].toInt() and 0xFF else -1
            if (left == 0 && right == 0) { score += 3; why += "isolated between zero bytes" }
            if (abs and 0xF == 0L)       { score += 2; why += "16-byte aligned" }
            if (abs >= size() - 0x1000)  { score += 2; why += "last 4K" }
            if (v == 0x01)               { score += 1; why += "reads S-ON (0x01)" }

            val pageStart = (abs and 0xFFF.inv()).toInt().let { it - start.toInt() }
            if (pageStart >= 0) {
                var w = 4
                while (w <= CONTEXT && i - w >= 0) {
                    val field = i - w
                    if (field >= pageStart && u32(buf, field) == crc(buf, pageStart, field)) {
                        score += 6; why += "CRC32 at -0x${Integer.toHexString(w)} validates page"
                        break
                    }
                    w += 4
                }
            }
            if (score >= 3) out += Candidate(abs, score, why)
        }
        return out.sortedByDescending { it.score }.take(12)
    }

    fun trial(off: Long): Int? {
        val orig = read(off, 1)[0].toInt() and 0xFF
        Journal.begin(dev(), off, orig)
        val rb = Native.nativeBlkWrite(dev(), off, 0x00)
        if (rb != 0x00) { Journal.finish("writeback-mismatch"); return null }
        return rb
    }

    fun confirm() = Journal.finish("confirmed")

    fun revert(): Boolean {
        val p = Journal.pending() ?: return false
        val ok = Native.nativeBlkWrite(p.first, p.second, p.third) == p.third
        Journal.finish("reverted")
        return ok
    }

    fun current(): Int? = runCatching { read(size() - 0x1000, 0x1000) }.getOrNull()?.let { null }
}
