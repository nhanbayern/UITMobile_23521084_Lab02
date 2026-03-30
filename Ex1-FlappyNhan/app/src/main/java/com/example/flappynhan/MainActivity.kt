package com.example.flappynhan

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import com.example.flappynhan.ui.GameView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val btnManual = findViewById<Button>(R.id.btn_manual)
        val btnAi = findViewById<Button>(R.id.btn_ai)

        btnManual.setOnClickListener {
            startGame(false)
        }

        btnAi.setOnClickListener {
            startGame(true)
        }
    }

    private fun startGame(isAi: Boolean) {
        val intent = Intent(this, GameActivity::class.java)
        intent.putExtra("isAi", isAi)
        startActivity(intent)
    }
}