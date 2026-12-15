package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LoanAgreementDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(loan: LoanAgreementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(loans: List<LoanAgreementEntity>)

    @Update
    suspend fun update(loan: LoanAgreementEntity)

    @Query("SELECT * FROM loan_agreements")
    fun getAllLoans(): Flow<List<LoanAgreementEntity>>

    @Query("SELECT * FROM loan_agreements WHERE status = 'ACTIVE'")
    suspend fun getActiveLoans(): List<LoanAgreementEntity>

    @Query("SELECT * FROM loan_agreements WHERE id = :id LIMIT 1")
    suspend fun getLoanById(id: String): LoanAgreementEntity?

    @Query("SELECT * FROM loan_agreements WHERE playerId = :playerId AND status = 'ACTIVE' LIMIT 1")
    suspend fun getActiveLoanForPlayer(playerId: String): LoanAgreementEntity?

    @Query("SELECT * FROM loan_agreements WHERE parentClubId = :clubId OR borrowingClubId = :clubId")
    suspend fun getLoansForClub(clubId: String): List<LoanAgreementEntity>

    @Query("DELETE FROM loan_agreements WHERE id = :id")
    suspend fun deleteById(id: String)
}
