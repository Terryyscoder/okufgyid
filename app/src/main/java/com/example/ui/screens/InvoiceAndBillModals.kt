package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.example.core.InvoicePdfHelper
import com.example.core.amountInIndianWords
import com.example.core.formatInvoiceDateTime
import com.example.core.formatNumberPlain
import com.example.core.formatRupees
import com.example.data.local.CatalogItemEntity
import com.example.data.model.Bill
import com.example.data.model.BillLineItem
import com.example.data.model.BillType
import com.example.data.model.BusinessProfile
import com.example.data.model.Party
import com.example.data.model.PaymentStatus
import com.example.ui.theme.AmberText
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardWhite
import com.example.ui.theme.CreamBackground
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
fun InvoiceDetailScreen(
    bill: Bill,
    profile: BusinessProfile,
    onBack: () -> Unit,
    onEditBusinessProfile: () -> Unit,
    onUpdatePayment: (Double) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var showPaymentModal by remember { mutableStateOf(false) }

    val status = bill.statusEnum
    val stampColor = when (status) {
        PaymentStatus.PAID -> EmeraldPrimary
        PaymentStatus.UNPAID -> RoseText
        PaymentStatus.HALF_PAID -> AmberText
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar matching Screenshot 9
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = InkPrimary
                    )
                }
                Text(
                    text = "Invoice #${bill.invoiceNumber}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = InkPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    onClick = { showPaymentModal = true },
                    shape = RoundedCornerShape(20.dp),
                    color = EmeraldTint,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .testTag("invoice_update_payment_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Payments,
                            contentDescription = null,
                            tint = EmeraldDark,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Pay Status",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldDark,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 96.dp)
            ) {
                // White Paper Invoice Card matching Screenshot 9
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CardBorder, RoundedCornerShape(14.dp)),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column {
                        Column(modifier = Modifier.padding(16.dp)) {
                            // Business Header + Logo
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = profile.businessName.ifBlank { "VoiceKhata Pro Store" },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = InkPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    if (profile.address.isBlank() && profile.phone1.isBlank()) {
                                        Text(
                                            text = "Add business details",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RoseText,
                                            modifier = Modifier.clickable { onEditBusinessProfile() }
                                        )
                                    } else {
                                        if (profile.address.isNotBlank()) {
                                            Text(
                                                text = profile.address,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = InkSecondary
                                            )
                                        }
                                        val line = listOfNotNull(
                                            profile.phone1.takeIf { it.isNotBlank() },
                                            profile.gstin.takeIf { it.isNotBlank() }?.let { "GST: $it" }
                                        ).joinToString(" • ")
                                        if (line.isNotBlank()) {
                                            Text(
                                                text = line,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = InkSecondary
                                            )
                                        }
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "INVOICE #${bill.invoiceNumber}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFF476478),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(width = 64.dp, height = 34.dp)
                                            .border(1.dp, CardBorder, RoundedCornerShape(4.dp))
                                            .clickable { onEditBusinessProfile() },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (profile.logoUri.isNotBlank()) {
                                            Image(
                                                painter = rememberAsyncImagePainter(Uri.parse(profile.logoUri)),
                                                contentDescription = "Business Logo",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Text(
                                                text = "LOGO",
                                                fontSize = 10.sp,
                                                color = InkSecondary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = CardBorder)
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "BILL TO:",
                                        fontSize = 9.sp,
                                        color = InkSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = bill.partyName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InkPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "INVOICE NUMBER: ${bill.invoiceNumber}",
                                        fontSize = 9.5.sp,
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = "INVOICE DATE: ${formatInvoiceDateTime(bill.createdAt)}",
                                        fontSize = 9.5.sp,
                                        color = InkPrimary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Items Table Header
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFF6F6F6))
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("#", fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(18.dp))
                                Text("Item Name", fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.7f))
                                Text("Quantity", fontSize = 9.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.9f))
                                Text("Price/Unit", fontSize = 9.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                                Text("Amount", fontSize = 9.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                            }
                            HorizontalDivider(color = CardBorder)

                            val displayItems = if (bill.items.isNotEmpty()) {
                                bill.items
                            } else {
                                listOf(
                                    BillLineItem(
                                        name = bill.billType.replace("_", " "),
                                        quantity = 1.0,
                                        unit = "",
                                        pricePerUnit = bill.totalAmount,
                                        amount = bill.totalAmount
                                    )
                                )
                            }

                            displayItems.forEachIndexed { idx, line ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${idx + 1}", fontSize = 9.5.sp, color = InkSecondary, modifier = Modifier.width(18.dp))
                                    Text(line.name, fontSize = 9.5.sp, color = InkPrimary, modifier = Modifier.weight(1.7f))
                                    Text(
                                        text = "${formatNumberPlain(line.quantity, false)} ${line.unit}".trim(),
                                        fontSize = 9.5.sp,
                                        color = InkPrimary,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(0.9f)
                                    )
                                    Text(
                                        text = formatRupees(line.pricePerUnit, true),
                                        fontSize = 9.5.sp,
                                        color = InkPrimary,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = formatRupees(line.amount, true),
                                        fontSize = 9.5.sp,
                                        color = InkPrimary,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                HorizontalDivider(color = CardBorder.copy(alpha = 0.5f))
                            }

                            // Table Summary Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Spacer(modifier = Modifier.width(18.dp))
                                Text(
                                    text = "Total (${displayItems.size} items)",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1.7f)
                                )
                                Text(
                                    text = formatNumberPlain(displayItems.sumOf { it.quantity }, false),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(0.9f)
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                Text(
                                    text = formatRupees(bill.totalAmount, true),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Lower Split Section: Words + Payment QR + Bank vs Totals + Stamp + Signature
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = "INVOICE AMOUNT IN WORDS",
                                            fontSize = 8.5.sp,
                                            color = InkSecondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = amountInIndianWords(bill.totalAmount),
                                            fontSize = 10.sp,
                                            color = InkPrimary
                                        )
                                    }

                                    if (profile.upiId.isBlank()) {
                                        DashedActionBox(
                                            label = "+ Add\nPayment\nQR",
                                            onClick = onEditBusinessProfile,
                                            modifier = Modifier.size(width = 76.dp, height = 66.dp)
                                        )
                                    } else {
                                        Surface(
                                            onClick = {
                                                val upiUri = Uri.parse(
                                                    "upi://pay?pa=${Uri.encode(profile.upiId)}&pn=${Uri.encode(profile.businessName)}&am=${formatNumberPlain(bill.balanceAmount.takeIf { it > 0.01 } ?: bill.totalAmount, true)}&cu=INR"
                                                )
                                                val intent = Intent(Intent.ACTION_VIEW, upiUri)
                                                try {
                                                    context.startActivity(intent)
                                                } catch (_: Exception) {
                                                    Toast.makeText(context, "UPI ID: ${profile.upiId}", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            color = EmeraldTint,
                                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.4f))
                                        ) {
                                            Column(modifier = Modifier.padding(8.dp)) {
                                                Text("UPI PAY", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = EmeraldDark)
                                                Text(profile.upiId, fontSize = 9.5.sp, color = InkPrimary)
                                            }
                                        }
                                    }

                                    if (profile.bankAccountNumber.isBlank()) {
                                        DashedActionBox(
                                            label = "+ Add bank details",
                                            onClick = onEditBusinessProfile,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    } else {
                                        Column {
                                            Text("BANK DETAILS", fontSize = 8.5.sp, color = InkSecondary, fontWeight = FontWeight.Bold)
                                            Text("A/C: ${profile.bankAccountNumber}", fontSize = 9.5.sp, color = InkPrimary)
                                            if (profile.ifsc.isNotBlank()) {
                                                Text("IFSC: ${profile.ifsc}", fontSize = 9.5.sp, color = InkPrimary)
                                            }
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1.1f),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Surface(
                                        color = Color(0xFFF6F6F6),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            InvoiceTotalLine("Sub Total", formatNumberPlain(bill.totalAmount, true))
                                            InvoiceTotalLine("Total", formatRupees(bill.totalAmount, true), bold = true)
                                            InvoiceTotalLine("Received", formatNumberPlain(bill.receivedAmount, true))
                                            if (bill.balanceAmount > 0.01) {
                                                InvoiceTotalLine("Balance", formatRupees(bill.balanceAmount, true), bold = true, valueColor = RoseText)
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    // PAID / UNPAID / HALF PAYMENT Rectangular Stamp (matches Screenshot 9)
                                    Box(
                                        modifier = Modifier
                                            .clickable { showPaymentModal = true }
                                            .rotate(-6f)
                                            .border(2.dp, stampColor, RoundedCornerShape(6.dp))
                                            .padding(3.dp)
                                            .border(1.dp, stampColor, RoundedCornerShape(4.dp))
                                            .padding(horizontal = 14.dp, vertical = 5.dp)
                                            .testTag("invoice_status_stamp")
                                    ) {
                                        Text(
                                            text = status.stampLabel,
                                            color = stampColor,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 1.5.sp
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))
                                    HorizontalDivider(color = CardBorder)
                                    Spacer(modifier = Modifier.height(4.dp))

                                    if (profile.signaturePoints.isNotBlank()) {
                                        SignaturePreviewCanvas(
                                            serialized = profile.signaturePoints,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(34.dp)
                                        )
                                    } else {
                                        Text(
                                            text = "Add your signature",
                                            fontSize = 9.sp,
                                            color = InkSecondary,
                                            modifier = Modifier.clickable { onEditBusinessProfile() }
                                        )
                                    }
                                    Text(
                                        text = "For ${profile.businessName.ifBlank { "VoiceKhata Pro" }}",
                                        fontSize = 9.sp,
                                        color = InkSecondary,
                                        textAlign = TextAlign.End
                                    )
                                }
                            }
                        }

                        // Grey Footer Band matching Screenshot 9
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFF3F4F6))
                                .padding(14.dp)
                        ) {
                            Text(
                                text = profile.businessName.ifBlank { "VoiceKhata Pro" },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary
                            )
                            Text(
                                text = "Please use #${bill.invoiceNumber} as a further reference number",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = InkPrimary
                            )
                            Text(
                                text = "For any questions please contact us at ${profile.phone1}",
                                fontSize = 9.sp,
                                color = InkSecondary
                            )
                            Text(
                                text = "Thank you for your business",
                                fontSize = 9.sp,
                                color = InkSecondary
                            )
                        }
                    }
                }
            }
        }

        // Dark Circular Print/PDF FAB on bottom right
        FloatingActionButton(
            onClick = {
                val uri = InvoicePdfHelper.createInvoicePdfUri(context, bill, profile)
                InvoicePdfHelper.shareFileUri(context, uri, "application/pdf", "Invoice #${bill.invoiceNumber}")
            },
            shape = CircleShape,
            containerColor = InkPrimary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 78.dp)
        ) {
            Icon(Icons.Rounded.Print, contentDescription = "Export or Print Invoice PDF")
        }

        // Bottom Wide Green Share Invoice Button matching Screenshot 9
        Button(
            onClick = {
                val uri = InvoicePdfHelper.createInvoicePdfUri(context, bill, profile)
                InvoicePdfHelper.shareFileUri(context, uri, "application/pdf", "Share Invoice #${bill.invoiceNumber}")
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 44.dp, vertical = 14.dp)
                .fillMaxWidth()
                .height(50.dp)
                .testTag("share_invoice_button"),
            shape = RoundedCornerShape(26.dp),
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White)
        ) {
            Icon(Icons.Rounded.IosShare, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Share invoice", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }

    if (showPaymentModal) {
        UpdatePaymentDialog(
            bill = bill,
            onDismiss = { showPaymentModal = false },
            onConfirm = { newReceived ->
                onUpdatePayment(newReceived)
                showPaymentModal = false
            }
        )
    }
}

@Composable
private fun InvoiceTotalLine(
    label: String,
    value: String,
    bold: Boolean = false,
    valueColor: Color = InkPrimary
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            color = if (bold) InkPrimary else InkSecondary,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = value,
            fontSize = 10.sp,
            color = valueColor,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun DashedActionBox(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(EmeraldTint.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
            .drawBehind {
                drawRoundRect(
                    color = EmeraldDark.copy(alpha = 0.55f),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    style = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    )
                )
            }
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 9.5.sp,
            color = EmeraldDark,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            lineHeight = 12.sp
        )
    }
}

