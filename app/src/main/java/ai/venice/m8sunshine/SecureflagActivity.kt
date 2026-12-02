package ai.venice.m8sunshine

import android.app.Activity
import android.os.Bundle
import android.widget.*

class SecureflagActivity : Activity() {
    private lateinit var list: LinearLayout
    private lateinit var hex: TextView
    private lateinit var status: TextView
    private var picked: Long? = null

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        setContentView(R.layout.activity_flag)
        Journal.init(this)
        list = findViewById(R.id.list)
        hex = findViewById(R.id.hex)
        status = findViewById(R.id.status)

        findViewById<Button>(R.id.backup).setOnClickListener { backup() }
        findViewById<Button>(R.id.scan).setOnClickListener { scan() }
        findViewById<Button>(R.id.trial).setOnClickListener { trial() }
        findViewById<Button>(R.id.confirm).setOnClickListener { status.text = "confirmed: ${Secureflag.confirm()}" }
        findViewById<Button>(R.id.revert).setOnClickListener { status.text = "reverted: ${Secureflag.revert()}" }

        Journal.pending()?.let {
            status.text = "pending trial at 0x${java.lang.Long.toHexString(it.second)} — confirm or revert"
        }
    }

    private fun backup() {
        val r = Unlock.backupHboot(this)
        status.text = if (r) "hboot backup written, sha recorded" else "backup FAILED"
    }

    private fun scan() {
        list.removeAllViews()
        val cs = Secureflag.candidates()
        if (cs.isEmpty()) { status.text = "no candidates — widen TAIL or back up and inspect manually"; return }
        for (c in cs) {
            val tv = TextView(this)
            tv.textSize = 12f
            tv.typeface = android.graphics.Typeface.MONOSPACE
            tv.text = "0x%x  score %d\n  %s".format(c.off, c.score, c.reasons.joinToString("; "))
            tv.setOnClickListener {
                picked = c.off
                status.text = "picked 0x${java.lang.Long.toHexString(c.off)}"
                show(c.off)
            }
            list.addView(tv)
        }
        status.text = "${cs.size} candidates"
    }

    private fun show(off: Long) {
        val from = (off - 0x20).coerceAtLeast(0)
        val b = Secureflag.read(from, 0x40)
        val sb = StringBuilder()
        for (i in b.indices step 16) {
            sb.append("%08x  ".format(from + i))
            for (j in 0 until 16) sb.append("%02x ".format(b[i + j]))
            sb.append('\n')
        }
        hex.text = sb
    }

    private fun trial() {
        val o = picked ?: run { status.text = "pick a candidate first"; return }
        val rb = Secureflag.trial(o)
        status.text = if (rb == 0) "trial write OK at 0x${java.lang.Long.toHexString(o)} — reboot to bootloader and read the line"
                       else "trial FAILED (readback mismatch) — auto-reverting: ${Secureflag.revert()}"
    }
}
