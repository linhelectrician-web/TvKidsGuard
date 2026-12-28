package com.example.tvkidsguard

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

data class MathQuestion(
    val prompt: String,
    val correctAnswer: Int,
    val choices: List<Int>
)

class MathGameEngine(private val context: Context) {

    private val prefs by lazy {
        context.getSharedPreferences("KidsGuardPrefs", Context.MODE_PRIVATE)
    }

    val rewardSecondsPerQuestion = 5 * 60 // 5 phút / lượt thưởng

    fun getMaxDailyBonusCount(): Int =
        prefs.getInt("max_daily_bonus_count", 3).coerceIn(0, 10)

    fun getRequiredStreak(): Int =
        prefs.getInt("required_streak", 2).coerceIn(1, 5)

    fun generateQuestion(): MathQuestion {
        val isAddition = Random.nextBoolean()
        val a: Int
        val b: Int
        val answer: Int
        val prompt: String

        if (isAddition) {
            answer = Random.nextInt(2, 21)
            a = Random.nextInt(0, answer + 1)
            b = answer - a
            prompt = "$a + $b = ?"
        } else {
            a = Random.nextInt(1, 21)
            b = Random.nextInt(0, a + 1)
            answer = a - b
            prompt = "$a - $b = ?"
        }

        val distractors = mutableSetOf<Int>()
        while (distractors.size < 2) {
            val candidate = answer + Random.nextInt(-3, 4)
            if (candidate != answer && candidate in 0..20) {
                distractors.add(candidate)
            }
        }

        return MathQuestion(prompt, answer, (distractors + answer).shuffled())
    }

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun remainingBonusPlaysToday(): Int {
        val today = todayKey()
        val savedDate = prefs.getString("bonus_date", today)
        val used = if (savedDate == today) prefs.getInt("bonus_count", 0) else 0
        return (getMaxDailyBonusCount() - used).coerceAtLeast(0)
    }

    fun consumeBonusPlay(): Boolean {
        val maxPlays = getMaxDailyBonusCount()
        if (maxPlays <= 0) return false

        val today = todayKey()
        val savedDate = prefs.getString("bonus_date", today)
        val used = if (savedDate == today) prefs.getInt("bonus_count", 0) else 0
        if (used >= maxPlays) return false

        prefs.edit()
            .putString("bonus_date", today)
            .putInt("bonus_count", used + 1)
            .apply()
        return true
    }
}
