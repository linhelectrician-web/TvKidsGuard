package com.example.tvkidsguard

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val prefs by lazy { getSharedPreferences("KidsGuardPrefs", Context.MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(80, 40, 80, 40)
        }

        val infoText = TextView(this).apply {
            text = "QUẢN LÝ THỜI GIAN XEM GOOGLE TV"
            textSize = 28f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 24)
        }

        val btn30 = Button(this).apply {
            text = "Đặt 30 phút & Bắt đầu"
            setOnClickListener { startGuard(30 * 60) }
        }

        val btn60 = Button(this).apply {
            text = "Đặt 60 phút & Bắt đầu"
            setOnClickListener { startGuard(60 * 60) }
        }

        val btnStop = Button(this).apply {
            text = "Tạm dừng / Tắt giới hạn"
            setOnClickListener {
                prefs.edit().putBoolean("is_running", false).apply()
                stopService(Intent(this@MainActivity, TvGuardService::class.java))
                Toast.makeText(this@MainActivity, "Đã tắt giới hạn giờ", Toast.LENGTH_SHORT).show()
            }
        }

        val maxPlaysInput = EditText(this).apply {
            hint = "Số lượt thưởng/ngày (0-10)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(prefs.getInt("max_daily_bonus_count", 3).toString())
        }

        val streakInput = EditText(this).apply {
            hint = "Số câu đúng liên tiếp (1-5)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(prefs.getInt("required_streak", 2).toString())
        }

        val saveConfigBtn = Button(this).apply {
            text = "Lưu cấu hình Toán"
            setOnClickListener {
                val maxPlays = maxPlaysInput.text.toString().toIntOrNull()?.coerceIn(0, 10) ?: 3
                val streak = streakInput.text.toString().toIntOrNull()?.coerceIn(1, 5) ?: 2
                prefs.edit()
                    .putInt("max_daily_bonus_count", maxPlays)
                    .putInt("required_streak", streak)
                    .apply()
                Toast.makeText(
                    this@MainActivity,
                    "Đã lưu: $maxPlays lượt/ngày, chuỗi $streak câu",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        layout.addView(infoText)
        layout.addView(btn30)
        layout.addView(btn60)
        layout.addView(btnStop)
        layout.addView(maxPlaysInput)
        layout.addView(streakInput)
        layout.addView(saveConfigBtn)
        setContentView(layout)

        checkOverlayPermission()
    }

    private fun checkOverlayPermission() {
        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
            Toast.makeText(this, "Vui lòng bật quyền 'Hiển thị trên ứng dụng khác'", Toast.LENGTH_LONG).show()
        }
    }

    private fun startGuard(seconds: Int) {
        if (!Settings.canDrawOverlays(this)) {
            checkOverlayPermission()
            return
        }
        prefs.edit()
            .putInt("remaining_seconds", seconds)
            .putBoolean("is_running", true)
            .putBoolean("reset_warning_flag", true)
            .apply()
        startForegroundService(Intent(this, TvGuardService::class.java))
        Toast.makeText(this, "Đã kích hoạt: ${seconds / 60} phút", Toast.LENGTH_SHORT).show()
        moveTaskToBack(true)
    }
}
