package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatRupees
import com.example.core.formatShortBillDate
import com.example.data.model.Bill
import com.example.data.model.BillType
import com.example.data.model.BusinessProfile
import com.example.data.model.PaymentStatus
import com.example.ui.components.BillSummaryCard
import com.example.ui.theme.AmberText
import com.example.ui.theme.AmberTint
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
import com.example.ui.theme.MaroonAvatar
import com.example.ui.theme.PdfRed
import com.example.ui.theme.RoseText
import com.example.ui.theme.RoseTint
import com.example.ui.theme.SkyBlueText
import com.example.ui.theme.SkyBlueTint
import com.example.ui.theme.WarmSurfaceVariant
import java.util.Calendar

enum class SalesPeriod(val label: String) {
    TODAY("Today"),
    THIS_WEEK("This week"),
    THIS_MONTH("This month")
}

@Composable
fun HomeScreen(
    profile: BusinessProfile,
    bills: List<Bill>,
    onOpenBusinessProfile: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenAddTxn: () -> Unit,
    onOpenScanBill: () -> Unit,
    onOpenPaymentIn: () -> Unit,
    onOpenPaymentOut: () -> Unit,
    onViewAllBills: () -> Unit,
    onOpenInvoice: (Bill) -> Unit,
    onSharePdf: (Bill) -> Unit,
    onUpdatePayment: (Bill) -> Unit,
    onDeleteBill: (Bill) -> Unit
) {
    var selectedPeriod by remember { mutableStateOf(SalesPeriod.THIS_WEEK) }
    var showSaleReport by remember { mutableStateOf(false) }
    var showDaybook by remember { mutableStateOf(false) }

    val filteredSales = remember(bills, selectedPeriod) {
        val now = Calendar.getInstance()
        val startCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            when (selectedPeriod) {
                SalesPeriod.TODAY -> {}
                SalesPeriod.THIS_WEEK -> add(Calendar.DAY_OF_YEAR, -6)
                SalesPeriod.THIS_MONTH -> set(Calendar.DAY_OF_MONTH, 1)
            }
        }
        val startMillis = startCal.timeInMillis
        val endMillis = now.timeInMillis + 60_000L
        bills.filter { bill ->
            bill.typeEnum == BillType.SALE &&
                (bill.createdAt?.toDate()?.time ?: System.currentTimeMillis()) in startMillis..endMillis
        }.sumOf { it.totalAmount }
    }

    val initial = profile.businessName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "V"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaroonAvatar)
                        .clickable { onOpenBusinessProfile() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initial,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = profile.businessName.ifBlank { "My Store" },
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenBusinessProfile() }
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    onClick = onOpenGuide,
                    shape = RoundedCornerShape(8.dp),
                    color = PdfRed,
                    modifier = Modifier.size(width = 34.dp, height = 24.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "VoiceKhata Quick Guide",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Sales Summary Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CardBorder, RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sales",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = formatRupees(filteredSales),
                                style = MaterialTheme.typography.titleLarge,
                                color = EmeraldPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(WarmSurfaceVariant)
                            .padding(4.dp)
                    ) {
                        SalesPeriod.entries.forEach { period ->
                            val isSelected = period == selectedPeriod
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (isSelected) CardWhite else Color.Transparent)
                                    .clickable { selectedPeriod = period }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = period.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) InkPrimary else InkSecondary,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Links Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CardBorder, RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Quick Links",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        QuickLinkTile(
                            icon = Icons.Rounded.AddCard,
                            label = "Add Txn",
                            bgColor = EmeraldTint,
                            iconTint = EmeraldDark,
                            onClick = onOpenAddTxn,
                            modifier = Modifier.weight(1f)
                        )
                        QuickLinkTile(
                            icon = Icons.Rounded.DocumentScanner,
                            label = "Scan Bill",
                            bgColor = IndigoTint,
                            iconTint = IndigoSale,
                            onClick = onOpenScanBill,
                            modifier = Modifier.weight(1f)
                        )
                        QuickLinkTile(
                            icon = Icons.Rounded.ShowChart,
                            label = "Sale Report",
                            bgColor = SkyBlueTint,
                            iconTint = SkyBlueText,
                            onClick = { showSaleReport = true },
                            modifier = Modifier.weight(1f)
                        )
                        QuickLinkTile(
                            icon = Icons.Rounded.MenuBook,
                            label = "Daybook",
                            bgColor = AmberTint,
                            iconTint = AmberText,
                            onClick = { showDaybook = true },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            onClick = onOpenPaymentIn,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("payment_in_button"),
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldTint
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SouthWest,
                                    contentDescription = null,
                                    tint = EmeraldDark,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Payment In",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = EmeraldDark,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Surface(
                            onClick = onOpenPaymentOut,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("payment_out_button"),
                            shape = RoundedCornerShape(12.dp),
                            color = RoseTint
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowOutward,
                                    contentDescription = null,
                                    tint = RoseText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Payment Out",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = RoseText,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent Bills Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "RECENT BILLS",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSecondary,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = "View All",
                    style = MaterialTheme.typography.titleSmall,
                    color = EmeraldDark,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onViewAllBills() }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        if (bills.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CardBorder, RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No bills recorded yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Tap 'Add New Sale' to speak/type a bill or tap the camera to scan a bill.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
            }
        } else {
            items(bills.take(5), key = { it.id }) { bill ->
                BillSummaryCard(
                    bill = bill,
                    onOpenInvoice = { onOpenInvoice(bill) },
                    onSharePdf = { onSharePdf(bill) },
                    onUpdatePayment = { onUpdatePayment(bill) },
                    onDelete = { onDeleteBill(bill) }
                )
            }
        }
    }

    if (showSaleReport) {
        SaleReportDialog(bills = bills, onDismiss = { showSaleReport = false })
    }
    if (showDaybook) {
        DaybookDialog(bills = bills, onOpenInvoice = onOpenInvoice, onDismiss = { showDaybook = false })
    }
}

