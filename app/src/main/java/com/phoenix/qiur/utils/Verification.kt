package com.phoenix.qiur.utils

import android.util.Patterns
import com.phoenix.qiur.screen.home.component.CodeInputDraft
import zxingcpp.BarcodeReader
import java.math.BigDecimal

object FieldKeys {
    const val RAW = "raw"
    const val TEXT = "text"
    const val URL = "url"
    const val SSID = "ssid"
    const val PASSWORD = "password"
    const val LATITUDE = "latitude"
    const val LONGITUDE = "longitude"
    const val QUERY = "query"
    const val PHONE = "phone"
    const val EMAIL_TO = "email_to"
    const val UPI_PAYEE = "upi_payee"
    const val UPI_AMOUNT = "upi_amount"
}

fun isUppercaseOnlyFormat(format: BarcodeReader.Format): Boolean =
    format in setOf(
        BarcodeReader.Format.CODE_39,
        BarcodeReader.Format.CODE_39_STD,
        BarcodeReader.Format.CODE_32
    )

fun isDigitsOnlyRawFormat(format: BarcodeReader.Format): Boolean =
    format in setOf(
        BarcodeReader.Format.EAN_13,
        BarcodeReader.Format.EAN_UPC,
        BarcodeReader.Format.ISBN,
        BarcodeReader.Format.EAN_8,
        BarcodeReader.Format.UPC_A,
        BarcodeReader.Format.UPC_E,
        BarcodeReader.Format.ITF,
        BarcodeReader.Format.ITF_14
    )

object CodeValidator {

    fun validateRawFormat(format: BarcodeReader.Format, rawInput: String): Map<String, String> {
        val value = rawInput.trim()
        if (value.isEmpty()) {
            return mapOf(FieldKeys.RAW to "Value cannot be empty.")
        }

        val message: String? = when (format) {
            BarcodeReader.Format.EAN_13,
            BarcodeReader.Format.EAN_UPC,
            BarcodeReader.Format.ISBN -> validateGtinCheckDigit(value, expectedLength = 13)

            BarcodeReader.Format.EAN_8 -> validateGtinCheckDigit(value, expectedLength = 8)

            BarcodeReader.Format.UPC_A -> validateGtinCheckDigit(value, expectedLength = 12)

            BarcodeReader.Format.UPC_E -> {
                if (!value.matches(Regex("^\\d+$"))) "Only digits (0-9) are allowed."
                else if (value.length !in 6..8) "UPC-E must be 6 to 8 digits."
                else null
            }

            BarcodeReader.Format.ITF,
            BarcodeReader.Format.ITF_14 -> {
                if (!value.matches(Regex("^\\d+$"))) "Only digits (0-9) are allowed."
                else if (value.length % 2 != 0) "ITF barcodes require an even number of digits."
                else null
            }

            BarcodeReader.Format.CODE_39,
            BarcodeReader.Format.CODE_39_STD,
            BarcodeReader.Format.CODE_32 -> {
                val allowed = Regex("^[0-9A-Z\\-. $/+%]+$")
                if (!value.matches(allowed)) {
                    "Supports A-Z, 0-9, space, and - . $ / + %."
                } else null
            }

            BarcodeReader.Format.CODE_39_EXT,
            BarcodeReader.Format.CODE_93,
            BarcodeReader.Format.CODE_128 -> {
                if (!value.all { it.code in 0..127 }) {
                    "${format.name} only supports ASCII characters."
                } else null
            }

            BarcodeReader.Format.CODABAR -> {
                if (!value.matches(Regex("^[0-9A-Da-d\\-$:/.+]+$"))) {
                    "Codabar only supports digits, A-D, and - $ : / . +."
                } else null
            }

            else -> null
        }

        return if (message != null) mapOf(FieldKeys.RAW to message) else emptyMap()
    }

