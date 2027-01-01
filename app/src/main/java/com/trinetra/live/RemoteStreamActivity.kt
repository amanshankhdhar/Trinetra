package com.trinetra.live

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.pedro.common.ConnectChecker
import com.pedro.encoder.input.sources.audio.MicrophoneSource
import com.pedro.encoder.input.sources.video.BufferVideoSource
import com.pedro.library.generic.GenericStream
import com.trinetra.live.databinding.ActivityRemoteStreamBinding
import com.trinetra.live.net.MjpegClient
import java.util.Locale

/**
 * Phase 2 - Step 3: stream a WIRELESS camera (Director-selected MJPEG feed) to YouTube RTMPS.
 * Pipeline: MjpegClient -> JPEG decode -> 720x1280 ARGB pixels -> BufferVideoSource.setBuffer
 * -> GenericStream (GL preview + H264 encode) -> RTMPS. Audio = THIS phone's microphone.
 * BufferVideoSource lives in RootEncoder's encoder module (no new dependency).
 * Custom source is passed via the 4-arg GenericStream constructor because the default
 * Camera2Source rejects portrait heights in prepareVideo.
 */
class RemoteStreamActivity : AppCompatActivity(), ConnectChecker {

    companion object {
        const val EXTRA_URL = "feed_url"
        const val EXTRA_NAME = "feed_name"
        private const val OUT_W = 720
        private const val OUT_H = 1280
        private const val V_BITRATE = 3500 * 1024
    }

    private lateinit var binding: ActivityRemoteStreamBinding
    private lateinit var stream: GenericStream
    private lateinit var source: BufferVideoSource
    private lateinit var client: MjpegClient
    private var prepared = false
    private val pixels = IntArray(OUT_W * OUT_H)

    private val prefs by lazy { getSharedPreferences("trinetra_stream", Context.MODE_PRIVATE) }
    private val corePerms = arrayOf(Manifest.permission.RECORD_AUDIO)

    private fun permsToRequest(): Array<String> =
        if (Build.VERSION.SDK_INT >= 33) corePerms + Manifest.permission.POST_NOTIFICATIONS else corePerms

