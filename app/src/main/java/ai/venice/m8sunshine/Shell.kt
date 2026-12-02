package ai.venice.m8sunshine

import java.io.BufferedReader
import java.io.InputStreamReader

object Shell {
    fun su(cmd: String): Pair<Int, String> {
        return try {
            val proc = ProcessBuilder("su", "-c", cmd)
                .redirectErrorStream(true)
                .start()
            val out = BufferedReader(InputStreamReader(proc.inputStream)).use { it.readText() }
            val code = proc.waitFor()
            code to out
        } catch (e: Exception) {
            -1 to (e.message ?: "su failed")
        }
    }
}
