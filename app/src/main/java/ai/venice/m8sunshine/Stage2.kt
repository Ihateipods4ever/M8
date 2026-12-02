package ai.venice.m8sunshine

import android.content.Context
import java.io.File

object Stage2 {
    fun installStub(ctx: Context): Boolean {
        val lib = File(ctx.applicationInfo.nativeLibraryDir, "libshroot.so")
        if (!lib.exists()) return false
        val cmd = "mount -o rw,remount /system && " +
            "cp ${lib.absolutePath} /system/bin/shroot && " +
            "chown 0:0 /system/bin/shroot && " +
            "chmod 6755 /system/bin/shroot && " +
            "mount -o ro,remount /system"
        return Shell.su(cmd).first == 0
    }

    fun probe(): String {
        val r = Shell.su(
            "/system/bin/shroot -c 'cat /proc/self/attr/current; mount -o rw,remount /system && echo RW_OK'"
        )
        return r.second.trim().ifEmpty { "no output (exit ${r.first})" }
    }
}
