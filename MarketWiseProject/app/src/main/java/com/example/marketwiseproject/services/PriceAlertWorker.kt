package com.example.marketwiseproject.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.marketwiseproject.R
import com.example.marketwiseproject.data.db.AppDatabase
import com.example.marketwiseproject.data.repository.CryptoRepository
import com.example.marketwiseproject.data.repository.StockRepository
import kotlinx.coroutines.flow.first

class PriceAlertWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    private val cryptoRepository = CryptoRepository()
    private val stockRepository = StockRepository() // Assumes default constructor works or I'll fix it
    private val database = AppDatabase.getDatabase(context)

    override suspend fun doWork(): Result {
        return try {
            val alerts = database.priceAlertDao().getAllAlerts().first()

            for (alert in alerts) {
                val price = triggeredPrice(
                    symbol = alert.symbol,
                    targetPrice = alert.targetPrice,
                    isAbove = alert.isAbove,
                    isEnabled = alert.isEnabled,
                    cryptoPrice = { symbol ->
                        cryptoRepository.getTopCryptos()
                            .find { it.symbol.equals(symbol, ignoreCase = true) }?.price
                    },
                    stockPrice = { symbol ->
                        stockRepository.getStockDetails(symbol).getOrNull()?.currentPrice
                    }
                ) ?: continue
                sendNotification(
                    "Price Alert: ${alert.symbol}",
                    "Current price: $$price reached target: $$${alert.targetPrice}"
                )
            }

            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private fun sendNotification(title: String, message: String) {
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "price_alerts",
                "Price Alerts",
                NotificationManager.IMPORTANCE_HIGH
            )
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(applicationContext, "price_alerts")
            .setSmallIcon(R.mipmap.ic_launcher) // Fallback icon
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }
}
