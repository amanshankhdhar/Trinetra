package com.trinetra.live

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Bundle
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.trinetra.live.databinding.ActivityDirectorBinding
import com.trinetra.live.net.NetUtil

/**
 * Phase 2 - Step 1 (v0.2.1 fix): DIRECTOR receiver.
 * Loads the sender's MJPEG http:// stream in a WebView exactly like Chrome:
 *  - normalizes input (IP / IP:PORT / http://IP:PORT) so the port is never doubled
 *  - mixedContentMode ALWAYS_ALLOW + same-origin baseUrl + manifest cleartext
 *  - WebViewClient updates status (no stuck "Connecting...")
 */
class DirectorActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDirectorBinding

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDirectorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val s = binding.webView.settings
        s.javaScriptEnabled = false
        s.loadWithOverviewMode = true
        s.useWideViewPort = true
        s.setSupportZoom(false)
        s.cacheMode = WebSettings.LOAD_NO_CACHE
        s.blockNetworkImage = false
        // KEY FIX: allow http subresources inside the wrapper page (default NEVER_ALLOW blocks them).
        s.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        binding.webView.setBackgroundColor(0xFF000000.toInt())

        binding.webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                binding.tvDirectorStatus.text = getString(R.string.director_connecting, url ?: "")
                binding.tvDirectorStatus.setTextColor(ContextCompat.getColor(this@DirectorActivity, R.color.white_60))
            }
            override fun onPageFinished(view: WebView?, url: String?) {
                binding.tvDirectorStatus.text = getString(R.string.director_live)
                binding.tvDirectorStatus.setTextColor(ContextCompat.getColor(this@DirectorActivity, R.color.saffron))
            }
            override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                if (request?.isForMainFrame == true) {
                    binding.tvDirectorStatus.text = getString(R.string.director_error)
                    binding.tvDirectorStatus.setTextColor(ContextCompat.getColor(this@DirectorActivity, R.color.saffron))
                }
            }
        }

        binding.btnConnect.setOnClickListener {
            val url = normalize(binding.etIp.text.toString())
            if (url == null) { toast(getString(R.string.invalid_url)); return@setOnClickListener }
            val html = "<html><head><meta name='viewport' content='width=device-width,initial-scale=1'></head>" +
                "<body style='margin:0;background:#000'>" +
                "<img src='$url' style='width:100%;height:auto;display:block'/></body></html>"
            // baseUrl = same http origin -> img is same-origin (not mixed); cleartext allowed by manifest.
            binding.webView.loadDataWithBaseURL(url, html, "text/html", "utf-8", null)
        }
    }

    /** Accepts "IP", "IP:PORT", "http(s)://IP:PORT/path". Never doubles the port. */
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
        binding.webView.destroy()
        super.onDestroy()
    }

    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_LONG).show()
}
