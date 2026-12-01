package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FreelanceFlowDao {

    @Query("SELECT * FROM pockets ORDER BY sortOrder ASC")
    fun observePockets(): Flow<List<PocketEntity>>

    @Query("SELECT * FROM pockets ORDER BY sortOrder ASC")
    suspend fun getPocketsSnapshot(): List<PocketEntity>

    @Query("SELECT COUNT(*) FROM pockets")
    suspend fun countPockets(): Int

    @Query("SELECT * FROM pockets WHERE id = :id LIMIT 1")
    suspend fun getPocketById(id: String): PocketEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPockets(pockets: List<PocketEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPocket(pocket: PocketEntity)

    @Update
    suspend fun updatePocket(pocket: PocketEntity)

    @Update
    suspend fun updatePockets(pockets: List<PocketEntity>)

    @Query("UPDATE pockets SET balance = balance + :delta WHERE id = :pocketId")
    suspend fun adjustPocketBalance(pocketId: String, delta: Long)

    @Query("DELETE FROM pockets WHERE id = :pocketId AND isDefault = 0")
    suspend fun deleteCustomPocket(pocketId: String)

    @Query("DELETE FROM pockets")
    suspend fun deleteAllPockets()

    @Query("SELECT * FROM transactions ORDER BY dateMillis DESC")
    fun observeTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY dateMillis DESC")
    suspend fun getTransactionsSnapshot(): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<TransactionEntity>)

    @Query("DELETE FROM transactions WHERE id = :transactionId")
    suspend fun deleteTransactionById(transactionId: String)

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()

    @Transaction
    suspend fun recordIncomeAndAllocate(
        transaction: TransactionEntity,
        allocations: List<AllocationRecord>
    ) {
        insertTransaction(transaction)
        allocations.forEach { alloc ->
            if (alloc.amount != 0L) {
                adjustPocketBalance(alloc.pocketId, alloc.amount)
            }
        }
    }

    @Transaction
    suspend fun recordExpenseAndDeduct(
        transaction: TransactionEntity,
        pocketId: String,
        amount: Long
    ) {
        insertTransaction(transaction)
        adjustPocketBalance(pocketId, -amount)
    }

    @Transaction
    suspend fun recordTransferBetweenPockets(
        transaction: TransactionEntity,
        fromPocketId: String,
        toPocketId: String,
        amount: Long
    ) {
        insertTransaction(transaction)
        adjustPocketBalance(fromPocketId, -amount)
        adjustPocketBalance(toPocketId, amount)
    }

    @Transaction
    suspend fun replaceAllData(
        pockets: List<PocketEntity>,
        transactions: List<TransactionEntity>
    ) {
        deleteAllTransactions()
        deleteAllPockets()
        insertPockets(pockets)
        insertTransactions(transactions)
    }
}
