
package com.trinetra.live

import android.annotation.SuppressLint
import android.content.Intent
import android.media.MediaPlayer
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.trinetra.live.databinding.ActivitySplashBinding

/**
 * Phase 1.5 premium splash (1.5 s). Optional intro sound: resolved by name at runtime
 * (R.raw.trinetra_intro) so the app builds & runs even when no audio file is present.
 * Ends with finish() + fade-to-black already done in the view -> no ghost under MainActivity.
 */
@SuppressLint("CustomSplashScreen")
class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding
    private var navigated = false
    private var player: MediaPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        playIntroSound()
        binding.auraBlink.onFinished = { openMain() }
        binding.auraBlink.start()
    }

    private fun playIntroSound() {
        val resId = resources.getIdentifier("trinetra_intro", "raw", packageName)
        if (resId == 0) return
        try {
            player = MediaPlayer.create(this, resId)
            player?.setOnCompletionListener { mp -> mp.release(); player = null }
            player?.start()
        } catch (e: Exception) {
            try { player?.release() } catch (_: Exception) {}
            player = null
        }
    }

    @Suppress("DEPRECATION")
    private fun openMain() {
        if (navigated || isFinishing) return
        navigated = true
        stopPlayer()
        startActivity(Intent(this, MainActivity::class.java))
        overridePendingTransition(R.anim.tn_fade_in, 0)
        finish()
    }

    private fun stopPlayer() {
        try { player?.stop(); player?.release() } catch (_: Exception) {}
        player = null
    }

    override fun onDestroy() {
        stopPlayer()
        super.onDestroy()
    }
}
