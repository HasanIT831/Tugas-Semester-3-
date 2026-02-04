package com.example.ursaevent

/**
 * 🔒 Fungsi hashing sederhana
 * Huruf: geser +2
 * Angka: geser +5
 * Simbol: tetap
 */
fun customHash(input: String): String {
    val sb = StringBuilder()
    for (char in input) {
        val hashedChar = when {
            char.isLetter() -> {
                val base = if (char.isUpperCase()) 'A' else 'a'
                ((char - base + 2) % 26 + base.code).toChar()
            }
            char.isDigit() -> {
                val base = '0'
                ((char - base + 5) % 10 + base.code).toChar()
            }
            else -> char
        }
        sb.append(hashedChar)
    }
    return sb.toString()
}
