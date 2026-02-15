package com.tank2.projector

import android.app.Activity
import android.content.Intent
import android.os.Bundle

class FixProjectorActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sendBroadcast(Intent(FixProjectorReceiver.ACTION).setPackage(packageName))
        finish()
        overridePendingTransition(0, 0)
    }
}
