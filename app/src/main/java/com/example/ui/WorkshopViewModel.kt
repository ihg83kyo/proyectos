package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.CashMovementEntity
import com.example.data.CustomerVehicleEntity
import com.example.data.ItemType
import com.example.data.LineItem
import com.example.data.LineItemJsonCodec
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.PriceTier
import com.example.data.QuoteEntity
import com.example.data.RemissionEntity
import com.example.data.ServiceOrderEntity
import com.example.data.SettingsStore
import com.example.data.WorkshopRepository
import com.example.data.WorkshopSettings
import com.example.data.calculateBreakdown
import com.example.service.GeminiQuoteService
import com.example.util.LicenseManager
import com.example.util.LicenseState
import com.example.util.LicenseStatusType
import com.example.util.todayIsoDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class WorkshopScreen(
    val route: String,
    val title: String,
    val shortTitle: String
) {
    ORDERS("orders", "Orden de Servicio", "Taller"),
    QUOTER("quoter", "Cotizador IA + Voz", "Cotizar"),
    CUSTOMERS("customers", "Clientes y Autos", "Clientes"),
    POS("pos", "Remisión y Cobro", "Cobro"),
    HISTORY("history", "Remisiones Cobradas", "Historial"),
    CASH_CLOSE("cash_close", "Cierre de Caja", "Caja")
}

val QUICK_SERVICES = listOf(
    "Afinación Completa",
    "Cambio de Aceite",
    "Frenos",
    "Diagnóstico Escáner"
)

data class OrderDraftState(
    val step: Int = 0, // 0 = Cliente, 1 = Vehículo, 2 = Servicio
    val entryDate: String = todayIsoDate(),
    val phone: String = "",
    val customerName: String = "",
    val company: String = "",
    val brand: String = "",
    val model: String = "",
    val year: String = "",
    val plates: String = "",
    val color: String = "",
    val mileage: String = "",
    val vin: String = "",
    val reportedIssue: String = "",
    val mechanic: String = "",
    val status: OrderStatus = OrderStatus.EN_FILA,
    val quickServices: Set<String> = emptySet()
)

data class QuoteDraftState(
    val editingFolio: String? = null, // null means use settings.currentQuoteFolio
    val customerName: String = "",
    val phone: String = "",
    val vehicleSummary: String = "",
    val plates: String = "",
    val faultDescription: String = "",
    val priceTier: PriceTier = PriceTier.SEGURO,
    val includeIva: Boolean = false,
    val sourceLabel: String = "Manual",
    val items: List<LineItem> = emptyList(),
    val isGenerating: Boolean = false,
    val statusNotice: String? = null
)

data class RemissionDraftState(
    val activeFolio: String? = null, // locked folio if viewing a paid one or explicitly initialized
    val linkedOrderId: Long? = null,
    val customerName: String = "",
    val phone: String = "",
    val vehicleSummary: String = "",
    val plates: String = "",
    val items: List<LineItem> = emptyList(),
    val includeIva: Boolean = false,
    val paymentMethod: PaymentMethod = PaymentMethod.EFECTIVO,
    val cashReceivedText: String = "",
    val paid: Boolean = false,
    val paidAtMillis: Long? = null,
    val isReprintMode: Boolean = false
)

data class CashSummary(
    val cashIn: Double = 0.0,
    val cashOut: Double = 0.0,
    val cardIn: Double = 0.0,
    val cardOut: Double = 0.0,
    val speiIn: Double = 0.0,
    val speiOut: Double = 0.0,
    val creditReceivable: Double = 0.0
) {
    val netCash: Double get() = cashIn - cashOut
    val netCard: Double get() = cardIn - cardOut
    val netSpei: Double get() = speiIn - speiOut
    val totalRealIn: Double get() = cashIn + cardIn + speiIn
    val totalOut: Double get() = cashOut + cardOut + speiOut
    // Ganancia Neta Total / Flujo Real EXCLUDES credit receivable
    val netRealBalance: Double get() = totalRealIn - totalOut
}

class WorkshopViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val settingsStore = SettingsStore(application)
    private val repository = WorkshopRepository(db, settingsStore)
    private val quoteService = GeminiQuoteService()

    private val _currentScreen = MutableStateFlow(WorkshopScreen.ORDERS)
    val currentScreen: StateFlow<WorkshopScreen> = _currentScreen.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val settings: StateFlow<WorkshopSettings> = repository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = WorkshopSettings()
    )

    private val _clockTick = MutableStateFlow(System.currentTimeMillis())

    val licenseState: StateFlow<LicenseState> = combine(
        settings,
        _clockTick
    ) { prefs, now ->
        if (!prefs.loadedFromDisk) {
            return@combine LicenseState(status = LicenseStatusType.LOADING)
        }
        val deviceCode = LicenseManager.computeDeviceCode(
            context = getApplication(),
            fallbackId = prefs.fallbackDeviceId
        )
        if (prefs.licenseKey.isNotBlank() && LicenseManager.verifyKey(deviceCode, prefs.licenseKey)) {
            LicenseState(
                status = LicenseStatusType.ACTIVE,
                deviceCode = deviceCode,
                remainingMillis = 0L,
                savedKey = LicenseManager.formatKeyDisplay(prefs.licenseKey)
            )
        } else {
            val effectiveStart = if (prefs.trialStartMillis > 0L) prefs.trialStartMillis else now
            val effectiveNow = maxOf(now, prefs.lastSeenMillis)
            val elapsed = (effectiveNow - effectiveStart).coerceAtLeast(0L)
            val remaining = (LicenseManager.TRIAL_DURATION_MILLIS - elapsed).coerceAtLeast(0L)
            LicenseState(
                status = if (remaining > 0L) LicenseStatusType.TRIAL else LicenseStatusType.EXPIRED,
                deviceCode = deviceCode,
                remainingMillis = remaining,
                savedKey = ""
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LicenseState(status = LicenseStatusType.LOADING)
    )

    init {
        viewModelScope.launch {
            settingsStore.ensureTrialInitialized(System.currentTimeMillis())
        }
        viewModelScope.launch {
            while (true) {
                delay(60_000L)
                val now = System.currentTimeMillis()
                _clockTick.value = now
                settingsStore.ensureTrialInitialized(now)
            }
        }
    }

    fun activateLicense(enteredKey: String): Boolean {
        val deviceCode = licenseState.value.deviceCode.ifBlank {
            LicenseManager.computeDeviceCode(
                context = getApplication(),
                fallbackId = settings.value.fallbackDeviceId
            )
        }
        if (!LicenseManager.verifyKey(deviceCode, enteredKey)) {
            return false
        }
        val formatted = LicenseManager.formatKeyDisplay(enteredKey)
        viewModelScope.launch {
            settingsStore.setLicenseKey(formatted)
            _clockTick.value = System.currentTimeMillis()
            toast("Licencia activada permanentemente. ¡Gracias!")
        }
        return true
    }

    val orders: StateFlow<List<ServiceOrderEntity>> = repository.orders.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val customers: StateFlow<List<CustomerVehicleEntity>> = repository.customers.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val quotes: StateFlow<List<QuoteEntity>> = repository.quotes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val paidRemissions: StateFlow<List<RemissionEntity>> = repository.remissions.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val cashMovements: StateFlow<List<CashMovementEntity>> = repository.cashMovements.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val cashSummary: StateFlow<CashSummary> = cashMovements.map { movements ->
        var cashIn = 0.0
        var cashOut = 0.0
        var cardIn = 0.0
        var cardOut = 0.0
        var speiIn = 0.0
        var speiOut = 0.0
        var creditIn = 0.0

        movements.forEach { m ->
            val isIngreso = m.type.equals("INGRESO", ignoreCase = true)
            when (PaymentMethod.fromLabel(m.paymentMethod)) {
                PaymentMethod.EFECTIVO -> if (isIngreso) cashIn += m.amount else cashOut += m.amount
                PaymentMethod.TARJETA -> if (isIngreso) cardIn += m.amount else cardOut += m.amount
                PaymentMethod.SPEI -> if (isIngreso) speiIn += m.amount else speiOut += m.amount
                PaymentMethod.CREDITO -> if (isIngreso) creditIn += m.amount
            }
        }
        CashSummary(
            cashIn = cashIn,
            cashOut = cashOut,
            cardIn = cardIn,
            cardOut = cardOut,
            speiIn = speiIn,
            speiOut = speiOut,
            creditReceivable = creditIn
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CashSummary()
    )

    private val _orderDraft = MutableStateFlow(OrderDraftState())
    val orderDraft: StateFlow<OrderDraftState> = _orderDraft.asStateFlow()

    private val _quoteDraft = MutableStateFlow(QuoteDraftState())
    val quoteDraft: StateFlow<QuoteDraftState> = _quoteDraft.asStateFlow()

    private val _remissionDraft = MutableStateFlow(RemissionDraftState())
    val remissionDraft: StateFlow<RemissionDraftState> = _remissionDraft.asStateFlow()

    val currentEffectiveQuoteFolio: StateFlow<String> = combine(
        _quoteDraft,
        settings
    ) { draft, prefs ->
        draft.editingFolio ?: prefs.currentQuoteFolio
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "COT-001")

    val currentEffectiveRemissionFolio: StateFlow<String> = combine(
        _remissionDraft,
        settings
    ) { draft, prefs ->
        draft.activeFolio ?: prefs.currentRemissionFolio
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "REM-001")

    private fun toast(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    fun navigateTo(screen: WorkshopScreen) {
        _currentScreen.value = screen
    }

    // --- SETTINGS ---
    fun updateWorkshopName(name: String) {
        viewModelScope.launch {
            repository.saveWorkshopName(name)
            toast("Nombre del taller actualizado.")
        }
    }

    fun updateGeminiApiKey(key: String) {
        viewModelScope.launch {
            repository.saveGeminiApiKey(key)
            val msg = if (key.isBlank()) {
                "API Key eliminada. Se usará Tabulador Blindado local."
            } else {
                "API Key de Gemini guardada localmente."
            }
            toast(msg)
        }
    }

    fun resetSystemToZero() {
        viewModelScope.launch {
            repository.resetAllDataKeepingIdentity()
            _orderDraft.value = OrderDraftState()
            _quoteDraft.value = QuoteDraftState()
            _remissionDraft.value = RemissionDraftState()
            toast("Sistema reiniciado en ceros (folios en 1). Taller y API Key conservados.")
        }
    }

    // --- MODULE A: SERVICE ORDERS ---
    fun updateOrderDraft(transform: (OrderDraftState) -> OrderDraftState) {
        _orderDraft.update(transform)
    }

    fun resetOrderDraft() {
        _orderDraft.value = OrderDraftState()
    }

    fun saveNewOrder() {
        val draft = _orderDraft.value
        if (draft.customerName.isBlank()) {
            toast("El nombre del cliente es obligatorio.")
            _orderDraft.update { it.copy(step = 0) }
            return
        }
        if (draft.brand.isBlank() || draft.plates.isBlank()) {
            toast("Marca y placas son obligatorias.")
            _orderDraft.update { it.copy(step = 1) }
            return
        }

        val folio = settings.value.currentOrderFolio
        val entity = ServiceOrderEntity(
            folio = folio,
            entryDate = draft.entryDate.ifBlank { todayIsoDate() },
            customerName = draft.customerName.trim(),
            phone = draft.phone.trim(),
            company = draft.company.trim(),
            brand = draft.brand.trim(),
            model = draft.model.trim(),
            year = draft.year.trim(),
            plates = draft.plates.trim().uppercase(),
            color = draft.color.trim(),
            mileage = draft.mileage.trim(),
            vin = draft.vin.trim().uppercase(),
            reportedIssue = draft.reportedIssue.trim(),
            mechanic = draft.mechanic.trim(),
            status = draft.status.label,
            quickServicesCsv = draft.quickServices.joinToString(", ")
        )

        viewModelScope.launch {
            repository.createOrderAndSyncCustomer(entity)
            _orderDraft.value = OrderDraftState()
            toast("Orden $folio guardada y cliente sincronizado.")
        }
    }

    fun updateOrderStatus(orderId: Long, newStatus: OrderStatus) {
        viewModelScope.launch {
            repository.updateOrderStatus(orderId, newStatus.label)
        }
    }

    fun updateOrder(order: ServiceOrderEntity) {
        viewModelScope.launch {
            repository.updateOrderAndSyncCustomer(order)
            toast("Orden ${order.folio} actualizada.")
        }
    }

    fun deleteOrderOnly(order: ServiceOrderEntity) {
        viewModelScope.launch {
            repository.deleteOrderOnly(order.id)
            toast("Orden ${order.folio} retirada de taller (cliente conservado).")
        }
    }

    fun sendOrderToQuoter(order: ServiceOrderEntity) {
        val vehicle = listOf(order.brand, order.model, order.year)
            .filter { it.isNotBlank() }
            .joinToString(" ")
        val faultParts = listOf(order.reportedIssue, order.quickServicesCsv)
            .filter { it.isNotBlank() }
            .joinToString(" | ")
        _quoteDraft.value = QuoteDraftState(
            editingFolio = null,
            customerName = order.customerName,
            phone = order.phone,
            vehicleSummary = vehicle,
            plates = order.plates,
            faultDescription = faultParts,
            priceTier = PriceTier.SEGURO
        )
        _currentScreen.value = WorkshopScreen.QUOTER
        toast("Datos de ${order.folio} enviados al Cotizador IA.")
    }

    fun sendOrderToPos(order: ServiceOrderEntity) {
        if (_remissionDraft.value.paid) {
            // Do not overwrite an already-paid locked view without advancing folio cleanly
            viewModelScope.launch {
                repository.advanceRemissionFolio()
                populatePosFromOrder(order)
            }
        } else {
            populatePosFromOrder(order)
        }
    }

    private fun populatePosFromOrder(order: ServiceOrderEntity) {
        val vehicle = listOf(order.brand, order.model, order.year)
            .filter { it.isNotBlank() }
            .joinToString(" ")
        val defaultItems = if (order.quickServicesCsv.isNotBlank()) {
            order.quickServicesCsv.split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .map { service ->
                    LineItem(
                        description = service,
                        type = ItemType.MANO_DE_OBRA,
                        quantity = 1.0,
                        unitPrice = 0.0
                    )
                }
        } else {
            emptyList()
        }
        _remissionDraft.value = RemissionDraftState(
            activeFolio = null,
            linkedOrderId = order.id,
            customerName = order.customerName,
            phone = order.phone,
            vehicleSummary = vehicle,
            plates = order.plates,
            items = defaultItems,
            paid = false,
            isReprintMode = false
        )
        _currentScreen.value = WorkshopScreen.POS
        toast("Orden ${order.folio} vinculada a Remisión.")
    }

    // --- MODULE C: CUSTOMERS ---
    fun updateCustomer(customer: CustomerVehicleEntity) {
        viewModelScope.launch {
            repository.updateCustomer(customer)
            toast("Registro de ${customer.plates} actualizado.")
        }
    }

    fun deleteCustomer(customer: CustomerVehicleEntity) {
        viewModelScope.launch {
            repository.deleteCustomer(customer)
            toast("Registro de ${customer.plates} eliminado.")
        }
    }

    fun startQuickOrderFromCustomer(customer: CustomerVehicleEntity) {
        _orderDraft.value = OrderDraftState(
            step = 2,
            entryDate = todayIsoDate(),
            phone = customer.phone,
            customerName = customer.customerName,
            company = customer.company,
            brand = customer.brand,
            model = customer.model,
            year = customer.year,
            plates = customer.plates,
            color = customer.color,
            mileage = customer.lastMileage,
            vin = customer.vin,
            status = OrderStatus.EN_FILA
        )
        _currentScreen.value = WorkshopScreen.ORDERS
        toast("Datos de ${customer.plates} precargados. Completa el servicio.")
    }

    // --- MODULE B: AI QUOTER ---
    fun updateQuoteDraft(transform: (QuoteDraftState) -> QuoteDraftState) {
        _quoteDraft.update(transform)
    }

    fun addQuoteItem(item: LineItem) {
        _quoteDraft.update { it.copy(items = it.items + item) }
    }

    fun updateQuoteItem(updated: LineItem) {
        _quoteDraft.update { draft ->
            draft.copy(items = draft.items.map { if (it.id == updated.id) updated else it })
        }
    }

    fun removeQuoteItem(itemId: String) {
        _quoteDraft.update { draft ->
            draft.copy(items = draft.items.filterNot { it.id == itemId })
        }
    }

    fun runAiQuoteEstimate() {
        val draft = _quoteDraft.value
        if (draft.faultDescription.isBlank()) {
            toast("Describe o dicta la falla o servicio primero.")
            return
        }
        viewModelScope.launch {
            _quoteDraft.update { it.copy(isGenerating = true, statusNotice = null) }
            val result = quoteService.estimateQuote(
                apiKey = settings.value.geminiApiKey,
                vehicleSummary = draft.vehicleSummary,
                faultDescription = draft.faultDescription,
                priceTier = draft.priceTier
            )
            _quoteDraft.update {
                it.copy(
                    items = result.items,
                    sourceLabel = result.sourceLabel,
                    isGenerating = false,
                    statusNotice = result.notice
                )
            }
        }
    }

    fun saveCurrentQuote() {
        val draft = _quoteDraft.value
        if (draft.items.isEmpty()) {
            toast("Agrega al menos una partida antes de guardar.")
            return
        }
        val isNewFolio = draft.editingFolio == null
        val folio = draft.editingFolio ?: settings.value.currentQuoteFolio
        val breakdown = calculateBreakdown(draft.items, draft.includeIva)
        val entity = QuoteEntity(
            folio = folio,
            customerName = draft.customerName.trim(),
            phone = draft.phone.trim(),
            vehicleSummary = draft.vehicleSummary.trim(),
            plates = draft.plates.trim().uppercase(),
            faultDescription = draft.faultDescription.trim(),
            priceTier = draft.priceTier.name,
            source = draft.sourceLabel,
            includeIva = draft.includeIva,
            itemsJson = LineItemJsonCodec.encode(draft.items),
            subtotal = breakdown.subtotalBeforeDiscount,
            discountTotal = breakdown.discountTotal,
            ivaTotal = breakdown.ivaTotal,
            total = breakdown.grandTotal
        )
        viewModelScope.launch {
            repository.saveQuote(entity, isNewFolio)
            _quoteDraft.update { it.copy(editingFolio = folio) }
            toast("Cotización $folio guardada.")
        }
    }

    fun newBlankQuote() {
        _quoteDraft.value = QuoteDraftState()
    }

    fun loadQuoteIntoEditor(quote: QuoteEntity) {
        _quoteDraft.value = QuoteDraftState(
            editingFolio = quote.folio,
            customerName = quote.customerName,
            phone = quote.phone,
            vehicleSummary = quote.vehicleSummary,
            plates = quote.plates,
            faultDescription = quote.faultDescription,
            priceTier = PriceTier.fromName(quote.priceTier),
            includeIva = quote.includeIva,
            sourceLabel = quote.source,
            items = LineItemJsonCodec.decode(quote.itemsJson),
            statusNotice = "Cotización ${quote.folio} cargada para edición."
        )
        toast("Editando ${quote.folio}.")
    }

    fun deleteQuote(quote: QuoteEntity) {
        viewModelScope.launch {
            repository.deleteQuote(quote.id)
            if (_quoteDraft.value.editingFolio == quote.folio) {
                _quoteDraft.value = QuoteDraftState()
            }
            toast("Cotización ${quote.folio} eliminada.")
        }
    }

    fun sendQuoteToPos() {
        val draft = _quoteDraft.value
        if (draft.items.isEmpty()) {
            toast("Agrega partidas antes de pasar a cobro.")
            return
        }
        val apply = {
            _remissionDraft.value = RemissionDraftState(
                activeFolio = null,
                linkedOrderId = null,
                customerName = draft.customerName,
                phone = draft.phone,
                vehicleSummary = draft.vehicleSummary,
                plates = draft.plates,
                items = draft.items,
                includeIva = draft.includeIva,
                paid = false,
                isReprintMode = false
            )
            _currentScreen.value = WorkshopScreen.POS
            toast("Cotización transferida a Remisión y Cobro.")
        }
        if (_remissionDraft.value.paid) {
            viewModelScope.launch {
                if (!_remissionDraft.value.isReprintMode) {
                    repository.advanceRemissionFolio()
                }
                apply()
            }
        } else {
            apply()
        }
    }

    // --- MODULE D: POS & REMISSION ---
    fun updateRemissionDraft(transform: (RemissionDraftState) -> RemissionDraftState) {
        if (_remissionDraft.value.paid) return
        _remissionDraft.update(transform)
    }

    fun addRemissionItem(item: LineItem) {
        if (_remissionDraft.value.paid) return
        _remissionDraft.update { it.copy(items = it.items + item) }
    }

    fun updateRemissionItem(updated: LineItem) {
        if (_remissionDraft.value.paid) return
        _remissionDraft.update { draft ->
            draft.copy(items = draft.items.map { if (it.id == updated.id) updated else it })
        }
    }

    fun removeRemissionItem(itemId: String) {
        if (_remissionDraft.value.paid) return
        _remissionDraft.update { draft ->
            draft.copy(items = draft.items.filterNot { it.id == itemId })
        }
    }

    fun collectAndRegisterRemission() {
        val draft = _remissionDraft.value
        if (draft.paid) {
            toast("Folio ya cobrado y bloqueado contra doble cobro.")
            return
        }
        if (draft.items.isEmpty()) {
            toast("Agrega al menos una partida para cobrar.")
            return
        }
        val breakdown = calculateBreakdown(draft.items, draft.includeIva)
        if (breakdown.grandTotal <= 0.0) {
            toast("El total debe ser mayor a $0.00.")
            return
        }
        val folio = draft.activeFolio ?: settings.value.currentRemissionFolio
        val received = if (draft.paymentMethod == PaymentMethod.EFECTIVO) {
            draft.cashReceivedText.toDoubleOrNull() ?: breakdown.grandTotal
        } else {
            breakdown.grandTotal
        }
        val change = if (draft.paymentMethod == PaymentMethod.EFECTIVO) {
            (received - breakdown.grandTotal).coerceAtLeast(0.0)
        } else {
            0.0
        }

        val now = System.currentTimeMillis()
        val entity = RemissionEntity(
            folio = folio,
            linkedOrderId = draft.linkedOrderId,
            customerName = draft.customerName.trim().ifBlank { "Cliente Mostrador" },
            phone = draft.phone.trim(),
            vehicleSummary = draft.vehicleSummary.trim(),
            plates = draft.plates.trim().uppercase(),
            itemsJson = LineItemJsonCodec.encode(draft.items),
            includeIva = draft.includeIva,
            subtotal = breakdown.subtotalBeforeDiscount,
            discountTotal = breakdown.discountTotal,
            ivaTotal = breakdown.ivaTotal,
            total = breakdown.grandTotal,
            paymentMethod = draft.paymentMethod.label,
            cashReceived = received,
            changeGiven = change,
            paid = true,
            createdAt = now
        )

        viewModelScope.launch {
            val result = repository.registerPaidRemission(entity)
            result.onSuccess {
                _remissionDraft.update {
                    it.copy(
                        activeFolio = folio,
                        paid = true,
                        paidAtMillis = now,
                        cashReceivedText = received.toString(),
                        isReprintMode = false
                    )
                }
                val orderNote = if (draft.linkedOrderId != null) " Orden retirada de taller." else ""
                toast("Remisión $folio cobrada (${draft.paymentMethod.label}).$orderNote")
            }.onFailure { err ->
                toast(err.message ?: "No se pudo registrar el cobro.")
            }
        }
    }

    fun startNewRemission() {
        val current = _remissionDraft.value
        viewModelScope.launch {
            // Only increment folio when leaving a freshly paid remission (not reprint mode)
            if (current.paid && !current.isReprintMode) {
                repository.advanceRemissionFolio()
            }
            _remissionDraft.value = RemissionDraftState()
            toast("Nueva remisión lista.")
        }
    }

    // --- MODULE E: PAID HISTORY ---
    fun openRemissionForReprint(remission: RemissionEntity) {
        val current = _remissionDraft.value
        viewModelScope.launch {
            if (current.paid && !current.isReprintMode) {
                repository.advanceRemissionFolio()
            }
            _remissionDraft.value = RemissionDraftState(
                activeFolio = remission.folio,
                linkedOrderId = null,
                customerName = remission.customerName,
                phone = remission.phone,
                vehicleSummary = remission.vehicleSummary,
                plates = remission.plates,
                items = LineItemJsonCodec.decode(remission.itemsJson),
                includeIva = remission.includeIva,
                paymentMethod = PaymentMethod.fromLabel(remission.paymentMethod),
                cashReceivedText = if (remission.cashReceived > 0) remission.cashReceived.toString() else "",
                paid = true,
                paidAtMillis = remission.createdAt,
                isReprintMode = true
            )
            _currentScreen.value = WorkshopScreen.POS
            toast("Vista de reimpresión bloqueada: ${remission.folio}")
        }
    }

    fun deletePaidRemission(remission: RemissionEntity) {
        viewModelScope.launch {
            repository.deletePaidRemissionAndRevertCash(remission.id)
            if (_remissionDraft.value.activeFolio == remission.folio) {
                _remissionDraft.value = RemissionDraftState()
            }
            toast("Remisión ${remission.folio} borrada e ingreso revertido en Cierre de Caja.")
        }
    }

    // --- MODULE F: CASH CLOSE ---
    fun addWorkshopExpense(description: String, method: PaymentMethod, amount: Double) {
        if (description.isBlank() || amount <= 0.0) {
            toast("Ingresa concepto y monto válido.")
            return
        }
        viewModelScope.launch {
            repository.addExpense(description, method, amount)
            toast("Gasto registrado en ${method.label}.")
        }
    }

    fun deleteExpenseMovement(movement: CashMovementEntity) {
        if (movement.linkedRemissionId != null) {
            toast("Este ingreso proviene de una remisión. Bórralo desde Remisiones Cobradas.")
            return
        }
        viewModelScope.launch {
            repository.deleteCashMovement(movement.id)
            toast("Movimiento de gasto eliminado.")
        }
    }
}
