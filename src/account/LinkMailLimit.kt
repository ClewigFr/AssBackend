package com.ass.account

import com.ass.dao.normalizeEmail
import java.util.concurrent.ConcurrentHashMap

/**
 * Caps the emails carrying a link (password reset, address verification) sent to one address.
 * Asking for one costs a stranger nothing but lands in someone's inbox, and the per-IP limit
 * alone doesn't stop a request spread over many IPs: without this cap anyone could flood an
 * address with our emails (and hurt the sending domain's reputation).
 *
 * In memory, keyed by normalized address, never logged. [maxPerHour] <= 0 disables it.
 */
class LinkMailLimit(private val maxPerHour: Int, private val maxEntries: Int = 50_000) {
    private class Window(val start: Long, var sent: Int)
    private val windows = ConcurrentHashMap<String, Window>()

    /** Counts one email to [email]; false (not counted: don't send it) over the cap. */
    fun take(email: String, now: Long = System.currentTimeMillis()): Boolean {
        if (maxPerHour <= 0) return true
        val key = normalizeEmail(email)
        if (windows.size >= maxEntries && !windows.containsKey(key)) {
            windows.entries.removeIf { now - it.value.start >= HOUR_MS }
            // Still full: many addresses are being targeted at once. New ones get no email rather
            // than the table being cleared, which would lift the cap of the addresses already in it
            if (windows.size >= maxEntries) return false
        }
        var ok = false
        windows.compute(key) { _, w ->
            val window = if (w == null || now - w.start >= HOUR_MS) Window(now, 0) else w
            if (window.sent < maxPerHour) {
                window.sent++
                ok = true
            }
            window
        }
        return ok
    }

    private companion object {
        const val HOUR_MS = 60L * 60 * 1000
    }
}
