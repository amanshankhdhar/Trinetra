package com.trinetra.live

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.ImageFormat
import android.graphics.Rect
import android.graphics.YuvImage
import android.hardware.Camera
import android.os.Bundle
import android.view.SurfaceHolder
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.trinetra.live.databinding.ActivityCameraSenderBinding
import com.trinetra.live.net.NetUtil
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Phase 2 - Step 1: CAMERA (sender). Captures via platform Camera1 (NV21 preview),
 * JPEG-encodes frames and serves MJPEG over a tiny embedded HTTP server (ServerSocket).
 * Zero new dependencies. Director renders it in a WebView.
 */
@Suppress("DEPRECATION")
class CameraSenderActivity : AppCompatActivity(), SurfaceHolder.Callback {

    private lateinit var binding: ActivityCameraSenderBinding
    private var camera: Camera? = null
    @Volatile private var latestJpeg: ByteArray? = null
    @Volatile private var running = false
    private var server: ServerSocket? = null
    private val clients = CopyOnWriteArrayList<Socket>()
    private var lastEncode = 0L

    private val permLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) openCamera() else toast(getString(R.string.perm_needed))
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCameraSenderBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.tvSenderUrl.text = "http://${NetUtil.localIpv4()}:${NetUtil.PORT}"
        binding.surfaceView.holder.addCallback(this)
        startServer()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            // camera opened in surfaceCreated
        } else {
            permLauncher.launch(Manifest.permission.CAMERA)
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
            // consume HTTP request headers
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
                Thread.sleep(66) // ~15 fps
            }
        } catch (e: Exception) { /* client left */ } finally {
            clients.remove(s); try { s.close() } catch (_: Exception) {}
        }
    }

    private fun openCamera() {
        try {
            val cam = Camera.open() ?: return
            val p = cam.parameters
            val size = p.supportedPreviewSizes.firstOrNull { it.width == 640 && it.height == 480 }
                ?: p.supportedPreviewSizes.first()
            p.setPreviewSize(size.width, size.height)
            p.previewFormat = ImageFormat.NV21
            cam.parameters = p
            cam.setDisplayOrientation(90)
            cam.setPreviewCallback { data, c ->
                val now = System.currentTimeMillis()
                if (now - lastEncode < 66 || data == null) return@setPreviewCallback
                lastEncode = now
                val ps = c.parameters.previewSize
                val yuv = YuvImage(data, ImageFormat.NV21, ps.width, ps.height, null)
                val bos = ByteArrayOutputStream()
                yuv.compressToJpeg(Rect(0, 0, ps.width, ps.height), 60, bos)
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
        running = false
        try { server?.close() } catch (_: Exception) {}
        clients.forEach { try { it.close() } catch (_: Exception) {} }
        camera?.setPreviewCallback(null)
        try { camera?.stopPreview() } catch (_: Exception) {}
        camera?.release(); camera = null
        super.onDestroy()
    }

    @SuppressLint("SetTextI18n")
    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_LONG).show()
}
