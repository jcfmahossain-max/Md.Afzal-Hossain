package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.model.CollectionDateEntity
import com.example.data.model.CollectionEntryEntity
import com.example.data.model.ReportMetaEntity
import com.example.data.model.WorkerEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LedgerDao {
    @Query("SELECT * FROM report_meta WHERE id = 1")
    fun observeMeta(): Flow<ReportMetaEntity?>

    @Query("SELECT * FROM report_meta WHERE id = 1")
    suspend fun getMetaOnce(): ReportMetaEntity?

    @Query("SELECT * FROM collection_dates ORDER BY dateIso ASC")
    fun observeDates(): Flow<List<CollectionDateEntity>>

    @Query("SELECT * FROM workers ORDER BY sortOrder ASC, id ASC")
    fun observeWorkers(): Flow<List<WorkerEntity>>

    @Query("SELECT * FROM collection_entries")
    fun observeEntries(): Flow<List<CollectionEntryEntity>>

    @Query("SELECT COUNT(*) FROM workers")
    suspend fun getWorkerCount(): Int

    @Query("SELECT COUNT(*) FROM collection_dates")
    suspend fun getDateCount(): Int

    @Query("SELECT MAX(sortOrder) FROM workers")
    suspend fun getMaxSortOrder(): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeta(meta: ReportMetaEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDate(date: CollectionDateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDates(dates: List<CollectionDateEntity>)

    @Query("DELETE FROM collection_dates WHERE dateIso = :dateIso")
    suspend fun deleteDate(dateIso: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorker(worker: WorkerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkers(workers: List<WorkerEntity>)

    @Query("UPDATE workers SET name = :name WHERE id = :id")
    suspend fun updateWorkerName(id: Int, name: String)

    @Query("UPDATE workers SET openingAmount = :opening WHERE id = :id")
    suspend fun updateWorkerOpening(id: Int, opening: Double)

    @Query("UPDATE workers SET name = :name, openingAmount = :opening WHERE id = :id")
    suspend fun updateWorkerDetails(id: Int, name: String, opening: Double)

    @Query("DELETE FROM workers WHERE id = :id")
    suspend fun deleteWorkerById(id: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: CollectionEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(entries: List<CollectionEntryEntity>)

    @Query("DELETE FROM collection_entries WHERE workerId = :workerId AND dateIso = :dateIso")
    suspend fun deleteEntry(workerId: Int, dateIso: String)

    @Query("DELETE FROM collection_entries")
    suspend fun clearEntries()

    @Query("DELETE FROM workers")
    suspend fun clearWorkers()

    @Query("DELETE FROM collection_dates")
    suspend fun clearDates()

    @Query("DELETE FROM report_meta")
    suspend fun clearMeta()

    @Transaction
    suspend fun replaceAll(
        meta: ReportMetaEntity,
        dates: List<CollectionDateEntity>,
        workers: List<WorkerEntity>,
        entries: List<CollectionEntryEntity>,
    ) {
        clearEntries()
        clearWorkers()
        clearDates()
        clearMeta()
        upsertMeta(meta)
        if (dates.isNotEmpty()) insertDates(dates)
        if (workers.isNotEmpty()) insertWorkers(workers)
        if (entries.isNotEmpty()) insertEntries(entries)
    }
}
