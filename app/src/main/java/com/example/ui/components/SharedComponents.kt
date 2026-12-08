package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import com.example.data.model.PaymentStatus
import com.example.ui.theme.AmberText
import com.example.ui.theme.AmberTint
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardWhite
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldTint
import com.example.ui.theme.IndigoSale
import com.example.ui.theme.IndigoTint
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PdfRed
import com.example.ui.theme.RoseText
import com.example.ui.theme.RoseTint

enum class MainTab(val label: String) {
    HOME("Home"),
    PARTIES("Parties"),
    BILLS("Bills"),
    ITEMS("Items"),
    MORE("More")
}

@Composable
fun VoiceKhataBottomBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    Surface(
        color = CardWhite,
        shadowElevation = 8.dp
    ) {
        Column {
            HorizontalDivider(thickness = 1.dp, color = CardBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val icon: ImageVector = when (tab) {
                        MainTab.HOME -> if (isSelected) Icons.Rounded.Home else Icons.Outlined.Home
                        MainTab.PARTIES -> if (isSelected) Icons.Rounded.People else Icons.Outlined.PeopleOutline
                        MainTab.BILLS -> if (isSelected) Icons.Rounded.SwapVert else Icons.Outlined.SwapVert
                        MainTab.ITEMS -> if (isSelected) Icons.Rounded.Inventory2 else Icons.Outlined.Inventory2
                        MainTab.MORE -> if (isSelected) Icons.Rounded.GridView else Icons.Outlined.GridView
                    }
                    val tint = if (isSelected) EmeraldPrimary else InkSecondary
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectTab(tab) }
                            .minimumInteractiveComponentSize()
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("nav_${tab.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier.size(23.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = tint,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingVoiceActionBar(
    isItemsTab: Boolean,
    onCameraClick: () -> Unit,
    onKeyboardClick: () -> Unit,
    onPrimaryVoiceClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.padding(bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier
                .size(50.dp)
                .shadow(6.dp, CircleShape)
                .testTag(if (isItemsTab) "items_camera_button" else "sale_camera_button"),
            shape = CircleShape,
            color = CardWhite,
            border = BorderStroke(1.dp, CardBorder),
            onClick = onCameraClick
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = if (isItemsTab) "Separate items from image" else "Scan bill image",
                    tint = InkPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        if (isItemsTab) {
            Surface(
                modifier = Modifier
                    .size(50.dp)
                    .shadow(6.dp, CircleShape)
                    .testTag("items_keyboard_button"),
                shape = CircleShape,
                color = CardWhite,
                border = BorderStroke(1.dp, CardBorder),
                onClick = onKeyboardClick
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Keyboard,
                        contentDescription = "Type item manually",
                        tint = InkPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        Button(
            onClick = onPrimaryVoiceClick,
            modifier = Modifier
                .height(50.dp)
                .shadow(6.dp, RoundedCornerShape(26.dp))
                .testTag(if (isItemsTab) "add_new_item_voice_button" else "add_new_sale_voice_button"),
            shape = RoundedCornerShape(26.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isItemsTab) EmeraldPrimary else IndigoSale,
                contentColor = Color.White
            )
        ) {
            Icon(
                imageVector = Icons.Rounded.Mic,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isItemsTab) "Add New Item" else "Add New Sale",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun PaymentStatusPill(status: PaymentStatus) {
    val (bg, fg) = when (status) {
        PaymentStatus.PAID -> EmeraldTint to EmeraldDark
        PaymentStatus.UNPAID -> RoseTint to RoseText
        PaymentStatus.HALF_PAID -> AmberTint to AmberText
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = status.stampLabel,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun BillSummaryCard(
    bill: Bill,
    onOpenInvoice: () -> Unit,
    onSharePdf: () -> Unit,
    onUpdatePayment: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val (typeBg, typeFg, typeLabel) = when (bill.typeEnum) {
        BillType.SALE -> Triple(EmeraldTint, EmeraldDark, "SALE")
        BillType.PURCHASE -> Triple(IndigoTint, IndigoSale, "PURCHASE")
        BillType.PAYMENT_IN -> Triple(EmeraldTint, EmeraldDark, "PAYMENT IN")
        BillType.PAYMENT_OUT -> Triple(RoseTint, RoseText, "PAYMENT OUT")
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
            .clickable { onOpenInvoice() }
            .testTag("bill_card_${bill.invoiceNumber}"),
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
                Text(
                    text = bill.partyName,
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "#${bill.invoiceNumber}",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(typeBg)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = typeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = typeFg,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    PaymentStatusPill(bill.statusEnum)
                }
                Text(
                    text = formatShortBillDate(bill.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Total",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = formatRupees(bill.totalAmount),
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Balance",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = formatRupees(bill.balanceAmount),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (bill.balanceAmount > 0.01) RoseText else InkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onSharePdf,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Reply,
                            contentDescription = "Share bill",
                            tint = InkSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Surface(
                        onClick = onOpenInvoice,
                        shape = RoundedCornerShape(6.dp),
                        color = PdfRed,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    ) {
                        Text(
                            text = "Pdf",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "More options",
                                tint = InkSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("View Invoice") },
                                onClick = {
                                    menuExpanded = false
                                    onOpenInvoice()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Update Payment Status") },
                                onClick = {
                                    menuExpanded = false
                                    onUpdatePayment()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Delete Bill", color = RoseText) },
                                onClick = {
                                    menuExpanded = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
