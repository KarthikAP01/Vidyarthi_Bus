package com.vbus.app.ui.main

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.vbus.app.data.model.Alternative
import com.vbus.app.databinding.ActivityAlternativesBinding

class AlternativesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAlternativesBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAlternativesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        setupRecyclerView()
    }

    private fun setupRecyclerView() {
        val mockData = listOf(
            Alternative("1", "City Express", "101B", "5550123"),
            Alternative("2", "Metro Transit", "202", "5550456"),
            Alternative("3", "Rapid Bus", "45A", "5550789"),
            Alternative("4", "Shuttle Service", "S1", "5551011")
        )

        binding.rvAlternatives.apply {
            layoutManager = LinearLayoutManager(this@AlternativesActivity)
            adapter = AlternativeAdapter(mockData)
            setHasFixedSize(true)
        }
    }
}
