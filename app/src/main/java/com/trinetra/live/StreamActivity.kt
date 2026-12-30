package com.trinetra.live

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.pedro.common.ConnectChecker
import com.pedro.encoder.input.sources.video.Camera2Source
import com.pedro.library.generic.GenericStream
import com.trinetra.live.databinding.ActivityStreamBinding
import java.util.Locale

/**
 * Phase 1 - Step 3 (notification fix): background/screen-off streaming via foreground service.
 * Notification permission is requested UP-FRONT with camera/mic (so it is granted before the
 * service posts its notification), and re-posted on grant. Fixes "allowed but no notification".
 */
class StreamActivity : AppCompatActivity(), ConnectChecker {

    private lateinit var binding: ActivityStreamBinding
    private lateinit var stream: GenericStream
    private var prepared = false

    private val prefs by lazy { getSharedPreferences("trinetra_stream", Context.MODE_PRIVATE) }
    private val corePerms = arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)

    private fun permsToRequest(): Array<String> =
        if (Build.VERSION.SDK_INT >= 33) corePerms + Manifest.permission.POST_NOTIFICATIONS else corePerms

    private val stopReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) {
            if (i?.action == StreamService.ACTION_STOP) { stopLive(); stopStreamService() }
        }
    }

    private val permLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            if (result[Manifest.permission.CAMERA] == true && result[Manifest.permission.RECORD_AUDIO] == true) {
                startPreviewAuto()
            } else {
                setStatus("PERMISSION NEEDED"); toast(getString(R.string.perm_needed))
            }
            // If notification permission just granted while live, re-post the FGS notification.
            if (Build.VERSION.SDK_INT >= 33 && result[Manifest.permission.POST_NOTIFICATIONS] == true
                && stream.isStreaming) {
                startStreamService()
            }
        }

    private val notifLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted && stream.isStreaming) startStreamService()
        }

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStreamBinding.inflate(layoutInflater)
        setContentView(binding.root)

        stream = GenericStream(this, this)
        stream.getStreamClient().setReTries(3)
        prepared = prepareStream()

        binding.etUrl.setText(prefs.getString("last_url", ""))
        binding.btnStart.setOnClickListener { startLive() }
        binding.btnStop.setOnClickListener { stopLive(); stopStreamService() }
        binding.btnSwitch.setOnClickListener { switchCamera() }
        binding.surfaceView.setOnTouchListener { v, e ->
            if (e.action == MotionEvent.ACTION_UP) {
                (stream.videoSource as? Camera2Source)?.tapToFocus(v, e); v.performClick()
            }
            true
        }

        ContextCompat.registerReceiver(
            this, stopReceiver, IntentFilter(StreamService.ACTION_STOP), ContextCompat.RECEIVER_NOT_EXPORTED
        )

        setLiveUi(false)
        setStatus(getString(R.string.status_idle))
        // Request camera + mic + notifications together, BEFORE any streaming.
        if (!hasPermissions() || !notifGranted()) permLauncher.launch(permsToRequest())
    }

    private fun prepareStream(): Boolean = try {
        stream.prepareVideo(1920, 1080, 4500 * 1024, rotation = 90) &&
            stream.prepareAudio(44100, true, 128 * 1024)
    } catch (e: IllegalArgumentException) { toast(getString(R.string.encoder_error)); false }

    override fun onResume() {
        super.onResume()
        if (hasPermissions() && prepared) startPreviewAuto()
    }

    private fun startPreviewAuto() {
        if (!prepared || stream.isOnPreview) return
        stream.startPreview(binding.surfaceView, true)
        (stream.videoSource as? Camera2Source)?.enableAutoFocus()
        if (!stream.isStreaming) setStatus("PREVIEW")
    }

    override fun onDestroy() {
        unregisterReceiver(stopReceiver)
        stopStreamService()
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
        ContextCompat.startForegroundService(this, Intent(this, StreamService::class.java))
    }

    private fun stopStreamService() { stopService(Intent(this, StreamService::class.java)) }

    private fun switchCamera() {
        try {
            (stream.videoSource as? Camera2Source)?.switchCamera()
            (stream.videoSource as? Camera2Source)?.enableAutoFocus()
        } catch (e: Exception) { toast(getString(R.string.switch_error)) }
    }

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
        keepScreenOn(live)
    }

    private fun setStatus(text: String) {
        binding.tvStatus.text = text
        val active = text == "LIVE" || text == "CONNECTING" || text == "RETRYING"
        binding.tvStatus.setTextColor(ContextCompat.getColor(this, if (active) R.color.saffron else R.color.white_60))
    }

    private fun keepScreenOn(on: Boolean) {
        if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_LONG).show()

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
