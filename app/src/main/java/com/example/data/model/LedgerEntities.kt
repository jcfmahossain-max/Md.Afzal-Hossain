package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlin.math.max

@Entity(tableName = "report_meta")
data class ReportMetaEntity(
    @PrimaryKey val id: Int = 1,
    val title: String,
    val dateFrom: String,
    val dateTo: String,
    val nextWorkerId: Int,
)

@Entity(tableName = "collection_dates")
data class CollectionDateEntity(
    @PrimaryKey val dateIso: String,
)

@Entity(tableName = "workers")
data class WorkerEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val openingAmount: Double = 0.0,
    val sortOrder: Int = 0,
)

@Entity(
    tableName = "collection_entries",
    primaryKeys = ["workerId", "dateIso"],
    foreignKeys = [
        ForeignKey(
            entity = WorkerEntity::class,
            parentColumns = ["id"],
            childColumns = ["workerId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = CollectionDateEntity::class,
            parentColumns = ["dateIso"],
            childColumns = ["dateIso"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("dateIso")],
)
data class CollectionEntryEntity(
    val workerId: Int,
    val dateIso: String,
    val amount: Double,
)

data class WorkerSummary(
    val id: Int,
    val name: String,
    val opening: Double,
    val values: Map<String, Double>,
    val sortOrder: Int,
) {
    fun amountOn(dateIso: String): Double = max(0.0, values[dateIso] ?: 0.0)

    fun totalFor(dates: List<String>): Double = dates.sumOf { amountOn(it) }

    fun balanceFor(dates: List<String>): Double = max(0.0, opening - totalFor(dates))

    fun rateFor(dates: List<String>): Double =
        if (opening > 0.0) (totalFor(dates) / opening) * 100.0 else 0.0
}

data class LedgerSnapshot(
    val title: String = DefaultSeedData.DEFAULT_TITLE,
    val dateFrom: String = DefaultSeedData.DEFAULT_DATE_FROM,
    val dateTo: String = DefaultSeedData.DEFAULT_DATE_TO,
    val nextWorkerId: Int = DefaultSeedData.DEFAULT_NEXT_ID,
    val dates: List<String> = emptyList(),
    val workers: List<WorkerSummary> = emptyList(),
) {
    val totalOpening: Double
        get() = workers.sumOf { max(0.0, it.opening) }

    val totalCollected: Double
        get() = workers.sumOf { it.totalFor(dates) }

    val totalRemaining: Double
        get() = max(0.0, totalOpening - totalCollected)

    val overallRate: Double
        get() = if (totalOpening > 0.0) (totalCollected / totalOpening) * 100.0 else 0.0

    fun dateTotal(dateIso: String): Double =
        workers.sumOf { it.amountOn(dateIso) }
}

object DefaultSeedData {
    const val DEFAULT_TITLE = "শাখাভিত্তিক চলতি বকেয়া আদায়"
    const val DEFAULT_DATE_FROM = "17/12/2026"
    const val DEFAULT_DATE_TO = "17/01/2027"
    const val DEFAULT_NEXT_ID = 6

    val defaultDates = listOf(
        "2026-12-17",
        "2026-12-20",
        "2026-12-21",
        "2026-12-22",
        "2026-12-23",
        "2026-12-24",
        "2026-12-28",
        "2026-12-29",
        "2026-12-30",
    )

    val defaultWorkerNames = listOf(
        "মোঃ এনামুল হক",
        "দীপক কুমার",
        "মোঃ রিপন মিয়া",
        "মোঃ মিজকনুর রহমান",
        "সুকুমার কর্মকার",
    )

    fun defaultMeta() = ReportMetaEntity(
        id = 1,
        title = DEFAULT_TITLE,
        dateFrom = DEFAULT_DATE_FROM,
        dateTo = DEFAULT_DATE_TO,
        nextWorkerId = DEFAULT_NEXT_ID,
    )

    fun defaultWorkers() = defaultWorkerNames.mapIndexed { index, name ->
        WorkerEntity(
            id = index + 1,
            name = name,
            openingAmount = 0.0,
            sortOrder = index,
        )
    }

    fun defaultDateEntities() = defaultDates.map { CollectionDateEntity(dateIso = it) }
}
