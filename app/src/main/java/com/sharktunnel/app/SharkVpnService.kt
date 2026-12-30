package com.sharktunnel.app

import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor

class SharkVpnService : VpnService() {
    private var vpnInterface: ParcelFileDescriptor? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP") {
            stopVpn()
            return START_NOT_STICKY
        }

        val name = intent?.getStringExtra("name") ?: "Shark Tunnel"
        val type = intent?.getStringExtra("type") ?: ""

        stopVpn()

        vpnInterface = Builder()
            .setSession(name + " " + type)
            .addAddress("10.8.0.2", 32)
            .addRoute("0.0.0.0", 0)
            .addDnsServer("8.8.8.8")
            .setMtu(1500)
            .establish()

        return START_STICKY
    }

    private fun stopVpn() {
        try { vpnInterface?.close() } catch (e: Exception) {}
        vpnInterface = null
        stopSelf()
    }

    override fun onDestroy() {
        try { vpnInterface?.close() } catch (e: Exception) {}
        super.onDestroy()
    }
}
