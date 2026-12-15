package com.rzdsdo.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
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
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            selectedImage = uri
            statusView.text =
                if (uri != null) "Фотография выбрана" else "Фотография не выбрана"
        }

    private val speechLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                val text = result.data
                    ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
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

        scroll.addView(root)
        setContentView(scroll)

        addText("RZD SDO", 30, 0xFFFF3030.toInt())
        addText("AI-помощник по обучению СДО РЖД", 15)

        addText("Ключ Gemini API", 16)

        apiInput = EditText(this).apply {
            hint = "Вставь свой API-ключ"
            setSingleLine(true)
            setText(prefs.getString("api_key", ""))
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFF999999.toInt())
            setBackgroundColor(0xFF252525.toInt())
        }
        root.addView(apiInput, params())

        val saveKey = makeButton("СОХРАНИТЬ КЛЮЧ")
        saveKey.setOnClickListener {
            val key = apiInput.text.toString().trim()
            prefs.edit().putString("api_key", key).apply()
            toast("Ключ сохранён")
        }
        root.addView(saveKey, params())

        addText("Твой вопрос", 19)

        questionInput = EditText(this).apply {
            hint = "Напиши вопрос по СДО РЖД..."
            minLines = 3
            gravity = android.view.Gravity.TOP
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFF999999.toInt())
            setBackgroundColor(0xFF252525.toInt())
        }
        root.addView(questionInput, params())

        root.addView(makeButton("ВЫБРАТЬ ФОТО"), params()).setOnClickListener {
            imagePicker.launch("image/*")
        }

        root.addView(makeButton("ГОЛОСОВОЙ ВВОД"), params()).setOnClickListener {
            startVoiceInput()
        }

        statusView = addText("Фотография не выбрана", 13)

        root.addView(makeButton("ОТПРАВИТЬ ВОПРОС"), params()).setOnClickListener {
            sendQuestion()
        }

        addText("Ответ помощника", 20)

        answerView = addText("Здесь появится ответ Gemini.", 16)

        addText("История вопросов", 20)

        root.addView(makeButton("ОЧИСТИТЬ ИСТОРИЮ"), params()).setOnClickListener {
            prefs.edit().remove("history").apply()
            loadHistory()
            toast("История очищена")
        }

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

    private fun startVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Продиктуй вопрос")
        }

        try {
            speechLauncher.launch(intent)
        } catch (e: Exception) {
            toast("Голосовой ввод недоступен")
        }
    }

    private fun sendQuestion() {
        val question = questionInput.text.toString().trim()
        val key = apiInput.text.toString().trim()

        if (key.isEmpty()) {
            toast("Сначала введи API-ключ Gemini")
            return
        }

        if (question.isEmpty() && selectedImage == null) {
            toast("Напиши вопрос или выбери фотографию")
            return
        }

        prefs.edit().putString("api_key", key).apply()

        answerView.text = "Gemini анализирует запрос..."
        val imageUri = selectedImage
        selectedImage = null
        statusView.text = "Фотография не выбрана"

        executor.execute {
            try {
                val answer = askGemini(key, question, imageUri)

                runOnUiThread {
                    answerView.text = answer
                    saveHistory(question, answer)
                    loadHistory()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    answerView.text = "Ошибка: ${e.message ?: "Не удалось получить ответ"}"
                }
            }
        }
    }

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
            Ты — учебный помощник по СДО РЖД.
            Отвечай на русском языке.
            Объясняй простыми словами.
            При решении задач показывай формулы и ход решения.
            При анализе фотографий внимательно изучай текст и изображения.
            Если информации недостаточно, честно сообщи об этом.
            Не выдумывай правила безопасности и нормативы.

            Вопрос пользователя:
            $question
        """.trimIndent()

        parts.put(JSONObject().put("text", prompt))

        if (imageUri != null) {
            val bitmap = contentResolver.openInputStream(imageUri).use {
                BitmapFactory.decodeStream(it)
            } ?: throw Exception("Не удалось открыть фотографию")

            val scaled = Bitmap.createScaledBitmap(
                bitmap,
                minOf(bitmap.width, 1200),
                (bitmap.height * minOf(1.0, 1200.0 / bitmap.width)).toInt()
                    .coerceAtLeast(1),
                true
            )

            val output = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 80, output)

            val imagePart = JSONObject()
                .put(
                    "inline_data",
                    JSONObject()
                        .put("mime_type", "image/jpeg")
                        .put(
                            "data",
                            android.util.Base64.encodeToString(
                                output.toByteArray(),
                                android.util.Base64.NO_WRAP
                            )
                        )
                )

            parts.put(imagePart)
        }

        val body = JSONObject()
            .put(
                "contents",
                JSONArray().put(
                    JSONObject().put("parts", parts)
                )
            )

        val connection = url.openConnection() as HttpURLConnection

        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 30000
            connection.readTimeout = 60000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("x-goog-api-key", key)

            connection.outputStream.use {
                it.write(body.toString().toByteArray(Charsets.UTF_8))
            }

            val code = connection.responseCode
            val stream =
                if (code in 200..299) connection.inputStream
                else connection.errorStream

            val response = stream.bufferedReader().use { it.readText() }

            if (code !in 200..299) {
                throw Exception("Gemini HTTP $code: $response")
            }

            val json = JSONObject(response)

            return json
                .getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")

        } finally {
            connection.disconnect()
        }
    }

    private fun saveHistory(question: String, answer: String) {
        val history = try {
            JSONArray(prefs.getString("history", "[]"))
        } catch (e: Exception) {
            JSONArray()
        }

        val item = JSONObject()
            .put("question", question)
            .put("answer", answer)

        val updated = JSONArray()
        updated.put(item)

        for (i in 0 until minOf(history.length(), 49)) {
            updated.put(history.getJSONObject(i))
        }

        prefs.edit().putString("history", updated.toString()).apply()
    }

    private fun loadHistory() {
        if (!::historyView.isInitialized) return

        historyView.removeAllViews()

        val history = try {
            JSONArray(prefs.getString("history", "[]"))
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
            }

            val response = TextView(this).apply {
                text = "Ответ: $answer"
                textSize = 14f
                setTextColor(0xFFCCCCCC.toInt())
            }

            val delete = Button(this).apply {
                text = "УДАЛИТЬ"
                setOnClickListener {
                    deleteHistoryItem(i)
                }
            }

            card.addView(title)
            card.addView(response)
            card.addView(delete)

            historyView.addView(card, params())
        }
    }

    private fun deleteHistoryItem(index: Int) {
        val old = try {
            JSONArray(prefs.getString("history", "[]"))
        } catch (e: Exception) {
            JSONArray()
        }

        val updated = JSONArray()

        for (i in 0 until old.length()) {
            if (i != index) {
                updated.put(old.getJSONObject(i))
            }
        }

        prefs.edit().putString("history", updated.toString()).apply()
        loadHistory()
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        executor.shutdown()
        super.onDestroy()
    }
}
