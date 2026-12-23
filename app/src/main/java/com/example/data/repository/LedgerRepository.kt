package com.example.data.repository

import com.example.data.db.LedgerDao
import com.example.data.model.CollectionDateEntity
import com.example.data.model.CollectionEntryEntity
import com.example.data.model.DefaultSeedData
import com.example.data.model.LedgerSnapshot
import com.example.data.model.ReportMetaEntity
import com.example.data.model.WorkerEntity
import com.example.data.model.WorkerSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max

sealed interface RestoreResult {
    data class Success(val workerCount: Int, val dateCount: Int) : RestoreResult
    data class Error(val messageBn: String) : RestoreResult
}

sealed interface AddDateResult {
    data object Added : AddDateResult
    data object AlreadyExists : AddDateResult
}

class LedgerRepository(private val dao: LedgerDao) {
    private val seedMutex = Mutex()

    val ledgerFlow: Flow<LedgerSnapshot> = combine(
        dao.observeMeta(),
        dao.observeDates(),
        dao.observeWorkers(),
        dao.observeEntries(),
    ) { meta, dates, workers, entries ->
        val entriesByWorker = entries.groupBy { it.workerId }
            .mapValues { (_, list) -> list.associate { it.dateIso to max(0.0, it.amount) } }

        val effectiveMeta = meta ?: DefaultSeedData.defaultMeta()
        LedgerSnapshot(
            title = effectiveMeta.title,
            dateFrom = effectiveMeta.dateFrom,
            dateTo = effectiveMeta.dateTo,
            nextWorkerId = effectiveMeta.nextWorkerId,
            dates = dates.map { it.dateIso },
            workers = workers.map { worker ->
                WorkerSummary(
                    id = worker.id,
                    name = worker.name,
                    opening = max(0.0, worker.openingAmount),
                    values = entriesByWorker[worker.id].orEmpty(),
                    sortOrder = worker.sortOrder,
                )
            },
        )
    }

    suspend fun ensureSeeded() {
        seedMutex.withLock {
            val existingMeta = dao.getMetaOnce()
            if (existingMeta == null) {
                dao.replaceAll(
                    meta = DefaultSeedData.defaultMeta(),
                    dates = DefaultSeedData.defaultDateEntities(),
                    workers = DefaultSeedData.defaultWorkers(),
                    entries = emptyList(),
                )
            }
        }
    }

    suspend fun updateReportMeta(title: String, dateFrom: String, dateTo: String) {
        val current = dao.getMetaOnce() ?: DefaultSeedData.defaultMeta()
        dao.upsertMeta(
            current.copy(
                title = title.trim().ifEmpty { DefaultSeedData.DEFAULT_TITLE },
                dateFrom = dateFrom.trim(),
                dateTo = dateTo.trim(),
            )
        )
    }

