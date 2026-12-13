package com.example.anu.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class AnuAutomationService : AccessibilityService() {

    companion object {
        var instance: AnuAutomationService? = null
        var pendingSearchQuery: String? = null
        var pendingTargetApp: String? = null
        var stepStage: Int = 0

        private val blockedPaymentPackages = listOf(
            "com.phonepe.app",
            "com.google.android.apps.nbu.paisa.user",
            "net.one97.paytm",
            "in.org.npci.upiapp",
            "com.sbi",
            "com.icicibank",
            "com.axis.mobile",
            "com.hdfc"
        )

        fun executeYouTubeOrAppSearch(targetPkg: String, query: String) {
            if (blockedPaymentPackages.any { targetPkg.contains(it, ignoreCase = true) }) return
            pendingTargetApp = targetPkg
            pendingSearchQuery = query
            stepStage = 1
        }
    }

    private val handler = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        if (blockedPaymentPackages.any { pkg.contains(it, ignoreCase = true) }) {
            pendingSearchQuery = null
            stepStage = 0
            return
        }

        val query = pendingSearchQuery ?: return
        if (pendingTargetApp != null && !pkg.contains(pendingTargetApp!!, ignoreCase = true)) return

        val root = rootInActiveWindow ?: return

        if (stepStage == 1) {
            // Find Search icon/button and click it
            val searchNodes = findNodesByTextOrDesc(root, listOf("Search", "সার্চ", "খোঁজ"))
            val clickableSearch = searchNodes.firstOrNull { it.isClickable } ?: searchNodes.firstOrNull()?.parent
            if (clickableSearch != null && clickableSearch.isClickable) {
                clickableSearch.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                stepStage = 2
            } else {
                // Maybe EditText is already visible
                val editNode = findEditText(root)
                if (editNode != null) {
                    typeAndSubmit(editNode, query)
                }
            }
        } else if (stepStage == 2) {
            val editNode = findEditText(root)
            if (editNode != null) {
                typeAndSubmit(editNode, query)
            }
        } else if (stepStage == 3) {
            // Click the first video/result item after search loads
            handler.postDelayed({
                val currentRoot = rootInActiveWindow ?: return@postDelayed
                if (clickFirstVideoResult(currentRoot, query)) {
                    pendingSearchQuery = null
                    stepStage = 0
                }
            }, 1600)
            stepStage = 4
        }
    }

    private fun typeAndSubmit(editNode: AccessibilityNodeInfo, query: String) {
        val args = Bundle()
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, query)
        editNode.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        editNode.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)

        handler.postDelayed({
            // Submit search via IME action or clicking first suggestion
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                editNode.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
            }
            stepStage = 3
        }, 700)
    }

    private fun clickFirstVideoResult(root: AccessibilityNodeInfo, query: String): Boolean {
        val keywords = query.split(" ").filter { it.length > 2 }
        val allNodes = mutableListOf<AccessibilityNodeInfo>()
        collectNodes(root, allNodes)

        for (node in allNodes) {
            val desc = node.contentDescription?.toString() ?: ""
            val txt = node.text?.toString() ?: ""
            val combined = "$desc $txt"
            if (combined.length > 15 && keywords.any { combined.contains(it, ignoreCase = true) }) {
                var target: AccessibilityNodeInfo? = node
                while (target != null && !target.isClickable) {
                    target = target.parent
                }
                if (target != null && target.isClickable) {
                    target.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                    return true
                }
            }
        }
        // Fallback tap at first video card position (center-upper screen)
        performTap(540f, 720f)
        return true
    }

    fun performTap(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 80))
            .build()
        dispatchGesture(gesture, null, null)
    }

    private fun findEditText(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.className?.toString()?.contains("EditText") == true) return node
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findEditText(child)
            if (found != null) return found
        }
        return null
    }

    private fun findNodesByTextOrDesc(root: AccessibilityNodeInfo, terms: List<String>): List<AccessibilityNodeInfo> {
        val result = mutableListOf<AccessibilityNodeInfo>()
        val all = mutableListOf<AccessibilityNodeInfo>()
        collectNodes(root, all)
        for (n in all) {
            val t = n.text?.toString() ?: ""
            val d = n.contentDescription?.toString() ?: ""
            if (terms.any { t.equals(it, true) || d.contains(it, true) }) {
                result.add(n)
            }
        }
        return result
    }

    private fun collectNodes(node: AccessibilityNodeInfo, list: MutableList<AccessibilityNodeInfo>) {
        list.add(node)
        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { collectNodes(it, list) }
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        instance = null
    }
}
