package com.pilgrimscan.core.network

import android.content.Context
import android.net.wifi.WifiManager

class WifiLockManager(
    private val lockSupplier: () -> MulticastLockDelegate,
) {
    constructor(context: Context, tag: String = LOCK_TAG) : this({
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val lock =
            wm?.createMulticastLock(tag)?.apply {
                setReferenceCounted(false)
            }
        AndroidMulticastLockDelegate(lock)
    })

    private var delegate: MulticastLockDelegate? = null

    val isHeld: Boolean
        get() = delegate?.isHeld == true

    @Synchronized
    fun acquire() {
        if (delegate == null) {
            delegate = lockSupplier()
        }
        delegate?.acquire()
    }

    @Synchronized
    fun release() {
        delegate?.release()
    }

    companion object {
        const val LOCK_TAG = "PilgrimScan:MulticastLock"
    }
}

interface MulticastLockDelegate {
    val isHeld: Boolean

    fun acquire()

    fun release()
}

class AndroidMulticastLockDelegate(
    private val lock: WifiManager.MulticastLock?,
) : MulticastLockDelegate {
    override val isHeld: Boolean
        get() = lock?.isHeld == true

    override fun acquire() {
        if (lock?.isHeld == false) {
            lock.acquire()
        }
    }

    override fun release() {
        if (lock?.isHeld == true) {
            lock.release()
        }
    }
}
