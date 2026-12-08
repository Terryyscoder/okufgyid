package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.InvoicePdfHelper
import com.example.core.configureAppCheck
import com.example.core.signOutUser
import com.example.data.local.VoiceKhataDatabase
import com.example.data.model.Bill
import com.example.data.model.BillType
import com.example.data.model.BusinessProfile
import com.example.data.model.Party
import com.example.data.repository.AiAssistantRepository
import com.example.data.repository.CatalogRepository
import com.example.data.repository.KhataRepository
import com.example.ui.AiTaskState
import com.example.ui.ImageTargetMode
import com.example.ui.StreamState
import com.example.ui.VoiceKhataViewModel
import com.example.ui.components.FloatingVoiceActionBar
import com.example.ui.components.MainTab
import com.example.ui.components.VoiceKhataBottomBar
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BillsScreen
import com.example.ui.screens.BusinessProfileScreen
import com.example.ui.screens.CameraSourceAndExtractionDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InvoiceDetailScreen
import com.example.ui.screens.ItemsScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.NewBillBuilderDialog
import com.example.ui.screens.PartiesScreen
import com.example.ui.screens.UpdatePaymentDialog
import com.example.ui.screens.VoiceAiCommandDialog
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.RoseText
import com.example.ui.theme.VoiceKhataProTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before setContent / ViewModels
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            VoiceKhataProTheme {
                AppRoot()
            }
        }
    }
}

private sealed interface SubRoute {
    data object None : SubRoute
    data class Invoice(val billId: String) : SubRoute
    data object BusinessProfileEdit : SubRoute
    data object About : SubRoute
}

@Composable
private fun AppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            VoiceKhataAuthenticatedShell(currentUserId = user.uid)
        }
    }
}

