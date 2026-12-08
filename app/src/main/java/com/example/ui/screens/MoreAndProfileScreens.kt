package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.rememberAsyncImagePainter
import com.example.data.model.BusinessProfile
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardWhite
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldTint
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MaroonAvatar
import com.example.ui.theme.WarmSurfaceVariant

@Composable
fun MoreScreen(
    profile: BusinessProfile,
    onOpenBusinessProfile: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val context = LocalContext.current
    var showHelpDialog by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var feedbackText by remember { mutableStateOf("") }

    val initial = profile.businessName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "V"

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
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "More",
                        style = MaterialTheme.typography.headlineMedium,
                        color = InkPrimary
                    )
                }
                HorizontalDivider(thickness = 1.dp, color = CardBorder)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Profile Summary Card matching Screenshot 4
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
                        .clickable { onOpenBusinessProfile() }
                        .testTag("more_business_profile_card"),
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
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaroonAvatar),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initial,
                                color = Color.White,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.businessName.ifBlank { "My Kirana Store" },
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = profile.phone1.ifBlank { "Tap to add business phone & GSTIN" },
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Edit business profile",
                            tint = InkSecondary
                        )
                    }
                }
            }

            // Share voice feedback Green Banner matching Screenshot 4
            item {
                Surface(
                    onClick = { showFeedbackDialog = true },
                    shape = RoundedCornerShape(16.dp),
                    color = EmeraldPrimary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChatBubbleOutline,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Share voice feedback",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = Color.White
                        )
                    }
                }
            }

            // BUSINESS Section
            item {
                Text(
                    text = "BUSINESS",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSecondary,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CardBorder, RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite)
                ) {
                    Column {
                        MoreMenuRow(
                            icon = Icons.Rounded.Settings,
                            label = "Shop Settings",
                            onClick = onOpenBusinessProfile
                        )
                        HorizontalDivider(color = CardBorder)
                        MoreMenuRow(
                            icon = Icons.Rounded.CardGiftcard,
                            label = "Refer",
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Try VoiceKhata Pro for Hindi, English & Hinglish voice billing, camera item extraction, and 20,000-item catalog!"
                                    )
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Refer VoiceKhata Pro"))
                            }
                        )
                    }
                }
            }

            // APP Section
            item {
                Text(
                    text = "APP",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSecondary,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CardBorder, RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite)
                ) {
                    Column {
                        MoreMenuRow(
                            icon = Icons.AutoMirrored.Rounded.HelpOutline,
                            label = "Help & support",
                            onClick = { showHelpDialog = true }
                        )
                        HorizontalDivider(color = CardBorder)
                        MoreMenuRow(
                            icon = Icons.Rounded.Info,
                            label = "About",
                            onClick = onOpenAbout,
                            testTag = "more_about_row"
                        )
                    }
                }
            }
        }
    }

    // Need Help Dialog matching Screenshot 8
    if (showHelpDialog) {
        Dialog(onDismissRequest = { showHelpDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = CardWhite,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Need help?",
                        style = MaterialTheme.typography.headlineSmall,
                        color = InkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Talk to our team on a call or chat with us on WhatsApp.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HelpContactTile(
                            icon = Icons.Rounded.Call,
                            label = "Call us",
                            onClick = {
                                showHelpDialog = false
                                val tel = profile.phone1.ifBlank { "+919726975771" }
                                try {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$tel")))
                                } catch (_: Exception) {
                                    Toast.makeText(context, "Support: $tel", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        HelpContactTile(
                            icon = Icons.Rounded.Chat,
                            label = "WhatsApp",
                            onClick = {
                                showHelpDialog = false
                                val url = "https://wa.me/?text=${Uri.encode("Hi VoiceKhata Pro Support")}"
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                } catch (_: Exception) {
                                    Toast.makeText(context, "WhatsApp not installed", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    if (showFeedbackDialog) {
        AlertDialog(
            onDismissRequest = { showFeedbackDialog = false },
            title = { Text("Share Feedback", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = feedbackText,
                    onValueChange = { feedbackText = it },
                    label = { Text("Your suggestion or feedback") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showFeedbackDialog = false
                        feedbackText = ""
                        Toast.makeText(context, "Thank you for your feedback!", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Send")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFeedbackDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MoreMenuRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(WarmSurfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = InkPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = InkPrimary,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = InkSecondary
        )
    }
}

@Composable
private fun HelpContactTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = WarmSurfaceVariant,
        modifier = modifier.height(112.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(EmeraldTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = EmeraldDark,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = InkPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onLogout: () -> Unit
) {
    BackHandler { onBack() }

    var showTerms by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = InkPrimary)
            }
            Text(
                text = "About",
                style = MaterialTheme.typography.headlineSmall,
                color = InkPrimary,
                fontWeight = FontWeight.Bold
            )
        }

        Column(modifier = Modifier.padding(16.dp)) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CardBorder, RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite)
            ) {
                Column {
                    MoreMenuRow(
                        icon = Icons.Rounded.Description,
                        label = "Terms & Conditions",
                        onClick = { showTerms = true }
                    )
                    HorizontalDivider(color = CardBorder)
                    MoreMenuRow(
                        icon = Icons.Rounded.Shield,
                        label = "Privacy",
                        onClick = { showPrivacy = true }
                    )
                    HorizontalDivider(color = CardBorder)
                    MoreMenuRow(
                        icon = Icons.AutoMirrored.Rounded.Logout,
                        label = "Logout",
                        onClick = { showLogoutConfirm = true },
                        testTag = "about_logout_row"
                    )
                }
            }
        }
    }

    if (showTerms) {
        AlertDialog(
            onDismissRequest = { showTerms = false },
            title = { Text("Terms & Conditions", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "VoiceKhata Pro helps retail and kirana businesses manage customer ledgers, invoices, and item catalogs. Verify generated GST/tax totals before official tax filing."
                )
            },
            confirmButton = {
                TextButton(onClick = { showTerms = false }) { Text("OK") }
            }
        )
    }

    if (showPrivacy) {
        AlertDialog(
            onDismissRequest = { showPrivacy = false },
            title = { Text("Privacy", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Your business profile, parties, and invoices are isolated to your signed-in Google account via Cloud Firestore security rules. Item catalogs up to 20,000 items are stored locally for instant search."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacy = false }) { Text("OK") }
            }
        )
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text("Logout?", fontWeight = FontWeight.Bold) },
            text = { Text("You will be signed out of your VoiceKhata Pro Google account.") },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutConfirm = false
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Logout")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showLogoutConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun BusinessProfileScreen(
    initialProfile: BusinessProfile,
    onBack: () -> Unit,
    onSave: (BusinessProfile) -> Unit
) {
    BackHandler { onBack() }

    var showBasicTab by remember { mutableStateOf(true) }
    var showIndustryPicker by remember { mutableStateOf(false) }
    var showSignaturePad by remember { mutableStateOf(false) }

    var businessName by remember(initialProfile) { mutableStateOf(initialProfile.businessName) }
    var industry by remember(initialProfile) { mutableStateOf(initialProfile.industry) }
    var gstin by remember(initialProfile) { mutableStateOf(initialProfile.gstin) }
    var phone1 by remember(initialProfile) { mutableStateOf(initialProfile.phone1) }
    var phone2 by remember(initialProfile) { mutableStateOf(initialProfile.phone2) }
    var email by remember(initialProfile) { mutableStateOf(initialProfile.email) }
    var address by remember(initialProfile) { mutableStateOf(initialProfile.address) }
    var licenseNumber by remember(initialProfile) { mutableStateOf(initialProfile.licenseNumber) }
    var pincode by remember(initialProfile) { mutableStateOf(initialProfile.pincode) }
    var description by remember(initialProfile) { mutableStateOf(initialProfile.description) }
    var upiId by remember(initialProfile) { mutableStateOf(initialProfile.upiId) }
    var bankAccountNumber by remember(initialProfile) { mutableStateOf(initialProfile.bankAccountNumber) }
    var ifsc by remember(initialProfile) { mutableStateOf(initialProfile.ifsc) }
    var logoUri by remember(initialProfile) { mutableStateOf(initialProfile.logoUri) }
    var signaturePoints by remember(initialProfile) { mutableStateOf(initialProfile.signaturePoints) }

    val draftProfile = BusinessProfile(
        id = initialProfile.id,
        userId = initialProfile.userId,
        businessName = businessName,
        industry = industry,
        gstin = gstin,
        phone1 = phone1,
        phone2 = phone2,
        email = email,
        address = address,
        licenseNumber = licenseNumber,
        pincode = pincode,
        description = description,
        upiId = upiId,
        bankAccountNumber = bankAccountNumber,
        ifsc = ifsc,
        logoUri = logoUri,
        signaturePoints = signaturePoints,
        createdAt = initialProfile.createdAt,
        updatedAt = initialProfile.updatedAt
    )

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) logoUri = uri.toString()
    }

    val completion = draftProfile.completionPercent()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = InkPrimary)
            }
            Text(
                text = "Business Profile",
                style = MaterialTheme.typography.headlineSmall,
                color = InkPrimary,
                fontWeight = FontWeight.Bold
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Circular Logo Uploader with progress arc matching Screenshot 2
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clickable {
                            logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawArc(
                            color = CardBorder,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = 3.dp.toPx())
                        )
                        drawArc(
                            color = EmeraldPrimary,
                            startAngle = -90f,
                            sweepAngle = 360f * (completion / 100f),
                            useCenter = false,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(78.dp)
                            .clip(CircleShape)
                            .background(EmeraldTint),
                        contentAlignment = Alignment.Center
                    ) {
                        if (logoUri.isNotBlank()) {
                            Image(
                                painter = rememberAsyncImagePainter(Uri.parse(logoUri)),
                                contentDescription = "Business Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add Logo", tint = EmeraldDark, modifier = Modifier.size(18.dp))
                                Text("Logo", style = MaterialTheme.typography.labelMedium, color = EmeraldDark, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Profile $completion% completed",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }

            // Segmented Pill Toggle: Basic Details | Business Details
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(WarmSurfaceVariant)
                    .padding(4.dp)
            ) {
                listOf(true to "Basic Details", false to "Business Details").forEach { (isBasic, label) ->
                    val selected = showBasicTab == isBasic
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (selected) CardWhite else Color.Transparent)
                            .clickable { showBasicTab = isBasic }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (selected) InkPrimary else InkSecondary,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            if (showBasicTab) {
                ProfileFieldCard(
                    label = "BUSINESS NAME",
                    value = businessName,
                    onValueChange = { businessName = it },
                    placeholder = "Enter business name"
                )

                // Industry card with Change pill button matching Screenshot 2
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CardBorder, RoundedCornerShape(14.dp)),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "INDUSTRY",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary,
                                letterSpacing = 0.6.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = industry,
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPrimary
                            )
                        }
                        Surface(
                            onClick = { showIndustryPicker = true },
                            shape = RoundedCornerShape(18.dp),
                            color = EmeraldTint
                        ) {
                            Text(
                                text = "Change",
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldDark,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                ProfileFieldCard(
                    label = "GSTIN",
                    value = gstin,
                    onValueChange = { gstin = it.uppercase() },
                    placeholder = "15-character GST number"
                )
                ProfileFieldCard(
                    label = "PHONE NUMBER 1",
                    value = phone1,
                    onValueChange = { phone1 = it },
                    placeholder = "10-digit number",
                    keyboardType = KeyboardType.Phone
                )
                ProfileFieldCard(
                    label = "PHONE NUMBER 2",
                    value = phone2,
                    onValueChange = { phone2 = it },
                    placeholder = "10-digit number",
                    keyboardType = KeyboardType.Phone
                )
                ProfileFieldCard(
                    label = "EMAIL ID",
                    value = email,
                    onValueChange = { email = it },
                    placeholder = "name@example.com",
                    keyboardType = KeyboardType.Email
                )
            } else {
                ProfileFieldCard(
                    label = "BUSINESS ADDRESS",
                    value = address,
                    onValueChange = { address = it },
                    placeholder = "Shop number, street, area"
                )
                ProfileFieldCard(
                    label = "SHOP LICENSE NUMBER",
                    value = licenseNumber,
                    onValueChange = { licenseNumber = it },
                    placeholder = "Drug, FSSAI or trade license — printed on invoices"
                )
                ProfileFieldCard(
                    label = "PINCODE",
                    value = pincode,
                    onValueChange = { pincode = it },
                    placeholder = "6-digit pincode",
                    keyboardType = KeyboardType.Number
                )
                ProfileFieldCard(
                    label = "BUSINESS DESCRIPTION",
                    value = description,
                    onValueChange = { description = it },
                    placeholder = "What your business sells or does"
                )
                ProfileFieldCard(
                    label = "UPI ID",
                    value = upiId,
                    onValueChange = { upiId = it },
                    placeholder = "name@bank — used for the invoice payment QR"
                )
                ProfileFieldCard(
                    label = "BANK ACCOUNT NUMBER",
                    value = bankAccountNumber,
                    onValueChange = { bankAccountNumber = it },
                    placeholder = "Printed on the invoice with the IFSC",
                    keyboardType = KeyboardType.Number
                )
                ProfileFieldCard(
                    label = "IFSC",
                    value = ifsc,
                    onValueChange = { ifsc = it.uppercase() },
                    placeholder = "e.g. HDFC0000482"
                )

                Text(
                    text = "Signature",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary,
                    fontWeight = FontWeight.Bold
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .background(CardWhite, RoundedCornerShape(16.dp))
                        .drawBehind {
                            drawRoundRect(
                                color = CardBorder,
                                cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                                style = Stroke(
                                    width = 1.5.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                                )
                            )
                        }
                        .clickable { showSignaturePad = true },
                    contentAlignment = Alignment.Center
                ) {
                    if (signaturePoints.isNotBlank()) {
                        SignaturePreviewCanvas(
                            serialized = signaturePoints,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(WarmSurfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Draw,
                                contentDescription = "Draw signature",
                                tint = EmeraldDark
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Sticky Cancel / Save Bar matching Screenshot 2 & 10
        Surface(
            color = CreamBackground,
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CardWhite,
                        contentColor = InkPrimary
                    )
                ) {
                    Text("Cancel", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { onSave(draftProfile) },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_business_profile_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = Color.White
                    )
                ) {
                    Text("Save", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showIndustryPicker) {
        val options = listOf(
            "General Store (Kirana)",
            "Grocery & Supermarket",
            "Medical & Pharmacy",
            "Hardware & Electronics",
            "Clothing & Textiles",
            "Wholesale & Distribution"
        )
        AlertDialog(
            onDismissRequest = { showIndustryPicker = false },
            title = { Text("Select Industry", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    options.forEach { opt ->
                        TextButton(
                            onClick = {
                                industry = opt
                                showIndustryPicker = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(opt, color = InkPrimary, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showIndustryPicker = false }) { Text("Close") }
            }
        )
    }

    if (showSignaturePad) {
        SignaturePadDialog(
            onDismiss = { showSignaturePad = false },
            onSaveSignature = { serialized ->
                signaturePoints = serialized
                showSignaturePad = false
            }
        )
    }
}

@Composable
private fun ProfileFieldCard(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CardBorder, RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary,
                letterSpacing = 0.6.sp
            )
            TextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = { Text(placeholder, color = InkMuted) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SignaturePadDialog(
    onDismiss: () -> Unit,
    onSaveSignature: (String) -> Unit
) {
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    val activeStroke = remember { mutableStateListOf<Offset>() }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Draw Signature", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Sign inside the box below:", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CardWhite)
                        .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    activeStroke.clear()
                                    activeStroke.add(offset)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    activeStroke.add(change.position)
                                },
                                onDragEnd = {
                                    if (activeStroke.size > 1) {
                                        strokes.add(activeStroke.toList())
                                    }
                                    activeStroke.clear()
                                }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        (strokes + listOf(activeStroke.toList())).forEach { pts ->
                            if (pts.size > 1) {
                                val path = Path().apply {
                                    moveTo(pts.first().x, pts.first().y)
                                    pts.drop(1).forEach { lineTo(it.x, it.y) }
                                }
                                drawPath(
                                    path = path,
                                    color = InkPrimary,
                                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val w = canvasSize.width.coerceAtLeast(1).toFloat()
                    val h = canvasSize.height.coerceAtLeast(1).toFloat()
                    val serialized = strokes.joinToString(";") { stroke ->
                        stroke.joinToString("|") { pt ->
                            "${(pt.x / w).coerceIn(0f, 1f)},${(pt.y / h).coerceIn(0f, 1f)}"
                        }
                    }
                    onSaveSignature(serialized)
                },
                enabled = strokes.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text("Use Signature")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { strokes.clear() }) { Text("Clear") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}
