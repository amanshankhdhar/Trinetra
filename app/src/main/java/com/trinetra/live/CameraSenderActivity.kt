package com.trinetra.live

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.ImageFormat
import android.graphics.Rect
import android.graphics.YuvImage
import android.hardware.Camera
import android.os.Build
import android.os.Bundle
import android.view.SurfaceHolder
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.trinetra.live.databinding.ActivityCameraSenderBinding
import com.trinetra.live.net.NetUtil
import com.trinetra.live.net.NsdAdvertiser
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Phase 2 - Step 3: CAMERA sender. Frames are rotated 90° CW (NV21) BEFORE JPEG,
 * so the wire format is UPRIGHT PORTRAIT 480x640 — Director cells render it correctly.
 * Tuning knobs: CAP_W/CAP_H, FRAME_MS (~15 fps), JPEG_Q.
 */
@Suppress("DEPRECATION")
class CameraSenderActivity : AppCompatActivity(), SurfaceHolder.Callback {

    private companion object {
        const val CAP_W = 640
        const val CAP_H = 480
        const val FRAME_MS = 66L   // ~15 fps
        const val JPEG_Q = 65
    }

    private lateinit var binding: ActivityCameraSenderBinding
    private var camera: Camera? = null
    @Volatile private var latestJpeg: ByteArray? = null
    @Volatile private var running = false
    private var server: ServerSocket? = null
    private val clients = CopyOnWriteArrayList<Socket>()
    private var lastEncode = 0L
    private var advertiser: NsdAdvertiser? = null
    private var rotated: ByteArray? = null
    private val bos = ByteArrayOutputStream()

    private val permLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) openCamera() else toast(getString(R.string.perm_needed))
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCameraSenderBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.tvSenderUrl.text = "http://${NetUtil.localIpv4()}:${NetUtil.PORT}"
        binding.tvSenderNsd.text = getString(R.string.director_scanning)
        binding.surfaceView.holder.addCallback(this)
        startServer()
        startAdvertiser()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            permLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun startAdvertiser() {
        val model = Build.MODEL.replace(Regex("[^A-Za-z0-9]"), "").take(10)
        val name = "Trinetra-$model-${(100..999).random()}"
        advertiser = NsdAdvertiser(this, name, NetUtil.PORT).apply {
            onState = { registered ->
                if (!isDestroyed) {
                    binding.tvSenderNsd.text = if (registered.isNotEmpty())
                        getString(R.string.sender_nsd_ok, registered)
                    else getString(R.string.sender_nsd_fail)
                }
            }
            start()
        }
    }

    private fun startServer() {
        running = true
        Thread {
            try {
                server = ServerSocket(NetUtil.PORT)
                while (running) {
                    val s = server?.accept() ?: break
                    clients.add(s)
                    Thread { serveClient(s) }.start()
                }
            } catch (e: Exception) { /* closed */ }
        }.start()
    }

    private fun serveClient(s: Socket) {
        try {
            s.soTimeout = 5000
            val input = s.getInputStream().bufferedReader()
            while (true) { val line = input.readLine() ?: break; if (line.isEmpty()) break }
            val out: OutputStream = s.getOutputStream()
            out.write(("HTTP/1.1 200 OK\r\nConnection: close\r\nCache-Control: no-cache\r\n" +
                "Content-Type: multipart/x-mixed-replace; boundary=frame\r\n\r\n").toByteArray())
            while (running && !s.isClosed) {
                val j = latestJpeg
                if (j == null) { Thread.sleep(30); continue }
                out.write(("--frame\r\nContent-Type: image/jpeg\r\nContent-Length: " + j.size + "\r\n\r\n").toByteArray())
                out.write(j)
                out.write("\r\n".toByteArray())
                out.flush()
                Thread.sleep(FRAME_MS)
            }
        } catch (e: Exception) { /* client left */ } finally {
            clients.remove(s); try { s.close() } catch (_: Exception) {}
        }
    }

    /** NV21 rotate 90° clockwise: (w,h) -> (h,w). Reuses one output buffer (no per-frame GC). */
    private fun rotate90(src: ByteArray, w: Int, h: Int): ByteArray {
        val size = w * h * 3 / 2
        var out = rotated
        if (out == null || out.size != size) { out = ByteArray(size); rotated = out }
        var i = 0
        for (x in 0 until w) {
            for (y in h - 1 downTo 0) { out[i++] = src[y * w + x] }
        }
        val fs = w * h
        var x = 0
        while (x < w) {
            var y = h / 2 - 1
            while (y >= 0) {
                val s = fs + y * w + x
                out[i++] = src[s]      // V
                out[i++] = src[s + 1]  // U
                y--
            }
            x += 2
        }
        return out
    }

    private fun openCamera() {
        try {
            val cam = Camera.open() ?: return
            val p = cam.parameters
            val size = p.supportedPreviewSizes.firstOrNull { it.width == CAP_W && it.height == CAP_H }
                ?: p.supportedPreviewSizes.first()
            p.setPreviewSize(size.width, size.height)
            p.previewFormat = ImageFormat.NV21
            cam.parameters = p
            cam.setDisplayOrientation(90)
            cam.setPreviewCallback { data, c ->
                val now = System.currentTimeMillis()
                if (now - lastEncode < FRAME_MS || data == null) return@setPreviewCallback
                lastEncode = now
                val ps = c.parameters.previewSize
                val rot = rotate90(data, ps.width, ps.height)
                val yuv = YuvImage(rot, ImageFormat.NV21, ps.height, ps.width, null)
                bos.reset()
                yuv.compressToJpeg(Rect(0, 0, ps.height, ps.width), JPEG_Q, bos)
                latestJpeg = bos.toByteArray()
            }
            camera = cam
            try { cam.setPreviewDisplay(binding.surfaceView.holder); cam.startPreview() } catch (_: Exception) {}
        } catch (e: Exception) { toast(getString(R.string.encoder_error)) }
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) openCamera()
    }
    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        try { camera?.setPreviewDisplay(holder); camera?.startPreview() } catch (_: Exception) {}
    }
    override fun surfaceDestroyed(holder: SurfaceHolder) {
        try { camera?.stopPreview() } catch (_: Exception) {}
    }

    override fun onDestroy() {
        advertiser?.stop()
        running = false
        try { server?.close() } catch (_: Exception) {}
        clients.forEach { try { it.close() } catch (_: Exception) {} }
        camera?.setPreviewCallback(null)
        try { camera?.stopPreview() } catch (_: Exception) {}
        camera?.release(); camera = null
        super.onDestroy()
    }

    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_LONG).show()
}
