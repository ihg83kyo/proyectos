package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomerVehicleDao {
    @Query("SELECT * FROM customers_vehicles ORDER BY updatedAt DESC")
    fun getAll(): Flow<List<CustomerVehicleEntity>>

    @Query("SELECT * FROM customers_vehicles WHERE UPPER(plates) = UPPER(:plates) LIMIT 1")
    suspend fun findByPlates(plates: String): CustomerVehicleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CustomerVehicleEntity): Long

    @Update
    suspend fun update(entity: CustomerVehicleEntity)

    @Delete
    suspend fun delete(entity: CustomerVehicleEntity)

    @Query("DELETE FROM customers_vehicles")
    suspend fun deleteAll()
}

@Dao
interface ServiceOrderDao {
    @Query("SELECT * FROM service_orders ORDER BY createdAt DESC")
    fun getAll(): Flow<List<ServiceOrderEntity>>

    @Query("SELECT * FROM service_orders WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ServiceOrderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(order: ServiceOrderEntity): Long

    @Update
    suspend fun update(order: ServiceOrderEntity)

    @Query("UPDATE service_orders SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)

    @Query("DELETE FROM service_orders WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM service_orders")
    suspend fun deleteAll()
}

@Dao
interface QuoteDao {
    @Query("SELECT * FROM quotes ORDER BY createdAt DESC")
    fun getAll(): Flow<List<QuoteEntity>>

    @Query("SELECT * FROM quotes WHERE folio = :folio LIMIT 1")
    suspend fun findByFolio(folio: String): QuoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(quote: QuoteEntity): Long

    @Update
    suspend fun update(quote: QuoteEntity)

    @Query("DELETE FROM quotes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM quotes")
    suspend fun deleteAll()
}

@Dao
interface RemissionDao {
    @Query("SELECT * FROM remissions ORDER BY createdAt DESC")
    fun getAll(): Flow<List<RemissionEntity>>

    @Query("SELECT * FROM remissions WHERE folio = :folio LIMIT 1")
    suspend fun findByFolio(folio: String): RemissionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(remission: RemissionEntity): Long

    @Query("DELETE FROM remissions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM remissions")
    suspend fun deleteAll()
}

@Dao
interface CashMovementDao {
    @Query("SELECT * FROM cash_movements ORDER BY timestamp DESC")
    fun getAll(): Flow<List<CashMovementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(movement: CashMovementEntity): Long

    @Query("DELETE FROM cash_movements WHERE linkedRemissionId = :remissionId")
    suspend fun deleteByRemissionId(remissionId: Long)

    @Query("DELETE FROM cash_movements WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM cash_movements")
    suspend fun deleteAll()
}
