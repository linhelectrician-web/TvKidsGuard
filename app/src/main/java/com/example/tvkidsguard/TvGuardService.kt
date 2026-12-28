package com.example.tvkidsguard

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.*
import android.view.Gravity
import android.view.WindowManager
import android.widget.*
import androidx.core.app.NotificationCompat

class TvGuardService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var windowManager: WindowManager? = null
    private var lockView: LinearLayout? = null
    private var warningView: LinearLayout? = null
    private var isLocked = false
    private var isWarningVisible = false
    private var warningShownForCurrentSession = false

    private val mathEngine by lazy { MathGameEngine(this) }
    private var currentQuestion: MathQuestion? = null
    private var currentStreak = 0
    private var gameContainer: LinearLayout? = null
    private var gameFeedbackText: TextView? = null

    private val prefs by lazy { getSharedPreferences("KidsGuardPrefs", Context.MODE_PRIVATE) }

    private val timerRunnable = object : Runnable {
        override fun run() {
            val isRunning = prefs.getBoolean("is_running", false)
            var remainingSec = prefs.getInt("remaining_seconds", 3600)

            if (prefs.getBoolean("reset_warning_flag", false)) {
                warningShownForCurrentSession = false
                removeWarningOverlay()
                prefs.edit().putBoolean("reset_warning_flag", false).apply()
            }

            if (isRunning) {
                if (remainingSec > 0) {
                    if (isLocked) removeLockOverlay()

                    if (remainingSec <= 300 && !warningShownForCurrentSession && !isWarningVisible) {
                        warningShownForCurrentSession = true
                        showFiveMinuteWarningOverlay(remainingSec)
                    }

                    remainingSec--
                    prefs.edit().putInt("remaining_seconds", remainingSec).apply()
                } else {
                    removeWarningOverlay()
                    if (!isLocked) showLockOverlay()
                }
            } else {
                removeWarningOverlay()
                if (isLocked) removeLockOverlay()
            }
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        handler.post(timerRunnable)
    }

    private fun startForegroundNotification() {
        val channelId = "tv_guard_channel"
        val channel = NotificationChannel(channelId, "TV Kids Guard", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Đang quản lý thời gian xem TV")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .build()
        startForeground(1, notification)
    }

    private fun showFiveMinuteWarningOverlay(remainingSec: Int) {
        isWarningVisible = true
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_FULLSCREEN,
            PixelFormat.TRANSLUCENT
        )

        val mins = (remainingSec + 59) / 60
        val ackButton = Button(this).apply {
            text = "Dạ con biết rồi"
            textSize = 22f
            setPadding(48, 24, 48, 24)
            setOnClickListener { removeWarningOverlay() }
        }

        warningView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#E6111827"))
            setPadding(80, 80, 80, 80)
            isFocusableInTouchMode = true

            val title = TextView(context).apply {
                text = "SẮP HẾT GIỜ XEM TV!"
                textSize = 38f
                setTextColor(Color.parseColor("#FBBF24"))
                gravity = Gravity.CENTER
            }

            val body = TextView(context).apply {
                text = "Thời gian xem chỉ còn khoảng $mins phút (coi như sắp hết giờ). Bé chuẩn bị nghỉ nhé!"
                textSize = 22f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setPadding(0, 24, 0, 40)
            }

            addView(title)
            addView(body)
            addView(ackButton)
        }

        windowManager?.addView(warningView, params)
        ackButton.requestFocus()
    }

    private fun removeWarningOverlay() {
        warningView?.let {
            windowManager?.removeView(it)
            warningView = null
        }
        isWarningVisible = false
    }

    private fun showLockOverlay() {
        isLocked = true
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_FULLSCREEN,
            PixelFormat.TRANSLUCENT
        )

        lockView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#F20F172A"))
            setPadding(80, 80, 80, 80)

            val title = TextView(context).apply {
                text = "ĐÃ HẾT GIỜ XEM TV!"
                textSize = 36f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
            }

            val sub = TextView(context).apply {
                text = "Nghỉ ngơi mắt hoặc học bài nhé. Bố mẹ nhập mã PIN để mở thêm giờ:"
                textSize = 18f
                setTextColor(Color.LTGRAY)
                setPadding(0, 20, 0, 30)
                gravity = Gravity.CENTER
            }

            val pinInput = EditText(context).apply {
                hint = "Nhập mã PIN (mặc định: 1234)"
                inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
                setTextColor(Color.WHITE)
                setHintTextColor(Color.GRAY)
                textSize = 24f
                gravity = Gravity.CENTER
                width = 500
            }

            val statusText = TextView(context).apply {
                setTextColor(Color.RED)
                textSize = 16f
                setPadding(0, 10, 0, 16)
            }

            val unlockBtn = Button(context).apply {
                text = "Mở khóa (+30 phút)"
                textSize = 18f
                setOnClickListener {
                    val savedPin = prefs.getString("parent_pin", "1234")
                    if (pinInput.text.toString() == savedPin) {
                        prefs.edit()
                            .putInt("remaining_seconds", 1800)
                            .putBoolean("reset_warning_flag", true)
                            .apply()
                        removeLockOverlay()
                    } else {
                        statusText.text = "Sai mã PIN! Thử lại."
                        pinInput.text.clear()
                    }
                }
            }

            val remainingPlays = mathEngine.remainingBonusPlaysToday()
            val playGameBtn = Button(context).apply {
                text = if (remainingPlays > 0) {
                    "Chơi Toán lớp 1 (+5 phút, còn $remainingPlays lượt hôm nay)"
                } else {
                    "Hôm nay đã hết lượt thưởng Toán"
                }
                textSize = 18f
                isEnabled = remainingPlays > 0
                setOnClickListener {
                    openMathQuiz(statusText, this)
                }
            }

            gameFeedbackText = TextView(context).apply {
                textSize = 20f
                gravity = Gravity.CENTER
                setPadding(0, 12, 0, 12)
            }

            gameContainer = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(0, 20, 0, 0)
            }

            addView(title)
            addView(sub)
            addView(pinInput)
            addView(statusText)
            addView(unlockBtn)
            addView(playGameBtn)
            addView(gameFeedbackText)
            addView(gameContainer)
        }

        windowManager?.addView(lockView, params)
    }

    private fun openMathQuiz(lockStatusText: TextView, playGameBtn: Button) {
        val container = gameContainer ?: return
        val remainingPlays = mathEngine.remainingBonusPlaysToday()
        val requiredStreak = mathEngine.getRequiredStreak()

        if (remainingPlays <= 0) {
            playGameBtn.isEnabled = false
            playGameBtn.text = "Hôm nay đã hết lượt thưởng Toán"
            gameFeedbackText?.setTextColor(Color.YELLOW)
            gameFeedbackText?.text = "Đã đạt giới hạn thưởng hôm nay. Nhờ bố mẹ nhập mã PIN nhé."
            return
        }

        val q = mathEngine.generateQuestion()
        currentQuestion = q
        container.removeAllViews()

        val progressView = TextView(this).apply {
            text = "Chuỗi đúng: $currentStreak / $requiredStreak câu (còn $remainingPlays lượt/ngày)"
            textSize = 18f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 10)
        }
        container.addView(progressView)

        val questionView = TextView(this).apply {
            text = "Câu hỏi: ${q.prompt}"
            textSize = 32f
            setTextColor(Color.parseColor("#38BDF8"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 20)
        }
        container.addView(questionView)

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        q.choices.forEach { choice ->
            val btn = Button(this).apply {
                text = choice.toString()
                textSize = 26f
                setPadding(48, 24, 48, 24)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(16, 0, 16, 0) }

                setOnClickListener {
                    lockStatusText.text = ""
                    if (choice == q.correctAnswer) {
                        currentStreak++
                        if (currentStreak >= requiredStreak) {
                            if (mathEngine.consumeBonusPlay()) {
                                val updatedRem = prefs.getInt("remaining_seconds", 0) +
                                    mathEngine.rewardSecondsPerQuestion
                                prefs.edit()
                                    .putInt("remaining_seconds", updatedRem)
                                    .putBoolean("reset_warning_flag", true)
                                    .apply()
                                currentStreak = 0
                                container.removeAllViews()
                                gameFeedbackText?.setTextColor(Color.parseColor("#4ADE80"))
                                gameFeedbackText?.text = "Giỏi quá! Đã cộng thêm 5 phút."
                                removeLockOverlay()
                            }
                        } else {
                            gameFeedbackText?.setTextColor(Color.parseColor("#4ADE80"))
                            gameFeedbackText?.text = "Đúng rồi! Thêm ${requiredStreak - currentStreak} câu nữa nhé."
                            openMathQuiz(lockStatusText, playGameBtn)
                        }
                    } else {
                        currentStreak = 0
                        gameFeedbackText?.setTextColor(Color.parseColor("#F87171"))
                        gameFeedbackText?.text = "Chưa đúng, chuỗi về 0 — làm lại từ đầu nhé!"
                        openMathQuiz(lockStatusText, playGameBtn)
                    }
                }
            }
            row.addView(btn)
        }

        container.addView(row)
        row.getChildAt(0)?.requestFocus()
    }

    private fun removeLockOverlay() {
        lockView?.let {
            windowManager?.removeView(it)
            lockView = null
        }
        isLocked = false
    }

    override fun onDestroy() {
        handler.removeCallbacks(timerRunnable)
        removeWarningOverlay()
        removeLockOverlay()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
