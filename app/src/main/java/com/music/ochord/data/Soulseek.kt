package com.music.ochord.data

import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.concurrent.Executors
import java.util.zip.InflaterInputStream
import kotlin.concurrent.thread

/** Login and search on the Soulseek network. Calls block, so keep them off the main thread. */
class Soulseek(private val host: String = "server.slsknet.org", private val port: Int = 2242) {
    data class Result(
        val user: String, val path: String, val size: Long,
        val bitrate: Int, val freeSlot: Boolean, val speed: Int,
    )

    @Volatile var onResult: (Result) -> Unit = {}
    @Volatile var connected = false
        private set
    @Volatile private var token = (System.currentTimeMillis() % 100000).toInt()

    private var server: Socket? = null
    private var listener: ServerSocket? = null
    private val peers = Executors.newFixedThreadPool(24)

    private class Out {
        private val data = ByteArrayOutputStream()
        fun byte(v: Int) = apply { data.write(v) }
        fun int(v: Int) = apply { data.write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v).array()) }
        fun text(v: String) = apply { val b = v.toByteArray(); int(b.size); data.write(b) }
        /** The message with its length in front. */
        fun frame(): ByteArray = Out().int(data.size()).also { data.writeTo(it.data) }.data.toByteArray()
    }

    private fun ByteBuffer.text(): String {
        val length = int
        require(length in 0..remaining())
        return ByteArray(length).also { get(it) }.decodeToString()
    }

    private fun DataInputStream.frame(): ByteBuffer {
        val length = Integer.reverseBytes(readInt())
        require(length in 1..4_000_000)
        return ByteBuffer.wrap(ByteArray(length).also { readFully(it) }).order(ByteOrder.LITTLE_ENDIAN)
    }

    private fun send(message: Out) {
        val socket = requireNotNull(server) { "Not connected" }
        synchronized(socket) { socket.getOutputStream().apply { write(message.frame()); flush() } }
    }

    /** Throws with the server's reason if the login is refused. */
    fun login(user: String, password: String) {
        close()
        val socket = Socket().apply { connect(InetSocketAddress(host, port), 15000) }
        server = socket
        socket.soTimeout = 20000
        val input = DataInputStream(socket.getInputStream().buffered())
        val hash = MessageDigest.getInstance("MD5").digest((user + password).toByteArray())
            .joinToString("") { "%02x".format(it) }
        send(Out().int(1).text(user).text(password).int(160).text(hash).int(1))
        val reply = input.frame()
        require(reply.int == 1) { "Unexpected reply from the server" }
        require(reply.get().toInt() == 1) { "Login refused: ${reply.text()}" }
        socket.soTimeout = 0

        val listen = ServerSocket(0)
        listener = listen
        send(Out().int(2).int(listen.localPort))
        send(Out().int(35).int(0).int(0))
        connected = true
        thread(isDaemon = true) {
            runCatching {
                while (true) {
                    val socketIn = listen.accept()
                    peers.execute { readPeer(socketIn, null) }
                }
            }
        }
        thread(isDaemon = true) {
            runCatching { while (true) handle(input.frame()) }
            if (server === socket) connected = false
        }
    }

    /** Peers that can't reach the phone ask, through the server, to be called instead. */
    private fun handle(message: ByteBuffer) {
        if (message.int != 18) return
        message.text()
        if (message.text() != "P") return
        val ip = ByteArray(4).also { message.get(it) }.reversedArray()
        val peerPort = message.int
        val pierce = message.int
        peers.execute {
            runCatching {
                val socket = Socket()
                socket.connect(InetSocketAddress(java.net.InetAddress.getByAddress(ip), peerPort), 8000)
                socket.getOutputStream().write(Out().byte(0).int(pierce).frame())
                readPeer(socket, pierce)
            }
        }
    }

    private fun readPeer(socket: Socket, pierced: Int?) {
        runCatching {
            socket.use {
                it.soTimeout = 15000
                val input = DataInputStream(it.getInputStream().buffered())
                // An incoming connection introduces itself before the first message.
                if (pierced == null && input.frame().get().toInt() !in 0..1) return
                val message = input.frame()
                if (message.int == 9) results(message)
            }
        }
    }

    private fun results(packed: ByteBuffer) {
        val inflated = ByteArrayOutputStream()
        InflaterInputStream(packed.array().inputStream(4, packed.capacity() - 4)).use { zip ->
            val chunk = ByteArray(8192)
            while (inflated.size() < 8_000_000) {
                val n = zip.read(chunk)
                if (n < 0) break
                inflated.write(chunk, 0, n)
            }
        }
        val b = ByteBuffer.wrap(inflated.toByteArray()).order(ByteOrder.LITTLE_ENDIAN)
        val user = b.text()
        if (b.int != token) return
        val found = mutableListOf<Triple<String, Long, Int>>()
        repeat(b.int.coerceIn(0, 500)) {
            b.get()
            val path = b.text()
            val size = b.long
            b.text()
            var bitrate = 0
            repeat(b.int) {
                val kind = b.int
                val value = b.int
                if (kind == 0) bitrate = value
            }
            found += Triple(path, size, bitrate)
        }
        val free = b.get().toInt() != 0
        val speed = b.int
        found.forEach { (path, size, bitrate) -> onResult(Result(user, path, size, bitrate, free, speed)) }
    }

    fun search(query: String) {
        token++
        send(Out().int(26).int(token).text(query))
    }

    fun close() {
        connected = false
        runCatching { server?.close() }
        runCatching { listener?.close() }
        server = null
    }
}
