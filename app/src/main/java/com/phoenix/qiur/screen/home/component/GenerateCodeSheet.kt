package com.phoenix.qiur.screen.home.component

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phoenix.qiur.ui.theme.firstListShape
import com.phoenix.qiur.ui.theme.lastListShape
import com.phoenix.qiur.ui.theme.middleListShape
import com.phoenix.qiur.utils.CodeContent
import com.phoenix.qiur.utils.CodeContentType
import com.phoenix.qiur.utils.CodeValidator
import com.phoenix.qiur.utils.FieldKeys
import com.phoenix.qiur.utils.isDigitsOnlyRawFormat
import com.phoenix.qiur.utils.isUppercaseOnlyFormat
import kotlinx.coroutines.launch
import zxingcpp.BarcodeReader
import androidx.core.net.toUri


sealed interface GenerateTarget {
    val title: String
    val description: String
    val format: BarcodeReader.Format

    data class Content(
        val contentType: CodeContentType,
        override val title: String,
        override val description: String,
        override val format: BarcodeReader.Format = BarcodeReader.Format.QR_CODE
    ) : GenerateTarget

    data class RawFormat(
        override val format: BarcodeReader.Format,
        override val description: String,
        override val title: String = format.name
    ) : GenerateTarget
}

data class CodeInputDraft(
    val text: String = "",
    val url: String = "",
    val ssid: String = "",
    val password: String = "",
    val security: CodeContent.WifiSecurity = CodeContent.WifiSecurity.WPA,
    val hidden: Boolean = false,
    val latitude: String = "",
    val longitude: String = "",
    val query: String = "",
    val phone: String = "",
    val emailTo: String = "",
    val emailSubject: String = "",
    val emailBody: String = "",
    val upiPayeeAddress: String = "",
    val upiPayeeName: String = "",
    val upiAmount: String = "",
    val rawValue: String = ""
)

val contentTargets = listOf(
    GenerateTarget.Content(CodeContentType.TEXT, "Text", "Plain text message or note"),
    GenerateTarget.Content(CodeContentType.URL, "Website URL", "Link starting with https://"),
    GenerateTarget.Content(
        CodeContentType.WIFI,
        "Wi-Fi Network",
        "SSID, password, and security type"
    ),
    GenerateTarget.Content(CodeContentType.GEO, "Geo Location", "Latitude, longitude, and label"),
    GenerateTarget.Content(CodeContentType.PHONE, "Phone Number", "Dialable telephone number"),
    GenerateTarget.Content(CodeContentType.EMAIL, "Email", "Recipient, subject, and body"),
    GenerateTarget.Content(
        CodeContentType.PAYMENT_UPI,
        "UPI Payment",
        "Payee VPA, name, and amount"
    )
)

