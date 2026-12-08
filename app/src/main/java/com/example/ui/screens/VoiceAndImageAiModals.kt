package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.formatNumberPlain
import com.example.core.formatRupees
import com.example.data.local.ParsedSpreadsheetItem
import com.example.data.model.BillLineItem
import com.example.data.model.BillType
import com.example.data.model.PaymentStatus
import com.example.data.repository.AiExtractedItem
import com.example.data.repository.AiVoiceCommandResult
import com.example.ui.AiTaskState
import com.example.ui.ImageTargetMode
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardWhite
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldTint
import com.example.ui.theme.IndigoSale
import com.example.ui.theme.IndigoTint
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.RoseText
import com.example.ui.theme.WarmSurfaceVariant
import kotlin.math.roundToLong

@Composable
fun VoiceAiCommandDialog(
    initialTranscript: String,
    aiState: AiTaskState,
    onDismiss: () -> Unit,
    onParseWithAi: (String) -> Unit,
    onApplyVoiceCommand: (AiVoiceCommandResult) -> Unit
) {
    val context = LocalContext.current
    var transcript by remember(initialTranscript) { mutableStateOf(initialTranscript) }
    var speechLocale by remember { mutableStateOf("en-IN") }
    var micNotice by remember { mutableStateOf<String?>(null) }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            transcript = spoken
            onParseWithAi(spoken)
        }
    }

    val launchSpeechIntent = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, speechLocale)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak in Hindi, English, or Hinglish...")
        }
        try {
            speechLauncher.launch(intent)
        } catch (_: Exception) {
            micNotice = "Speech recognizer unavailable on this device. Type your command below."
        }
    }

    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchSpeechIntent()
        } else {
            micNotice = "Microphone permission denied. You can still type in Hindi, English, or Hinglish."
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Mic, contentDescription = null, tint = IndigoSale)
                Text("VoiceKhata AI Assistant", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = speechLocale == "en-IN",
                        onClick = { speechLocale = "en-IN" },
                        label = { Text("Hinglish / EN") }
                    )
                    FilterChip(
                        selected = speechLocale == "hi-IN",
                        onClick = { speechLocale = "hi-IN" },
                        label = { Text("हिन्दी (Hindi)") }
                    )
                }

                OutlinedTextField(
                    value = transcript,
                    onValueChange = { transcript = it },
                    label = { Text("Speak or type command") },
                    placeholder = { Text("e.g. Aditya ne 500 udhaar liye / 2 kg moong dal") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        val hasPerm = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) {
                            launchSpeechIntent()
                        } else {
                            audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoSale),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Tap to Speak (${if (speechLocale == "hi-IN") "Hindi" else "Hinglish / English"})")
                }

                if (!micNotice.isNullOrBlank()) {
                    Text(micNotice!!, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                }

                // Quick sample chips
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "Aditya ne 500 udhaar liye",
                        "2 kilo moong dal aur 1 harpic cash sale",
                        "सरसों तेल 180 रुपये लीटर"
                    ).forEach { sample ->
                        Surface(
                            onClick = { transcript = sample },
                            shape = RoundedCornerShape(16.dp),
                            color = WarmSurfaceVariant
                        ) {
                            Text(
                                text = sample,
                                style = MaterialTheme.typography.labelSmall,
                                color = InkPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                when (aiState) {
                    is AiTaskState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = IndigoSale)
                            Text(aiState.label, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    is AiTaskState.Error -> {
                        Text(aiState.message, style = MaterialTheme.typography.bodySmall, color = RoseText)
                    }
                    is AiTaskState.VoiceCommandReady -> {
                        val res = aiState.result
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldTint,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${res.intent} • ${res.partyName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = EmeraldDark,
                                    fontWeight = FontWeight.Bold
                                )
                                res.items.forEach { item ->
                                    Text(
                                        text = "• ${item.name}: ${formatNumberPlain(item.quantity, false)} ${item.unit} × ${formatRupees(item.salePrice)} = ${formatRupees(item.lineAmount)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkPrimary
                                    )
                                }
                                HorizontalDivider(color = CardBorder)
                                Text(
                                    text = "Total: ${formatRupees(res.totalAmount)}  |  Received: ${formatRupees(res.receivedAmount)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = InkPrimary
                                )
                            }
                        }
                    }
                    else -> Unit
                }
            }
        },
        confirmButton = {
            if (aiState is AiTaskState.VoiceCommandReady) {
                Button(
                    onClick = { onApplyVoiceCommand(aiState.result) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Save Entry")
                }
            } else {
                Button(
                    onClick = { onParseWithAi(transcript) },
                    enabled = transcript.isNotBlank() && aiState !is AiTaskState.Loading,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Calculate with AI")
                }
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun CameraSourceAndExtractionDialog(
    targetMode: ImageTargetMode,
    aiState: AiTaskState,
    onLaunchCamera: () -> Unit,
    onLaunchGallery: () -> Unit,
    onDismiss: () -> Unit,
    onSaveSeparatedItemsToCatalog: (List<ParsedSpreadsheetItem>) -> Unit,
    onCreateBillFromSeparatedItems: (
        partyName: String,
        items: List<BillLineItem>,
        totalAmount: Double,
        receivedAmount: Double
    ) -> Unit
) {
    val editableItems = remember(aiState) {
        mutableStateListOf<Pair<Boolean, AiExtractedItem>>().apply {
            if (aiState is AiTaskState.ImageItemsReady) {
                addAll(aiState.result.items.map { true to it })
            }
        }
    }

    var partyName by remember(aiState) {
        mutableStateOf(
            if (aiState is AiTaskState.ImageItemsReady && aiState.result.partyName.isNotBlank()) {
                aiState.result.partyName
            } else {
                "Cash Sale"
            }
        )
    }
    var paymentMode by remember { mutableStateOf(PaymentStatus.PAID) }
    var halfPaidText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (targetMode == ImageTargetMode.SEPARATE_CATALOG_ITEMS) {
                    "Separate Items from Image"
                } else {
                    "Scan Bill / Separate Items"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (aiState) {
                    is AiTaskState.Idle -> {
                        Text(
                            text = "Capture a photo of a handwritten list, kirana parchi, printed bill, or rate card. Gemini AI will separate each item and auto-calculate prices.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                        Button(
                            onClick = onLaunchCamera,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_camera_capture_button")
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open Camera")
                        }
                        OutlinedButton(
                            onClick = onLaunchGallery,
                            border = BorderStroke(1.dp, EmeraldPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_gallery_picker_button")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = EmeraldDark, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Choose from Photos", color = EmeraldDark)
                        }
                    }

                    is AiTaskState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = EmeraldPrimary)
                            Text(aiState.label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    is AiTaskState.Error -> {
                        Text(aiState.message, style = MaterialTheme.typography.bodySmall, color = RoseText)
                        Button(
                            onClick = onLaunchCamera,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Retake Photo")
                        }
                    }

                    is AiTaskState.ImageItemsReady -> {
                        Text(
                            text = "AI separated ${editableItems.size} items:",
                            style = MaterialTheme.typography.titleSmall,
                            color = EmeraldDark,
                            fontWeight = FontWeight.Bold
                        )

                        if (targetMode == ImageTargetMode.SCAN_BILL_TO_INVOICE) {
                            OutlinedTextField(
                                value = partyName,
                                onValueChange = { partyName = it },
                                label = { Text("Party / Customer Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        editableItems.forEachIndexed { idx, (checked, item) ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CardWhite,
                                border = BorderStroke(1.dp, CardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { isChecked ->
                                            editableItems[idx] = isChecked to item
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.name, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                                        Text(
                                            text = "${item.languageTag} • ${formatNumberPlain(item.quantity, false)} ${item.unit} × ${formatRupees(item.salePrice)} = ${formatRupees(item.lineAmount)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkSecondary
                                        )
                                    }
                                }
                            }
                        }

                        val selectedItems = editableItems.filter { it.first }.map { it.second }
                        val sumTotal = ((selectedItems.sumOf { it.lineAmount }) * 100.0).roundToLong() / 100.0
                        Text(
                            text = "Calculated Total: ${formatRupees(sumTotal)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary,
                            fontWeight = FontWeight.Bold
                        )

                        if (targetMode == ImageTargetMode.SCAN_BILL_TO_INVOICE) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = paymentMode == PaymentStatus.PAID,
                                    onClick = { paymentMode = PaymentStatus.PAID },
                                    label = { Text("Paid") }
                                )
                                FilterChip(
                                    selected = paymentMode == PaymentStatus.HALF_PAID,
                                    onClick = {
                                        paymentMode = PaymentStatus.HALF_PAID
                                        halfPaidText = formatNumberPlain(sumTotal / 2.0, false)
                                    },
                                    label = { Text("Half Paid") }
                                )
                                FilterChip(
                                    selected = paymentMode == PaymentStatus.UNPAID,
                                    onClick = { paymentMode = PaymentStatus.UNPAID },
                                    label = { Text("Unpaid") }
                                )
                            }
                            if (paymentMode == PaymentStatus.HALF_PAID) {
                                OutlinedTextField(
                                    value = halfPaidText,
                                    onValueChange = { halfPaidText = it },
                                    label = { Text("Received Amount ₹") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    else -> Unit
                }
            }
        },
        confirmButton = {
            if (aiState is AiTaskState.ImageItemsReady) {
                val selected = editableItems.filter { it.first }.map { it.second }
                if (targetMode == ImageTargetMode.SEPARATE_CATALOG_ITEMS) {
                    Button(
                        onClick = {
                            onSaveSeparatedItemsToCatalog(
                                selected.map {
                                    ParsedSpreadsheetItem(
                                        name = it.name,
                                        code = "",
                                        languageTag = it.languageTag,
                                        unit = it.unit,
                                        salePrice = it.salePrice,
                                        purchasePrice = it.purchasePrice
                                    )
                                }
                            )
                        },
                        enabled = selected.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                    ) {
                        Text("Save ${selected.size} Items")
                    }
                } else {
                    val sumTotal = ((selected.sumOf { it.lineAmount }) * 100.0).roundToLong() / 100.0
                    val received = when (paymentMode) {
                        PaymentStatus.PAID -> sumTotal
                        PaymentStatus.UNPAID -> 0.0
                        PaymentStatus.HALF_PAID -> (halfPaidText.toDoubleOrNull() ?: (sumTotal / 2.0)).coerceIn(0.0, sumTotal)
                    }
                    Button(
                        onClick = {
                            onCreateBillFromSeparatedItems(
                                partyName.ifBlank { "Cash Sale" },
                                selected.map {
                                    BillLineItem(
                                        name = it.name,
                                        quantity = it.quantity,
                                        unit = it.unit,
                                        pricePerUnit = it.salePrice,
                                        amount = it.lineAmount
                                    )
                                },
                                sumTotal,
                                received
                            )
                        },
                        enabled = selected.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                    ) {
                        Text("Create Invoice")
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
