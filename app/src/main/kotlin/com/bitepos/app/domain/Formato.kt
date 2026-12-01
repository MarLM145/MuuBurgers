package com.bitepos.app.domain

import java.text.NumberFormat
import java.util.Locale

fun Double.dinero(): String = NumberFormat.getCurrencyInstance(Locale("es", "MX")).format(this)
