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

    // --- POCKETS SQL ---
    @Query("SELECT * FROM pockets ORDER BY sort_order ASC")
    fun observePockets(): Flow<List<PocketEntity>>

    @Query("SELECT * FROM pockets ORDER BY sort_order ASC")
    suspend fun getPocketsSnapshot(): List<PocketEntity>

    @Query("SELECT COUNT(*) FROM pockets")
    suspend fun countPockets(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPockets(pockets: List<PocketEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPocket(pocket: PocketEntity)

    @Update
    suspend fun updatePockets(pockets: List<PocketEntity>)

    @Update
    suspend fun updatePocket(pocket: PocketEntity)

    @Query("UPDATE pockets SET balance = balance + :delta WHERE id = :pocketId")
    suspend fun adjustPocketBalance(pocketId: String, delta: Long)

    @Query("DELETE FROM pockets WHERE id = :pocketId AND is_default = 0")
    suspend fun deleteCustomPocket(pocketId: String)

    @Query("DELETE FROM pockets WHERE id = :pocketId AND type = 'FIXED_BILL'")
    suspend fun deleteFixedBillPocket(pocketId: String)

    @Query("DELETE FROM pockets")
    suspend fun deleteAllPockets()

    // --- TRANSACTIONS & RELATIONAL ALLOCATIONS SQL ---
    @Transaction
    @Query("SELECT * FROM transactions ORDER BY date_millis DESC")
    fun observeTransactionsWithAllocations(): Flow<List<TransactionWithAllocations>>

    @Transaction
    @Query("SELECT * FROM transactions ORDER BY date_millis DESC")
    suspend fun getTransactionsWithAllocationsSnapshot(): List<TransactionWithAllocations>

    @Transaction
    @Query("SELECT * FROM transactions WHERE id = :transactionId LIMIT 1")
    suspend fun getTransactionWithAllocationsById(transactionId: String): TransactionWithAllocations?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<TransactionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllocations(allocations: List<TransactionAllocationEntity>)

    @Query("DELETE FROM transactions WHERE id = :transactionId")
    suspend fun deleteTransactionById(transactionId: String)

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()

    @Query("DELETE FROM transaction_allocations")
    suspend fun deleteAllAllocations()

    @Query("SELECT COUNT(*) FROM transaction_allocations")
    fun observeAllocationCount(): Flow<Int>

    // --- APP SETTINGS SQL ---
    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettingsSnapshot(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: AppSettingsEntity)

    // --- BANK ACCOUNTS WALLET SQL ---
    @Query("SELECT * FROM bank_accounts ORDER BY sort_order ASC")
    fun observeBankAccounts(): Flow<List<BankAccountEntity>>

    @Query("SELECT * FROM bank_accounts ORDER BY sort_order ASC")
    suspend fun getBankAccountsSnapshot(): List<BankAccountEntity>

    @Query("SELECT COUNT(*) FROM bank_accounts")
    suspend fun countBankAccounts(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBankAccounts(banks: List<BankAccountEntity>)

    @Update
    suspend fun updateBankAccount(bank: BankAccountEntity)

    @Query("DELETE FROM bank_accounts")
    suspend fun deleteAllBankAccounts()

    // --- CUSTOM POCKET-TO-BANK ALLOCATION RULES SQL ---
    @Query("SELECT * FROM pocket_bank_rules")
    fun observePocketBankRules(): Flow<List<PocketBankRuleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPocketBankRule(rule: PocketBankRuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPocketBankRules(rules: List<PocketBankRuleEntity>)

    @Query("DELETE FROM pocket_bank_rules WHERE pocket_id = :pocketId")
    suspend fun deletePocketBankRule(pocketId: String)

    @Query("DELETE FROM pocket_bank_rules")
    suspend fun deleteAllPocketBankRules()

    @Transaction
    suspend fun replaceAllPocketBankRules(rules: List<PocketBankRuleEntity>) {
        deleteAllPocketBankRules()
        if (rules.isNotEmpty()) {
            insertPocketBankRules(rules)
        }
    }

    // --- ATOMIC SQL TRANSACTIONS ---
    @Transaction
    suspend fun recordIncomeAndAllocate(
        transaction: TransactionEntity,
        allocations: List<TransactionAllocationEntity>
    ) {
        insertTransaction(transaction)
        if (allocations.isNotEmpty()) {
            insertAllocations(allocations)
        }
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
    suspend fun deleteTransactionAndRollbackBalances(transactionId: String) {
        val existing = getTransactionWithAllocationsById(transactionId) ?: return
        val tx = existing.transaction
        when (tx.transactionType()) {
            TransactionType.INCOME -> {
                existing.allocations.forEach { alloc ->
                    if (alloc.amount != 0L) {
                        adjustPocketBalance(alloc.pocketId, -alloc.amount)
                    }
                }
            }
            TransactionType.EXPENSE -> {
                tx.pocketId?.let { adjustPocketBalance(it, tx.amount) }
            }
            TransactionType.TRANSFER -> {
                tx.pocketId?.let { adjustPocketBalance(it, tx.amount) }
                tx.targetPocketId?.let { adjustPocketBalance(it, -tx.amount) }
            }
        }
        // Foreign key ON DELETE CASCADE automatically removes child transaction_allocations rows
        deleteTransactionById(transactionId)
    }

    @Transaction
    suspend fun replaceAllData(
        pockets: List<PocketEntity>,
        transactions: List<TransactionEntity>,
        allocations: List<TransactionAllocationEntity>
    ) {
        deleteAllAllocations()
        deleteAllTransactions()
        deleteAllPockets()
        insertPockets(pockets)
        if (transactions.isNotEmpty()) {
            insertTransactions(transactions)
        }
        if (allocations.isNotEmpty()) {
            insertAllocations(allocations)
        }
    }
}