    fun validateContent(contentType: CodeContentType, draft: CodeInputDraft): Map<String, String> {
        val errors = mutableMapOf<String, String>()

        when (contentType) {
            CodeContentType.TEXT -> {
                if (draft.text.isBlank()) {
                    errors[FieldKeys.TEXT] = "Please enter text to encode."
                }
            }

            CodeContentType.URL -> {
                val clean = draft.url.trim()
                if (clean.isEmpty()) {
                    errors[FieldKeys.URL] = "Please enter a URL."
                } else {
                    val candidate = if ("://" in clean) clean else "https://$clean"
                    if (!Patterns.WEB_URL.matcher(candidate).matches()) {
                        errors[FieldKeys.URL] = "Enter a valid URL (e.g., https://example.com)."
                    }
                }
            }

            CodeContentType.WIFI -> {
                if (draft.ssid.isBlank()) {
                    errors[FieldKeys.SSID] = "Network SSID is required."
                } else if (draft.ssid.toByteArray(Charsets.UTF_8).size > 32) {
                    errors[FieldKeys.SSID] = "SSID must be 32 bytes or fewer."
                }
                if (draft.security == CodeContent.WifiSecurity.WPA && draft.password.length !in 8..63) {
                    errors[FieldKeys.PASSWORD] = "WPA password must be 8 to 63 characters."
                }
            }

            CodeContentType.GEO -> {
                val lat = draft.latitude.trim().toDoubleOrNull()
                if (lat == null) {
                    errors[FieldKeys.LATITUDE] = "Enter a valid number (-90 to 90)."
                } else if (lat !in -90.0..90.0) {
                    errors[FieldKeys.LATITUDE] = "Latitude must be between -90 and 90."
                }

                val lng = draft.longitude.trim().toDoubleOrNull()
                if (lng == null) {
                    errors[FieldKeys.LONGITUDE] = "Enter a valid number (-180 to 180)."
                } else if (lng !in -180.0..180.0) {
                    errors[FieldKeys.LONGITUDE] = "Longitude must be between -180 and 180."
                }
            }

            CodeContentType.PHONE -> {
                val cleaned = draft.phone.trim()
                if (!cleaned.matches(Regex("^\\+?[0-9\\s\\-()]{4,20}$"))) {
                    errors[FieldKeys.PHONE] = "Enter a valid phone number."
                }
            }

            CodeContentType.EMAIL -> {
                val to = draft.emailTo.trim()
                if (to.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(to).matches()) {
                    errors[FieldKeys.EMAIL_TO] = "Enter a valid recipient email address."
                }
            }

            CodeContentType.PAYMENT_UPI -> {
                val pa = draft.upiPayeeAddress.trim()
                if (!pa.matches(Regex("^[a-zA-Z0-9.\\-_]{2,256}@[a-zA-Z0-9]{2,64}$"))) {
                    errors[FieldKeys.UPI_PAYEE] = "Enter a valid UPI ID (e.g., name@bank)."
                }
                if (draft.upiAmount.isNotBlank()) {
                    val amount = draft.upiAmount.trim().toBigDecimalOrNull()
                    if (amount == null || amount <= BigDecimal.ZERO) {
                        errors[FieldKeys.UPI_AMOUNT] = "Amount must be greater than 0."
                    }
                }
            }

            else -> errors.putAll(validateRawFormat(BarcodeReader.Format.QR_CODE, draft.rawValue))
        }

        return errors
    }

    private fun validateGtinCheckDigit(digits: String, expectedLength: Int): String? {
        if (!digits.matches(Regex("^\\d+$"))) {
            return "Only digits (0-9) are allowed."
        }
        if (digits.length != expectedLength) {
            return "Must be exactly $expectedLength digits."
        }

        val payload = digits.dropLast(1)
        val actualCheck = digits.last().digitToInt()

        var sum = 0
        var multiplyByThree = true
        for (i in payload.lastIndex downTo 0) {
            val d = payload[i].digitToInt()
            sum += if (multiplyByThree) d * 3 else d
            multiplyByThree = !multiplyByThree
        }

        val expectedCheck = (10 - (sum % 10)) % 10
        return if (expectedCheck == actualCheck) {
            null
        } else {
            "Invalid check digit (expected $expectedCheck, got $actualCheck)."
        }
    }
}