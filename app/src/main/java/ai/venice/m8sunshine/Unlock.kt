package ai.venice.m8sunshine

import android.content.Context
import java.io.File
import java.security.MessageDigest

object Unlock {
    private fun sha(f: File): String =
        MessageDigest.getInstance("SHA-256").digest(f.readBytes())
            .joinToString("") { "%02x".format(it) }

    fun backupHboot(ctx: Context): Boolean {
        val dev = Partitions.hboot()
        val sz = Native.nativeBlkSize(dev)
        if (sz <= 0) return false
        val out = File(ctx.getExternalFilesDir(null), "hboot_backup.img")
        java.io.RandomAccessFile(dev, "r").use { raf ->
            out.outputStream().use { os ->
                val buf = ByteArray(1 shl 16)
                var left = sz
                while (left > 0) {
                    val n = raf.read(buf, 0, minOf(buf.size.toLong(), left.toLong()).toInt())
                    if (n <= 0) break
                    os.write(buf, 0, n); left -= n
                }
            }
        }
        File(ctx.filesDir, "hboot.sha").writeText("$sz ${sha(out)}")
        return out.length() == sz
    }

    fun restoreHboot(ctx: Context): Boolean {
        val meta = File(ctx.filesDir, "hboot.sha")
        if (!meta.exists()) return false
        val (sz, digest) = meta.readText().split(" ").let { it[0].toLong() to it[1] }
        val img = File(ctx.getExternalFilesDir(null), "hboot_backup.img")
        if (img.length() != sz || sha(img) != digest) return false
        return Shell.su("dd if=${img.absolutePath} of=${Partitions.hboot()} bs=4096").first == 0
    }

    fun flashHboot(ctx: Context): Boolean {
        val dev = Partitions.hboot()
        val psz = Native.nativeBlkSize(dev)
        val tmp = File(ctx.cacheDir, "hboot.img")
        ctx.assets.open("hboot_3.19_unlocked.img").use { i ->
            tmp.outputStream().use { o -> i.copyTo(o) }
        }
        if (tmp.length() != psz) return false
        Shell.su("dd if=${tmp.absolutePath} of=$dev bs=4096").let { if (it.first != 0) return false }
        return Native.nativeBlkSize(dev) == psz
    }

    fun superCid(): Boolean {
        val dev = Partitions.cid()
        val orig = java.io.RandomAccessFile(dev, "r").use { b -> ByteArray(8).also { it2 -> b.readFully(it2) } }
        Journal.begin(dev, 0, orig[0].toInt())
        File("/data/local/tmp/cid.orig").writeBytes(orig)
        java.io.RandomAccessFile(dev, "rw").use { it.seek(0); it.write("11111111".toByteArray()) }
        return java.io.RandomAccessFile(dev, "r").use { b ->
            ByteArray(8).also { b.readFully(it) }.decodeToString() == "11111111"
        }
    }
}
