package ai.venice.m8sunshine

import android.content.Context
import java.io.File

object Verify {
    fun report(ctx: Context): String {
        val sb = StringBuilder()
        val dev = Partitions.hboot()
        val flag = runCatching { Secureflag.read(Native.nativeBlkSize(dev) - 0x1000, 0x1000) }.getOrNull()

        sb.appendLine("uid            ${android.os.Process.myUid()} ${if (android.os.Process.myUid() == 0) "OK" else "FAIL"}")
        sb.appendLine("enforce        ${runCatching { File("/sys/fs/selinux/enforce").readText().trim() }.getOrDefault("?")}")
        sb.appendLine("shroot         ${File("/system/bin/shroot").let { if (it.exists()) "present" else "missing" }}")
        sb.appendLine("shroot probe   ${Stage2.probe().lines().joinToString(" / ")}")
        sb.appendLine("hboot size     ${Native.nativeBlkSize(dev)}")
        sb.appendLine("hboot backup   ${if (File(ctx.filesDir, "hboot.sha").exists()) "recorded" else "NONE"}")

        val pending = Journal.pending()
        sb.appendLine("journal        ${pending?.let { "TRIAL at 0x${java.lang.Long.toHexString(it.second)}" } ?: "clean"}")

        if (flag != null) {
            val ones = flag.count { it.toInt() == 1 }
            val zeros = flag.count { it.toInt() == 0 }
            sb.appendLine("tail 0x01/0x00 $ones / $zeros")
        }
        sb.appendLine()
        sb.appendLine("After reboot: fastboot getvar all | grep -E 'secure|unlocked'")
        sb.appendLine("  secure: no   unlocked: yes   <- both required before flashing")
        return sb.toString()
    }
}