    private val stopReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) {
            if (i?.action == StreamService.ACTION_STOP) { stopLive(); stopStreamService() }
        }
    }

    private val permLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            if (result[Manifest.permission.RECORD_AUDIO] == true) {
                if (!prepared) prepared = prepareStream()
                startPreviewAuto()
            } else {
                setStatus("PERMISSION NEEDED"); toast(getString(R.string.perm_needed))
            }
            if (Build.VERSION.SDK_INT >= 33 && result[Manifest.permission.POST_NOTIFICATIONS] == true
                && stream.isStreaming) startStreamService()
        }

    private val notifLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted && stream.isStreaming) startStreamService()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRemoteStreamBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val feedUrl = intent.getStringExtra(EXTRA_URL) ?: run { finish(); return }
        binding.tvName.text = intent.getStringExtra(EXTRA_NAME) ?: getString(R.string.remote_title)

        source = BufferVideoSource(BufferVideoSource.Format.ARGB, V_BITRATE)
        stream = GenericStream(this, this, source, MicrophoneSource())
        stream.getStreamClient().setReTries(3)
        prepared = prepareStream()

        client = MjpegClient(feedUrl) { jpeg ->
            val bmp = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size) ?: return@MjpegClient
            val scaled = if (bmp.width != OUT_W || bmp.height != OUT_H)
                Bitmap.createScaledBitmap(bmp, OUT_W, OUT_H, true) else bmp
            scaled.getPixels(pixels, 0, OUT_W, 0, 0, OUT_W, OUT_H)
            source.setBuffer(pixels)
            if (scaled !== bmp) scaled.recycle()
            bmp.recycle()
        }
        client.start()

        binding.etUrl.setText(prefs.getString("last_url", ""))
        binding.btnStart.setOnClickListener { startLive() }
        binding.btnStop.setOnClickListener { stopLive(); stopStreamService() }

        ContextCompat.registerReceiver(
            this, stopReceiver, IntentFilter(StreamService.ACTION_STOP), ContextCompat.RECEIVER_NOT_EXPORTED
        )

        setLiveUi(false)
        setStatus(getString(R.string.status_idle))
        if (!hasPermissions() || !notifGranted()) permLauncher.launch(permsToRequest())
    }

    private fun prepareStream(): Boolean = try {
        // Frames are ALREADY upright portrait -> rotation = 0.
        stream.prepareVideo(OUT_W, OUT_H, V_BITRATE, rotation = 0) &&
            stream.prepareAudio(44100, true, 128 * 1024)
    } catch (e: IllegalArgumentException) { toast(getString(R.string.encoder_error)); false }

    override fun onResume() {
        super.onResume()
        if (prepared) startPreviewAuto()
    }

    private fun startPreviewAuto() {
        if (!prepared || stream.isOnPreview) return
        stream.startPreview(binding.surfaceView, true)
        if (!stream.isStreaming) setStatus("PREVIEW")
    }

    override fun onDestroy() {
        unregisterReceiver(stopReceiver)
        stopStreamService()
        client.stop()
        stream.release()
        super.onDestroy()
    }

    private fun startLive() {
        val url = binding.etUrl.text.toString().trim()
        if (!url.startsWith("rtmp://") && !url.startsWith("rtmps://")) { toast(getString(R.string.invalid_url)); return }
        if (!hasPermissions()) { permLauncher.launch(permsToRequest()); return }
        if (!notifGranted()) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        if (!prepared) { prepared = prepareStream(); if (!prepared) return }
        prefs.edit().putString("last_url", url).apply()
        if (!stream.isStreaming) { setStatus("CONNECTING"); stream.startStream(url) }
    }

    private fun stopLive() { if (stream.isStreaming) stream.stopStream() }

    private fun startStreamService() {
        ContextCompat.startForegroundService(this,
            Intent(this, StreamService::class.java).putExtra(StreamService.EXTRA_MIC_ONLY, true))
    }

    private fun stopStreamService() { stopService(Intent(this, StreamService::class.java)) }

    private fun hasPermissions(): Boolean = corePerms.all {
        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
    }

    private fun notifGranted(): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun setLiveUi(live: Boolean) {
        binding.btnStart.isEnabled = !live
        binding.btnStop.isEnabled = live
        binding.etUrl.isEnabled = !live
        binding.tvLiveBadge.visibility = if (live) View.VISIBLE else View.GONE
        if (live) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun setStatus(text: String) {
        binding.tvStatus.text = text
        val active = text == "LIVE" || text == "CONNECTING" || text == "RETRYING"
        binding.tvStatus.setTextColor(ContextCompat.getColor(this, if (active) R.color.saffron else R.color.white_60))
    }

    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_LONG).show()

    override fun onConnectionStarted(url: String) = runOnUiThread { setStatus("CONNECTING") }
    override fun onConnectionSuccess() = runOnUiThread { setStatus("LIVE"); setLiveUi(true); startStreamService() }
    override fun onConnectionFailed(reason: String) = runOnUiThread {
        if (stream.getStreamClient().reTry(3000, reason, null)) setStatus("RETRYING")
        else { stopLive(); stopStreamService(); setLiveUi(false); setStatus("ERROR"); toast(reason) }
    }
    override fun onDisconnect() = runOnUiThread {
        stopStreamService(); setLiveUi(false)
        setStatus(if (stream.isOnPreview) "PREVIEW" else "IDLE")
        binding.tvBitrate.text = getString(R.string.bitrate_idle)
    }
    override fun onAuthError() = runOnUiThread {
        stopLive(); stopStreamService(); setLiveUi(false); setStatus("AUTH ERROR"); toast(getString(R.string.auth_error))
    }
    override fun onAuthSuccess() = runOnUiThread { setStatus("CONNECTING") }
    override fun onNewBitrate(bitrate: Long) = runOnUiThread {
        binding.tvBitrate.text = if (bitrate >= 1_000_000) String.format(Locale.US, "%.2f Mbps", bitrate / 1_000_000.0)
        else String.format(Locale.US, "%d kbps", bitrate / 1000)
    }
}
