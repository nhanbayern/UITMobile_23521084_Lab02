package com.example.uit_mobile_lab01_assigment2.ui

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.uit_mobile_lab01_assigment2.BuildConfig
import com.example.uit_mobile_lab01_assigment2.data.SentimentApi
import com.example.uit_mobile_lab01_assigment2.data.SentimentRepository
import com.example.uit_mobile_lab01_assigment2.model.SentimentResult
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import okhttp3.Interceptor
import okhttp3.ResponseBody

enum class SentimentProvider {
    GEMINI,
    PHOBERT
}

class MainViewModel : ViewModel() {
    private val _sentimentResult = MutableLiveData<SentimentResult>()
    val sentimentResult: LiveData<SentimentResult> = _sentimentResult

    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading

    private val _error = MutableLiveData<String?>(null)
    val error: LiveData<String?> = _error

    private val _provider = MutableLiveData(SentimentProvider.GEMINI)
    val provider: LiveData<SentimentProvider> = _provider

    private val repository: SentimentRepository

    init {
        Log.d("MainViewModel", "Initializing Retrofit with Gemini key length: ${BuildConfig.GEMINI_API_KEY.length}")

        val logging = HttpLoggingInterceptor { message ->
            Log.d("OkHttp", message)
        }.apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        val jsonInterceptor = Interceptor { chain ->
            val request = chain.request()
            val requestBodyStr = request.body?.let { body ->
                val buffer = okio.Buffer()
                body.writeTo(buffer)
                buffer.readUtf8()
            } ?: ""

            val reqLog = """{"type":"HTTP_REQUEST","method":"${request.method}","url":"${request.url}","body":${if (requestBodyStr.isEmpty()) "null" else requestBodyStr}}"""
            Log.d("HTTP_JSON", reqLog)

            val response = chain.proceed(request)
            val respBodyStr = response.body?.string() ?: ""
            val respLog = """{"type":"HTTP_RESPONSE","code":${response.code},"message":"${response.message}","body":${if (respBodyStr.isEmpty()) "null" else respBodyStr}}"""
            Log.d("HTTP_JSON", respLog)

            response.newBuilder()
                .body(ResponseBody.create(response.body?.contentType(), respBodyStr))
                .build()
        }

        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(jsonInterceptor)
            .addInterceptor(logging)
            .build()

        val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            explicitNulls = false
        }
        val contentType = "application/json".toMediaType()

        val geminiRetrofit = Retrofit.Builder()
            .baseUrl("https://generativelanguage.googleapis.com/")
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()

        val phoBertRetrofit = Retrofit.Builder()
            .baseUrl("https://router.huggingface.co/")
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()

        val geminiApi = geminiRetrofit.create(SentimentApi::class.java)
        val phoBertApi = phoBertRetrofit.create(SentimentApi::class.java)
        repository = SentimentRepository(geminiApi, phoBertApi)
    }

    fun setProvider(provider: SentimentProvider) {
        _provider.value = provider
    }

    fun analyzeSentiment(sentence: String) {
        if (sentence.isBlank()) {
            _error.value = "Please enter a sentence"
            return
        }

        Log.d("MainViewModel", "Analyzing sentiment for: $sentence with provider ${_provider.value}")
        viewModelScope.launch {
            _loading.value = true
            _error.value = ""
            try {
                val result = when (_provider.value ?: SentimentProvider.GEMINI) {
                    SentimentProvider.GEMINI -> repository.analyzeSentiment(sentence)
                    SentimentProvider.PHOBERT -> repository.analyzeSentimentPhoBert(sentence)
                }
                _sentimentResult.value = result
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error in analyzeSentiment: ${e.message}", e)
                _error.value = e.message ?: "An error occurred"
            } finally {
                _loading.value = false
            }
        }
    }
}