@Composable
fun SignaturePreviewCanvas(
    serialized: String,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokes = serialized.split(";").filter { it.isNotBlank() }
        strokes.forEach { stroke ->
            val pts = stroke.split("|").mapNotNull { pair ->
                val parts = pair.split(",")
                val x = parts.getOrNull(0)?.toFloatOrNull()
                val y = parts.getOrNull(1)?.toFloatOrNull()
                if (x != null && y != null) Offset(x * size.width, y * size.height) else null
            }
            if (pts.size > 1) {
                val path = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    pts.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(
                    path = path,
                    color = InkPrimary,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}

@Composable
fun UpdatePaymentDialog(
    bill: Bill,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var receivedText by remember { mutableStateOf(formatNumberPlain(bill.receivedAmount, false)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Invoice #${bill.invoiceNumber} Payment Status", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Total Bill: ${formatRupees(bill.totalAmount)}", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = (receivedText.toDoubleOrNull() ?: 0.0) >= bill.totalAmount - 0.01,
                        onClick = { receivedText = formatNumberPlain(bill.totalAmount, false) },
                        label = { Text("Paid") }
                    )
                    FilterChip(
                        selected = (receivedText.toDoubleOrNull() ?: 0.0).let { it > 0.01 && it < bill.totalAmount - 0.01 },
                        onClick = {
                            val half = ((bill.totalAmount / 2.0) * 100.0).roundToLong() / 100.0
                            receivedText = formatNumberPlain(half, false)
                        },
                        label = { Text("Half Paid") }
                    )
                    FilterChip(
                        selected = (receivedText.toDoubleOrNull() ?: 0.0) <= 0.01,
                        onClick = { receivedText = "0" },
                        label = { Text("Unpaid") }
                    )
                }
                OutlinedTextField(
                    value = receivedText,
                    onValueChange = { receivedText = it },
                    label = { Text("Received Amount ₹") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                val previewReceived = (receivedText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, bill.totalAmount)
                val previewStatus = PaymentStatus.compute(bill.totalAmount, previewReceived)
                Text(
                    text = "Status will show: ${previewStatus.stampLabel} (Balance ${formatRupees((bill.totalAmount - previewReceived).coerceAtLeast(0.0))})",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = (receivedText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, bill.totalAmount)
                    onConfirm(amt)
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text("Update")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun NewBillBuilderDialog(
    initialBillType: BillType,
    initialParty: Party? = null,
    parties: List<Party>,
    catalogItems: List<CatalogItemEntity>,
    onDismiss: () -> Unit,
    onCreateBill: (
        billType: BillType,
        partyId: String?,
        partyName: String,
        items: List<BillLineItem>,
        totalAmount: Double,
        receivedAmount: Double
    ) -> Unit
) {
    var billType by remember { mutableStateOf(initialBillType) }
    var partyName by remember {
        mutableStateOf(
            initialParty?.name ?: if (initialBillType == BillType.SALE) "Cash Sale" else ""
        )
    }
    var selectedPartyId by remember { mutableStateOf(initialParty?.id) }
    val lineItems = remember { mutableStateListOf<BillLineItem>() }

    // Quick add item row state
    var itemQuery by remember { mutableStateOf("") }
    var itemQtyText by remember { mutableStateOf("1") }
    var itemUnit by remember { mutableStateOf("kg") }
    var itemPriceText by remember { mutableStateOf("") }

    var directPaymentAmountText by remember {
        mutableStateOf(
            initialParty?.balance?.takeIf { it > 0.0 }?.let { formatNumberPlain(it, false) } ?: ""
        )
    }

    val isPaymentOnly = billType == BillType.PAYMENT_IN || billType == BillType.PAYMENT_OUT
    val autoTotal = remember(lineItems.toList(), directPaymentAmountText, isPaymentOnly) {
        if (isPaymentOnly) (directPaymentAmountText.toDoubleOrNull() ?: 0.0)
        else ((lineItems.sumOf { it.amount }) * 100.0).roundToLong() / 100.0
    }

    var paymentMode by remember { mutableStateOf(PaymentStatus.PAID) }
    var customReceivedText by remember { mutableStateOf("") }

    val resolvedReceived = when {
        isPaymentOnly -> autoTotal
        paymentMode == PaymentStatus.PAID -> autoTotal
        paymentMode == PaymentStatus.UNPAID -> 0.0
        else -> (customReceivedText.toDoubleOrNull() ?: (autoTotal / 2.0)).coerceIn(0.0, autoTotal)
    }

    val matchingCatalog = remember(itemQuery, catalogItems) {
        if (itemQuery.isBlank()) emptyList()
        else catalogItems.filter {
            it.name.contains(itemQuery, ignoreCase = true) ||
                it.code.contains(itemQuery, ignoreCase = true)
        }.take(4)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = when (billType) {
                    BillType.SALE -> "New Sale / Invoice"
                    BillType.PURCHASE -> "New Purchase Bill"
                    BillType.PAYMENT_IN -> "Payment In"
                    BillType.PAYMENT_OUT -> "Payment Out"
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
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(BillType.SALE to "Sale", BillType.PURCHASE to "Purchase").forEach { (t, lbl) ->
                        if (!isPaymentOnly) {
                            FilterChip(
                                selected = billType == t,
                                onClick = { billType = t },
                                label = { Text(lbl) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = partyName,
                    onValueChange = {
                        partyName = it
                        selectedPartyId = parties.firstOrNull { p -> p.name.equals(it.trim(), ignoreCase = true) }?.id
                    },
                    label = { Text("Party / Customer Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (isPaymentOnly) {
                    OutlinedTextField(
                        value = directPaymentAmountText,
                        onValueChange = { directPaymentAmountText = it },
                        label = { Text("Payment Amount ₹ *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WarmSurfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = IndigoSale, modifier = Modifier.size(16.dp))
                                Text("Add Item (Auto-Calculates Total)", style = MaterialTheme.typography.labelMedium, color = InkPrimary)
                            }
                            OutlinedTextField(
                                value = itemQuery,
                                onValueChange = { itemQuery = it },
                                label = { Text("Item Name (Hindi/English/Hinglish)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (matchingCatalog.isNotEmpty()) {
                                matchingCatalog.forEach { cat ->
                                    Surface(
                                        onClick = {
                                            itemQuery = cat.name
                                            itemUnit = cat.unit
                                            itemPriceText = formatNumberPlain(cat.salePrice, false)
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = CardWhite,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(cat.name, style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                                            Text("${formatRupees(cat.salePrice)}/${cat.unit}", style = MaterialTheme.typography.bodySmall, color = EmeraldDark, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = itemQtyText,
                                    onValueChange = { itemQtyText = it },
                                    label = { Text("Qty") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(0.8f)
                                )
                                OutlinedTextField(
                                    value = itemUnit,
                                    onValueChange = { itemUnit = it },
                                    label = { Text("Unit") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.8f)
                                )
                                OutlinedTextField(
                                    value = itemPriceText,
                                    onValueChange = { itemPriceText = it },
                                    label = { Text("Rate ₹") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            val qty = itemQtyText.toDoubleOrNull() ?: 1.0
                            val rate = itemPriceText.toDoubleOrNull() ?: 0.0
                            val linePreview = ((qty * rate) * 100.0).roundToLong() / 100.0
                            Button(
                                onClick = {
                                    if (itemQuery.isNotBlank() && rate >= 0.0) {
                                        lineItems.add(
                                            BillLineItem(
                                                name = itemQuery.trim(),
                                                quantity = qty,
                                                unit = itemUnit.ifBlank { "pcs" },
                                                pricePerUnit = rate,
                                                amount = linePreview
                                            )
                                        )
                                        itemQuery = ""
                                        itemQtyText = "1"
                                        itemPriceText = ""
                                    }
                                },
                                enabled = itemQuery.isNotBlank() && itemPriceText.toDoubleOrNull() != null,
                                colors = ButtonDefaults.buttonColors(containerColor = IndigoSale),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Item (${formatRupees(linePreview)})")
                            }
                        }
                    }

                    if (lineItems.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            lineItems.forEachIndexed { idx, li ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${li.name} (${formatNumberPlain(li.quantity, false)} ${li.unit})",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = formatRupees(li.amount),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(
                                        onClick = { lineItems.removeAt(idx) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Remove line item", tint = RoseText, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = CardBorder)
                    Text(
                        text = "Auto-Calculated Total: ${formatRupees(autoTotal)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = EmeraldDark,
                        fontWeight = FontWeight.Bold
                    )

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
                                customReceivedText = formatNumberPlain(autoTotal / 2.0, false)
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
                            value = customReceivedText,
                            onValueChange = { customReceivedText = it },
                            label = { Text("Half / Partial Paid Amount ₹") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanParty = partyName.trim().ifBlank { "Cash Sale" }
                    onCreateBill(
                        billType,
                        selectedPartyId,
                        cleanParty,
                        lineItems.toList(),
                        autoTotal,
                        resolvedReceived
                    )
                },
                enabled = autoTotal > 0.0 || lineItems.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text("Create Invoice")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
