
package com.rzdsdo.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : ComponentActivity() {

    private lateinit var questionInput: EditText
    private lateinit var answerText: TextView
    private lateinit var imagePreview: ImageView
    private lateinit var imageInfo: TextView

    private var selectedImage: Uri? = null

    private val red = Color.rgb(220, 38, 48)
    private val dark = Color.rgb(15, 16, 20)
    private val card = Color.rgb(27, 29, 35)
    private val field = Color.rgb(37, 39, 47)
    private val white = Color.WHITE
    private val gray = Color.rgb(165, 168, 178)

    private val imagePicker =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                selectedImage = uri
                imagePreview.setImageURI(uri)
                imagePreview.visibility = View.VISIBLE
                imageInfo.visibility = View.VISIBLE
                imageInfo.text = "Фотография добавлена"
            }
        }

    private val voiceInput =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->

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

        window.statusBarColor = dark
        window.navigationBarColor = dark
        window.decorView.systemUiVisibility = 0

        createInterface()
    }

    private fun createInterface() {

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(dark)
        }

        val scroll = ScrollView(this).apply {
            fillViewport = true
            clipToPadding = false
            setPadding(dp(18), dp(12), dp(18), dp(24))
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        // HEADER

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(12), 0, dp(5))
        }

        val logo = TextView(this).apply {
            text = "РЖД"
            textSize = 17f
            setTextColor(white)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            background = rounded(red, 14)
            layoutParams = LinearLayout.LayoutParams(
                dp(58), dp(52)
            )
        }

        val headerText = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), 0, 0, 0)
        }

        headerText.addView(makeText("RZD SDO", 23f, white, true))
        headerText.addView(
            makeText("УМНЫЙ ПОМОЩНИК МАШИНИСТА", 10f, gray)
        )

        header.addView(logo)
        header.addView(headerText)

        // WELCOME CARD

        val welcomeCard = makePanel()

        welcomeCard.addView(
            makeText("Чем могу помочь?", 23f, white, true)
        )

        welcomeCard.addView(
            makeText(
                "Задавай вопросы по обучению и СДО РЖД",
                13f,
                gray
            ).apply {
                setPadding(0, dp(7), 0, 0)
            }
        )

        // QUESTION INPUT

        val questionCard = makePanel()

        questionCard.addView(
            makeText("ТВОЙ ВОПРОС", 12f, gray, true)
        )

        questionInput = EditText(this).apply {
            hint = "Напиши вопрос по СДО РЖД..."
            textSize = 16f
            setTextColor(white)
            setHintTextColor(Color.rgb(125, 128, 138))
            gravity = Gravity.TOP
            minLines = 4
            maxLines = 7
            setPadding(dp(13), dp(13), dp(13), dp(13))
            background = rounded(field, 12)
        }

        questionCard.addView(
            questionInput,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(12)
            }
        )

        // IMAGE PREVIEW

        imagePreview = ImageView(this).apply {
            visibility = View.GONE
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            background = rounded(field, 12)
            setPadding(dp(5), dp(5), dp(5), dp(5))
        }

        questionCard.addView(
            imagePreview,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(190)
            ).apply {
                topMargin = dp(12)
            }
        )

        imageInfo = makeText(
            "Фотография добавлена",
            12f,
            gray
        ).apply {
            visibility = View.GONE
            setPadding(0, dp(7), 0, 0)
        }

        questionCard.addView(imageInfo)

        // PHOTO BUTTON

        val photoButton = makeActionButton(
            "📷",
            "Добавить фотографию",
            "Выбрать изображение из галереи"
        ) {
            imagePicker.launch("image/*")
        }

        // VOICE BUTTON

        val voiceButton = makeActionButton(
            "🎤",
            "Голосовой ввод",
            "Продиктовать вопрос"
        ) {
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
                voiceInput.launch(intent)
            } catch (e: Exception) {
                Toast.makeText(
                    this,
                    "Голосовой ввод недоступен",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        // SEND BUTTON

        val sendButton = TextView(this).apply {
            text = "ОТПРАВИТЬ ВОПРОС   ➜"
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            gravity = Gravity.CENTER
            background = rounded(red, 14)
            setPadding(dp(15), dp(18), dp(15), dp(18))
            isClickable = true
            isFocusable = true

            setOnClickListener {
                val question = questionInput.text.toString().trim()

                if (question.isEmpty() && selectedImage == null) {
                    Toast.makeText(
                        this@MainActivity,
                        "Введи вопрос или добавь фотографию",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        this@MainActivity,
                        "Подключение Gemini будет добавлено следующим этапом",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }

        // ANSWER

        val answerCard = makePanel()

        answerCard.addView(
            makeText("ОТВЕТ ПОМОЩНИКА", 12f, gray, true)
        )

        answerText = makeText(
            "Здесь появятся ответы, объяснения и разбор заданий по материалам СДО РЖД.",
            15f,
            white
        ).apply {
            setPadding(0, dp(14), 0, dp(5))
        }

        answerCard.addView(answerText)

        // FOOTER

        val footer = makeText(
            "RZD SDO  •  ПОМОЩНИК ДЛЯ ОБУЧЕНИЯ",
            10f,
            gray
        ).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(25), 0, dp(10))
        }

        // BUILD SCREEN

        content.addView(header)
        content.addView(space(20))
        content.addView(welcomeCard)
        content.addView(space(15))
        content.addView(questionCard)
        content.addView(space(12))
        content.addView(photoButton)
        content.addView(space(10))
        content.addView(voiceButton)
        content.addView(space(15))
        content.addView(sendButton)
        content.addView(space(22))
        content.addView(answerCard)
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

    private fun makePanel(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(17), dp(16), dp(17))
            background = rounded(card, 17)
        }
    }

    private fun makeText(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)

            if (bold) {
                typeface = Typeface.DEFAULT_BOLD
            }
        }
    }

    private fun makeActionButton(
        icon: String,
        title: String,
        subtitle: String,
        action: () -> Unit
    ): LinearLayout {

        val button = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(13), dp(16), dp(13))
            background = rounded(card, 15)
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }

        val iconView = TextView(this).apply {
            text = icon
            textSize = 25f
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                dp(43), dp(43)
            )
        }

        val textColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }

        textColumn.addView(
            makeText(title, 15f, white, true)
        )

        textColumn.addView(
            makeText(subtitle, 11f, gray).apply {
                setPadding(0, dp(4), 0, 0)
            }
        )

        button.addView(iconView)
        button.addView(
            textColumn,
            LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
            )
        )

        button.addView(
            makeText("›", 27f, gray)
        )

        return button
    }

    private fun rounded(color: Int, radius: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    private fun space(height: Int): View {
        return View(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                1,
                dp(height)
            )
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
