package com.pilgrimscan.core.network

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WifiLockManagerTest {
    private class FakeMulticastLockDelegate : MulticastLockDelegate {
        override var isHeld: Boolean = false
            private set

        override fun acquire() {
            isHeld = true
        }

        override fun release() {
            isHeld = false
        }
    }

    @Test
    fun testLockInitiallyNotHeld() {
        val manager = WifiLockManager { FakeMulticastLockDelegate() }
        assertFalse(manager.isHeld)
    }

    @Test
    fun testAcquireChangesStateToHeld() {
        val manager = WifiLockManager { FakeMulticastLockDelegate() }
        manager.acquire()
        assertTrue(manager.isHeld)
    }

    @Test
    fun testReleaseChangesStateToNotHeld() {
        val manager = WifiLockManager { FakeMulticastLockDelegate() }
        manager.acquire()
        manager.release()
        assertFalse(manager.isHeld)
    }

    @Test
    fun testIdempotentAcquireAndRelease() {
        val manager = WifiLockManager { FakeMulticastLockDelegate() }
        manager.acquire()
        manager.acquire()
        assertTrue(manager.isHeld)
        manager.release()
        manager.release()
        assertFalse(manager.isHeld)
    }
}
