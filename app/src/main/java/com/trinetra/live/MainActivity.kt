package com.trinetra.live

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.trinetra.live.databinding.ActivityMainBinding

/** Dashboard shell. Version bottom-corner; routes to YouTube live + Phase 2 link modes. */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.tvVersion.text = BuildConfig.VERSION_NAME
        binding.btnNext.setOnClickListener { startActivity(Intent(this, StreamActivity::class.java)) }
        binding.btnCamera.setOnClickListener { startActivity(Intent(this, CameraSenderActivity::class.java)) }
        binding.btnDirector.setOnClickListener { startActivity(Intent(this, DirectorActivity::class.java)) }
    }
}
