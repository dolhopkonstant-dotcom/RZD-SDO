package com.rzdsdo.app

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.PopupMenu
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
    private lateinit var answerView: TextView
    private lateinit var historyView: LinearLayout
    private lateinit var statusView: TextView

    private var selectedImage: Uri? = null
    private var isSending = false

    private val prefs by lazy {
        getSharedPreferences("rzd_sdo", MODE_PRIVATE)
    }

    private val bg = Color.rgb(38, 42, 47)
    private val cardBg = Color.rgb(53, 59, 66)
    private val fieldBg = Color.rgb(30, 34, 39)
    private val red = Color.rgb(210, 39, 49)
    private val white = Color.WHITE
    private val muted = Color.rgb(183, 190, 198)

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

                val spokenText = result.data
                    ?.getStringArrayListExtra(
                        RecognizerIntent.EXTRA_RESULTS
                    )
                    ?.firstOrNull()

                if (!spokenText.isNullOrBlank()) {
                    questionInput.setText(spokenText)
                    questionInput.setSelection(
                        questionInput.text.length
                    )

                    // Автоматическая отправка после распознавания
                    sendQuestion()
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildInterface()
        loadHistory()
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun background(
        color: Int,
        radius: Int = 16,
        strokeColor: Int? = null
    ): GradientDrawable {

        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()

            if (strokeColor != null) {
                setStroke(dp(1), strokeColor)
            }
        }
    }

    private fun makeText(
        value: String,
        size: Float,
        color: Int = white,
        bold: Boolean = false
    ): TextView {

        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)

            if (bold) {
                setTypeface(null, Typeface.BOLD)
            }
        }
    }

    private fun makeButton(
        value: String,
        color: Int = red
    ): Button {

        return Button(this).apply {
            text = value
            textSize = 13f
            setTextColor(white)
            isAllCaps = false
            typeface = Typeface.DEFAULT_BOLD
            background = background(color, 13)
            minHeight = dp(48)
            stateListAnimator = null
        }
    }

    private fun vertical(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
    }

    private fun horizontal(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
    }

    private fun params(
        width: Int = LinearLayout.LayoutParams.MATCH_PARENT,
        height: Int = LinearLayout.LayoutParams.WRAP_CONTENT
    ): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(width, height)
    }

    private fun buildInterface() {

        val scroll = ScrollView(this).apply {
            setBackgroundColor(bg)
            isFillViewport = true
        }

        root = vertical().apply {
            setPadding(
                dp(20),
                dp(22),
                dp(20),
                dp(30)
            )
            setBackgroundColor(bg)
        }

        scroll.addView(root)
        setContentView(scroll)

        // Верхняя панель

        val header = horizontal()

        val logo = TextView(this).apply {
            text = "RZ"
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            gravity = Gravity.CENTER
            background = background(red, 13)
        }

        header.addView(
            logo,
            params(dp(52), dp(52))
        )

        val brand = vertical().apply {
            setPadding(dp(12), 0, 0, 0)
        }

        brand.addView(
            makeText("RZD SDO", 20f, white, true)
        )

        brand.addView(
            makeText(
                "ИНТЕЛЛЕКТУАЛЬНЫЙ ПОМОЩНИК",
                9f,
                muted,
                true
            )
        )

        header.addView(
            brand,
            LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        )

        val menuButton = TextView(this).apply {
            text = "⋮"
            textSize = 32f
            gravity = Gravity.CENTER
            setTextColor(white)
            background = background(cardBg, 12)
        }

        header.addView(
            menuButton,
            params(dp(48), dp(48))
        )

        menuButton.setOnClickListener {
            showMenu(menuButton)
        }

        root.addView(header)

        // Красная полоса

        val stripe = View(this).apply {
            background = background(red, 4)
        }

        root.addView(
            stripe,
            params(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(5)
            ).apply {
                topMargin = dp(18)
                bottomMargin = dp(24)
            }
        )

        // Приветствие

        root.addView(
            makeText(
                "Добро пожаловать",
                26f,
                white,
                true
            )
        )

        val subtitle = makeText(
            "Помощник по обучению и работе на железной дороге",
            13f,
            muted
        )

        subtitle.setPadding(0, dp(6), 0, dp(22))
        root.addView(subtitle)

        // Карточки функций

        val features = horizontal()

        val learningCard = featureCard(
            "01",
            "ОБУЧЕНИЕ СДО",
            "Вопросы и правила"
        )

        val photoCard = featureCard(
            "02",
            "АНАЛИЗ ФОТО",
            "Задания и билеты"
        )

        features.addView(
            learningCard,
            LinearLayout.LayoutParams(
                0,
                dp(112),
                1f
            ).apply {
                rightMargin = dp(6)
            }
        )

        features.addView(
            photoCard,
            LinearLayout.LayoutParams(
                0,
                dp(112),
                1f
            ).apply {
                leftMargin = dp(6)
            }
        )

        root.addView(features)

        learningCard.setOnClickListener {
            questionInput.requestFocus()
            Toast.makeText(
                this,
                "Напиши вопрос по обучению СДО",
                Toast.LENGTH_SHORT
            ).show()
        }

        photoCard.setOnClickListener {
            imagePicker.launch("image/*")
        }

        // Блок вопроса

        val questionCard = vertical().apply {
            setPadding(dp(16), dp(16), dp(16), dp(16))
            background = background(cardBg, 18)
        }

        val questionTitle = makeText(
            "Задай свой вопрос",
            19f,
            white,
            true
        )

        questionCard.addView(questionTitle)

        val questionSubtitle = makeText(
            "Опиши задачу или ситуацию на железной дороге",
            12f,
            muted
        )

        questionSubtitle.setPadding(0, dp(5), 0, dp(12))
        questionCard.addView(questionSubtitle)

        questionInput = EditText(this).apply {
            hint = "Напиши вопрос по СДО РЖД..."
            textSize = 15f
            minLines = 4
            maxLines = 8
            gravity = Gravity.TOP
            setPadding(
                dp(14),
                dp(14),
                dp(14),
                dp(14)
            )
            setTextColor(white)
            setHintTextColor(muted)
            background = background(fieldBg, 12)
        }

        questionCard.addView(
            questionInput,
            params()
        )

        statusView = makeText(
            "Фотография не выбрана",
            11f,
            muted
        )

        statusView.setPadding(0, dp(10), 0, dp(8))
        questionCard.addView(statusView)

        // Кнопки фото и голоса

        val actionRow = horizontal()

        val photoButton = makeButton(
            "＋  Фото",
            Color.rgb(74, 82, 91)
        )

        val voiceButton = makeButton(
            "●  Голос",
            Color.rgb(74, 82, 91)
        )

        actionRow.addView(
            photoButton,
            LinearLayout.LayoutParams(
                0,
                dp(48),
                1f
            ).apply {
                rightMargin = dp(5)
            }
        )

        actionRow.addView(
            voiceButton,
            LinearLayout.LayoutParams(
                0,
                dp(48),
                1f
            ).apply {
                leftMargin = dp(5)
            }
        )

        questionCard.addView(actionRow)

        photoButton.setOnClickListener {
            imagePicker.launch("image/*")
        }

        voiceButton.setOnClickListener {
            startVoiceInput()
        }

        val sendButton = makeButton(
            "ОТПРАВИТЬ ВОПРОС"
        )

        questionCard.addView(
            sendButton,
            params().apply {
                topMargin = dp(12)
            }
        )

        sendButton.setOnClickListener {
            sendQuestion()
        }

        root.addView(
            questionCard,
            params().apply {
                topMargin = dp(20)
            }
        )

        // Ответ Gemini

        val answerCard = vertical().apply {
            setPadding(dp(16), dp(16), dp(16), dp(16))
            background = background(cardBg, 18)
        }

        answerCard.addView(
            makeText(
                "ОТВЕТ ПОМОЩНИКА",
                13f,
                red,
                true
            )
        )

        answerView = makeText(
            "Здесь появится ответ Gemini.",
            15f,
            white
        )

        answerView.setPadding(0, dp(12), 0, dp(4))

        answerCard.addView(answerView)

        root.addView(
            answerCard,
            params().apply {
                topMargin = dp(16)
            }
        )

        // История

        val historyHeader = horizontal()

        historyHeader.addView(
            makeText(
                "Последние вопросы",
                19f,
                white,
                true
            ),
            LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        )

        val clearButton = TextView(this).apply {
            text = "Очистить"
            textSize = 12f
            setTextColor(red)
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }

        historyHeader.addView(clearButton)

        clearButton.setOnClickListener {
            prefs.edit()
                .remove("history")
                .apply()

            loadHistory()
            toast("История очищена")
        }

        root.addView(
            historyHeader,
            params().apply {
                topMargin = dp(24)
                bottomMargin = dp(10)
            }
        )

        historyView = vertical()
        root.addView(historyView)

        // Нижняя подпись

        val footer = makeText(
            "RZD SDO  •  УЧЕБНЫЙ ПОМОЩНИК",
            10f,
            muted,
            true
        )

        footer.gravity = Gravity.CENTER
        footer.setPadding(0, dp(25), 0, dp(8))

        root.addView(footer)
    }

    private fun featureCard(
        number: String,
        title: String,
        description: String
    ): LinearLayout {

        val card = vertical().apply {
            setPadding(dp(13), dp(12), dp(10), dp(10))
            background = background(cardBg, 16)
        }

        card.addView(
            makeText(number, 12f, red, true)
        )

        val titleView = makeText(
            title,
            13f,
            white,
            true
        )

        titleView.setPadding(0, dp(8), 0, dp(4))
        card.addView(titleView)

        card.addView(
            makeText(description, 11f, muted)
        )

        return card
    }

    // Меню настроек

    private fun showMenu(anchor: View) {

        val popup = PopupMenu(this, anchor)

        popup.menu.add("Настройки")
        popup.menu.add("Очистить историю")
        popup.menu.add("О приложении")

        popup.setOnMenuItemClickListener { item ->

            when (item.title.toString()) {

                "Настройки" -> showSettings()

                "Очистить историю" -> {
                    prefs.edit()
                        .remove("history")
                        .apply()

                    loadHistory()
                    toast("История очищена")
                }

                "О приложении" -> {
                    AlertDialog.Builder(this)
                        .setTitle("RZD SDO")
                        .setMessage(
                            "Интеллектуальный помощник по обучению СДО РЖД."
                        )
                        .setPositiveButton("Закрыть", null)
                        .show()
                }
            }

            true
        }

        popup.show()
    }

    // Настройки API

    private fun showSettings() {

        val container = vertical().apply {
            setPadding(
                dp(20),
                dp(10),
                dp(20),
                dp(5)
            )
        }

        container.addView(
            makeText(
                "Ключ Gemini API",
                15f,
                white,
                true
            )
        )

        val keyInput = EditText(this).apply {
            hint = "Вставь API-ключ"
            setSingleLine(true)
            inputType =
                InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_VARIATION_PASSWORD

            setText(prefs.getString("api_key", ""))
            setTextColor(white)
            setHintTextColor(muted)
            background = background(fieldBg, 10)
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }

        container.addView(
            keyInput,
            params().apply {
                topMargin = dp(10)
            }
        )

        val showKey = CheckBox(this).apply {
            text = "Показать API-ключ"
            setTextColor(white)
            buttonTintList =
                android.content.res.ColorStateList.valueOf(red)
        }

        container.addView(showKey)

        showKey.setOnCheckedChangeListener { _, checked ->

            keyInput.inputType = if (checked) {
                InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            } else {
                InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_VARIATION_PASSWORD
            }

            keyInput.setSelection(keyInput.text.length)
        }

        AlertDialog.Builder(this)
            .setTitle("Настройки")
            .setView(container)
            .setPositiveButton("СОХРАНИТЬ") { _, _ ->

                val key = keyInput.text.toString().trim()

                prefs.edit()
                    .putString("api_key", key)
                    .apply()

                toast("Настройки сохранены")
            }
            .setNegativeButton("ОТМЕНА", null)
            .show()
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
                "Продиктуй вопрос по СДО РЖД"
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

        if (isSending) {
            toast("Дождись завершения предыдущего запроса")
            return
        }

        val question = questionInput.text.toString().trim()
        val key = prefs.getString("api_key", "") ?: ""
        val imageUri = selectedImage

        if (key.isBlank()) {
            toast("Добавь Gemini API-ключ в настройках")
            showSettings()
            return
        }

        if (question.isEmpty() && imageUri == null) {
            toast("Напиши вопрос или выбери фотографию")
            return
        }

        isSending = true

        answerView.text = "Анализирую запрос..."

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
                        if (question.isBlank()) {
                            "Вопрос по фотографии"
                        } else {
                            question
                        },
                        answer
                    )

                    loadHistory()
                    isSending = false
                }

            } catch (e: Exception) {

                runOnUiThread {

                    answerView.text =
                        "Ошибка: ${e.message ?: "Неизвестная ошибка"}"

                    isSending = false
                }
            }
        }
    }

    // Запрос Gemini

    private fun askGemini(
        key: String,
        question: String,
        imageUri: Uri?
    ): String {

        val url = URL(
            "https://generativelanguage.googleapis.com/v1beta/models/" +
                "gemini-3.5-flash-lite:generateContent"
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
            Для вопросов безопасности отделяй подтверждённые
            требования от предположений.

            Вопрос пользователя:
            $question
        """.trimIndent()

        parts.put(
            JSONObject().put("text", prompt)
        )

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

            return result.toString().ifBlank {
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
            updated.put(history.getJSONObject(i))
        }

        prefs.edit()
            .putString("history", updated.toString())
            .apply()
    }

    // История вопросов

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

            val card = vertical().apply {
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = background(cardBg, 14)
            }

            val title = makeText(
                question,
                14f,
                white,
                true
            )

            card.addView(title)

            val response = makeText(
                answer,
                12f,
                muted
            )

            response.maxLines = 5
            response.setPadding(0, dp(8), 0, dp(8))

            card.addView(response)

            val deleteButton = TextView(this).apply {
                text = "Удалить запись"
                textSize = 12f
                setTextColor(red)
                gravity = Gravity.END
                setPadding(0, dp(8), 0, 0)
            }

            deleteButton.setOnClickListener {
                deleteHistoryItem(i)
            }

            card.addView(deleteButton)

            root.post {
                // Пустое действие не требуется.
            }

            historyView.addView(
                card,
                params().apply {
                    bottomMargin = dp(10)
                }
            )
        }

        if (history.length() == 0) {
            val empty = makeText(
                "Здесь пока нет сохранённых вопросов.",
                12f,
                muted
            )

            empty.setPadding(0, dp(10), 0, dp(10))
            historyView.addView(empty)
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
                updated.put(old.getJSONObject(i))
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