@Composable
private fun VoiceKhataAuthenticatedShell(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: VoiceKhataViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val firestore = FirebaseFirestore.getInstance(dbId)
                val khataRepo = KhataRepository(firestore)
                val roomDb = VoiceKhataDatabase.getInstance(app)
                val catalogRepo = CatalogRepository(roomDb.catalogDao(), khataRepo)
                val aiRepo = AiAssistantRepository()
                VoiceKhataViewModel(khataRepo, catalogRepo, aiRepo, currentUserId)
            }
        }
    )

    val profileState by viewModel.businessProfileState.collectAsStateWithLifecycle()
    val partiesState by viewModel.partiesState.collectAsStateWithLifecycle()
    val billsState by viewModel.billsState.collectAsStateWithLifecycle()
    val catalogItems by viewModel.catalogItems.collectAsStateWithLifecycle()
    val totalCatalogCount by viewModel.catalogCount.collectAsStateWithLifecycle()
    val itemSearchQuery by viewModel.itemSearchQuery.collectAsStateWithLifecycle()
    val itemLanguageFilter by viewModel.itemLanguageFilter.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val spreadsheetState by viewModel.spreadsheetState.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMsg) {
        if (!snackbarMsg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(snackbarMsg!!)
            viewModel.clearSnackbar()
        }
    }

    var selectedTab by remember { mutableStateOf(MainTab.HOME) }
    var subRoute by remember { mutableStateOf<SubRoute>(SubRoute.None) }

    // Modal states
    var showVoiceDialog by remember { mutableStateOf(false) }
    var voiceSeedText by remember { mutableStateOf("") }
    var showManualItemDialog by remember { mutableStateOf(false) }
    var newBillModalConfig by remember { mutableStateOf<Pair<BillType, Party?>?>(null) }
    var paymentUpdateBill by remember { mutableStateOf<Bill?>(null) }
    var cameraDialogMode by remember { mutableStateOf<ImageTargetMode?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var showGuideDialog by remember { mutableStateOf(false) }

    // File / Image / Camera Launchers
    val excelPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.parseSpreadsheetFile(context, uri)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val mode = cameraDialogMode ?: ImageTargetMode.SEPARATE_CATALOG_ITEMS
        if (uri != null) {
            viewModel.analyzeImageWithAi(context, uri, mode)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        val mode = cameraDialogMode ?: ImageTargetMode.SEPARATE_CATALOG_ITEMS
        if (success && uri != null) {
            viewModel.analyzeImageWithAi(context, uri, mode)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val tempUri = InvoicePdfHelper.createTempCameraImageUri(context)
            pendingCameraUri = tempUri
            takePictureLauncher.launch(tempUri)
        } else {
            viewModel.showMessage("Camera permission denied. You can choose an image from Photos.")
        }
    }

    val profile = (profileState as? StreamState.Success)?.data ?: BusinessProfile(userId = currentUserId)
    val parties = (partiesState as? StreamState.Success)?.data.orEmpty()
    val bills = (billsState as? StreamState.Success)?.data.orEmpty()

    // Full-screen SubRoutes (Invoice, Business Profile, About)
    when (val route = subRoute) {
        is SubRoute.Invoice -> {
            val bill = bills.firstOrNull { it.id == route.billId }
            if (bill != null) {
                InvoiceDetailScreen(
                    bill = bill,
                    profile = profile,
                    onBack = { subRoute = SubRoute.None },
                    onEditBusinessProfile = { subRoute = SubRoute.BusinessProfileEdit },
                    onUpdatePayment = { newReceived ->
                        viewModel.updateBillPayment(bill, newReceived)
                    }
                )
            } else {
                subRoute = SubRoute.None
            }
            return
        }

        SubRoute.BusinessProfileEdit -> {
            BusinessProfileScreen(
                initialProfile = profile,
                onBack = { subRoute = SubRoute.None },
                onSave = { updated ->
                    viewModel.saveBusinessProfile(updated) {
                        subRoute = SubRoute.None
                    }
                }
            )
            return
        }

        SubRoute.About -> {
            AboutScreen(
                onBack = { subRoute = SubRoute.None },
                onLogout = {
                    signOutUser(credentialManager, scope)
                }
            )
            return
        }

        SubRoute.None -> Unit
    }

    Scaffold(
        containerColor = CreamBackground,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            VoiceKhataBottomBar(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            val activeError = (profileState as? StreamState.Error)?.message
                ?: (partiesState as? StreamState.Error)?.message
                ?: (billsState as? StreamState.Error)?.message

            if (activeError != null && bills.isEmpty() && parties.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                        Text(activeError, color = RoseText)
                    }
                }
            } else if (profileState is StreamState.Loading && billsState is StreamState.Loading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = EmeraldPrimary)
                }
            } else {
                when (selectedTab) {
                    MainTab.HOME -> HomeScreen(
                        profile = profile,
                        bills = bills,
                        onOpenBusinessProfile = { subRoute = SubRoute.BusinessProfileEdit },
                        onOpenGuide = { showGuideDialog = true },
                        onOpenAddTxn = { newBillModalConfig = BillType.SALE to null },
                        onOpenScanBill = {
                            viewModel.resetAiState()
                            cameraDialogMode = ImageTargetMode.SCAN_BILL_TO_INVOICE
                        },
                        onOpenPaymentIn = { newBillModalConfig = BillType.PAYMENT_IN to null },
                        onOpenPaymentOut = { newBillModalConfig = BillType.PAYMENT_OUT to null },
                        onViewAllBills = { selectedTab = MainTab.BILLS },
                        onOpenInvoice = { bill -> subRoute = SubRoute.Invoice(bill.id) },
                        onSharePdf = { bill ->
                            val uri = InvoicePdfHelper.createInvoicePdfUri(context, bill, profile)
                            InvoicePdfHelper.shareFileUri(context, uri, "application/pdf", "Invoice #${bill.invoiceNumber}")
                        },
                        onUpdatePayment = { bill -> paymentUpdateBill = bill },
                        onDeleteBill = { bill -> viewModel.deleteBill(bill) }
                    )

                    MainTab.PARTIES -> PartiesScreen(
                        parties = parties,
                        bills = bills,
                        onOpenGuide = { showGuideDialog = true },
                        onTryVoiceExample = { seed ->
                            voiceSeedText = seed
                            viewModel.resetAiState()
                            showVoiceDialog = true
                        },
                        onSaveParty = { id, name, phone, type, bal, notes ->
                            viewModel.addOrUpdateParty(
                                partyId = id,
                                name = name,
                                phone = phone,
                                partyType = type,
                                balanceDeltaOrInitial = bal,
                                isAbsoluteBalance = true,
                                notes = notes
                            )
                        },
                        onDeleteParty = { id -> viewModel.deleteParty(id) },
                        onRecordPartyPayment = { party ->
                            val type = if (party.typeEnum.name == "CUSTOMER") BillType.PAYMENT_IN else BillType.PAYMENT_OUT
                            newBillModalConfig = type to party
                        },
                        onOpenInvoice = { bill -> subRoute = SubRoute.Invoice(bill.id) }
                    )

                    MainTab.BILLS -> BillsScreen(
                        bills = bills,
                        onExportPdfReport = {
                            val first = bills.firstOrNull()
                            if (first != null) {
                                val uri = InvoicePdfHelper.createInvoicePdfUri(context, first, profile)
                                InvoicePdfHelper.shareFileUri(context, uri, "application/pdf", "VoiceKhata Invoice #${first.invoiceNumber}")
                            } else {
                                viewModel.showMessage("No bills to export yet.")
                            }
                        },
                        onExportCsvReport = {
                            if (bills.isNotEmpty()) {
                                val uri = InvoicePdfHelper.createBillsCsvUri(context, bills)
                                InvoicePdfHelper.shareFileUri(context, uri, "text/csv", "VoiceKhata Bills Report")
                            } else {
                                viewModel.showMessage("No bills to export yet.")
                            }
                        },
                        onOpenInvoice = { bill -> subRoute = SubRoute.Invoice(bill.id) },
                        onSharePdf = { bill ->
                            val uri = InvoicePdfHelper.createInvoicePdfUri(context, bill, profile)
                            InvoicePdfHelper.shareFileUri(context, uri, "application/pdf", "Invoice #${bill.invoiceNumber}")
                        },
                        onUpdatePayment = { bill -> paymentUpdateBill = bill },
                        onDeleteBill = { bill -> viewModel.deleteBill(bill) }
                    )

                    MainTab.ITEMS -> ItemsScreen(
                        items = catalogItems,
                        totalCatalogCount = totalCatalogCount,
                        searchQuery = itemSearchQuery,
                        languageFilter = itemLanguageFilter,
                        aiState = aiState,
                        spreadsheetState = spreadsheetState,
                        showManualItemDialog = showManualItemDialog,
                        onDismissManualItemDialog = { showManualItemDialog = false },
                        onSearchChange = viewModel::setItemSearchQuery,
                        onLanguageFilterChange = viewModel::setItemLanguageFilter,
                        onImportExcelClick = {
                            excelPicker.launch(
                                arrayOf(
                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                    "text/csv",
                                    "text/comma-separated-values",
                                    "text/tab-separated-values",
                                    "text/plain"
                                )
                            )
                        },
                        onExportPdfClick = {
                            viewModel.showMessage("Use Share on any invoice for PDF, or Excel icon for catalog CSV.")
                        },
                        onExportCsvClick = {
                            scope.launch {
                                val all = viewModel.getAllCatalogItemsForExport()
                                if (all.isNotEmpty()) {
                                    val uri = InvoicePdfHelper.createCatalogCsvUri(context, all)
                                    InvoicePdfHelper.shareFileUri(context, uri, "text/csv", "VoiceKhata Items Catalog")
                                } else {
                                    viewModel.showMessage("Catalog is empty.")
                                }
                            }
                        },
                        onSaveItem = { id, name, code, lang, unit, sale, purchase ->
                            viewModel.saveCatalogItem(id, name, code, lang, unit, sale, purchase)
                        },
                        onDeleteItem = { id -> viewModel.deleteCatalogItem(id) },
                        onRequestAiPriceCalc = { name, unit, purchase, note ->
                            viewModel.calculateItemPriceWithAi(name, unit, purchase, note)
                        },
                        onResetAiState = viewModel::resetAiState,
                        onUpdateSpreadsheetAdjustments = viewModel::updateSpreadsheetAdjustments,
                        onCommitSpreadsheetImport = viewModel::commitSpreadsheetImport,
                        onDismissSpreadsheetDialog = viewModel::closeSpreadsheetDialog,
                        onAdjustAllCatalogPrices = viewModel::adjustAllCatalogPrices
                    )

                    MainTab.MORE -> MoreScreen(
                        profile = profile,
                        onOpenBusinessProfile = { subRoute = SubRoute.BusinessProfileEdit },
                        onOpenAbout = { subRoute = SubRoute.About }
                    )
                }
            }

            if (selectedTab != MainTab.MORE) {
                FloatingVoiceActionBar(
                    isItemsTab = selectedTab == MainTab.ITEMS,
                    onCameraClick = {
                        viewModel.resetAiState()
                        cameraDialogMode = if (selectedTab == MainTab.ITEMS) {
                            ImageTargetMode.SEPARATE_CATALOG_ITEMS
                        } else {
                            ImageTargetMode.SCAN_BILL_TO_INVOICE
                        }
                    },
                    onKeyboardClick = {
                        viewModel.resetAiState()
                        showManualItemDialog = true
                    },
                    onPrimaryVoiceClick = {
                        voiceSeedText = ""
                        viewModel.resetAiState()
                        showVoiceDialog = true
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }

    // Voice / Hinglish-Hindi-English AI Modal
    if (showVoiceDialog) {
        VoiceAiCommandDialog(
            initialTranscript = voiceSeedText,
            aiState = aiState,
            onDismiss = {
                showVoiceDialog = false
                viewModel.resetAiState()
            },
            onParseWithAi = { text -> viewModel.parseVoiceOrTextWithAi(text) },
            onApplyVoiceCommand = { command ->
                viewModel.applyVoiceCommandToLedger(command, parties) { newBillId ->
                    showVoiceDialog = false
                    subRoute = SubRoute.Invoice(newBillId)
                }
            }
        )
    }

    // Camera / Gallery Item Separator & Bill Scan Modal
    cameraDialogMode?.let { mode ->
        CameraSourceAndExtractionDialog(
            targetMode = mode,
            aiState = aiState,
            onLaunchCamera = {
                val hasCamPerm = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
                if (hasCamPerm) {
                    val tempUri = InvoicePdfHelper.createTempCameraImageUri(context)
                    pendingCameraUri = tempUri
                    takePictureLauncher.launch(tempUri)
                } else {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            },
            onLaunchGallery = {
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onDismiss = {
                cameraDialogMode = null
                viewModel.resetAiState()
            },
            onSaveSeparatedItemsToCatalog = { parsed ->
                viewModel.saveExtractedCatalogItems(parsed)
                cameraDialogMode = null
            },
            onCreateBillFromSeparatedItems = { partyName, items, total, received ->
                cameraDialogMode = null
                viewModel.resetAiState()
                viewModel.createBill(
                    billType = BillType.SALE,
                    partyId = parties.firstOrNull { it.name.equals(partyName, ignoreCase = true) }?.id,
                    partyName = partyName,
                    items = items,
                    totalAmount = total,
                    receivedAmount = received
                ) { newBillId ->
                    subRoute = SubRoute.Invoice(newBillId)
                }
            }
        )
    }

    // New Manual / Auto-Calculated Bill Builder Modal
    newBillModalConfig?.let { (initialType, initialParty) ->
        NewBillBuilderDialog(
            initialBillType = initialType,
            initialParty = initialParty,
            parties = parties,
            catalogItems = catalogItems,
            onDismiss = { newBillModalConfig = null },
            onCreateBill = { billType, partyId, partyName, items, total, received ->
                newBillModalConfig = null
                viewModel.createBill(
                    billType = billType,
                    partyId = partyId,
                    partyName = partyName,
                    items = items,
                    totalAmount = total,
                    receivedAmount = received
                ) { newBillId ->
                    if (billType == BillType.SALE || billType == BillType.PURCHASE) {
                        subRoute = SubRoute.Invoice(newBillId)
                    }
                }
            }
        )
    }

    // Quick Payment Status Updater (Paid / Half Payment / Unpaid)
    paymentUpdateBill?.let { targetBill ->
        UpdatePaymentDialog(
            bill = targetBill,
            onDismiss = { paymentUpdateBill = null },
            onConfirm = { newReceived ->
                viewModel.updateBillPayment(targetBill, newReceived)
                paymentUpdateBill = null
            }
        )
    }

    if (showGuideDialog) {
        AlertDialog(
            onDismissRequest = { showGuideDialog = false },
            title = { Text("VoiceKhata Pro Guide", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "1. Speak or type in Hindi, English, or Hinglish using Add New Sale / Add New Item.\n" +
                        "2. Tap the Camera icon to snap a handwritten parchi or price list — AI separates all items automatically.\n" +
                        "3. Use Import on Items to upload an Excel (.xlsx) or CSV sheet (up to 20,000 items) and adjust all prices.\n" +
                        "4. Every invoice automatically displays PAID, UNPAID, or HALF PAYMENT status stamps."
                )
            },
            confirmButton = {
                TextButton(onClick = { showGuideDialog = false }) { Text("Got it") }
            }
        )
    }
}