@Composable
private fun QuickLinkTile(
    icon: ImageVector,
    label: String,
    bgColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = InkPrimary,
            maxLines = 1
        )
    }
}

@Composable
fun BillsScreen(
    bills: List<Bill>,
    onExportPdfReport: () -> Unit,
    onExportCsvReport: () -> Unit,
    onOpenInvoice: (Bill) -> Unit,
    onSharePdf: (Bill) -> Unit,
    onUpdatePayment: (Bill) -> Unit,
    onDeleteBill: (Bill) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<PaymentStatus?>(null) }
    var periodFilter by remember { mutableStateOf<SalesPeriod?>(null) }
    var showFilterMenu by remember { mutableStateOf(false) }
    var showPeriodMenu by remember { mutableStateOf(false) }

    val filteredBills = remember(bills, searchQuery, statusFilter, periodFilter) {
        val now = System.currentTimeMillis()
        val minTime = when (periodFilter) {
            SalesPeriod.TODAY -> now - 24L * 3600L * 1000L
            SalesPeriod.THIS_WEEK -> now - 7L * 24L * 3600L * 1000L
            SalesPeriod.THIS_MONTH -> now - 30L * 24L * 3600L * 1000L
            null -> 0L
        }
        bills.filter { bill ->
            val matchesQuery = searchQuery.isBlank() ||
                bill.partyName.contains(searchQuery, ignoreCase = true) ||
                bill.invoiceNumber.toString().contains(searchQuery)
            val matchesStatus = statusFilter == null || bill.statusEnum == statusFilter
            val time = bill.createdAt?.toDate()?.time ?: now
            val matchesPeriod = time >= minTime
            matchesQuery && matchesStatus && matchesPeriod
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground)
    ) {
        // Header matching Screenshot 5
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
                        text = "Bills",
                        style = MaterialTheme.typography.headlineMedium,
                        color = InkPrimary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onExportPdfReport) {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = "Export Bills PDF",
                                tint = PdfRed
                            )
                        }
                        IconButton(onClick = onExportCsvReport) {
                            Icon(
                                imageVector = Icons.Rounded.TableChart,
                                contentDescription = "Export Bills Excel CSV",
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
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = "Search for parties",
                                color = InkSecondary,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = InkSecondary
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CardWhite,
                            unfocusedContainerColor = CardWhite,
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = CardBorder
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    Box {
                        Surface(
                            onClick = { showFilterMenu = true },
                            shape = RoundedCornerShape(14.dp),
                            color = if (statusFilter != null) EmeraldTint else CardWhite,
                            modifier = Modifier
                                .size(50.dp)
                                .border(1.dp, CardBorder, RoundedCornerShape(14.dp))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.FilterList,
                                    contentDescription = "Filter by payment status",
                                    tint = if (statusFilter != null) EmeraldDark else InkPrimary
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showFilterMenu,
                            onDismissRequest = { showFilterMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("All Statuses") },
                                onClick = { statusFilter = null; showFilterMenu = false }
                            )
                            PaymentStatus.entries.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text(st.stampLabel) },
                                    onClick = { statusFilter = st; showFilterMenu = false }
                                )
                            }
                        }
                    }

                    Box {
                        Surface(
                            onClick = { showPeriodMenu = true },
                            shape = RoundedCornerShape(14.dp),
                            color = if (periodFilter != null) EmeraldTint else CardWhite,
                            modifier = Modifier
                                .size(50.dp)
                                .border(1.dp, CardBorder, RoundedCornerShape(14.dp))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = "Filter by date range",
                                    tint = if (periodFilter != null) EmeraldDark else InkPrimary
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showPeriodMenu,
                            onDismissRequest = { showPeriodMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("All Dates") },
                                onClick = { periodFilter = null; showPeriodMenu = false }
                            )
                            SalesPeriod.entries.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text(p.label) },
                                    onClick = { periodFilter = p; showPeriodMenu = false }
                                )
                            }
                        }
                    }
                }
            }

            if (filteredBills.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, CardBorder, RoundedCornerShape(16.dp)),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardWhite)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No matching bills",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Create a sale, scan a bill, or clear filters.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                    }
                }
            } else {
                items(filteredBills, key = { it.id }) { bill ->
                    BillSummaryCard(
                        bill = bill,
                        onOpenInvoice = { onOpenInvoice(bill) },
                        onSharePdf = { onSharePdf(bill) },
                        onUpdatePayment = { onUpdatePayment(bill) },
                        onDelete = { onDeleteBill(bill) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SaleReportDialog(
    bills: List<Bill>,
    onDismiss: () -> Unit
) {
    val sales = bills.filter { it.typeEnum == BillType.SALE }
    val totalSales = sales.sumOf { it.totalAmount }
    val collected = sales.sumOf { it.receivedAmount }
    val pending = sales.sumOf { it.balanceAmount }
    val paidCount = sales.count { it.statusEnum == PaymentStatus.PAID }
    val halfCount = sales.count { it.statusEnum == PaymentStatus.HALF_PAID }
    val unpaidCount = sales.count { it.statusEnum == PaymentStatus.UNPAID }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sale Report", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ReportRow("Total Sales (${sales.size} bills)", formatRupees(totalSales))
                ReportRow("Amount Collected", formatRupees(collected), EmeraldDark)
                ReportRow("Pending Udhaar / Balance", formatRupees(pending), RoseText)
                HorizontalDivider(color = CardBorder)
                ReportRow("Paid Invoices", "$paidCount")
                ReportRow("Half Payment Invoices", "$halfCount", AmberText)
                ReportRow("Unpaid Invoices", "$unpaidCount", RoseText)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun ReportRow(label: String, value: String, valueColor: Color = InkPrimary) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
        Text(value, style = MaterialTheme.typography.titleSmall, color = valueColor, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun DaybookDialog(
    bills: List<Bill>,
    onOpenInvoice: (Bill) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Daybook", fontWeight = FontWeight.Bold) },
        text = {
            if (bills.isEmpty()) {
                Text("No entries recorded yet.", color = InkSecondary)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    bills.take(8).forEach { bill ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onDismiss()
                                    onOpenInvoice(bill)
                                }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(bill.partyName, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                                Text(
                                    "${bill.typeEnum.name} • ${bill.statusEnum.stampLabel} • ${formatShortBillDate(bill.createdAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                            Text(
                                formatRupees(bill.totalAmount),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}
