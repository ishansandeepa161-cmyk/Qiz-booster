package com.ishansandeepa.qizbooster

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    companion object {
        var isQueueRunning = false
        var onAppForceStopped: (() -> Unit)? = null
    }

    private val freeFirePackage = "com.dts.freefireth"
    private val queue = ArrayDeque<String>()
    private lateinit var tvStatus: TextView

    private val targetApps = listOf(
        "com.whatsapp",
        "com.facebook.katana",
        "com.zhiliaoapp.musically",
        "com.google.android.youtube"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvStatus = findViewById(R.id.tvStatus)
        val btnEnableAccess = findViewById<Button>(R.id.btnEnableAccess)
        val btnBoost = findViewById<Button>(R.id.btnBoost)

        btnEnableAccess.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        onAppForceStopped = {
            runOnUiThread { processNextInQueue() }
        }

        btnBoost.setOnClickListener {
            tvStatus.text = "Applying DND, Brightness & RAM kill..."
            killBackgroundApps()
            enableDoNotDisturb()
            lowerBrightness()

            queue.clear()
            targetApps.filter { isInstalled(it) }.forEach { queue.add(it) }

            if (queue.isEmpty()) {
                launchFreeFire()
            } else {
                isQueueRunning = true
                processNextInQueue()
            }
        }
    }

    private fun processNextInQueue() {
        val nextPkg = queue.removeFirstOrNull()
        if (nextPkg == null) {
            isQueueRunning = false
            launchFreeFire()
            return
        }

        tvStatus.text = "Stopping: $nextPkg"
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$nextPkg")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(intent)
    }

    private fun killBackgroundApps() {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        packageManager.getInstalledApplications(0).forEach { app ->
            if (app.packageName != packageName && app.packageName != freeFirePackage) {
                am.killBackgroundProcesses(app.packageName)
            }
        }
    }

    private fun enableDoNotDisturb() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.isNotificationPolicyAccessGranted) {
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
        } else {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        }
    }

    private fun lowerBrightness() {
        if (Settings.System.canWrite(this)) {
            Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, 80)
        } else {
            startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
            })
        }
    }

    private fun isInstalled(pkg: String): Boolean = try {
        packageManager.getPackageInfo(pkg, 0)
        true
    } catch (_: Exception) {
        false
    }

    private fun launchFreeFire() {
        tvStatus.text = "Launching Free Fire..."
        val launchIntent = packageManager.getLaunchIntentForPackage(freeFirePackage)
        if (launchIntent != null) {
            startActivity(launchIntent)
        } else {
            Toast.makeText(this, "Free Fire installed නැහැ", Toast.LENGTH_SHORT).show()
        }
    }
}
