package com.trinetra.live

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.trinetra.live.databinding.ActivityMainBinding

/** Dashboard shell. Installed build version shown bottom-corner from BuildConfig. */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.tvVersion.text = BuildConfig.VERSION_NAME
        binding.btnNext.setOnClickListener {
            startActivity(Intent(this, StreamActivity::class.java))
        }
    }
}
