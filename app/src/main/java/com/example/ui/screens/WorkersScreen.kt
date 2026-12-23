package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LedgerSnapshot
import com.example.data.model.WorkerSummary
import com.example.ui.components.BrandHeader
import com.example.util.BengaliFormat

@Composable
fun WorkersScreen(
    snapshot: LedgerSnapshot,
    onAddWorkerClick: () -> Unit,
    onAddDateClick: () -> Unit,
    onEditWorkerClick: (WorkerSummary) -> Unit,
    onDeleteWorkerClick: (WorkerSummary) -> Unit,
    onQuickCollectClick: (WorkerSummary, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedDate by remember(snapshot.dates) {
        mutableStateOf(snapshot.dates.lastOrNull().orEmpty())
    }
    if (selectedDate !in snapshot.dates && snapshot.dates.isNotEmpty()) {
        selectedDate = snapshot.dates.last()
    }

    val filteredWorkers = remember(snapshot.workers, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) snapshot.workers
        else snapshot.workers.filter { it.name.contains(q, ignoreCase = true) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        BrandHeader(
            reportTitle = snapshot.title,
            dateFrom = snapshot.dateFrom,
            dateTo = snapshot.dateTo,
            compact = true,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Search + Add Worker
            item(key = "search_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("কর্মীর নাম খুঁজুন") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("worker_search_input"),
                    )
                    Button(
                        onClick = onAddWorkerClick,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("workers_add_btn"),
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = "কর্মী যোগ")
                    }
                }
            }

            // Quick Date Selector
            item(key = "date_selector") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "দ্রুত আদায়ের তারিখ নির্বাচন",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (snapshot.dates.isEmpty()) {
                            FilterChip(
                                selected = false,
                                onClick = onAddDateClick,
                                leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text("তারিখ যোগ") },
                            )
                        }
                    }
                    if (snapshot.dates.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(snapshot.dates, key = { "pick_$it" }) { dateIso ->
                                FilterChip(
                                    selected = selectedDate == dateIso,
                                    onClick = { selectedDate = dateIso },
                                    leadingIcon = if (selectedDate == dateIso) {
                                        {
                                            Icon(
                                                Icons.Rounded.CalendarMonth,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    } else null,
                                    label = { Text(BengaliFormat.formatDateDisplay(dateIso)) },
                                    modifier = Modifier.testTag("worker_date_chip_$dateIso"),
                                )
                            }
                        }
                    }
                }
            }

            if (filteredWorkers.isEmpty()) {
                item(key = "empty") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Group,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp),
                            )
                            Text(
                                text = if (snapshot.workers.isEmpty()) {
                                    "এখনো কোনো কর্মী যোগ করা হয়নি"
                                } else {
                                    "খোঁজা নামে কোনো কর্মী পাওয়া যায়নি"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Button(onClick = onAddWorkerClick) {
                                Icon(Icons.Rounded.PersonAdd, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("নতুন কর্মী যোগ করুন")
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = filteredWorkers,
                    key = { _, w -> "worker_card_${w.id}" },
                ) { index, worker ->
                    val total = worker.totalFor(snapshot.dates)
                    val balance = worker.balanceFor(snapshot.dates)
                    val rate = worker.rateFor(snapshot.dates)
                    val dayAmount = if (selectedDate.isNotEmpty()) worker.amountOn(selectedDate) else 0.0

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = BengaliFormat.toBengaliDigits((index + 1).toString()),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    }
                                }
                                Text(
                                    text = worker.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { onEditWorkerClick(worker) },
                                    modifier = Modifier.testTag("edit_worker_${worker.id}"),
                                ) {
                                    Icon(
                                        Icons.Rounded.Edit,
                                        contentDescription = "সম্পাদনা ${worker.name}",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteWorkerClick(worker) },
                                    modifier = Modifier.testTag("delete_worker_${worker.id}"),
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "মুছুন ${worker.name}",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                MiniMetric("শুরুর বকেয়া", BengaliFormat.formatBdt(worker.opening), Modifier.weight(1f))
                                MiniMetric(
                                    "মোট আদায়",
                                    BengaliFormat.formatBdt(total),
                                    Modifier.weight(1f),
                                    highlight = true,
                                )
                                MiniMetric("অবশিষ্ট", BengaliFormat.formatBdt(balance), Modifier.weight(1f))
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                LinearProgressIndicator(
                                    progress = { (rate / 100.0).toFloat().coerceIn(0f, 1f) },
                                    color = MaterialTheme.colorScheme.secondary,
                                    trackColor = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                )
                                Text(
                                    text = BengaliFormat.formatPercentBn(rate, 2),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }

                            if (selectedDate.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = { onQuickCollectClick(worker, selectedDate) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("quick_collect_${worker.id}"),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    val label = if (dayAmount > 0.0) {
                                        "${BengaliFormat.formatDateDisplay(selectedDate)} · আদায়: ${BengaliFormat.formatBdt(dayAmount)}"
                                    } else {
                                        "${BengaliFormat.formatDateDisplay(selectedDate)} · আদায় লিখুন"
                                    }
                                    Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            item(key = "bottom_space") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun MiniMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = if (highlight) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (highlight) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
