package com.example.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow

class WorkshopRepository(
    private val db: AppDatabase,
    private val settingsStore: SettingsStore
) {
    val customers: Flow<List<CustomerVehicleEntity>> = db.customerVehicleDao().getAll()
    val orders: Flow<List<ServiceOrderEntity>> = db.serviceOrderDao().getAll()
    val quotes: Flow<List<QuoteEntity>> = db.quoteDao().getAll()
    val remissions: Flow<List<RemissionEntity>> = db.remissionDao().getAll()
    val cashMovements: Flow<List<CashMovementEntity>> = db.cashMovementDao().getAll()
    val settings: Flow<WorkshopSettings> = settingsStore.settings

    suspend fun saveWorkshopName(name: String) = settingsStore.setWorkshopName(name)
    suspend fun saveGeminiApiKey(key: String) = settingsStore.setGeminiApiKey(key)

    suspend fun createOrderAndSyncCustomer(order: ServiceOrderEntity): Long {
        val cleanPlates = order.plates.trim().uppercase()
        val cleanOrder = order.copy(plates = cleanPlates)
        val orderId = db.withTransaction {
            val insertedId = db.serviceOrderDao().insert(cleanOrder)
            val existing = db.customerVehicleDao().findByPlates(cleanPlates)
            if (existing != null) {
                db.customerVehicleDao().update(
                    existing.copy(
                        customerName = cleanOrder.customerName.ifBlank { existing.customerName },
                        phone = cleanOrder.phone.ifBlank { existing.phone },
                        company = cleanOrder.company.ifBlank { existing.company },
                        brand = cleanOrder.brand.ifBlank { existing.brand },
                        model = cleanOrder.model.ifBlank { existing.model },
                        year = cleanOrder.year.ifBlank { existing.year },
                        color = cleanOrder.color.ifBlank { existing.color },
                        lastMileage = cleanOrder.mileage.ifBlank { existing.lastMileage },
                        vin = cleanOrder.vin.ifBlank { existing.vin },
                        lastVisitDate = cleanOrder.entryDate,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            } else {
                db.customerVehicleDao().insert(
                    CustomerVehicleEntity(
                        customerName = cleanOrder.customerName,
                        phone = cleanOrder.phone,
                        company = cleanOrder.company,
                        brand = cleanOrder.brand,
                        model = cleanOrder.model,
                        year = cleanOrder.year,
                        plates = cleanPlates,
                        color = cleanOrder.color,
                        lastMileage = cleanOrder.mileage,
                        vin = cleanOrder.vin,
                        lastVisitDate = cleanOrder.entryDate,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
            insertedId
        }
        settingsStore.incrementOrderNumber()
        return orderId
    }

    suspend fun updateOrderAndSyncCustomer(order: ServiceOrderEntity) {
        val cleanPlates = order.plates.trim().uppercase()
        val cleanOrder = order.copy(plates = cleanPlates)
        db.withTransaction {
            db.serviceOrderDao().update(cleanOrder)
            val existing = db.customerVehicleDao().findByPlates(cleanPlates)
            if (existing != null) {
                db.customerVehicleDao().update(
                    existing.copy(
                        customerName = cleanOrder.customerName.ifBlank { existing.customerName },
                        phone = cleanOrder.phone.ifBlank { existing.phone },
                        company = cleanOrder.company.ifBlank { existing.company },
                        brand = cleanOrder.brand.ifBlank { existing.brand },
                        model = cleanOrder.model.ifBlank { existing.model },
                        year = cleanOrder.year.ifBlank { existing.year },
                        color = cleanOrder.color.ifBlank { existing.color },
                        lastMileage = cleanOrder.mileage.ifBlank { existing.lastMileage },
                        vin = cleanOrder.vin.ifBlank { existing.vin },
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    suspend fun updateOrderStatus(orderId: Long, status: String) {
        db.serviceOrderDao().updateStatus(orderId, status)
    }

    suspend fun deleteOrderOnly(orderId: Long) {
        db.serviceOrderDao().deleteById(orderId)
    }

    suspend fun updateCustomer(customer: CustomerVehicleEntity) {
        db.customerVehicleDao().update(
            customer.copy(
                plates = customer.plates.trim().uppercase(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteCustomer(customer: CustomerVehicleEntity) {
        db.customerVehicleDao().delete(customer)
    }

    suspend fun saveQuote(quote: QuoteEntity, isNewFolio: Boolean): Long {
        val id = db.withTransaction {
            val existing = db.quoteDao().findByFolio(quote.folio)
            if (existing != null) {
                val updated = quote.copy(id = existing.id)
                db.quoteDao().update(updated)
                existing.id
            } else {
                db.quoteDao().insert(quote)
            }
        }
        if (isNewFolio) {
            settingsStore.incrementQuoteNumber()
        }
        return id
    }

    suspend fun deleteQuote(id: Long) {
        db.quoteDao().deleteById(id)
    }

    /**
     * Strictly prevents double billing on the same folio.
     * Also removes the linked active service order and records the cash movement atomically.
     */
    suspend fun registerPaidRemission(remission: RemissionEntity): Result<RemissionEntity> {
        return db.withTransaction {
            val existing = db.remissionDao().findByFolio(remission.folio)
            if (existing != null && existing.paid) {
                return@withTransaction Result.failure(
                    IllegalStateException("El folio ${remission.folio} ya fue cobrado.")
                )
            }
            val savedEntity = remission.copy(paid = true)
            val insertedId = db.remissionDao().insert(savedEntity)

            val vehiclePart = remission.vehicleSummary.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
            val concept = "Remisión ${remission.folio} - ${remission.customerName.ifBlank { "Cliente Mostrador" }}$vehiclePart"
            db.cashMovementDao().insert(
                CashMovementEntity(
                    timestamp = savedEntity.createdAt,
                    type = "INGRESO",
                    concept = concept,
                    folioRef = savedEntity.folio,
                    linkedRemissionId = insertedId,
                    paymentMethod = savedEntity.paymentMethod,
                    amount = savedEntity.total
                )
            )

            if (remission.linkedOrderId != null) {
                db.serviceOrderDao().deleteById(remission.linkedOrderId)
            }

            Result.success(savedEntity.copy(id = insertedId))
        }
    }

    suspend fun advanceRemissionFolio() {
        settingsStore.incrementRemissionNumber()
    }

    /**
     * Deletes a paid remission AND automatically reverts/removes its linked cash movement.
     */
    suspend fun deletePaidRemissionAndRevertCash(remissionId: Long) {
        db.withTransaction {
            db.cashMovementDao().deleteByRemissionId(remissionId)
            db.remissionDao().deleteById(remissionId)
        }
    }

    suspend fun addExpense(description: String, method: PaymentMethod, amount: Double) {
        db.cashMovementDao().insert(
            CashMovementEntity(
                timestamp = System.currentTimeMillis(),
                type = "GASTO",
                concept = description.trim(),
                folioRef = null,
                linkedRemissionId = null,
                paymentMethod = method.label,
                amount = amount
            )
        )
    }

    suspend fun deleteCashMovement(id: Long) {
        db.cashMovementDao().deleteById(id)
    }

    suspend fun resetAllDataKeepingIdentity() {
        db.withTransaction {
            db.serviceOrderDao().deleteAll()
            db.customerVehicleDao().deleteAll()
            db.quoteDao().deleteAll()
            db.remissionDao().deleteAll()
            db.cashMovementDao().deleteAll()
        }
        settingsStore.resetCountersKeepingIdentity()
    }
}
