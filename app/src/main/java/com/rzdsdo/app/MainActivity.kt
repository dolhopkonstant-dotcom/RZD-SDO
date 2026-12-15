package com.rzdsdo.app

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {

    private val executor = Executors.newSingleThreadExecutor()

    private lateinit var root: LinearLayout
    private lateinit var questionInput: EditText
    private lateinit var apiInput: EditText
    private lateinit var answerView: TextView
    private lateinit var historyView: LinearLayout
    private lateinit var statusView: TextView

    private var selectedImage: Uri? = null

    private val prefs by lazy {
        getSharedPreferences("rzd_sdo", MODE_PRIVATE)
    }

    private val imagePicker =
        registerForActivityResult(
            ActivityResultContracts.GetContent()
        ) { uri ->
            selectedImage = uri

            statusView.text = if (uri != null) {
                "Фотография выбрана"
            } else {
                "Фотография не выбрана"
            }
        }

    private val speechLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->

            if (result.resultCode == RESULT_OK) {

                val text = result.data
                    ?.getStringArrayListExtra(
                        RecognizerIntent.EXTRA_RESULTS
                    )
                    ?.firstOrNull()

                if (!text.isNullOrBlank()) {
                    questionInput.setText(text)
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        buildInterface()
        loadHistory()
    }

    private fun buildInterface() {

        val scroll = ScrollView(this)

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 35, 32, 35)
            setBackgroundColor(0xFF101010.toInt())
        }

        scroll.isFillViewport = true
        scroll.addView(root)

        setContentView(scroll)

        addText(
            "RZD SDO",
            30f,
            0xFFFF3030.toInt()
        )

        addText(
            "AI-помощник по обучению СДО РЖД",
            15f
        )

        addText("Ключ Gemini API", 18f)

        apiInput = EditText(this).apply {
            hint = "Вставь API-ключ"
            setSingleLine(true)
            setText(prefs.getString("api_key", ""))
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFF999999.toInt())
            setBackgroundColor(0xFF252525.toInt())
        }

        root.addView(apiInput, params())

        val saveKeyButton = makeButton("СОХРАНИТЬ КЛЮЧ")

        saveKeyButton.setOnClickListener {
            val key = apiInput.text.toString().trim()

            if (key.isEmpty()) {
                toast("Введи API-ключ")
            } else {
                prefs.edit()
                    .putString("api_key", key)
                    .apply()

                toast("Ключ сохранён")
            }
        }

        root.addView(saveKeyButton, params())

        addText("Твой вопрос", 19f)

        questionInput = EditText(this).apply {
            hint = "Напиши вопрос по СДО РЖД..."
            minLines = 3
            gravity = Gravity.TOP
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFF999999.toInt())
            setBackgroundColor(0xFF252525.toInt())
        }

        root.addView(questionInput, params())

        // Кнопка выбора фотографии

        val photoButton = makeButton("ВЫБРАТЬ ФОТО")

        photoButton.setOnClickListener {
            imagePicker.launch("image/*")
        }

        root.addView(photoButton, params())

        // Голосовой ввод

        val voiceButton = makeButton("ГОЛОСОВОЙ ВВОД")

        voiceButton.setOnClickListener {
            startVoiceInput()
        }

        root.addView(voiceButton, params())

        statusView = addText(
            "Фотография не выбрана",
            13f
        )

        // Отправка вопроса

        val sendButton = makeButton("ОТПРАВИТЬ ВОПРОС")

        sendButton.setOnClickListener {
            sendQuestion()
        }

        root.addView(sendButton, params())

        addText("Ответ помощника", 20f)

        answerView = addText(
            "Здесь появится ответ Gemini.",
            16f
        )

        addText("История вопросов", 20f)

        // Очистка истории

        val clearButton = makeButton("ОЧИСТИТЬ ИСТОРИЮ")

        clearButton.setOnClickListener {
            prefs.edit()
                .remove("history")
                .apply()

            loadHistory()
            toast("История очищена")
        }

        root.addView(clearButton, params())

        historyView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        root.addView(historyView, params())
    }

    private fun addText(
        value: String,
        size: Float,
        color: Int = 0xFFFFFFFF.toInt()
    ): TextView {

        val view = TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            setPadding(0, 14, 0, 14)
        }

        root.addView(view, params())

        return view
    }

    private fun makeButton(value: String): Button {

        return Button(this).apply {
            text = value
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xFFB71C1C.toInt())
        }
    }

    private fun params(): LinearLayout.LayoutParams {

        return LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = 12
        }
    }

    // Голосовой ввод

    private fun startVoiceInput() {

        val intent = Intent(
            RecognizerIntent.ACTION_RECOGNIZE_SPEECH
        ).apply {

            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )

            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE,
                "ru-RU"
            )

            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                "Продиктуй вопрос"
            )
        }

        try {
            speechLauncher.launch(intent)
        } catch (e: Exception) {
            toast("Голосовой ввод недоступен")
        }
    }

    // Отправка вопроса

    private fun sendQuestion() {

        val question = questionInput.text.toString().trim()
        val key = apiInput.text.toString().trim()

        val imageUri = selectedImage

        if (key.isEmpty()) {
            toast("Сначала введи API-ключ Gemini")
            return
        }

        if (question.isEmpty() && imageUri == null) {
            toast("Напиши вопрос или выбери фотографию")
            return
        }

        prefs.edit()
            .putString("api_key", key)
            .apply()

        answerView.text = "Gemini анализирует запрос..."

        selectedImage = null
        statusView.text = "Фотография не выбрана"

        executor.execute {

            try {

                val answer = askGemini(
                    key,
                    question,
                    imageUri
                )

                runOnUiThread {

                    answerView.text = answer

                    saveHistory(
                        question,
                        answer
                    )

                    loadHistory()
                }

            } catch (e: Exception) {

                runOnUiThread {
                    answerView.text =
                        "Ошибка: ${e.message ?: "Неизвестная ошибка"}"
                }
            }
        }
    }

    // Запрос к Gemini

    private fun askGemini(
        key: String,
        question: String,
        imageUri: Uri?
    ): String {

        val url = URL(
            "https://generativelanguage.googleapis.com/v1beta/models/" +
                "gemini-2.5-flash:generateContent"
        )

        val parts = JSONArray()

        val prompt = """
            Ты — интеллектуальный учебный помощник по СДО РЖД.

            Твои задачи:
            1. Отвечать на вопросы по железнодорожной тематике.
            2. Объяснять правила простым и понятным языком.
            3. Помогать изучать устройство локомотива.
            4. Разбирать электрическую безопасность.
            5. Решать учебные задачи с формулами.
            6. Анализировать фотографии и задания.
            7. Помогать готовиться к проверочным тестам.

            Отвечай на русском языке.

            Не выдумывай нормативы, правила и инструкции.
            Если не уверен в ответе, прямо сообщай об этом.
            Для вопросов безопасности особенно внимательно
            отделяй подтверждённые требования от предположений.

            Вопрос пользователя:
            $question
        """.trimIndent()

        parts.put(
            JSONObject().put("text", prompt)
        )

        // Добавление фотографии

        if (imageUri != null) {

            val bitmap = contentResolver
                .openInputStream(imageUri)
                .use { stream ->
                    BitmapFactory.decodeStream(stream)
                } ?: throw Exception(
                "Не удалось открыть фотографию"
            )

            val ratio = minOf(
                1f,
                1200f / bitmap.width,
                1200f / bitmap.height
            )

            val width = (bitmap.width * ratio)
                .toInt()
                .coerceAtLeast(1)

            val height = (bitmap.height * ratio)
                .toInt()
                .coerceAtLeast(1)

            val scaled = Bitmap.createScaledBitmap(
                bitmap,
                width,
                height,
                true
            )

            val output = ByteArrayOutputStream()

            scaled.compress(
                Bitmap.CompressFormat.JPEG,
                80,
                output
            )

            val imageData =
                android.util.Base64.encodeToString(
                    output.toByteArray(),
                    android.util.Base64.NO_WRAP
                )

            parts.put(
                JSONObject().put(
                    "inline_data",
                    JSONObject()
                        .put("mime_type", "image/jpeg")
                        .put("data", imageData)
                )
            )

            if (scaled !== bitmap) {
                scaled.recycle()
            }

            bitmap.recycle()
        }

        val body = JSONObject()
            .put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        parts
                    )
                )
            )

        val connection =
            url.openConnection() as HttpURLConnection

        try {

            connection.requestMethod = "POST"
            connection.connectTimeout = 30000
            connection.readTimeout = 60000
            connection.doOutput = true

            connection.setRequestProperty(
                "Content-Type",
                "application/json"
            )

            connection.setRequestProperty(
                "x-goog-api-key",
                key
            )

            connection.outputStream.use { stream ->
                stream.write(
                    body.toString().toByteArray(Charsets.UTF_8)
                )
            }

            val code = connection.responseCode

            val responseStream = if (code in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
                    ?: throw Exception("Gemini HTTP $code")
            }

            val response = responseStream
                .bufferedReader()
                .use { it.readText() }

            if (code !in 200..299) {
                throw Exception(
                    "Gemini HTTP $code: $response"
                )
            }

            val json = JSONObject(response)

            val candidates = json.optJSONArray("candidates")
                ?: throw Exception(
                    "Gemini не вернул ответ: $response"
                )

            if (candidates.length() == 0) {
                throw Exception("Ответ Gemini пуст")
            }

            val responseParts = candidates
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")

            val result = StringBuilder()

            for (i in 0 until responseParts.length()) {
                val part = responseParts.getJSONObject(i)
                val text = part.optString("text")

                if (text.isNotBlank()) {
                    result.append(text)
                }
            }

            result.toString().ifBlank {
                "Gemini не вернул текстовый ответ."
            }

        } finally {
            connection.disconnect()
        }
    }

    // Сохранение истории

    private fun saveHistory(
        question: String,
        answer: String
    ) {

        val history = try {
            JSONArray(
                prefs.getString("history", "[]")
            )
        } catch (e: Exception) {
            JSONArray()
        }

        val item = JSONObject()
            .put("question", question)
            .put("answer", answer)

        val updated = JSONArray()

        updated.put(item)

        for (i in 0 until minOf(history.length(), 49)) {
            updated.put(
                history.getJSONObject(i)
            )
        }

        prefs.edit()
            .putString("history", updated.toString())
            .apply()
    }

    // Отображение истории

    private fun loadHistory() {

        if (!::historyView.isInitialized) return

        historyView.removeAllViews()

        val history = try {
            JSONArray(
                prefs.getString("history", "[]")
            )
        } catch (e: Exception) {
            JSONArray()
        }

        for (i in 0 until history.length()) {

            val item = history.optJSONObject(i) ?: continue

            val question = item.optString("question")
            val answer = item.optString("answer")

            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(18, 12, 18, 12)
                setBackgroundColor(0xFF252525.toInt())
            }

            val title = TextView(this).apply {
                text = "Вопрос: $question"
                textSize = 15f
                setTextColor(0xFFFFFFFF.toInt())
                setPadding(0, 8, 0, 8)
            }

            val response = TextView(this).apply {
                text = "Ответ: $answer"
                textSize = 14f
                setTextColor(0xFFCCCCCC.toInt())
                setPadding(0, 8, 0, 8)
            }

            val deleteButton = Button(this).apply {

                text = "УДАЛИТЬ"

                setOnClickListener {
                    deleteHistoryItem(i)
                }
            }

            card.addView(title)
            card.addView(response)
            card.addView(deleteButton)

            historyView.addView(card, params())
        }
    }

    // Удаление отдельной записи

    private fun deleteHistoryItem(index: Int) {

        val old = try {
            JSONArray(
                prefs.getString("history", "[]")
            )
        } catch (e: Exception) {
            JSONArray()
        }

        val updated = JSONArray()

        for (i in 0 until old.length()) {

            if (i != index) {
                updated.put(
                    old.getJSONObject(i)
                )
            }
        }

        prefs.edit()
            .putString("history", updated.toString())
            .apply()

        loadHistory()
    }

    private fun toast(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }

    override fun onDestroy() {
        executor.shutdown()
        super.onDestroy()
    }
}
