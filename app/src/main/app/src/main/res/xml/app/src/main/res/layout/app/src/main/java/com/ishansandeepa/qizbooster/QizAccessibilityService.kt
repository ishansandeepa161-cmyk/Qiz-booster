package com.ishansandeepa.qizbooster

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class QizAccessibilityService : AccessibilityService() {

    private var handledCurrentApp = false

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!MainActivity.isQueueRunning || handledCurrentApp) return
        val root = rootInActiveWindow ?: return

        val forceStopNodes = root.findAccessibilityNodeInfosByText("Force stop")
        if (forceStopNodes.isNullOrEmpty()) return

        for (node in forceStopNodes) {
            if (node.isEnabled && node.isClickable) {
                handledCurrentApp = true
                node.performAction(AccessibilityNodeInfo.ACTION_CLICK)

                Handler(Looper.getMainLooper()).postDelayed({
                    val dialogRoot = rootInActiveWindow
                    dialogRoot?.findAccessibilityNodeInfosByText("OK")?.firstOrNull()?.let { ok ->
                        if (ok.isEnabled && ok.isClickable) {
                            ok.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                        }
                    }
                    performGlobalAction(GLOBAL_ACTION_BACK)
                    handledCurrentApp = false
                    MainActivity.onAppForceStopped?.invoke()
                }, 450)
                return
            }
        }
    }

    override fun onInterrupt() {
        handledCurrentApp = false
    }
}