val rawFormatTargets = listOf(
    GenerateTarget.RawFormat(BarcodeReader.Format.QR_CODE, "2D matrix QR code"),
    GenerateTarget.RawFormat(BarcodeReader.Format.DATA_MATRIX, "Compact 2D matrix code"),
    GenerateTarget.RawFormat(BarcodeReader.Format.AZTEC, "Compact 2D Aztec code"),
    GenerateTarget.RawFormat(BarcodeReader.Format.PDF_417, "Stacked 2D barcode"),
    GenerateTarget.RawFormat(BarcodeReader.Format.CODE_128, "High-density alphanumeric 1D barcode"),
    GenerateTarget.RawFormat(BarcodeReader.Format.CODE_39, "Alphanumeric 1D barcode"),
    GenerateTarget.RawFormat(BarcodeReader.Format.EAN_13, "13-digit retail product barcode"),
    GenerateTarget.RawFormat(BarcodeReader.Format.EAN_8, "8-digit compact retail barcode"),
    GenerateTarget.RawFormat(BarcodeReader.Format.UPC_A, "12-digit standard UPC barcode"),
    GenerateTarget.RawFormat(
        BarcodeReader.Format.CODABAR,
        "Numeric 1D barcode with start/stop chars"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodeFormatBottomSheet(
    onPick: (GenerateTarget) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberBottomSheetState(SheetValue.Hidden)
    val coroutineScope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = { onDismiss() },
        sheetState = sheetState,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            item {
                Text(
                    text = "Content Types",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                )
            }
            itemsIndexed(items = contentTargets) { index, target ->
                FormatTargetRow(
                    title = target.title,
                    target.description,
                    shape = when (index) {
                        0 -> firstListShape
                        contentTargets.lastIndex -> lastListShape
                        else -> middleListShape
                    },
                    onClick = {
                        coroutineScope.launch {
                            sheetState.hide()
                            onDismiss()
                        }
                        onPick(target)
                    }
                )
            }

            item {
                Text(
                    text = "Raw Codes",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                )
            }
            itemsIndexed(items = rawFormatTargets) { index, target ->
                FormatTargetRow(
                    title = target.title,
                    target.description,
                    shape = when (index) {
                        0 -> firstListShape
                        rawFormatTargets.lastIndex -> lastListShape
                        else -> middleListShape
                    },
                    onClick = {
                        coroutineScope.launch {
                            sheetState.hide()
                            onDismiss()
                        }
                        onPick(target)
                    }
                )
            }
        }
    }
}

