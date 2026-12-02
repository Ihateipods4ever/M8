package ai.venice.m8sunshine

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var log: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        Journal.init(this)

        log = findViewById(R.id.log)

        findViewById<Button>(R.id.stage2Btn).setOnClickListener {
            val installed = Stage2.installStub(this)
            say("Stage 2 install=$installed | probe=${Stage2.probe()}")
        }

        findViewById<Button>(R.id.flagBtn).setOnClickListener {
            startActivity(Intent(this, SecureflagActivity::class.java))
        }

        findViewById<Button>(R.id.verifyBtn).setOnClickListener {
            log.text = Verify.report(this)
        }

        Journal.pending()?.let {
            say("PENDING trial at 0x${java.lang.Long.toHexString(it.second)} — open the flag screen")
        }
    }

    private fun say(msg: String) {
        log.text = if (log.text.isNullOrEmpty()) msg else "${log.text}\n$msg"
    }
}
