package com.example.ui.util

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import org.json.JSONObject

data class ParsedQrCredentials(
    val appId: String,
    val appSecret: String,
    val sandbox: Boolean = false
)

object QrCodeHelper {

    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap? {
        return runCatching {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.MARGIN to 1
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            for (x in 0 until sizePx) {
                for (y in 0 until sizePx) {
                    bmp.setPixel(x, y, if (matrix[x, y]) Color.parseColor("#191C24") else Color.WHITE)
                }
            }
            bmp
        }.getOrNull()
    }

    fun parseCredentialPayload(raw: String): ParsedQrCredentials? {
        val text = raw.trim()
        if (text.isBlank()) return null

        // Format 1: JSON {"appId":"...","appSecret":"...","sandbox":true}
        if (text.startsWith("{")) {
            runCatching {
                val obj = JSONObject(text)
                val appId = obj.optString("appId").ifBlank { obj.optString("appid") }
                val secret = obj.optString("appSecret")
                    .ifBlank { obj.optString("clientSecret") }
                    .ifBlank { obj.optString("secret") }
                    .ifBlank { obj.optString("token") }
                val sandbox = obj.optBoolean("sandbox", false)
                if (appId.isNotBlank() && secret.isNotBlank()) {
                    return ParsedQrCredentials(appId, secret, sandbox)
                }
            }
        }

        // Format 2: URI scheme qqbot://login?appId=...&secret=...&sandbox=true
        if (text.contains("appId=", ignoreCase = true)) {
            runCatching {
                val uri = Uri.parse(text)
                val appId = uri.getQueryParameter("appId")
                    ?: uri.getQueryParameter("appid")
                    ?: ""
                val secret = uri.getQueryParameter("secret")
                    ?: uri.getQueryParameter("appSecret")
                    ?: uri.getQueryParameter("key")
                    ?: ""
                val sandbox = uri.getQueryParameter("sandbox")?.toBooleanStrictOrNull() ?: false
                if (appId.isNotBlank() && secret.isNotBlank()) {
                    return ParsedQrCredentials(appId, secret, sandbox)
                }
            }
        }

        // Format 3: appId:appSecret or appId|appSecret
        val separator = when {
            text.contains(":") && !text.startsWith("http") -> ":"
            text.contains("|") -> "|"
            else -> null
        }
        if (separator != null) {
            val parts = text.split(separator, limit = 2)
            if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                return ParsedQrCredentials(parts[0].trim(), parts[1].trim(), false)
            }
        }

        return null
    }
}