@Composable
private fun FormatTargetRow(
    title: String,
    subtitle: String,
    shape: androidx.compose.ui.graphics.Shape,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceColorAtElevation(4.dp))
            .clickable(onClick = { onClick() })
            .padding(vertical = 12.dp, horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun GenerateCodeInputDialog(
    target: GenerateTarget?,
    onDismiss: () -> Unit,
    onGenerate: (format: BarcodeReader.Format, content: CodeContent) -> Unit
) {
    if (target == null) return

    var draft by remember(target) { mutableStateOf(CodeInputDraft()) }
    var fieldErrors: Map<String, String> by remember(target) { mutableStateOf(emptyMap()) }

    fun setError(key: String, message: String?) {
        fieldErrors = if (message == null) {
            fieldErrors - key
        } else {
            fieldErrors + (key to message)
        }
    }

    fun handleDigitsOnlyChange(
        key: String,
        newValue: String,
        allowDecimal: Boolean = false,
        allowLeadingMinus: Boolean = false,
        onDraftUpdate: (String) -> Unit
    ) {
        onDraftUpdate(newValue)
        val regex = when {
            allowDecimal && allowLeadingMinus -> Regex("^-?\\d*(\\.\\d*)?$")
            allowDecimal -> Regex("^\\d*(\\.\\d*)?$")
            else -> Regex("^\\d*$")
        }
        if (newValue.isNotEmpty() && !newValue.matches(regex)) {
            setError(
                key,
                if (allowDecimal) "Only numeric digits are allowed." else "Only digits (0-9) are allowed."
            )
        } else {
            setError(key, null)
        }
    }

    fun submit() {
        val errors = when (target) {
            is GenerateTarget.RawFormat -> CodeValidator.validateRawFormat(
                target.format,
                draft.rawValue
            )

            is GenerateTarget.Content -> CodeValidator.validateContent(target.contentType, draft)
        }

        if (errors.isNotEmpty()) {
            fieldErrors = errors
            return
        }

        val built = buildCodeContent(target, draft)
        if (built == null) {
            fieldErrors = mapOf(FieldKeys.RAW to "Could not build code payload from input.")
            return
        }

        fieldErrors = emptyMap()
        onGenerate(target.format, built)
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Generate ${target.title}") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (target) {
                    is GenerateTarget.RawFormat -> {
                        val uppercaseOnly = isUppercaseOnlyFormat(target.format)
                        val digitsOnly = isDigitsOnlyRawFormat(target.format)
                        val rawError = fieldErrors[FieldKeys.RAW]

                        OutlinedTextField(
                            value = draft.rawValue,
                            onValueChange = { incoming ->
                                val normalized =
                                    if (uppercaseOnly) incoming.uppercase() else incoming
                                draft = draft.copy(rawValue = normalized)
                                if (digitsOnly && normalized.isNotEmpty() && !normalized.matches(
                                        Regex("^\\d*$")
                                    )
                                ) {
                                    setError(FieldKeys.RAW, "Only digits (0-9) are allowed.")
                                } else {
                                    setError(FieldKeys.RAW, null)
                                }
                            },
                            label = { Text(target.format.name) },
                            isError = rawError != null,
                            supportingText = rawError?.let { msg -> { Text(msg) } },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (digitsOnly) KeyboardType.Number else KeyboardType.Text
                            ),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    is GenerateTarget.Content -> when (target.contentType) {
                        CodeContentType.TEXT -> {
                            val err = fieldErrors[FieldKeys.TEXT]
                            OutlinedTextField(
                                value = draft.text,
                                onValueChange = {
                                    draft = draft.copy(text = it)
                                    setError(FieldKeys.TEXT, null)
                                },
                                label = { Text("Text") },
                                isError = err != null,
                                supportingText = err?.let { msg -> { Text(msg) } },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        CodeContentType.URL -> {
                            val err = fieldErrors[FieldKeys.URL]
                            OutlinedTextField(
                                value = draft.url,
                                onValueChange = {
                                    draft = draft.copy(url = it)
                                    setError(FieldKeys.URL, null)
                                },
                                label = { Text("URL") },
                                placeholder = { Text("https://example.com") },
                                isError = err != null,
                                supportingText = err?.let { msg -> { Text(msg) } },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        CodeContentType.WIFI -> {
                            val ssidErr = fieldErrors[FieldKeys.SSID]
                            val passErr = fieldErrors[FieldKeys.PASSWORD]

                            OutlinedTextField(
                                value = draft.ssid,
                                onValueChange = {
                                    draft = draft.copy(ssid = it)
                                    setError(FieldKeys.SSID, null)
                                },
                                label = { Text("Network SSID") },
                                isError = ssidErr != null,
                                supportingText = ssidErr?.let { msg -> { Text(msg) } },
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = draft.password,
                                onValueChange = {
                                    draft = draft.copy(password = it)
                                    setError(FieldKeys.PASSWORD, null)
                                },
                                label = { Text("Password") },
                                isError = passErr != null,
                                supportingText = passErr?.let { msg -> { Text(msg) } },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = draft.security == CodeContent.WifiSecurity.WPA
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    CodeContent.WifiSecurity.WPA,
                                    CodeContent.WifiSecurity.WEP,
                                    CodeContent.WifiSecurity.NONE
                                ).forEach { sec ->
                                    FilterChip(
                                        selected = draft.security == sec,
                                        onClick = {
                                            draft = draft.copy(security = sec)
                                            setError(FieldKeys.PASSWORD, null)
                                        },
                                        label = { Text(sec.name) }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { draft = draft.copy(hidden = !draft.hidden) }
                                    .padding(vertical = 4.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = draft.hidden,
                                    onCheckedChange = null
                                )
                                Text(
                                    text = "Hidden network",
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }
                        }

                        CodeContentType.GEO -> {
                            val latErr = fieldErrors[FieldKeys.LATITUDE]
                            val lngErr = fieldErrors[FieldKeys.LONGITUDE]

                            OutlinedTextField(
                                value = draft.latitude,
                                onValueChange = {
                                    handleDigitsOnlyChange(
                                        key = FieldKeys.LATITUDE,
                                        newValue = it,
                                        allowDecimal = true,
                                        allowLeadingMinus = true
                                    ) { v -> draft = draft.copy(latitude = v) }
                                },
                                label = { Text("Latitude") },
                                isError = latErr != null,
                                supportingText = latErr?.let { msg -> { Text(msg) } },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = draft.longitude,
                                onValueChange = {
                                    handleDigitsOnlyChange(
                                        key = FieldKeys.LONGITUDE,
                                        newValue = it,
                                        allowDecimal = true,
                                        allowLeadingMinus = true
                                    ) { v -> draft = draft.copy(longitude = v) }
                                },
                                label = { Text("Longitude") },
                                isError = lngErr != null,
                                supportingText = lngErr?.let { msg -> { Text(msg) } },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = draft.query,
                                onValueChange = { draft = draft.copy(query = it) },
                                label = { Text("Place / Query (Optional)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        CodeContentType.PHONE -> {
                            val phoneErr = fieldErrors[FieldKeys.PHONE]
                            OutlinedTextField(
                                value = draft.phone,
                                onValueChange = {
                                    draft = draft.copy(phone = it)
                                    if (it.isNotEmpty() && !it.matches(Regex("^[+0-9\\s\\-()]*$"))) {
                                        setError(
                                            FieldKeys.PHONE,
                                            "Only phone digits and separators (+ - ( )) are allowed."
                                        )
                                    } else {
                                        setError(FieldKeys.PHONE, null)
                                    }
                                },
                                label = { Text("Phone Number") },
                                isError = phoneErr != null,
                                supportingText = phoneErr?.let { msg -> { Text(msg) } },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        CodeContentType.EMAIL -> {
                            val toErr = fieldErrors[FieldKeys.EMAIL_TO]
                            OutlinedTextField(
                                value = draft.emailTo,
                                onValueChange = {
                                    draft = draft.copy(emailTo = it)
                                    setError(FieldKeys.EMAIL_TO, null)
                                },
                                label = { Text("To") },
                                isError = toErr != null,
                                supportingText = toErr?.let { msg -> { Text(msg) } },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = draft.emailSubject,
                                onValueChange = { draft = draft.copy(emailSubject = it) },
                                label = { Text("Subject (Optional)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = draft.emailBody,
                                onValueChange = { draft = draft.copy(emailBody = it) },
                                label = { Text("Body (Optional)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        CodeContentType.PAYMENT_UPI -> {
                            val payeeErr = fieldErrors[FieldKeys.UPI_PAYEE]
                            val amtErr = fieldErrors[FieldKeys.UPI_AMOUNT]

                            OutlinedTextField(
                                value = draft.upiPayeeAddress,
                                onValueChange = {
                                    draft = draft.copy(upiPayeeAddress = it)
                                    setError(FieldKeys.UPI_PAYEE, null)
                                },
                                label = { Text("UPI ID / Payee Address") },
                                isError = payeeErr != null,
                                supportingText = payeeErr?.let { msg -> { Text(msg) } },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = draft.upiPayeeName,
                                onValueChange = { draft = draft.copy(upiPayeeName = it) },
                                label = { Text("Payee Name (Optional)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = draft.upiAmount,
                                onValueChange = {
                                    handleDigitsOnlyChange(
                                        key = FieldKeys.UPI_AMOUNT,
                                        newValue = it,
                                        allowDecimal = true,
                                        allowLeadingMinus = false
                                    ) { v -> draft = draft.copy(upiAmount = v) }
                                },
                                label = { Text("Amount (Optional)") },
                                isError = amtErr != null,
                                supportingText = amtErr?.let { msg -> { Text(msg) } },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        else -> {
                            val rawErr = fieldErrors[FieldKeys.RAW]
                            OutlinedTextField(
                                value = draft.rawValue,
                                onValueChange = {
                                    draft = draft.copy(rawValue = it)
                                    setError(FieldKeys.RAW, null)
                                },
                                label = { Text("Raw Content") },
                                isError = rawErr != null,
                                supportingText = rawErr?.let { msg -> { Text(msg) } },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = ::submit) {
                Text("Generate")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun buildCodeContent(target: GenerateTarget, draft: CodeInputDraft): CodeContent? {
    return when (target) {
        is GenerateTarget.RawFormat -> {
            val raw = draft.rawValue.trim()
            if (raw.isEmpty()) null else CodeContent.Text(raw = raw)
        }

        is GenerateTarget.Content -> when (target.contentType) {
            CodeContentType.TEXT -> {
                if (draft.text.isBlank()) null else CodeContent.Text(raw = draft.text)
            }

            CodeContentType.URL -> {
                val clean = draft.url.trim()
                if (clean.isEmpty()) return null
                val withScheme = if ("://" in clean) clean else "https://$clean"
                val uri = withScheme.toUri()
                CodeContent.Url(
                    raw = withScheme,
                    url = withScheme,
                    scheme = uri.scheme,
                    host = uri.host
                )
            }

            CodeContentType.WIFI -> {
                if (draft.ssid.isBlank()) return null
                val typeStr = when (draft.security) {
                    CodeContent.WifiSecurity.WPA -> "WPA"
                    CodeContent.WifiSecurity.WEP -> "WEP"
                    CodeContent.WifiSecurity.NONE, CodeContent.WifiSecurity.UNKNOWN -> "nopass"
                }
                val raw =
                    "WIFI:T:$typeStr;S:${draft.ssid};P:${draft.password};H:${if (draft.hidden) "true" else "false"};;"
                CodeContent.Wifi(
                    raw = raw,
                    ssid = draft.ssid,
                    password = draft.password.ifEmpty { null },
                    security = draft.security,
                    hidden = draft.hidden
                )
            }

            CodeContentType.GEO -> {
                val lat = draft.latitude.toDoubleOrNull() ?: return null
                val lng = draft.longitude.toDoubleOrNull() ?: return null
                val q = draft.query.trim().ifEmpty { null }
                val raw = if (q != null) "geo:$lat,$lng?q=${Uri.encode(q)}" else "geo:$lat,$lng"
                CodeContent.Geo(
                    raw = raw,
                    latitude = lat,
                    longitude = lng,
                    altitude = null,
                    query = q
                )
            }

            CodeContentType.PHONE -> {
                val num = draft.phone.trim()
                if (num.isEmpty()) null else CodeContent.Phone(raw = "tel:$num", number = num)
            }

            CodeContentType.EMAIL -> {
                val to = draft.emailTo.trim()
                if (to.isEmpty()) return null
                val raw =
                    "mailto:$to?subject=${Uri.encode(draft.emailSubject)}&body=${Uri.encode(draft.emailBody)}"
                CodeContent.Email(
                    raw = raw,
                    to = listOf(to),
                    subject = draft.emailSubject.ifBlank { null },
                    body = draft.emailBody.ifBlank { null },
                    cc = emptyList(),
                    bcc = emptyList()
                )
            }

            CodeContentType.PAYMENT_UPI -> {
                val pa = draft.upiPayeeAddress.trim()
                if (pa.isEmpty()) return null
                val amt = draft.upiAmount.trim().takeIf { it.isNotEmpty() }?.toBigDecimalOrNull()
                val raw = buildString {
                    append("upi://pay?pa=${Uri.encode(pa)}")
                    if (draft.upiPayeeName.isNotBlank()) append("&pn=${Uri.encode(draft.upiPayeeName.trim())}")
                    if (amt != null) append("&am=$amt&cu=INR")
                }
                CodeContent.UpiPayment(
                    raw = raw,
                    payeeAddress = pa,
                    payeeName = draft.upiPayeeName.trim().ifEmpty { null },
                    amount = amt,
                    currency = if (amt != null) "INR" else null,
                    note = null,
                    transactionRef = null
                )
            }

            else -> {
                val raw = draft.rawValue.trim()
                if (raw.isEmpty()) null else CodeContent.Text(raw = raw)
            }
        }
    }
}