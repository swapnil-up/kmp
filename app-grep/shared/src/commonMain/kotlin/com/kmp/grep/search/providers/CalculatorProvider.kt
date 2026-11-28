package com.kmp.grep.search.providers

import com.kmp.grep.search.ResultType
import com.kmp.grep.search.SearchAction
import com.kmp.grep.search.SearchProvider
import com.kmp.grep.search.SearchResult
import com.kmp.platform.Log
import kotlin.math.pow
import kotlin.math.round

class CalculatorProvider : SearchProvider {

    override suspend fun search(query: String): List<SearchResult> {
        val trimmed = query.trim()
        if (!looksLikeMath(trimmed)) return emptyList()

        return try {
            val result = evaluate(trimmed)
            val formatted = if (result == result.toLong().toDouble()) {
                result.toLong().toString()
            } else {
                val rounded = round(result * 1_000_000.0) / 1_000_000.0
                if (rounded == rounded.toLong().toDouble()) {
                    rounded.toLong().toString()
                } else {
                    rounded.toString()
                }
            }
            Log.d("GrepCalc", "query='$trimmed' => $formatted")
            listOf(
                SearchResult(
                    id = "calc_$trimmed",
                    title = formatted,
                    subtitle = trimmed,
                    type = ResultType.CALCULATOR,
                    actions = listOf(SearchAction.CopyToClipboard(formatted)),
                    relevance = 0.9f,
                )
            )
        } catch (e: Exception) {
            Log.e("GrepCalc", "Failed to evaluate '$trimmed'", e)
            emptyList()
        }
    }

    private fun looksLikeMath(s: String): Boolean {
        if (s.isEmpty()) return false
        if (s.length > 50) return false
        val mathChars = setOf('0', '1', '2', '3', '4', '5', '6', '7', '8', '9', '+', '-', '*', '/', '.', '(', ')', ' ', '%', '^')
        return s.all { it in mathChars } && s.any { it in '0'..'9' }
    }

    private fun evaluate(expr: String): Double {
        val tokens = tokenize(expr)
        val result = parseExpression(tokens, 0)
        return result.first
    }

    private fun tokenize(expr: String): List<String> {
        val tokens = mutableListOf<String>()
        var i = 0
        while (i < expr.length) {
            when {
                expr[i].isWhitespace() -> i++
                expr[i] in "+-" -> {
                    tokens.add(expr[i].toString())
                    i++
                }
                expr[i] in "*/^%" -> {
                    tokens.add(expr[i].toString())
                    i++
                }
                expr[i] == '(' || expr[i] == ')' -> {
                    tokens.add(expr[i].toString())
                    i++
                }
                expr[i].isDigit() || expr[i] == '.' -> {
                    val start = i
                    while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) i++
                    tokens.add(expr.substring(start, i))
                }
                else -> i++
            }
        }
        return tokens
    }

    private fun parseExpression(tokens: List<String>, pos: Int): Pair<Double, Int> {
        var (left, curPos) = parseTerm(tokens, pos)
        while (curPos < tokens.size && tokens[curPos] in listOf("+", "-")) {
            val op = tokens[curPos]
            val (right, nextPos) = parseTerm(tokens, curPos + 1)
            left = if (op == "+") left + right else left - right
            curPos = nextPos
        }
        return left to curPos
    }

    private fun parseTerm(tokens: List<String>, pos: Int): Pair<Double, Int> {
        var (left, curPos) = parsePower(tokens, pos)
        while (curPos < tokens.size && tokens[curPos] in listOf("*", "/", "%")) {
            val op = tokens[curPos]
            val (right, nextPos) = parsePower(tokens, curPos + 1)
            left = when (op) {
                "*" -> left * right
                "/" -> left / right
                "%" -> left % right
                else -> left
            }
            curPos = nextPos
        }
        return left to curPos
    }

    private fun parsePower(tokens: List<String>, pos: Int): Pair<Double, Int> {
        val (base, curPos) = parseUnary(tokens, pos)
        if (curPos < tokens.size && tokens[curPos] == "^") {
            val (exp, nextPos) = parseUnary(tokens, curPos + 1)
            return base.pow(exp) to nextPos
        }
        return base to curPos
    }

    private fun parseUnary(tokens: List<String>, pos: Int): Pair<Double, Int> {
        if (pos < tokens.size && tokens[pos] == "-") {
            val (value, nextPos) = parsePrimary(tokens, pos + 1)
            return -value to nextPos
        }
        if (pos < tokens.size && tokens[pos] == "+") {
            return parsePrimary(tokens, pos + 1)
        }
        return parsePrimary(tokens, pos)
    }

    private fun parsePrimary(tokens: List<String>, pos: Int): Pair<Double, Int> {
        if (pos >= tokens.size) return 0.0 to pos
        if (tokens[pos] == "(") {
            val (value, nextPos) = parseExpression(tokens, pos + 1)
            val afterParen = if (nextPos < tokens.size && tokens[nextPos] == ")") nextPos + 1 else nextPos
            return value to afterParen
        }
        val num = tokens[pos].toDoubleOrNull() ?: 0.0
        return num to pos + 1
    }
}
