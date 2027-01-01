package com.yuyan.imemodule.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import java.util.ArrayDeque

class OtpAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onServiceConnected() {
        instance = this
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    private fun matches(packageName: String?): Boolean {
        val targetPackage = packageName?.toString() ?: return false
        val root = runCatching { rootInActiveWindow }.getOrNull() ?: return false
        if (root.packageName?.toString() != targetPackage) return false
        val focused = findFocused(root) ?: return false
        if (focused.isPassword) return false
        val ownContext = listOf(
            focused.viewIdResourceName,
            focused.hintText?.toString(),
            focused.contentDescription?.toString(),
        ).filterNotNull().joinToString(" ")
        if (OtpParser.isVerificationField(ownContext, null)) return true
        if (OtpParser.isClearlyDifferentField(ownContext)) return false
        return hasVerificationPageContext(root)
    }

    private fun findFocused(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var visited = 0
        while (queue.isNotEmpty() && visited < MAX_NODES) {
            val node = queue.removeFirst()
            visited++
            if (node.isFocused) return node
            for (index in 0 until node.childCount) {
                node.getChild(index)?.let(queue::add)
            }
        }
        return null
    }

    private fun hasVerificationPageContext(root: AccessibilityNodeInfo): Boolean {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var visited = 0
        while (queue.isNotEmpty() && visited < MAX_NODES) {
            val node = queue.removeFirst()
            visited++
            if (!node.isFocused) {
                val values = listOf(
                    node.text,
                    node.contentDescription,
                    node.viewIdResourceName,
                )
                if (values.any { value ->
                        value != null && OtpParser.isVerificationPageContext(value.toString())
                    }
                ) return true
            }
            for (index in 0 until node.childCount) {
                node.getChild(index)?.let(queue::add)
            }
        }
        return false
    }

    companion object {
        private const val MAX_NODES = 200

        @Volatile
        private var instance: OtpAccessibilityService? = null

        fun isVerificationField(packageName: String?): Boolean =
            instance?.let { service ->
                runCatching { service.matches(packageName) }.getOrDefault(false)
            } == true

        fun isEnabled(context: Context): Boolean =
            context.getSystemService(AccessibilityManager::class.java)
                ?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                ?.any { info ->
                    val serviceInfo = info.resolveInfo?.serviceInfo ?: return@any false
                    serviceInfo.packageName == context.packageName &&
                        serviceInfo.name == OtpAccessibilityService::class.java.name
                } == true
    }
}
