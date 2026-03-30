package com.example.uit_mobile_lab01_assigment2

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.uit_mobile_lab01_assigment2.ui.MainViewModel
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText

class MainActivity : AppCompatActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val sentenceInput = findViewById<TextInputEditText>(R.id.sentenceInput)
        val analyzeButton = findViewById<Button>(R.id.analyzeButton)
        val resultCard = findViewById<MaterialCardView>(R.id.resultCard)
        val emojiTextView = findViewById<TextView>(R.id.emojiTextView)
        val sentimentValueTextView = findViewById<TextView>(R.id.sentimentValueTextView)
        val errorTextView = findViewById<TextView>(R.id.errorTextView)
        val loadingProgressBar = findViewById<ProgressBar>(R.id.loadingProgressBar)

        analyzeButton.setOnClickListener {
            val sentence = sentenceInput.text.toString()
            viewModel.analyzeSentiment(sentence)
        }

        viewModel.sentimentResult.observe(this) { result ->
            resultCard.visibility = View.VISIBLE
            errorTextView.visibility = View.GONE
            emojiTextView.text = result.emoji
            sentimentValueTextView.text = result.sentiment
            resultCard.setCardBackgroundColor(result.colorResId)
        }

        viewModel.loading.observe(this) { isLoading ->
            loadingProgressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
            analyzeButton.isEnabled = !isLoading
        }

        viewModel.error.observe(this) { errorMessage ->
            if (errorMessage != null) {
                resultCard.visibility = View.GONE
                errorTextView.visibility = View.VISIBLE
                errorTextView.text = errorMessage
            }
        }
    }
}

