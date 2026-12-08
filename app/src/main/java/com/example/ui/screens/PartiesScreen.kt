package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatRupees
import com.example.core.formatShortBillDate
import com.example.data.model.Bill
import com.example.data.model.Party
import com.example.data.model.PartyType
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardWhite
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldTint
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PdfRed
import com.example.ui.theme.RoseText
import com.example.ui.theme.WarmSurfaceVariant

@Composable
fun PartiesScreen(
    parties: List<Party>,
    bills: List<Bill>,
    onOpenGuide: () -> Unit,
    onTryVoiceExample: (String) -> Unit,
    onSaveParty: (partyId: String?, name: String, phone: String, type: PartyType, balance: Double, notes: String) -> Unit,
    onDeleteParty: (String) -> Unit,
    onRecordPartyPayment: (Party) -> Unit,
    onOpenInvoice: (Bill) -> Unit
) {
    var selectedType by remember { mutableStateOf(PartyType.CUSTOMER) }
    var searchQuery by remember { mutableStateOf("") }
    var editingParty by remember { mutableStateOf<Party?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var detailParty by remember { mutableStateOf<Party?>(null) }

    val filteredParties = remember(parties, selectedType, searchQuery) {
        parties.filter { p ->
            p.typeEnum == selectedType &&
                (searchQuery.isBlank() ||
                    p.name.contains(searchQuery, ignoreCase = true) ||
                    p.phone.contains(searchQuery, ignoreCase = true))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground)
    ) {
        Surface(color = CardWhite) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Parties",
                        style = MaterialTheme.typography.headlineMedium,
                        color = InkPrimary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = {
                                editingParty = null
                                showAddDialog = true
                            },
                            shape = RoundedCornerShape(22.dp),
                            color = EmeraldTint,
                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.28f)),
                            modifier = Modifier.testTag("add_party_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = EmeraldDark,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (selectedType == PartyType.CUSTOMER) "ग्राहक जोड़ें" else "सप्लायर जोड़ें",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = EmeraldDark,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Surface(
                            onClick = onOpenGuide,
                            shape = RoundedCornerShape(8.dp),
                            color = PdfRed,
                            modifier = Modifier.size(width = 34.dp, height = 24.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Parties Voice Guide",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = CardBorder)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PartyTypePill(
                        label = "Customers",
                        selected = selectedType == PartyType.CUSTOMER,
                        onClick = { selectedType = PartyType.CUSTOMER },
                        modifier = Modifier.weight(1f)
                    )
                    PartyTypePill(
                        label = "Suppliers",
                        selected = selectedType == PartyType.SUPPLIER,
                        onClick = { selectedType = PartyType.SUPPLIER },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = if (selectedType == PartyType.CUSTOMER) "Search customers" else "Search suppliers",
                            color = InkSecondary
                        )
                    },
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

            if (filteredParties.isEmpty() && searchQuery.isBlank()) {
                item {
                    PartiesEmptyStateCard(
                        partyType = selectedType,
                        onTryVoice = {
                            onTryVoiceExample(
                                if (selectedType == PartyType.CUSTOMER) "Aditya ne 500 udhaar liye"
                                else "Sharma Wholesaler se 1500 ka saman udhaar"
                            )
                        }
                    )
                }
            } else if (filteredParties.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, CardBorder, RoundedCornerShape(16.dp)),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardWhite)
                    ) {
                        Text(
                            text = "No matching parties found.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
            } else {
                items(filteredParties, key = { it.id }) { party ->
                    PartyCard(
                        party = party,
                        onClick = { detailParty = party }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        PartyFormDialog(
            initial = editingParty,
            defaultType = selectedType,
            onDismiss = { showAddDialog = false },
            onSave = { name, phone, type, balance, notes ->
                onSaveParty(editingParty?.id, name, phone, type, balance, notes)
                showAddDialog = false
            }
        )
    }

    detailParty?.let { party ->
        val partyBills = bills.filter {
            it.partyId == party.id || it.partyName.equals(party.name, ignoreCase = true)
        }
        AlertDialog(
            onDismissRequest = { detailParty = null },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(party.name, fontWeight = FontWeight.Bold)
                        if (party.phone.isNotBlank()) {
                            Text(party.phone, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                        }
                    }
                    Row {
                        IconButton(onClick = {
                            editingParty = party
                            detailParty = null
                            showAddDialog = true
                        }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit party", tint = InkSecondary)
                        }
                        IconButton(onClick = {
                            onDeleteParty(party.id)
                            detailParty = null
                        }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete party", tint = RoseText)
                        }
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (party.balance > 0.01) EmeraldTint else WarmSurfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (party.typeEnum == PartyType.CUSTOMER) "Udhaar Receivable" else "Payable Balance",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary
                            )
                            Text(
                                text = formatRupees(party.balance),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (party.balance > 0.01) RoseText else EmeraldDark
                            )
                        }
                    }
                    if (partyBills.isNotEmpty()) {
                        Text("Recent Party Bills", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                        partyBills.take(4).forEach { bill ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        detailParty = null
                                        onOpenInvoice(bill)
                                    }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "#${bill.invoiceNumber} • ${bill.statusEnum.stampLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkPrimary
                                )
                                Text(
                                    text = formatRupees(bill.totalAmount),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        detailParty = null
                        onRecordPartyPayment(party)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text(if (party.typeEnum == PartyType.CUSTOMER) "Payment In" else "Payment Out")
                }
            },
            dismissButton = {
                TextButton(onClick = { detailParty = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun PartyTypePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(44.dp),
        shape = RoundedCornerShape(22.dp),
        color = CardWhite,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) EmeraldPrimary else CardBorder
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) EmeraldDark else InkSecondary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun PartiesEmptyStateCard(
    partyType: PartyType,
    onTryVoice: () -> Unit
) {
    val examplePrompt = if (partyType == PartyType.CUSTOMER) {
        "Try: \"Aditya ne 500 udhaar liye\""
    } else {
        "Try: \"Sharma se 1500 ka saman\""
    }

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, CardBorder, RoundedCornerShape(20.dp)),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(156.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                        drawCircle(
                            color = Color(0xFFD5E9DF),
                            radius = size.minDimension * 0.48f,
                            style = Stroke(width = 2.dp.toPx(), pathEffect = dash)
                        )
                        drawCircle(
                            color = Color(0xFFD5E9DF),
                            radius = size.minDimension * 0.34f,
                            style = Stroke(width = 1.5.dp.toPx(), pathEffect = dash)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(EmeraldPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Voice Khata",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    FloatingAvatarBubble("?", Modifier.align(Alignment.TopStart).offset(x = 18.dp, y = 16.dp))
                    FloatingAvatarBubble("?", Modifier.align(Alignment.TopEnd).offset(x = (-14).dp, y = 26.dp))
                    FloatingAvatarBubble("A", Modifier.align(Alignment.BottomStart).offset(x = 26.dp, y = (-12).dp), highlight = true)
                    FloatingAvatarBubble("P", Modifier.align(Alignment.BottomEnd).offset(x = (-22).dp, y = (-8).dp), highlight = true)
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = if (partyType == PartyType.CUSTOMER) "No customer dues" else "No supplier dues",
                    style = MaterialTheme.typography.headlineSmall,
                    color = InkPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Say a name with the udhaar — they'll be added to your khata automatically.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    onClick = onTryVoice,
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFFF3FBF6),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(EmeraldTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = null,
                                tint = EmeraldDark,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = examplePrompt,
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = FontStyle.Italic,
                            color = InkPrimary
                        )
                    }
                }
            }
        }

        Column(modifier = Modifier.alpha(0.45f)) {
            Text(
                text = "YOUR LIST WILL LOOK ...",
                style = MaterialTheme.typography.labelMedium,
                color = InkSecondary,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .border(1.dp, CardBorder, CircleShape)
                        .background(CardWhite),
                    contentAlignment = Alignment.Center
                ) {
                    Text("A", color = InkSecondary, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Ascharya Soni", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                    Text("3 days ago", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                }
                Text("₹4,200", style = MaterialTheme.typography.titleMedium, color = InkSecondary)
            }
        }
    }
}

@Composable
private fun FloatingAvatarBubble(
    letter: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    Box(
        modifier = modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(if (highlight) Color(0xFFFBF3E4) else WarmSurfaceVariant)
            .border(1.dp, CardBorder, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = letter,
            style = MaterialTheme.typography.labelMedium,
            color = if (highlight) Color(0xFFB57C36) else InkMuted,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun PartyCard(
    party: Party,
    onClick: () -> Unit
) {
    val initial = party.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "P"
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(EmeraldTint),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleMedium,
                    color = EmeraldDark,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = party.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary
                )
                Text(
                    text = listOfNotNull(
                        party.phone.takeIf { it.isNotBlank() },
                        formatShortBillDate(party.updatedAt)
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatRupees(party.balance),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (party.balance > 0.01) RoseText else EmeraldDark
                )
                Text(
                    text = if (party.balance > 0.01) "Due" else "Settled",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (party.balance > 0.01) RoseText else EmeraldDark
                )
            }
        }
    }
}

@Composable
private fun PartyFormDialog(
    initial: Party?,
    defaultType: PartyType,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, type: PartyType, balance: Double, notes: String) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var partyType by remember { mutableStateOf(initial?.typeEnum ?: defaultType) }
    var balanceText by remember { mutableStateOf(initial?.balance?.takeIf { it > 0.0 }?.toString() ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "Add Party" else "Edit Party",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PartyTypePill(
                        label = "Customer",
                        selected = partyType == PartyType.CUSTOMER,
                        onClick = { partyType = PartyType.CUSTOMER },
                        modifier = Modifier.weight(1f)
                    )
                    PartyTypePill(
                        label = "Supplier",
                        selected = partyType == PartyType.SUPPLIER,
                        onClick = { partyType = PartyType.SUPPLIER },
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = balanceText,
                    onValueChange = { balanceText = it },
                    label = { Text("Opening Udhaar / Balance (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name, phone, partyType, balanceText.toDoubleOrNull() ?: 0.0, notes)
                    }
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
