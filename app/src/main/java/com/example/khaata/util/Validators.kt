package com.example.khaata.util

import android.util.Patterns

object Validators {
    fun isEmail(value: String): Boolean = Patterns.EMAIL_ADDRESS.matcher(value.trim()).matches()

    /** Returns an error message, or null when the password is acceptable. */
    fun passwordError(value: String): String? = when {
        value.length < 8 || value.none { it.isLetter() } || value.none { it.isDigit() } ->
            "Use 8+ chars with letters and numbers"
        else -> null
    }

    fun parseAmount(value: String): Double? = value.trim().toDoubleOrNull()?.takeIf { it > 0 }
}
