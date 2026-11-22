package com.example.khaata.data

import java.util.Locale
import kotlin.math.abs

enum class Currency(val code: String, val symbol: String, val label: String) {
    USD("USD", "$", "USD ($)"),
    EUR("EUR", "€", "EUR (€)"),
    GBP("GBP", "£", "GBP (£)"),
    PKR("PKR", "Rs", "PKR (Rs)"),
}

object Money {
    fun format(amount: Double, currency: Currency): String =
        "${currency.symbol} ${String.format(Locale.US, "%,.2f", abs(round2(amount)))}"

    fun signed(amount: Double, currency: Currency): String =
        (if (amount >= 0) "+" else "-") + format(amount, currency)
}
