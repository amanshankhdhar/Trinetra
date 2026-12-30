package com.trinetra.live

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.WebView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.trinetra.live.databinding.ActivityDirectorBinding
import com.trinetra.live.net.NetUtil

/**
 * Phase 2 - Step 1: DIRECTOR (receiver). Enter sender IP, render its MJPEG feed in a WebView.
 * NSD auto-discovery + multi-grid arrive in Step 2.
 */
class DirectorActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDirectorBinding

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDirectorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.webView.settings.javaScriptEnabled = false
        binding.webView.settings.loadWithOverviewMode = true
        binding.webView.settings.useWideViewPort = true
        binding.webView.setBackgroundColor(0xFF000000.toInt())

        binding.btnConnect.setOnClickListener {
            val ip = binding.etIp.text.toString().trim()
            if (ip.isEmpty()) { toast(getString(R.string.invalid_url)); return@setOnClickListener }
            val url = "http://$ip:${NetUtil.PORT}/"
            val html = "<html><body style='margin:0;background:#000'>" +
                "<img src='$url' style='width:100%;display:block'/></body></html>"
            binding.webView.loadDataWithBaseURL(null, html, "text/html", "utf-8", null)
            binding.tvDirectorStatus.text = getString(R.string.director_connecting, ip)
        }
    }

    override fun onDestroy() {
        binding.webView.destroy()
        super.onDestroy()
    }

    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_LONG).show()
}
