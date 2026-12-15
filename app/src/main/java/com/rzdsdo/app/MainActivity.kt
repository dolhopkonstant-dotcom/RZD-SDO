
package com.rzdsdo.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var questionInput: EditText
    private lateinit var answerText: TextView
    private lateinit var imagePreview: ImageView

    private var selectedImage: Uri? = null

    private val red = Color.rgb(220, 35, 45)
    private val dark = Color.rgb(18, 18, 22)
    private val panel = Color.rgb(32, 32, 38)
    private val white = Color.WHITE

    private val imagePicker =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                selectedImage = uri
                imagePreview.setImageURI(uri)
                imagePreview.visibility = android.view.View.VISIBLE
            }
        }

    private val voiceInput =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val words = result.data
                    ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                    ?.firstOrNull()

                if (!words.isNullOrBlank()) {
                    questionInput.setText(words)
                    questionInput.setSelection(questionInput.text.length)
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createInterface()
    }

    private fun createInterface() {
        window.statusBarColor = dark
        window.navigationBarColor = dark
        window.decorView.systemUiVisibility = 0

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(dark)
            setPadding(18, 12, 18, 18)
        }

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val header = TextView(this).apply {
            text = "RZD SDO"
            textSize = 30f
            setTextColor(red)
            gravity = Gravity.CENTER
            setPadding(8, 20, 8, 4)
            setTypeface(null, android.graphics.Typeface.BOLD)
        }

        val subtitle = TextView(this).apply {
            text = "УМНЫЙ ПОМОЩНИК ДЛЯ ОБУЧЕНИЯ РЖД"
            textSize = 11f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(4, 4, 4, 24)
        }

        val questionTitle = makeLabel("Задай свой вопрос")

        questionInput = EditText(this).apply {
            hint = "Напиши вопрос по СДО РЖД..."
            textSize = 16f
            setTextColor(white)
            setHintTextColor(Color.GRAY)
            gravity = Gravity.TOP
            minLines = 4
            maxLines = 7
            setPadding(14, 14, 14, 14)
            setBackgroundColor(panel)
        }

        imagePreview = ImageView(this).apply {
            visibility = android.view.View.GONE
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 220
            ).apply {
                topMargin = 12
            }
        }

        val photoButton = makeButton("📷  Добавить фотографию", panel)
        photoButton.setOnClickListener {
            imagePicker.launch("image/*")
        }

        val voiceButton = makeButton("🎤  Голосовой ввод", panel)
        voiceButton.setOnClickListener {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Продиктуй вопрос")
            }

            try {
                voiceInput.launch(intent)
            } catch (e: Exception) {
                Toast.makeText(
                    this,
                    "Голосовой ввод недоступен на устройстве",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        val askButton = makeButton("ОТПРАВИТЬ ВОПРОС", red)
        askButton.setTextColor(white)
        askButton.setOnClickListener {
            val question = questionInput.text.toString().trim()

            if (question.isEmpty() && selectedImage == null) {
                Toast.makeText(
                    this,
                    "Введи вопрос или добавь фотографию",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(
                    this,
                    "Подключение AI будет добавлено на следующем этапе",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        val answerTitle = makeLabel("Ответ искусственного интеллекта")

        answerText = TextView(this).apply {
            text = "Здесь будут отображаться ответы и объяснения по материалам СДО РЖД."
            textSize = 15f
            setTextColor(Color.LTGRAY)
            setPadding(16, 18, 16, 18)
            setBackgroundColor(panel)
            minHeight = 110
        }

        val footer = TextView(this).apply {
            text = "RZD SDO • AI ASSISTANT"
            textSize = 10f
            setTextColor(Color.GRAY)
            gravity = Gravity.CENTER
            setPadding(8, 30, 8, 10)
        }

        content.addView(header)
        content.addView(subtitle)
        content.addView(questionTitle)
        content.addView(questionInput)
        content.addView(imagePreview)
        content.addView(photoButton)
        content.addView(voiceButton)
        content.addView(askButton)
        content.addView(answerTitle)
        content.addView(answerText)
        content.addView(footer)

        scroll.addView(content)
        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        setContentView(root)
    }

    private fun makeLabel(value: String): TextView {
        return TextView(this).apply {
            text = value
            textSize = 17f
            setTextColor(white)
            setPadding(4, 16, 4, 10)
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
    }

    private fun makeButton(value: String, color: Int): Button {
        return Button(this).apply {
            text = value
            textSize = 14f
            setTextColor(white)
            setAllCaps(false)
            setBackgroundColor(color)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                58
            ).apply {
                topMargin = 12
            }
        }
    }
}
