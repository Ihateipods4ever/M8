package ai.venice.m8sunshine

import android.content.Context
import java.io.File
import java.util.Properties

/** Write-ahead record for every partition mutation. Reconcile on launch. */
object Journal {
    private lateinit var f: File

    fun init(ctx: Context) { f = File(ctx.filesDir, "journal.properties") }

    private fun load(): Properties = Properties().apply { if (f.exists()) f.inputStream().use { load(it) } }

    private fun save(p: Properties) { f.outputStream().use { p.store(it, null) } }

    fun begin(dev: String, off: Long, orig: Int) {
        val p = load()
        p["state"] = "trial"; p["dev"] = dev; p["off"] = off.toString(); p["orig"] = orig.toString()
        save(p)
    }

    fun finish(state: String) {
        val p = load(); p["state"] = state; save(p)
    }

    fun pending(): Triple<String, Long, Int>? {
        if (!f.exists()) return null
        val p = load()
        if (p.getProperty("state") != "trial") return null
        return Triple(p.getProperty("dev"), p.getProperty("off").toLong(), p.getProperty("orig").toInt())
    }

    fun clear() { f.delete() }
}
