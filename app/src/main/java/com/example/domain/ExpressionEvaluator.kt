package com.example.domain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

sealed class EvalResult {
    data class Success(val value: Double, val formatted: String) : EvalResult()
    data class Error(val message: String) : EvalResult()
}

object ExpressionEvaluator {

    fun evaluate(expression: String, isDegrees: Boolean = true): EvalResult {
        val cleaned = expression
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("π", "pi")
            .replace("√(", "sqrt(")
            .replace("√", "sqrt")
            .trim()
        if (cleaned.isBlank()) return EvalResult.Error("Empty")

        return try {
            val tokens = tokenize(cleaned)
            val parser = Parser(tokens, isDegrees)
            val result = parser.parseExpression()
            if (!parser.isAtEnd()) {
                return EvalResult.Error("Syntax error")
            }
            if (result.isNaN() || result.isInfinite()) {
                return EvalResult.Error("Math error")
            }
            val normalized = if (abs(result) < 1e-12) 0.0 else result
            EvalResult.Success(normalized, formatNumber(normalized))
        } catch (e: IllegalArgumentException) {
            EvalResult.Error(e.message ?: "Invalid expression")
        } catch (_: Exception) {
            EvalResult.Error("Syntax error")
        }
    }

    fun formatNumber(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "Error"
        val roundedInt = kotlin.math.round(value)
        if (abs(value - roundedInt) < 1e-10 && abs(roundedInt) < 1e15) {
            return roundedInt.toLong().toString()
        }
        val absVal = abs(value)
        return if (absVal >= 1e12 || (absVal > 0 && absVal < 1e-7)) {
            String.format(java.util.Locale.US, "%.6E", value)
        } else {
            val s = String.format(java.util.Locale.US, "%.10f", value)
                .trimEnd('0')
                .trimEnd('.')
            if (s == "-0") "0" else s
        }
    }

    private sealed class Token {
        data class Num(val value: Double) : Token()
        data class Op(val symbol: String) : Token()
        data class Func(val name: String) : Token()
        data object LParen : Token()
        data object RParen : Token()
    }

    private fun tokenize(input: String): List<Token> {
        val tokens = mutableListOf<Token>()
        var i = 0
        while (i < input.length) {
            val c = input[i]
            when {
                c.isWhitespace() -> i++
                c.isDigit() || c == '.' -> {
                    val start = i
                    while (i < input.length && (input[i].isDigit() || input[i] == '.')) i++
                    // Handle scientific notation like 1E5 or 1e-4
                    if (i < input.length && (input[i] == 'E' || input[i] == 'e')) {
                        val nextIdx = i + 1
                        if (nextIdx < input.length && (input[nextIdx].isDigit() || input[nextIdx] == '+' || input[nextIdx] == '-')) {
                            i++
                            if (input[i] == '+' || input[i] == '-') i++
                            while (i < input.length && input[i].isDigit()) i++
                        }
                    }
                    val numStr = input.substring(start, i)
                    val num = numStr.toDoubleOrNull() ?: throw IllegalArgumentException("Bad number")
                    insertImplicitMultiplyIfNeeded(tokens)
                    tokens.add(Token.Num(num))
                }
                c.isLetter() -> {
                    val start = i
                    while (i < input.length && (input[i].isLetter() || input[i].isDigit())) i++
                    val word = input.substring(start, i).lowercase()
                    insertImplicitMultiplyIfNeeded(tokens)
                    when (word) {
                        "pi" -> tokens.add(Token.Num(PI))
                        "e" -> tokens.add(Token.Num(Math.E))
                        else -> tokens.add(Token.Func(word))
                    }
                }
                c == '(' -> {
                    insertImplicitMultiplyIfNeeded(tokens)
                    tokens.add(Token.LParen)
                    i++
                }
                c == ')' -> {
                    tokens.add(Token.RParen)
                    i++
                }
                c in charArrayOf('+', '-', '*', '/', '^', '%', '!') -> {
                    tokens.add(Token.Op(c.toString()))
                    i++
                }
                else -> throw IllegalArgumentException("Unknown symbol '$c'")
            }
        }
        return tokens
    }

    private fun insertImplicitMultiplyIfNeeded(tokens: MutableList<Token>) {
        val last = tokens.lastOrNull() ?: return
        if (last is Token.Num || last is Token.RParen || (last is Token.Op && (last.symbol == "!" || last.symbol == "%"))) {
            tokens.add(Token.Op("*"))
        }
    }

