package com.example.marketwiseproject.services

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PriceAlertEvaluationTest {
    @Test
    fun `above alert triggers at or above the target`() = runTest {
        assertNull(evaluateCrypto(99.99, isAbove = true))
        assertEquals(100.0, evaluateCrypto(100.0, isAbove = true)!!, 0.0)
        assertEquals(100.01, evaluateCrypto(100.01, isAbove = true)!!, 0.0)
    }

    @Test
    fun `below alert triggers at or below the target`() = runTest {
        assertNull(evaluateCrypto(100.01, isAbove = false))
        assertEquals(100.0, evaluateCrypto(100.0, isAbove = false)!!, 0.0)
        assertEquals(99.99, evaluateCrypto(99.99, isAbove = false)!!, 0.0)
    }

    @Test
    fun `missing crypto quote falls back to the stock quote for the same symbol`() = runTest {
        val price = triggeredPrice(
            symbol = "AAPL",
            targetPrice = 100.0,
            isAbove = true,
            isEnabled = true,
            cryptoPrice = { symbol ->
                assertEquals("AAPL", symbol)
                null
            },
            stockPrice = { symbol ->
                assertEquals("AAPL", symbol)
                101.25
            }
        )

        assertEquals(101.25, price!!, 0.0)
    }

    @Test
    fun `missing quotes do not trigger even a below alert`() = runTest {
        val price = triggeredPrice(
            symbol = "UNKNOWN",
            targetPrice = 100.0,
            isAbove = false,
            isEnabled = true,
            cryptoPrice = { null },
            stockPrice = { null }
        )

        assertNull(price)
    }

    @Test
    fun `disabled alert skips both quote providers`() = runTest {
        val price = triggeredPrice(
            symbol = "BTC",
            targetPrice = 100.0,
            isAbove = true,
            isEnabled = false,
            cryptoPrice = { error("Disabled alerts must not request a crypto quote") },
            stockPrice = { error("Disabled alerts must not request a stock quote") }
        )

        assertNull(price)
    }

    private suspend fun evaluateCrypto(price: Double, isAbove: Boolean): Double? =
        triggeredPrice(
            symbol = "BTC",
            targetPrice = 100.0,
            isAbove = isAbove,
            isEnabled = true,
            cryptoPrice = { price },
            stockPrice = { error("A crypto quote must take priority over stock lookup") }
        )
}
