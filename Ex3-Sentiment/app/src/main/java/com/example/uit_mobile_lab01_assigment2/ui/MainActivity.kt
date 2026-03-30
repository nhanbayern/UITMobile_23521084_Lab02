package com.example.uit_mobile_lab01_assigment2.ui

import android.os.Bundle
import android.widget.Button
import android.widget.ProgressBar
import android.widget.RadioGroup
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.uit_mobile_lab01_assigment2.R
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText

class MainActivity : AppCompatActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val sentenceInput = findViewById<TextInputEditText>(R.id.sentenceInput)
        val providerRadioGroup = findViewById<RadioGroup>(R.id.providerRadioGroup)
        val analyzeButton = findViewById<Button>(R.id.analyzeButton)
        val resultCard = findViewById<MaterialCardView>(R.id.resultCard)
        val emojiTextView = findViewById<TextView>(R.id.emojiTextView)
        val sentimentValueTextView = findViewById<TextView>(R.id.sentimentValueTextView)
        val errorTextView = findViewById<TextView>(R.id.errorTextView)
        val loadingProgressBar = findViewById<ProgressBar>(R.id.loadingProgressBar)

        providerRadioGroup.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                R.id.geminiRadioButton -> viewModel.setProvider(SentimentProvider.GEMINI)
                R.id.phobertRadioButton -> viewModel.setProvider(SentimentProvider.PHOBERT)
            }
        }

        analyzeButton.setOnClickListener {
            val sentence = sentenceInput.text.toString()
            viewModel.analyzeSentiment(sentence)
        }

        viewModel.sentimentResult.observe(this) { result ->
            resultCard.visibility = android.view.View.VISIBLE
            resultCard.setCardBackgroundColor(result.colorResId)
            emojiTextView.text = result.emoji
            sentimentValueTextView.text = result.sentiment
            errorTextView.visibility = android.view.View.GONE
        }

        viewModel.error.observe(this) { error ->
            if (!error.isNullOrEmpty()) {
                errorTextView.text = error
                errorTextView.visibility = android.view.View.VISIBLE
                resultCard.visibility = android.view.View.GONE
            }
        }

        viewModel.loading.observe(this) { isLoading ->
            analyzeButton.isEnabled = !isLoading
            loadingProgressBar.visibility = if (isLoading) android.view.View.VISIBLE else android.view.View.GONE
        }
    }
}
