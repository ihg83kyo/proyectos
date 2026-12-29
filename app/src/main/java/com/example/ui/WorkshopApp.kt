package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.components.ConfirmDangerDialog
import com.example.ui.screens.AiQuoterScreen
import com.example.ui.screens.CashCloseScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.LicenseActivationDialog
import com.example.ui.screens.LicenseLockScreen
import com.example.ui.screens.PaidHistoryScreen
import com.example.ui.screens.PosRemissionScreen
import com.example.ui.screens.ServiceOrdersScreen
import com.example.ui.screens.TrialStatusBanner
import com.example.util.LicenseStatusType
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PitAmber
import com.example.ui.theme.PitCrimson
import com.example.ui.theme.PitEmerald
import com.example.ui.theme.PitWallNavy
import com.example.ui.theme.PitWallSlate
import com.example.ui.theme.SurfaceCanvas
import com.example.ui.theme.TextOnDark
import com.example.ui.theme.TextOnDarkMuted
import com.example.util.formatMxn
import kotlinx.coroutines.launch

private fun iconForScreen(screen: WorkshopScreen): ImageVector = when (screen) {
    WorkshopScreen.ORDERS -> Icons.Rounded.Build
    WorkshopScreen.QUOTER -> Icons.Rounded.AutoAwesome
    WorkshopScreen.CUSTOMERS -> Icons.Rounded.People
    WorkshopScreen.POS -> Icons.Rounded.PointOfSale
    WorkshopScreen.HISTORY -> Icons.Rounded.History
    WorkshopScreen.CASH_CLOSE -> Icons.Rounded.AccountBalanceWallet
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkshopApp(viewModel: WorkshopViewModel = viewModel()) {
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val quotes by viewModel.quotes.collectAsStateWithLifecycle()
    val paidRemissions by viewModel.paidRemissions.collectAsStateWithLifecycle()
    val cashMovements by viewModel.cashMovements.collectAsStateWithLifecycle()
    val cashSummary by viewModel.cashSummary.collectAsStateWithLifecycle()
    val orderDraft by viewModel.orderDraft.collectAsStateWithLifecycle()
    val quoteDraft by viewModel.quoteDraft.collectAsStateWithLifecycle()
    val remissionDraft by viewModel.remissionDraft.collectAsStateWithLifecycle()
    val effectiveQuoteFolio by viewModel.currentEffectiveQuoteFolio.collectAsStateWithLifecycle()
    val effectiveRemissionFolio by viewModel.currentEffectiveRemissionFolio.collectAsStateWithLifecycle()
    val licenseState by viewModel.licenseState.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showRenameDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showLicenseDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (licenseState.status == LicenseStatusType.LOADING) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PitWallNavy)
        )
        return
    }

    if (licenseState.isLocked) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = PitWallNavy,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { _ ->
            LicenseLockScreen(
                workshopName = settings.workshopName,
                licenseState = licenseState,
                onActivateKey = viewModel::activateLicense,
                onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
            )
        }
        return
    }

    BackHandler(enabled = drawerState.isOpen || currentScreen != WorkshopScreen.ORDERS) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            viewModel.navigateTo(WorkshopScreen.ORDERS)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = PitWallNavy,
                drawerContentColor = TextOnDark,
                modifier = Modifier.width(304.dp)
            ) {
                // Branded Pit Wall Drawer Header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    Text(
                        text = "TELEMETRÍA ACTIVA · TALLER",
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp,
                        color = PitAmber,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = settings.workshopName.uppercase(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextOnDark,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            scope.launch { drawerState.close() }
                            showRenameDialog = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, PitAmber.copy(alpha = 0.6f)),
                        modifier = Modifier.testTag("drawer_rename_button")
                    ) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.cd_edit_workshop_name),
                            tint = PitAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cambiar Nombre", color = PitAmber, fontSize = 12.sp)
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        color = PitWallSlate,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, PitEmerald.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "BALANCE NETO DEL TURNO",
                                fontFamily = MonoFontFamily,
                                fontSize = 9.sp,
                                color = TextOnDarkMuted,
                                letterSpacing = 0.6.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = formatMxn(cashSummary.netRealBalance),
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = if (cashSummary.netRealBalance >= 0) PitEmerald else PitCrimson
                            )
                        }
                    }
                }

                HorizontalDivider(color = PitWallSlate)
                Spacer(modifier = Modifier.height(8.dp))

                WorkshopScreen.entries.forEach { screen ->
                    val selected = currentScreen == screen
                    NavigationDrawerItem(
                        icon = {
                            Icon(
                                imageVector = iconForScreen(screen),
                                contentDescription = null,
                                tint = if (selected) PitAmber else TextOnDarkMuted
                            )
                        },
                        label = {
                            Text(
                                text = screen.title,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) TextOnDark else TextOnDarkMuted
                            )
                        },
                        selected = selected,
                        onClick = {
                            viewModel.navigateTo(screen)
                            scope.launch { drawerState.close() }
                        },
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = PitWallSlate,
                            unselectedContainerColor = PitWallNavy
                        ),
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .testTag("drawer_nav_${screen.route}")
                    )
                }

                Spacer(modifier = Modifier.weight(1f))
                HorizontalDivider(color = PitWallSlate)
                NavigationDrawerItem(
                    icon = {
                        Icon(
                            imageVector = if (licenseState.isActive) Icons.Rounded.VerifiedUser else Icons.Rounded.Key,
                            contentDescription = stringResource(R.string.cd_license_status),
                            tint = if (licenseState.isActive) PitEmerald else PitAmber
                        )
                    },
                    label = {
                        Column {
                            Text(
                                text = if (licenseState.isActive) "Licencia Activa" else "Activar Licencia",
                                color = if (licenseState.isActive) PitEmerald else PitAmber,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                            if (licenseState.isTrial) {
                                Text(
                                    text = "Prueba: ${licenseState.remainingText}",
                                    color = TextOnDarkMuted,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        showLicenseDialog = true
                    },
                    colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = PitWallNavy),
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 2.dp)
                        .testTag("drawer_license_button")
                )
                NavigationDrawerItem(
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = stringResource(R.string.cd_reset_system),
                            tint = PitCrimson
                        )
                    },
                    label = {
                        Text(
                            text = "Reiniciar Sistema en Ceros",
                            color = PitCrimson,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        showResetDialog = true
                    },
                    colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = PitWallNavy),
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("drawer_reset_system_button")
                )
            }
        }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = SurfaceCanvas,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = PitWallNavy,
                        titleContentColor = TextOnDark,
                        navigationIconContentColor = TextOnDark
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            modifier = Modifier.testTag("open_drawer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Menu,
                                contentDescription = stringResource(R.string.cd_open_menu)
                            )
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = settings.workshopName.uppercase(),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = currentScreen.title,
                                fontSize = 11.sp,
                                color = PitAmber,
                                maxLines = 1
                            )
                        }
                    },
                    actions = {
                        Surface(
                            color = PitWallSlate,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, PitEmerald.copy(alpha = 0.4f)),
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = "TURNO NETO",
                                    fontFamily = MonoFontFamily,
                                    fontSize = 8.sp,
                                    color = TextOnDarkMuted
                                )
                                Text(
                                    text = formatMxn(cashSummary.netRealBalance),
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (cashSummary.netRealBalance >= 0) PitEmerald else PitCrimson,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                // Quick-access Pit Wall Bottom Bar with all 6 core destinations
                NavigationBar(
                    containerColor = PitWallNavy,
                    contentColor = TextOnDark,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    WorkshopScreen.entries.forEach { screen ->
                        val selected = currentScreen == screen
                        NavigationBarItem(
                            selected = selected,
                            onClick = { viewModel.navigateTo(screen) },
                            icon = {
                                Icon(
                                    imageVector = iconForScreen(screen),
                                    contentDescription = screen.title,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = screen.shortTitle,
                                    fontSize = 9.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Clip
                                )
                            },
                            alwaysShowLabel = true,
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = PitWallNavy,
                                selectedTextColor = PitAmber,
                                indicatorColor = PitAmber,
                                unselectedIconColor = TextOnDarkMuted,
                                unselectedTextColor = TextOnDarkMuted
                            ),
                            modifier = Modifier.testTag("bottom_nav_${screen.route}")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SurfaceCanvas)
                    .padding(innerPadding)
            ) {
                TrialStatusBanner(
                    licenseState = licenseState,
                    onOpenActivation = { showLicenseDialog = true }
                )
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (currentScreen) {
                    WorkshopScreen.ORDERS -> ServiceOrdersScreen(
                        nextOrderFolio = settings.currentOrderFolio,
                        draft = orderDraft,
                        orders = orders,
                        onUpdateDraft = viewModel::updateOrderDraft,
                        onResetDraft = viewModel::resetOrderDraft,
                        onSaveOrder = viewModel::saveNewOrder,
                        onStatusChange = viewModel::updateOrderStatus,
                        onEditOrder = viewModel::updateOrder,
                        onDeleteOrder = viewModel::deleteOrderOnly,
                        onQuoteOrder = viewModel::sendOrderToQuoter,
                        onRemissionOrder = viewModel::sendOrderToPos
                    )

                    WorkshopScreen.QUOTER -> AiQuoterScreen(
                        workshopName = settings.workshopName,
                        apiKey = settings.geminiApiKey,
                        effectiveFolio = effectiveQuoteFolio,
                        draft = quoteDraft,
                        savedQuotes = quotes,
                        onSaveApiKey = viewModel::updateGeminiApiKey,
                        onUpdateDraft = viewModel::updateQuoteDraft,
                        onAddItem = viewModel::addQuoteItem,
                        onUpdateItem = viewModel::updateQuoteItem,
                        onRemoveItem = viewModel::removeQuoteItem,
                        onEstimateWithAi = viewModel::runAiQuoteEstimate,
                        onSaveQuote = viewModel::saveCurrentQuote,
                        onNewQuote = viewModel::newBlankQuote,
                        onLoadQuote = viewModel::loadQuoteIntoEditor,
                        onDeleteQuote = viewModel::deleteQuote,
                        onSendToPos = viewModel::sendQuoteToPos,
                        onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                    )

                    WorkshopScreen.CUSTOMERS -> CustomersScreen(
                        customers = customers,
                        onUpdateCustomer = viewModel::updateCustomer,
                        onDeleteCustomer = viewModel::deleteCustomer,
                        onQuickNewOrder = viewModel::startQuickOrderFromCustomer
                    )

                    WorkshopScreen.POS -> PosRemissionScreen(
                        workshopName = settings.workshopName,
                        effectiveFolio = effectiveRemissionFolio,
                        draft = remissionDraft,
                        onUpdateDraft = viewModel::updateRemissionDraft,
                        onAddItem = viewModel::addRemissionItem,
                        onUpdateItem = viewModel::updateRemissionItem,
                        onRemoveItem = viewModel::removeRemissionItem,
                        onCollectAndRegister = viewModel::collectAndRegisterRemission,
                        onNewRemission = viewModel::startNewRemission
                    )

                    WorkshopScreen.HISTORY -> PaidHistoryScreen(
                        remissions = paidRemissions,
                        onReprint = viewModel::openRemissionForReprint,
                        onDeleteAndRevert = viewModel::deletePaidRemission
                    )

                    WorkshopScreen.CASH_CLOSE -> CashCloseScreen(
                        summary = cashSummary,
                        movements = cashMovements,
                        onAddExpense = viewModel::addWorkshopExpense,
                        onDeleteExpense = viewModel::deleteExpenseMovement
                    )
                }
            }
            }
        }
    }

    if (showRenameDialog) {
        var newName by remember { mutableStateOf(settings.workshopName) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Cambiar Nombre del Taller", style = MaterialTheme.typography.titleLarge) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Nombre del taller") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rename_workshop_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateWorkshopName(newName)
                        showRenameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PitWallNavy),
                    modifier = Modifier.testTag("rename_workshop_save_button")
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (showResetDialog) {
        ConfirmDangerDialog(
            title = "Reiniciar Sistema en Ceros",
            message = "Se eliminarán TODAS las órdenes, clientes, cotizaciones, remisiones cobradas y movimientos de caja, y los folios volverán a REM-001, COT-001 y ORD-101. El nombre del taller, tu API Key de Gemini y el estado de tu licencia se conservarán.",
            confirmText = "Sí, Reiniciar Todo",
            onDismiss = { showResetDialog = false },
            onConfirm = {
                viewModel.resetSystemToZero()
                showResetDialog = false
            }
        )
    }

    if (showLicenseDialog) {
        LicenseActivationDialog(
            workshopName = settings.workshopName,
            licenseState = licenseState,
            onDismiss = { showLicenseDialog = false },
            onActivateKey = viewModel::activateLicense,
            onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
        )
    }
}
