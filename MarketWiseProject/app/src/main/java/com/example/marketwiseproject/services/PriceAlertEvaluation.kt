package com.example.marketwiseproject.services

internal suspend fun triggeredPrice(
    symbol: String,
    targetPrice: Double,
    isAbove: Boolean,
    isEnabled: Boolean,
    cryptoPrice: suspend (String) -> Double?,
    stockPrice: suspend (String) -> Double?
): Double? {
    if (!isEnabled) return null

    val price = cryptoPrice(symbol) ?: stockPrice(symbol) ?: return null
    return price.takeIf { if (isAbove) it >= targetPrice else it <= targetPrice }
}
