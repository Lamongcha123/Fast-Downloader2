package com.example.calculator

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.math.BigDecimal
import java.math.MathContext

class MainActivity : Activity() {

    private var expr = ""
    private lateinit var exprView: TextView
    private lateinit var resultView: TextView

    private val ops = setOf('+', '−', '×', '÷')

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F5F5F5"))
            setPadding(dp(12), dp(24), dp(12), dp(12))
        }

        exprView = TextView(this).apply {
            textSize = 32f
            gravity = Gravity.END or Gravity.BOTTOM
            setTextColor(Color.parseColor("#212121"))
        }
        resultView = TextView(this).apply {
            textSize = 22f
            gravity = Gravity.END
            setTextColor(Color.parseColor("#757575"))
            setPadding(0, dp(4), 0, dp(12))
        }
        root.addView(exprView, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(resultView, LinearLayout.LayoutParams(-1, -2))

        val rows = listOf(
            listOf("C", "⌫", "%", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "−"),
            listOf("1", "2", "3", "+"),
            listOf("0", ".", "=")
        )
        for (row in rows) {
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (label in row) {
                val weight = if (row.size == 3 && label == "0") 2f else 1f
                line.addView(makeButton(label), LinearLayout.LayoutParams(0, -1, weight).apply {
                    setMargins(dp(4), dp(4), dp(4), dp(4))
                })
            }
            root.addView(line, LinearLayout.LayoutParams(-1, dp(76)))
        }
        setContentView(root)
        refresh()
    }

    private fun makeButton(label: String): Button {
        val isOp = label in listOf("÷", "×", "−", "+", "=")
        val isClear = label == "C" || label == "⌫"
        val color = when {
            label == "=" -> "#FF6F00"
            isOp -> "#FFE0B2"
            isClear -> "#CFD8DC"
            else -> "#FFFFFF"
        }
        val bg = GradientDrawable().apply {
            cornerRadius = dp(18).toFloat()
            setColor(Color.parseColor(color))
        }
        return Button(this).apply {
            text = label
            textSize = 24f
            isAllCaps = false
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(if (label == "=") Color.WHITE else Color.parseColor("#212121"))
            background = bg
            setOnClickListener { onPress(label) }
        }
    }

    private fun onPress(k: String) {
        when (k) {
            "C" -> expr = ""
            "⌫" -> expr = expr.dropLast(1)
            "=" -> {
                val r = evaluate(expr)
                if (r != null) expr = format(r)
            }
            "." -> {
                val lastNum = expr.takeLastWhile { it.isDigit() || it == '.' }
                if (!lastNum.contains('.')) expr += if (lastNum.isEmpty()) "0." else "."
            }
            "%" -> if (expr.isNotEmpty() && (expr.last().isDigit())) expr += "%"
            "+", "−", "×", "÷" -> {
                if (expr.isEmpty()) {
                    if (k == "−") expr = "−"
                } else if (expr == "−") {
                    // nothing
                } else if (expr.last() in ops) {
                    expr = expr.dropLast(1) + k
                } else {
                    expr += k
                }
            }
            else -> expr += k
        }
        refresh()
    }

    private fun refresh() {
        exprView.text = expr.ifEmpty { "0" }
        val r = evaluate(expr)
        resultView.text = if (r != null && expr.any { it in ops || it == '%' }) "= " + format(r) else ""
    }

    private fun format(v: Double): String {
        if (v == Math.floor(v) && Math.abs(v) < 1e15) return v.toLong().toString()
        return BigDecimal(v).round(MathContext(12)).stripTrailingZeros().toPlainString()
    }

    private fun evaluate(s: String): Double? {
        if (s.isEmpty()) return null
        return try {
            Parser(s).parse()
        } catch (e: Exception) {
            null
        }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private class Parser(val s: String) {
        var p = 0

        fun parse(): Double {
            val v = expr()
            if (p < s.length) throw IllegalStateException()
            return v
        }

        fun expr(): Double {
            var v = term()
            while (p < s.length && (s[p] == '+' || s[p] == '−')) {
                val op = s[p++]
                val t = term()
                v = if (op == '+') v + t else v - t
            }
            return v
        }

        fun term(): Double {
            var v = factor()
            while (p < s.length && (s[p] == '×' || s[p] == '÷')) {
                val op = s[p++]
                val f = factor()
                if (op == '÷' && f == 0.0) throw ArithmeticException()
                v = if (op == '×') v * f else v / f
            }
            return v
        }

        fun factor(): Double {
            if (p < s.length && s[p] == '−') {
                p++
                return -factor()
            }
            val st = p
            while (p < s.length && (s[p].isDigit() || s[p] == '.')) p++
            if (st == p) throw IllegalStateException()
            var v = s.substring(st, p).toDouble()
            while (p < s.length && s[p] == '%') {
                p++
                v /= 100.0
            }
            return v
        }
    }
}