    private class Parser(private val tokens: List<Token>, private val isDegrees: Boolean) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= tokens.size

        private fun peek(): Token? = tokens.getOrNull(pos)

        private fun consume(): Token = tokens[pos++]

        fun parseExpression(): Double {
            var value = parseTerm()
            while (true) {
                val t = peek()
                if (t is Token.Op && (t.symbol == "+" || t.symbol == "-")) {
                    consume()
                    val rhs = parseTerm()
                    value = if (t.symbol == "+") value + rhs else value - rhs
                } else {
                    break
                }
            }
            return value
        }

        private fun parseTerm(): Double {
            var value = parseUnary()
            while (true) {
                val t = peek()
                if (t is Token.Op && (t.symbol == "*" || t.symbol == "/")) {
                    consume()
                    val rhs = parseUnary()
                    if (t.symbol == "*") {
                        value *= rhs
                    } else {
                        if (abs(rhs) < 1e-15) throw IllegalArgumentException("Cannot divide by 0")
                        value /= rhs
                    }
                } else {
                    break
                }
            }
            return value
        }

        private fun parseUnary(): Double {
            val t = peek()
            if (t is Token.Op && (t.symbol == "+" || t.symbol == "-")) {
                consume()
                val operand = parseUnary()
                return if (t.symbol == "-") -operand else operand
            }
            return parsePower()
        }

        private fun parsePower(): Double {
            val base = parsePostfix()
            val t = peek()
            if (t is Token.Op && t.symbol == "^") {
                consume()
                val exp = parseUnary()
                return base.pow(exp)
            }
            return base
        }

        private fun parsePostfix(): Double {
            var value = parsePrimary()
            while (true) {
                val t = peek()
                if (t is Token.Op && t.symbol == "!") {
                    consume()
                    if (value < 0 || value > 170 || abs(value - floor(value)) > 1e-9) {
                        throw IllegalArgumentException("Invalid factorial")
                    }
                    var fact = 1.0
                    for (k in 2..value.toInt()) fact *= k
                    value = fact
                } else if (t is Token.Op && t.symbol == "%") {
                    consume()
                    value /= 100.0
                } else {
                    break
                }
            }
            return value
        }

        private fun parsePrimary(): Double {
            val t = peek() ?: throw IllegalArgumentException("Unexpected end")
            return when (t) {
                is Token.Num -> {
                    consume()
                    t.value
                }
                is Token.LParen -> {
                    consume()
                    val v = parseExpression()
                    val close = peek()
                    if (close !is Token.RParen) throw IllegalArgumentException("Missing ')'")
                    consume()
                    v
                }
                is Token.Func -> {
                    consume()
                    val arg = if (peek() is Token.LParen) {
                        consume()
                        val v = parseExpression()
                        if (peek() !is Token.RParen) throw IllegalArgumentException("Missing ')'")
                        consume()
                        v
                    } else {
                        parseUnary()
                    }
                    applyFunction(t.name, arg)
                }
                else -> throw IllegalArgumentException("Syntax error")
            }
        }

        private fun applyFunction(name: String, arg: Double): Double {
            val rad = if (isDegrees) Math.toRadians(arg) else arg
            return when (name) {
                "sin" -> sin(rad)
                "cos" -> cos(rad)
                "tan" -> {
                    val c = cos(rad)
                    if (abs(c) < 1e-12) throw IllegalArgumentException("Undefined tan")
                    tan(rad)
                }
                "asin" -> {
                    if (arg < -1.0 || arg > 1.0) throw IllegalArgumentException("Domain error")
                    val res = asin(arg)
                    if (isDegrees) Math.toDegrees(res) else res
                }
                "acos" -> {
                    if (arg < -1.0 || arg > 1.0) throw IllegalArgumentException("Domain error")
                    val res = acos(arg)
                    if (isDegrees) Math.toDegrees(res) else res
                }
                "atan" -> {
                    val res = atan(arg)
                    if (isDegrees) Math.toDegrees(res) else res
                }
                "sqrt" -> {
                    if (arg < 0) throw IllegalArgumentException("Negative root")
                    sqrt(arg)
                }
                "ln" -> {
                    if (arg <= 0) throw IllegalArgumentException("Log domain error")
                    ln(arg)
                }
                "log" -> {
                    if (arg <= 0) throw IllegalArgumentException("Log domain error")
                    log10(arg)
                }
                "abs" -> abs(arg)
                else -> throw IllegalArgumentException("Unknown function $name")
            }
        }
    }
}
