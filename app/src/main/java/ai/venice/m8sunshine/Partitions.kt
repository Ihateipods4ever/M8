package ai.venice.m8sunshine

import java.io.File

object Partitions {
    private fun resolveByName(name: String): String {
        val candidates = listOf(
            "/dev/block/platform/msm_sdcc.1/by-name/$name",
            "/dev/block/bootdevice/by-name/$name"
        )
        return candidates.firstOrNull { File(it).exists() } ?: candidates.first()
    }

    fun hboot(): String = resolveByName("aboot")
    fun cid(): String = resolveByName("extra")
}
