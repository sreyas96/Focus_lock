package com.focuslock.app.gate

import kotlin.random.Random

// A single multiple-choice math question.
data class MathQuestion(
    val prompt: String,
    val options: List<Int>,
    val correct: Int
)

object MathGate {

    // Intermediate: 2-digit x 1-digit multiplication, or its inverse division.
    fun generateQuestion(): MathQuestion {
        val multiply = Random.nextBoolean()
        return if (multiply) {
            val a = Random.nextInt(12, 100)   // 2-digit
            val b = Random.nextInt(3, 10)     // 1-digit
            val answer = a * b
            MathQuestion("$a × $b = ?", buildOptions(answer), answer)
        } else {
            // division that comes out whole: (a*b) / b = a
            val a = Random.nextInt(12, 100)
            val b = Random.nextInt(3, 10)
            val product = a * b
            val answer = a
            MathQuestion("$product ÷ $b = ?", buildOptions(answer), answer)
        }
    }

    // A fresh batch of n distinct questions.
    fun generateBatch(n: Int): List<MathQuestion> = List(n) { generateQuestion() }

    // 4 options: the correct one + 3 plausible "close" wrong answers.
    private fun buildOptions(correct: Int): List<Int> {
        val set = linkedSetOf(correct)
        var guard = 0
        while (set.size < 4 && guard < 50) {
            guard++
            val delta = listOf(-12, -9, -7, -5, -3, -2, 2, 3, 5, 7, 9, 12).random()
            val candidate = correct + delta
            if (candidate > 0) set.add(candidate)
        }
        // pad if needed (very unlikely)
        var pad = correct + 1
        while (set.size < 4) { if (pad > 0) set.add(pad); pad++ }
        return set.toList().shuffled()
    }
}
