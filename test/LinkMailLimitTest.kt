package com.ass

import com.ass.account.LinkMailLimit
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LinkMailLimitTest {
    private val hour = 60L * 60 * 1000

    @Test
    fun capsEachAddressPerHour() {
        val limit = LinkMailLimit(maxPerHour = 2)
        assertTrue(limit.take("a@x.io", 0))
        assertTrue(limit.take(" A@X.io ", 1))
        assertFalse(limit.take("a@x.io", 2))
        // Another address has its own cap, and the window ends after an hour
        assertTrue(limit.take("b@x.io", 3))
        assertTrue(limit.take("a@x.io", hour))
    }

    @Test
    fun aFullTableRefusesNewAddressesWithoutForgettingTheOthers() {
        val limit = LinkMailLimit(maxPerHour = 1, maxEntries = 2)
        assertTrue(limit.take("a@x.io", 0))
        assertTrue(limit.take("b@x.io", 0))
        assertFalse(limit.take("c@x.io", 1))
        assertFalse(limit.take("a@x.io", 1))
        // Expired windows make room again
        assertTrue(limit.take("c@x.io", hour))
    }

    @Test
    fun zeroDisablesIt() {
        val limit = LinkMailLimit(maxPerHour = 0)
        repeat(100) { assertTrue(limit.take("a@x.io")) }
    }
}
