package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.detectLanguageTag
import com.example.core.formatNumberPlain
import com.example.core.formatRupees
import com.example.data.local.CatalogItemEntity
import com.example.data.local.VoiceKhataDatabase
import com.example.ui.AiTaskState
import com.example.ui.SpreadsheetImportDialogState
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardWhite
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldTint
import com.example.ui.theme.ExcelGreen
import com.example.ui.theme.IndigoSale
import com.example.ui.theme.IndigoTint
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PdfRed
import com.example.ui.theme.RoseText
import com.example.ui.theme.SkyBlueText
import com.example.ui.theme.SkyBlueTint
import com.example.ui.theme.WarmSurfaceVariant
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

@Composable
fun ItemsScreen(
    items: List<CatalogItemEntity>,
    totalCatalogCount: Int,
    searchQuery: String,
    languageFilter: String,
    aiState: AiTaskState,
    spreadsheetState: SpreadsheetImportDialogState?,
    showManualItemDialog: Boolean,
    onDismissManualItemDialog: () -> Unit,
    onSearchChange: (String) -> Unit,
    onLanguageFilterChange: (String) -> Unit,
    onImportExcelClick: () -> Unit,
    onExportPdfClick: () -> Unit,
    onExportCsvClick: () -> Unit,
    onSaveItem: (id: Long?, name: String, code: String, lang: String?, unit: String, salePrice: Double, purchasePrice: Double?) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onRequestAiPriceCalc: (name: String, unit: String, purchase: Double?, note: String) -> Unit,
    onResetAiState: () -> Unit,
    onUpdateSpreadsheetAdjustments: (pct: String, flat: String) -> Unit,
    onCommitSpreadsheetImport: () -> Unit,
    onDismissSpreadsheetDialog: () -> Unit,
    onAdjustAllCatalogPrices: (pct: Double, flat: Double, adjustPurchase: Boolean) -> Unit
) {
    var editingItem by remember { mutableStateOf<CatalogItemEntity?>(null) }
    var showBulkAdjustDialog by remember { mutableStateOf(false) }

    val formattedCount = remember(totalCatalogCount) {
        NumberFormat.getIntegerInstance(Locale.US).format(totalCatalogCount)
    }
    val formattedMax = remember {
        NumberFormat.getIntegerInstance(Locale.US).format(VoiceKhataDatabase.MAX_ITEM_CAPACITY)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground)
    ) {
        // Header matching Screenshot 3
        Surface(color = CardWhite) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Items",
                        style = MaterialTheme.typography.headlineMedium,
                        color = InkPrimary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onImportExcelClick,
                            shape = RoundedCornerShape(22.dp),
                            color = EmeraldTint,
                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.28f)),
                            modifier = Modifier.testTag("import_excel_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudUpload,
                                    contentDescription = "Import Excel or CSV",
                                    tint = EmeraldDark,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Import",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = EmeraldDark,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        IconButton(onClick = onExportPdfClick) {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = "Export Items PDF",
                                tint = PdfRed
                            )
                        }
                        IconButton(onClick = onExportCsvClick) {
                            Icon(
                                imageVector = Icons.Rounded.TableChart,
                                contentDescription = "Export Items Excel CSV",
                                tint = ExcelGreen
                            )
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = CardBorder)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Search Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search by name or code (Hindi/English/Hinglish)", color = InkSecondary) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = InkSecondary)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CardWhite,
                        unfocusedContainerColor = CardWhite,
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = CardBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Capacity Banner + Language Chips + Bulk Adjust All Prices
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Catalog: $formattedCount / $formattedMax items",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkSecondary
                        )
                        Surface(
                            onClick = { showBulkAdjustDialog = true },
                            shape = RoundedCornerShape(16.dp),
                            color = IndigoTint,
                            modifier = Modifier.testTag("bulk_price_adjust_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = IndigoSale,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Adjust All Prices",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IndigoSale,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "ALL" to "All Languages",
                            "HINGLISH" to "Hinglish",
                            "HINDI" to "हिन्दी (Hindi)",
                            "ENGLISH" to "English"
                        ).forEach { (key, label) ->
                            val selected = languageFilter == key
                            FilterChip(
                                selected = selected,
                                onClick = { onLanguageFilterChange(key) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldTint,
                                    selectedLabelColor = EmeraldDark
                                )
                            )
                        }
                    }
                }
            }

            if (items.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, CardBorder, RoundedCornerShape(18.dp)),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = CardWhite)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No items in catalog yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tap Camera to separate items from a photo, tap Import to upload an Excel/CSV sheet (up to 20,000 items), or tap Add New Item to speak/type in Hindi, English, or Hinglish.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                    }
                }
            } else {
                items(items, key = { it.id }) { item ->
                    CatalogItemCard(
                        item = item,
                        onEdit = { editingItem = item },
                        onDelete = { onDeleteItem(item.id) }
                    )
                }
            }
        }
    }

    if (showManualItemDialog || editingItem != null) {
        AddOrEditItemDialog(
            initial = editingItem,
            aiState = aiState,
            onDismiss = {
                editingItem = null
                onDismissManualItemDialog()
                onResetAiState()
            },
            onRequestAiPrice = onRequestAiPriceCalc,
            onSave = { name, code, lang, unit, sale, purchase ->
                onSaveItem(editingItem?.id, name, code, lang, unit, sale, purchase)
                editingItem = null
                onDismissManualItemDialog()
                onResetAiState()
            }
        )
    }

    if (spreadsheetState != null) {
        SpreadsheetImportDialog(
            state = spreadsheetState,
            onUpdateAdjustments = onUpdateSpreadsheetAdjustments,
            onConfirmImport = onCommitSpreadsheetImport,
            onDismiss = onDismissSpreadsheetDialog
        )
    }

    if (showBulkAdjustDialog) {
        BulkAdjustCatalogPricesDialog(
            itemCount = totalCatalogCount,
            onDismiss = { showBulkAdjustDialog = false },
            onApply = { pct, flat, adjustPurchase ->
                onAdjustAllCatalogPrices(pct, flat, adjustPurchase)
                showBulkAdjustDialog = false
            }
        )
    }
}

