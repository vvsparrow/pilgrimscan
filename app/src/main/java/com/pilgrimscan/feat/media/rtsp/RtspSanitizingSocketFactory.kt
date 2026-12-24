package com.pilgrimscan.feat.media.rtsp

import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.Socket
import java.net.SocketAddress
import java.nio.channels.SocketChannel
import javax.net.SocketFactory

class RtspSanitizingSocketFactory(
    private val delegate: SocketFactory = getDefault(),
) : SocketFactory() {
    override fun createSocket(): Socket = SanitizingSocket(delegate.createSocket())

    override fun createSocket(host: String, port: Int): Socket =
        SanitizingSocket(delegate.createSocket(host, port))

    override fun createSocket(host: String, port: Int, localHost: InetAddress, localPort: Int): Socket =
        SanitizingSocket(delegate.createSocket(host, port, localHost, localPort))

    override fun createSocket(host: InetAddress, port: Int): Socket =
        SanitizingSocket(delegate.createSocket(host, port))

    override fun createSocket(address: InetAddress, port: Int, localAddress: InetAddress, localPort: Int): Socket =
        SanitizingSocket(delegate.createSocket(address, port, localAddress, localPort))
}

private class SanitizingSocket(
    private val inner: Socket,
) : Socket() {
    @Volatile
    private var wrappedInput: InputStream? = null

    override fun getInputStream(): InputStream =
        wrappedInput ?: synchronized(this) {
            wrappedInput ?: RtspSanitizingInputStream(inner.getInputStream()).also { wrappedInput = it }
        }

    override fun getOutputStream(): OutputStream = inner.getOutputStream()

    override fun connect(endpoint: SocketAddress) = inner.connect(endpoint)

    override fun connect(endpoint: SocketAddress, timeout: Int) = inner.connect(endpoint, timeout)

    override fun bind(bindpoint: SocketAddress?) = inner.bind(bindpoint)

    override fun close() = inner.close()

    override fun shutdownInput() = inner.shutdownInput()

    override fun shutdownOutput() = inner.shutdownOutput()

    override fun setSoTimeout(timeout: Int) { inner.soTimeout = timeout }

    override fun getSoTimeout(): Int = inner.soTimeout

    override fun setTcpNoDelay(on: Boolean) { inner.tcpNoDelay = on }

    override fun getTcpNoDelay(): Boolean = inner.tcpNoDelay

    override fun setKeepAlive(on: Boolean) { inner.keepAlive = on }

    override fun getKeepAlive(): Boolean = inner.keepAlive

    override fun setReuseAddress(on: Boolean) { inner.reuseAddress = on }

    override fun getReuseAddress(): Boolean = inner.reuseAddress

    override fun setReceiveBufferSize(size: Int) { inner.receiveBufferSize = size }

    override fun getReceiveBufferSize(): Int = inner.receiveBufferSize

    override fun setSendBufferSize(size: Int) { inner.sendBufferSize = size }

    override fun getSendBufferSize(): Int = inner.sendBufferSize

    override fun getInetAddress(): InetAddress = inner.inetAddress

    override fun getPort(): Int = inner.port

    override fun getLocalAddress(): InetAddress = inner.localAddress

    override fun getLocalPort(): Int = inner.localPort

    override fun getRemoteSocketAddress(): SocketAddress = inner.remoteSocketAddress

    override fun getLocalSocketAddress(): SocketAddress = inner.localSocketAddress

    override fun isConnected(): Boolean = inner.isConnected

    override fun isClosed(): Boolean = inner.isClosed

    override fun isBound(): Boolean = inner.isBound

    override fun isInputShutdown(): Boolean = inner.isInputShutdown

    override fun isOutputShutdown(): Boolean = inner.isOutputShutdown

    override fun getChannel(): SocketChannel? = inner.channel
}
