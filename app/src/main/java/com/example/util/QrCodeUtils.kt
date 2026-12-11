package com.example.util

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.util.Locale

object QrCodeUtils {

    private val UPI_ID_REGEX = Regex("^[a-zA-Z0-9._\\-]{2,64}@[a-zA-Z0-9.\\-]{2,32}$")

    fun isValidUpiId(upiId: String): Boolean {
        return UPI_ID_REGEX.matches(upiId.trim())
    }

    internal fun formatUpiAmount(totalPaise: Long): String {
        val rupees = totalPaise.coerceIn(0L, 99_999_999L) / 100.0
        return String.format(Locale.US, "%.2f", rupees)
    }

    fun buildUpiPaymentUri(
        upiId: String,
        merchantName: String,
        totalPaise: Long,
        orderNote: String
    ): String {
        val cleanVpa = com.example.security.InputSanitizer.sanitizeText(upiId, 100)
        val cleanName = com.example.security.InputSanitizer.sanitizeText(merchantName, 60)
            .ifEmpty { "KadaiOrder" }
        val amountFormatted = formatUpiAmount(totalPaise)
        val cleanNote = com.example.security.InputSanitizer.sanitizeText(orderNote, 50)
            .ifEmpty { "Restaurant Bill" }

        return Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", cleanVpa)
            .appendQueryParameter("pn", cleanName)
            .appendQueryParameter("am", amountFormatted)
            .appendQueryParameter("cu", "INR")
            .appendQueryParameter("tn", cleanNote)
            .build()
            .toString()
    }

    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap? {
        if (content.isBlank()) return null
        return runCatching {
            val hints = mapOf(
                EncodeHintType.MARGIN to 1,
                EncodeHintType.CHARACTER_SET to "UTF-8"
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val width = matrix.width
            val height = matrix.height
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
                }
            }
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, width, 0, 0, width, height)
            }
        }.getOrNull()
    }
}