@Composable
private fun CatalogItemCard(
    item: CatalogItemEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val (langBg, langFg) = when (item.languageTag) {
        "HINDI" -> IndigoTint to IndigoSale
        "HINGLISH" -> EmeraldTint to EmeraldDark
        else -> SkyBlueTint to SkyBlueText
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
            .clickable { onEdit() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(langBg)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = item.languageTag,
                            style = MaterialTheme.typography.labelSmall,
                            color = langFg,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit item",
                            tint = InkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Delete item",
                            tint = RoseText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Strictly NO stock tracking — shows Sale Price, Purchase Price, and Unit/Code
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Sale Price", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = formatRupees(item.salePrice),
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text("Purchase Price", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.purchasePrice?.let { formatRupees(it) } ?: "—",
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text("Unit", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (item.code.isNotBlank()) "${item.unit} • ${item.code}" else item.unit,
                        style = MaterialTheme.typography.titleSmall,
                        color = EmeraldDark,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun AddOrEditItemDialog(
    initial: CatalogItemEntity?,
    aiState: AiTaskState,
    onDismiss: () -> Unit,
    onRequestAiPrice: (name: String, unit: String, purchase: Double?, note: String) -> Unit,
    onSave: (name: String, code: String, lang: String?, unit: String, sale: Double, purchase: Double?) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var code by remember { mutableStateOf(initial?.code ?: "") }
    var unit by remember { mutableStateOf(initial?.unit ?: "kg") }
    var languageTag by remember { mutableStateOf(initial?.languageTag ?: "AUTO") }
    var salePriceText by remember { mutableStateOf(initial?.salePrice?.let { formatNumberPlain(it, false) } ?: "") }
    var purchasePriceText by remember {
        mutableStateOf(initial?.purchasePrice?.let { formatNumberPlain(it, false) } ?: "")
    }
    var marginPercentText by remember { mutableStateOf("15") }
    var aiNote by remember { mutableStateOf("") }
    var aiExplanation by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(aiState) {
        if (aiState is AiTaskState.PriceCalculated) {
            val s = aiState.suggestion
            salePriceText = formatNumberPlain(s.suggestedSalePrice, false)
            if (s.suggestedPurchasePrice != null) {
                purchasePriceText = formatNumberPlain(s.suggestedPurchasePrice, false)
            }
            if (s.unit.isNotBlank()) unit = s.unit
            languageTag = s.languageTag
            aiExplanation = s.explanation
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "Add Item (Hindi / English / Hinglish)" else "Edit Item",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Item Name *") },
                    placeholder = { Text("e.g. Moong Dal Peeli / मूंग दाल") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unit") },
                        placeholder = { Text("kg / pcs / ltr") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text("Code / SKU") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Language selector
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("AUTO", "HINGLISH", "HINDI", "ENGLISH").forEach { tag ->
                        FilterChip(
                            selected = languageTag == tag,
                            onClick = { languageTag = tag },
                            label = { Text(tag) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = purchasePriceText,
                        onValueChange = { raw ->
                            purchasePriceText = raw
                            val p = raw.toDoubleOrNull()
                            val m = marginPercentText.toDoubleOrNull()
                            if (p != null && m != null) {
                                val autoSale = ((p * (1.0 + m / 100.0)) * 100.0).roundToLong() / 100.0
                                salePriceText = formatNumberPlain(autoSale, false)
                            }
                        },
                        label = { Text("Purchase ₹") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = marginPercentText,
                        onValueChange = { raw ->
                            marginPercentText = raw
                            val p = purchasePriceText.toDoubleOrNull()
                            val m = raw.toDoubleOrNull()
                            if (p != null && m != null) {
                                val autoSale = ((p * (1.0 + m / 100.0)) * 100.0).roundToLong() / 100.0
                                salePriceText = formatNumberPlain(autoSale, false)
                            }
                        },
                        label = { Text("Margin %") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(0.8f)
                    )
                }

                OutlinedTextField(
                    value = salePriceText,
                    onValueChange = { salePriceText = it },
                    label = { Text("Sale Price ₹ *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                // AI Price Auto-Calculate Box
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = IndigoTint,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = aiNote,
                            onValueChange = { aiNote = it },
                            placeholder = { Text("e.g. 30kg katta 4200, 15% margin") },
                            label = { Text("AI Price Helper Note") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = CardWhite,
                                unfocusedContainerColor = CardWhite
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                val note = aiNote.ifBlank { "Margin ${marginPercentText}% on unit $unit" }
                                onRequestAiPrice(name, unit, purchasePriceText.toDoubleOrNull(), note)
                            },
                            enabled = name.isNotBlank() && aiState !is AiTaskState.Loading,
                            colors = ButtonDefaults.buttonColors(containerColor = IndigoSale),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (aiState is AiTaskState.Loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Calculating...")
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("AI Auto-Calculate Price")
                            }
                        }
                        if (!aiExplanation.isNullOrBlank()) {
                            Text(aiExplanation!!, style = MaterialTheme.typography.bodySmall, color = IndigoSale)
                        }
                        if (aiState is AiTaskState.Error) {
                            Text(aiState.message, style = MaterialTheme.typography.bodySmall, color = RoseText)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val sale = salePriceText.toDoubleOrNull() ?: 0.0
                    val purchase = purchasePriceText.toDoubleOrNull()
                    val resolvedLang = if (languageTag == "AUTO") detectLanguageTag(name) else languageTag
                    onSave(name, code, resolvedLang, unit, sale, purchase)
                },
                enabled = name.isNotBlank() && (salePriceText.toDoubleOrNull() != null),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text("Save Item")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun SpreadsheetImportDialog(
    state: SpreadsheetImportDialogState,
    onUpdateAdjustments: (pct: String, flat: String) -> Unit,
    onConfirmImport: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Excel / CSV Price Sheet Import", fontWeight = FontWeight.Bold) },
        text = {
            when {
                state.isLoading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = EmeraldPrimary)
                        Text("Processing spreadsheet items...")
                    }
                }
                !state.error.isNullOrBlank() -> {
                    Text(state.error, color = RoseText)
                }
                state.parsed != null -> {
                    val parsed = state.parsed
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "File: ${parsed.fileName}",
                            style = MaterialTheme.typography.titleSmall,
                            color = InkPrimary
                        )
                        Text(
                            text = "Ready to import/update ${parsed.items.size} items (capacity 20,000). Matching items will have their prices automatically updated.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                        if (parsed.skippedRows > 0) {
                            Text(
                                text = "Skipped ${parsed.skippedRows} header/blank rows.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = state.percentAdjustment,
                                onValueChange = { onUpdateAdjustments(it, state.flatAdjustment) },
                                label = { Text("Price Adjust %") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = state.flatAdjustment,
                                onValueChange = { onUpdateAdjustments(state.percentAdjustment, it) },
                                label = { Text("Flat Adjust ₹") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = WarmSurfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Preview (first 3 items):", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                                parsed.items.take(3).forEach { item ->
                                    Text(
                                        text = "${item.name} (${item.unit}) — ${formatRupees(item.salePrice)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (state.parsed != null && !state.isLoading) {
                Button(
                    onClick = onConfirmImport,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Import & Adjust All")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun BulkAdjustCatalogPricesDialog(
    itemCount: Int,
    onDismiss: () -> Unit,
    onApply: (pct: Double, flat: Double, adjustPurchase: Boolean) -> Unit
) {
    var percentText by remember { mutableStateOf("0") }
    var flatText by remember { mutableStateOf("0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Adjust Prices for All Items", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Adjust sale prices across all $itemCount items in your catalog at once.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
                OutlinedTextField(
                    value = percentText,
                    onValueChange = { percentText = it },
                    label = { Text("Percentage change (e.g. 5 or -5)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = flatText,
                    onValueChange = { flatText = it },
                    label = { Text("Flat ₹ change per unit (e.g. 10 or -5)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onApply(
                        percentText.toDoubleOrNull() ?: 0.0,
                        flatText.toDoubleOrNull() ?: 0.0,
                        false
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text("Apply to All")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