    suspend fun addWorker(name: String, opening: Double = 0.0) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val currentMeta = dao.getMetaOnce() ?: DefaultSeedData.defaultMeta()
        val newId = currentMeta.nextWorkerId
        val sortOrder = (dao.getMaxSortOrder() ?: -1) + 1
        dao.upsertWorker(
            WorkerEntity(
                id = newId,
                name = trimmed,
                openingAmount = max(0.0, opening),
                sortOrder = sortOrder,
            )
        )
        dao.upsertMeta(currentMeta.copy(nextWorkerId = newId + 1))
    }

    suspend fun updateWorkerDetails(id: Int, name: String, opening: Double) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        dao.updateWorkerDetails(id = id, name = trimmed, opening = max(0.0, opening))
    }

    suspend fun updateWorkerOpening(id: Int, opening: Double) {
        dao.updateWorkerOpening(id = id, opening = max(0.0, opening))
    }

    suspend fun deleteWorker(id: Int) {
        dao.deleteWorkerById(id)
    }

    suspend fun addDate(dateIso: String): AddDateResult {
        val insertedId = dao.insertDate(CollectionDateEntity(dateIso = dateIso))
        return if (insertedId == -1L) AddDateResult.AlreadyExists else AddDateResult.Added
    }

    suspend fun deleteDate(dateIso: String) {
        dao.deleteDate(dateIso)
    }

    suspend fun setCollectionValue(workerId: Int, dateIso: String, amount: Double) {
        val clean = max(0.0, amount)
        if (clean == 0.0) {
            dao.deleteEntry(workerId, dateIso)
        } else {
            dao.upsertEntry(CollectionEntryEntity(workerId, dateIso, clean))
        }
    }

    suspend fun resetToDefaults() {
        dao.replaceAll(
            meta = DefaultSeedData.defaultMeta(),
            dates = DefaultSeedData.defaultDateEntities(),
            workers = DefaultSeedData.defaultWorkers(),
            entries = emptyList(),
        )
    }

    /**
     * Parses backups produced by both this Android app and the original HTML app:
     * { "dates": ["2026-12-17", ...], "workers": [{ "id": 1, "name": "...", "opening": 0, "values": { ... } }], "next": 6 }
     */
    suspend fun restoreFromJson(rawJson: String): RestoreResult {
        return try {
            val root = JSONObject(rawJson)
            val datesArr = root.optJSONArray("dates")
                ?: return RestoreResult.Error("ফাইলটি সঠিক ব্যাকআপ নয়")
            val workersArr = root.optJSONArray("workers")
                ?: return RestoreResult.Error("ফাইলটি সঠিক ব্যাকআপ নয়")

            val parsedDates = LinkedHashSet<String>()
            for (i in 0 until datesArr.length()) {
                val d = datesArr.optString(i).trim()
                if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(d)) {
                    parsedDates.add(d)
                }
            }
            val sortedDates = parsedDates.sorted()

            val workerEntities = mutableListOf<WorkerEntity>()
            val entryEntities = mutableListOf<CollectionEntryEntity>()
            var maxId = 0

            for (i in 0 until workersArr.length()) {
                val wObj = workersArr.optJSONObject(i) ?: continue
                val id = wObj.optInt("id", i + 1).let { if (it <= 0) i + 1 else it }
                if (id > maxId) maxId = id
                val name = wObj.optString("name").trim()
                if (name.isEmpty()) continue
                val opening = max(0.0, wObj.optDouble("opening", 0.0).takeIf { it.isFinite() } ?: 0.0)
                workerEntities.add(
                    WorkerEntity(
                        id = id,
                        name = name,
                        openingAmount = opening,
                        sortOrder = i,
                    )
                )

                val valuesObj = wObj.optJSONObject("values")
                if (valuesObj != null) {
                    val keys = valuesObj.keys()
                    while (keys.hasNext()) {
                        val dateKey = keys.next()
                        if (dateKey !in parsedDates) continue
                        val amount = max(
                            0.0,
                            valuesObj.optDouble(dateKey, 0.0).takeIf { it.isFinite() } ?: 0.0
                        )
                        if (amount > 0.0) {
                            entryEntities.add(
                                CollectionEntryEntity(
                                    workerId = id,
                                    dateIso = dateKey,
                                    amount = amount,
                                )
                            )
                        }
                    }
                }
            }

            val metaObj = root.optJSONObject("meta")
            val currentMeta = dao.getMetaOnce() ?: DefaultSeedData.defaultMeta()
            val nextId = max(root.optInt("next", maxId + 1), maxId + 1)
            val newMeta = ReportMetaEntity(
                id = 1,
                title = metaObj?.optString("title")?.trim()?.ifEmpty { null } ?: currentMeta.title,
                dateFrom = metaObj?.optString("from")?.trim()?.ifEmpty { null } ?: currentMeta.dateFrom,
                dateTo = metaObj?.optString("to")?.trim()?.ifEmpty { null } ?: currentMeta.dateTo,
                nextWorkerId = nextId,
            )

            dao.replaceAll(
                meta = newMeta,
                dates = sortedDates.map { CollectionDateEntity(it) },
                workers = workerEntities,
                entries = entryEntities,
            )
            RestoreResult.Success(workerCount = workerEntities.size, dateCount = sortedDates.size)
        } catch (_: Exception) {
            RestoreResult.Error("ফাইলটি সঠিক ব্যাকআপ নয়")
        }
    }
}
