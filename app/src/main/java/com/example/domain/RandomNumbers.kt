package com.example.domain

import java.security.SecureRandom

internal fun randomIntegers(min: Int, max: Int, count: Int, unique: Boolean, random: SecureRandom): List<Int> {
    val width = max.toLong() - min.toLong() + 1
    require(width > 0 && count in 1..50 && (!unique || count.toLong() <= width))
    // Use all 32 bits so even the full signed Int range works. Rejection avoids modulo bias.
    val sampleSpace = 1L shl 32
    val limit = sampleSpace - sampleSpace % width
    fun draw(): Int {
        var draw: Long
        do { draw = random.nextInt().toLong() and 0xFFFF_FFFFL } while (draw >= limit)
        return (min.toLong() + draw % width).toInt()
    }
    if (!unique) return List(count) { draw() }
    val values = LinkedHashSet<Int>()
    while (values.size < count) values.add(draw())
    return values.toList()
}
