package com.focuslock.app.monitor

import java.util.concurrent.ConcurrentHashMap

// Tracks temporary "you passed the gate, this app is unlocked" grants.
// After the grace window expires, the app needs the gate again.
object FrictionState {
    private val grants = ConcurrentHashMap<String, Long>() // package -> grantedUntilMillis

    fun grant(pkg: String, untilMillis: Long) { grants[pkg] = untilMillis }

    fun isGranted(pkg: String): Boolean {
        val until = grants[pkg] ?: return false
        if (System.currentTimeMillis() < until) return true
        grants.remove(pkg)
        return false
    }

    fun clearAll() { grants.clear() }
}
