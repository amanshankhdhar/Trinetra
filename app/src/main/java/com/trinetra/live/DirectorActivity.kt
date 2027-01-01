package com.trinetra.live

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.webkit.WebSettings
import android.webkit.WebView
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.trinetra.live.databinding.ActivityDirectorBinding
import com.trinetra.live.net.NetUtil
import com.trinetra.live.net.NsdScanner

/**
 * Phase 2 - Step 3: DIRECTOR. object-fit:cover fills cells (no black bars).
 * Tap a tile to SELECT it (saffron border) -> LIVE button streams that camera to YouTube
 * via RemoteStreamActivity (BufferVideoSource bridge).
 */
class DirectorActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDirectorBinding
    private lateinit var scanner: NsdScanner
    private val feeds = arrayOfNulls<Feed>(4)
    private lateinit var cells: List<FrameLayout>
    private val chipNames = mutableSetOf<String>()
    private var scanning = false
    private var selected = -1

    private class Feed(val name: String, val url: String, val webView: WebView)

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDirectorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        cells = listOf(binding.cell0, binding.cell1, binding.cell2, binding.cell3)
        cells.forEachIndexed { i, cell -> cell.setOnClickListener { select(i) } }

        scanner = NsdScanner(this).apply {
            onFound = { name, host, port -> addChip(name, host, port) }
            onLost = { name -> removeChip(name) }
            onScanState = { active ->
                scanning = active
                binding.btnScan.text = getString(if (active) R.string.btn_scan_stop else R.string.btn_scan)
            }
        }

        binding.btnScan.setOnClickListener { if (scanning) scanner.stop() else scanner.start() }
        binding.btnConnect.setOnClickListener {
            val url = normalize(binding.etIp.text.toString())
            if (url == null) { toast(getString(R.string.invalid_url)); return@setOnClickListener }
            addFeed(binding.etIp.text.toString().trim(), url)
        }
        binding.btnGoLive.setOnClickListener {
            val f = feeds.getOrNull(selected)
            if (f == null) { toast(getString(R.string.no_selection)); return@setOnClickListener }
            startActivity(Intent(this, RemoteStreamActivity::class.java)
                .putExtra(RemoteStreamActivity.EXTRA_URL, f.url)
                .putExtra(RemoteStreamActivity.EXTRA_NAME, f.name))
        }
        updateStatus()
        updateGoLive()
    }

    private fun select(slot: Int) {
        if (feeds[slot] == null) return
        selected = slot
        cells.forEachIndexed { i, cell ->
            cell.foreground = if (i == slot)
                ContextCompat.getDrawable(this, R.drawable.bg_cell_selected) else null
        }
        updateGoLive()
    }

    private fun updateGoLive() {
        val f = feeds.getOrNull(selected)
        binding.btnGoLive.isEnabled = f != null
        binding.btnGoLive.text = if (f != null)
            getString(R.string.btn_go_live_named, f.name) else getString(R.string.btn_go_live)
    }

    private fun addChip(name: String, host: String, port: Int) {
        if (chipNames.contains(name)) return
        chipNames.add(name)
        val chip = Button(this).apply {
            tag = name
            text = "$name\n$host:$port"
            isAllCaps = false
            textSize = 11f
            minHeight = 0
            minimumHeight = 0
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setBackgroundResource(R.drawable.bg_button_outline)
            setTextColor(ContextCompat.getColor(context, R.color.white))
            setOnClickListener { addFeed(name, "http://$host:$port/") }
        }
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        lp.rightMargin = dp(8)
        binding.chipRow.addView(chip, lp)
    }

    private fun removeChip(name: String) {
        chipNames.remove(name)
        for (i in 0 until binding.chipRow.childCount) {
            val v = binding.chipRow.getChildAt(i)
            if (v.tag == name) { binding.chipRow.removeViewAt(i); break }
        }
    }

    private fun addFeed(name: String, url: String) {
        if (feeds.any { it != null && it.url == url }) return
        val slot = feeds.indexOfFirst { it == null }
        if (slot == -1) { toast(getString(R.string.max_feeds)); return }

        val cell = cells[slot]
        (cell.getChildAt(0) as TextView).visibility = View.GONE

        val wv = makeWebView(url)
        cell.addView(wv, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        val label = TextView(this).apply {
            text = name
            textSize = 10f
            setTextColor(ContextCompat.getColor(context, R.color.white_60))
            typeface = ResourcesCompat.getFont(context, R.font.poppins_medium)
        }
        val labelLp = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT)
        labelLp.gravity = Gravity.BOTTOM or Gravity.START
        labelLp.setMargins(dp(6), dp(6), dp(6), dp(6))
        cell.addView(label, labelLp)

        val remove = TextView(this).apply {
            text = "✕"
            textSize = 14f
            setPadding(dp(10), dp(6), dp(10), dp(6))
            setTextColor(ContextCompat.getColor(context, R.color.saffron))
            setOnClickListener { removeFeed(slot) }
        }
        val removeLp = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT)
        removeLp.gravity = Gravity.TOP or Gravity.END
        cell.addView(remove, removeLp)

        feeds[slot] = Feed(name, url, wv)
        if (selected == -1) select(slot)
        updateStatus()
    }

    private fun removeFeed(slot: Int) {
        val f = feeds[slot] ?: return
        val cell = cells[slot]
        f.webView.stopLoading()
        f.webView.destroy()
        while (cell.childCount > 1) cell.removeViewAt(1)
        (cell.getChildAt(0) as TextView).visibility = View.VISIBLE
        cell.foreground = null
        feeds[slot] = null
        if (selected == slot) selected = -1
        updateStatus()
        updateGoLive()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun makeWebView(url: String): WebView {
        val wv = WebView(this)
        wv.settings.javaScriptEnabled = false
        wv.settings.loadWithOverviewMode = true
        wv.settings.useWideViewPort = true
        wv.settings.cacheMode = WebSettings.LOAD_NO_CACHE
        wv.settings.blockNetworkImage = false
        wv.settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        wv.setBackgroundColor(0xFF000000.toInt())
        // object-fit:cover -> portrait feed fills the cell cleanly, center-cropped, no black bars.
        val html = "<html><head><meta name='viewport' content='width=device-width,initial-scale=1'>" +
            "<style>html,body{margin:0;height:100%;background:#000}" +
            "img{width:100%;height:100%;object-fit:cover;display:block}</style></head>" +
            "<body><img src='$url'/></body></html>"
        wv.loadDataWithBaseURL(url, html, "text/html", "utf-8", null)
        return wv
    }

    private fun updateStatus() {
        val n = feeds.count { it != null }
        binding.tvDirectorStatus.text = getString(R.string.feeds_count, n)
        binding.tvDirectorStatus.setTextColor(ContextCompat.getColor(
            this, if (n > 0) R.color.saffron else R.color.white_60))
    }

    private fun normalize(input: String): String? {
        var s = input.trim()
        if (s.isEmpty()) return null
        s = s.removePrefix("http://").removePrefix("https://")
        s = s.substringBefore('/')
        if (s.isEmpty()) return null
        val host = s.substringBefore(':')
        if (host.isEmpty()) return null
        val port = if (s.contains(':')) (s.substringAfter(':').toIntOrNull() ?: return null) else NetUtil.PORT
        return "http://$host:$port/"
    }

    override fun onDestroy() {
        scanner.stop()
        for (i in feeds.indices) removeFeed(i)
        super.onDestroy()
    }

    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_LONG).show()
}
