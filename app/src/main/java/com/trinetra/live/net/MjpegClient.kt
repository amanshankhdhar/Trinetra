package com.trinetra.live.net

import java.io.BufferedInputStream
import java.io.DataInputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Minimal MJPEG (multipart/x-mixed-replace; boundary=frame) client.
 * Auto-reconnects while running. onFrame is called on the client thread with raw JPEG bytes.
 */
class MjpegClient(private val url: String, private val onFrame: (ByteArray) -> Unit) {

    @Volatile private var running = false
    private var thread: Thread? = null
    private var conn: HttpURLConnection? = null

    fun start() {
        if (running) return
        running = true
        thread = Thread {
            while (running) {
                try {
                    loop()
                } catch (e: Exception) {
                    if (running) try { Thread.sleep(1000) } catch (_: InterruptedException) {}
                } finally {
                    try { conn?.disconnect() } catch (_: Exception) {}
                    conn = null
                }
            }
        }.apply { isDaemon = true; start() }
    }

    fun stop() {
        running = false
        try { conn?.disconnect() } catch (_: Exception) {}
        thread?.interrupt()
        thread = null
    }

    private fun loop() {
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 5000
            readTimeout = 5000
            connect()
        }
        conn = c
        val ins = DataInputStream(BufferedInputStream(c.inputStream, 32 * 1024))
        // consume HTTP response headers
        while (running) { val l = readLine(ins) ?: return; if (l.isEmpty()) break }
        while (running) {
            val boundary = readLine(ins) ?: return
            if (boundary.isEmpty() || !boundary.startsWith("--")) continue
            var len = -1
            while (running) {
                val h = readLine(ins) ?: return
                if (h.isEmpty()) break
                val i = h.indexOf(':')
                if (i > 0 && h.substring(0, i).trim().equals("Content-Length", ignoreCase = true)) {
                    len = h.substring(i + 1).trim().toIntOrNull() ?: -1
                }
            }
            if (len <= 0) continue
            val buf = ByteArray(len)
            ins.readFully(buf)
            readLine(ins) // trailing CRLF after the JPEG payload
            onFrame(buf)
        }
    }

    private fun readLine(ins: DataInputStream): String? {
        val sb = StringBuilder()
        while (true) {
            val b = ins.read()
            if (b == -1) return null
            if (b == '\n'.code) break
            if (b != '\r'.code) sb.append(b.toChar())
        }
        return sb.toString()
    }
}
