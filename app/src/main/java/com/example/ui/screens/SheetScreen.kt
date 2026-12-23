package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LedgerSnapshot
import com.example.data.model.WorkerSummary
import com.example.ui.components.BrandHeader
import com.example.ui.theme.CobaltPrimary
import com.example.util.BengaliFormat

private val COL_SERIAL = 48.dp
private val COL_NAME = 152.dp
private val COL_MONEY = 92.dp
private val COL_PCT = 76.dp
private val COL_DATE = 92.dp
private val COL_ACTION = 60.dp

@Composable
fun SheetScreen(
    snapshot: LedgerSnapshot,
    onAddWorkerClick: () -> Unit,
    onAddDateClick: () -> Unit,
    onEditWorkerClick: (WorkerSummary) -> Unit,
    onDeleteWorkerClick: (WorkerSummary) -> Unit,
    onDeleteDateClick: (String) -> Unit,
    onCellClick: (WorkerSummary, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hScroll = rememberScrollState()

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

        // Title + Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = snapshot.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            FilledTonalButton(
                onClick = onAddDateClick,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("sheet_add_date_btn"),
            ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("তারিখ", style = MaterialTheme.typography.labelMedium)
            }
            FilledTonalButton(
                onClick = onAddWorkerClick,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("sheet_add_worker_btn"),
            ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("কর্মী", style = MaterialTheme.typography.labelMedium)
            }
        }

        // Date Chips Row
        if (snapshot.dates.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                item(key = "dates_label") {
                    Text(
                        text = "তারিখের কলাম:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 2.dp),
                    )
                }
                items(snapshot.dates, key = { "chip_$it" }) { dateIso ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 10.dp),
                        ) {
                            Text(
                                text = BengaliFormat.formatDateDisplay(dateIso),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            IconButton(
                                onClick = { onDeleteDateClick(dateIso) },
                                modifier = Modifier.testTag("delete_date_chip_$dateIso"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "তারিখ বাদ দিন ${BengaliFormat.formatDateDisplay(dateIso)}",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        // Spreadsheet Card with horizontally synchronized scroll
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(hScroll),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Sticky Cobalt Table Header
                    Row(
                        modifier = Modifier
                            .background(CobaltPrimary)
                            .height(48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HeaderCell("ক্রম", COL_SERIAL)
                        HeaderCell("কর্মীর নাম", COL_NAME, TextAlign.Start)
                        HeaderCell("শুরুর বকেয়া", COL_MONEY)
                        HeaderCell("মোট আদায়", COL_MONEY)
                        HeaderCell("অবশিষ্ট", COL_MONEY)
                        HeaderCell("আদায় %", COL_PCT)
                        snapshot.dates.forEach { d ->
                            HeaderCell(BengaliFormat.formatDateDisplay(d), COL_DATE)
                        }
                        HeaderCell("মোট অর্জন", COL_MONEY)
                        HeaderCell("ব্যবস্থা", COL_ACTION)
                    }

                    // Table Rows
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                    ) {
                        items(
                            items = snapshot.workers.withIndex().toList(),
                            key = { (_, w) -> "row_${w.id}" },
                        ) { (index, worker) ->
                            val rowBg = if (index % 2 == 1) {
                                MaterialTheme.colorScheme.surfaceVariant
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                            val total = worker.totalFor(snapshot.dates)
                            val balance = worker.balanceFor(snapshot.dates)
                            val rate = worker.rateFor(snapshot.dates)

                            Row(
                                modifier = Modifier
                                    .background(rowBg)
                                    .height(54.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BodyTextCell(
                                    text = BengaliFormat.toBengaliDigits((index + 1).toString()),
                                    width = COL_SERIAL,
                                    textAlign = TextAlign.Center,
                                )
                                // Worker Name (tap to edit name/opening)
                                Box(
                                    modifier = Modifier
                                        .width(COL_NAME)
                                        .height(54.dp)
                                        .clickable { onEditWorkerClick(worker) }
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    Text(
                                        text = worker.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                // Opening Arrears (tap to edit)
                                EditableAmountCell(
                                    text = BengaliFormat.formatNumberBn(worker.opening),
                                    width = COL_MONEY,
                                    isZero = worker.opening == 0.0,
                                    onClick = { onEditWorkerClick(worker) },
                                )
                                // Total Collected
                                BodyTextCell(
                                    text = BengaliFormat.formatNumberBn(total),
                                    width = COL_MONEY,
                                    bold = true,
                                    textAlign = TextAlign.End,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                // Remaining Balance
                                BodyTextCell(
                                    text = BengaliFormat.formatNumberBn(balance),
                                    width = COL_MONEY,
                                    textAlign = TextAlign.End,
                                )
                                // Recovery %
                                BodyTextCell(
                                    text = BengaliFormat.formatPercentBn(rate, 2),
                                    width = COL_PCT,
                                    bold = true,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                                // Daily Collection Cells
                                snapshot.dates.forEach { dateIso ->
                                    val amt = worker.amountOn(dateIso)
                                    EditableAmountCell(
                                        text = if (amt > 0.0) BengaliFormat.formatNumberBn(amt) else "০",
                                        width = COL_DATE,
                                        isZero = amt == 0.0,
                                        onClick = { onCellClick(worker, dateIso) },
                                        testTag = "cell_${worker.id}_$dateIso",
                                    )
                                }
                                // Row Total Achieved
                                BodyTextCell(
                                    text = BengaliFormat.formatNumberBn(total),
                                    width = COL_MONEY,
                                    bold = true,
                                    textAlign = TextAlign.End,
                                )
                                // Delete Worker
                                Box(
                                    modifier = Modifier.width(COL_ACTION),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    IconButton(
                                        onClick = { onDeleteWorkerClick(worker) },
                                        modifier = Modifier.testTag("sheet_delete_worker_${worker.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "কর্মী মুছুন ${worker.name}",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }

                    // Sticky Totals Footer Row
                    HorizontalDivider(thickness = 2.dp, color = CobaltPrimary)
                    Row(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .height(50.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(COL_SERIAL + COL_NAME)
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = "সর্বমোট",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        BodyTextCell(
                            text = BengaliFormat.formatNumberBn(snapshot.totalOpening),
                            width = COL_MONEY,
                            bold = true,
                            textAlign = TextAlign.End,
                        )
                        BodyTextCell(
                            text = BengaliFormat.formatNumberBn(snapshot.totalCollected),
                            width = COL_MONEY,
                            bold = true,
                            textAlign = TextAlign.End,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        BodyTextCell(
                            text = BengaliFormat.formatNumberBn(snapshot.totalRemaining),
                            width = COL_MONEY,
                            bold = true,
                            textAlign = TextAlign.End,
                        )
                        BodyTextCell(
                            text = BengaliFormat.formatPercentBn(snapshot.overallRate, 2),
                            width = COL_PCT,
                            bold = true,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        snapshot.dates.forEach { dateIso ->
                            BodyTextCell(
                                text = BengaliFormat.formatNumberBn(snapshot.dateTotal(dateIso)),
                                width = COL_DATE,
                                bold = true,
                                textAlign = TextAlign.End,
                            )
                        }
                        BodyTextCell(
                            text = BengaliFormat.formatNumberBn(snapshot.totalCollected),
                            width = COL_MONEY,
                            bold = true,
                            textAlign = TextAlign.End,
                        )
                        Box(modifier = Modifier.width(COL_ACTION))
                    }
                }
            }
        }

        // Bottom Hint
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.sheet_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = Color.Transparent,
                modifier = Modifier.size(1.dp),
            )
        }
    }
}

@Composable
private fun HeaderCell(
    text: String,
    width: Dp,
    textAlign: TextAlign = TextAlign.Center,
) {
    Box(
        modifier = Modifier
            .width(width)
            .padding(horizontal = 6.dp),
        contentAlignment = when (textAlign) {
            TextAlign.Start -> Alignment.CenterStart
            TextAlign.End -> Alignment.CenterEnd
            else -> Alignment.Center
        },
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = textAlign,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun BodyTextCell(
    text: String,
    width: Dp,
    textAlign: TextAlign = TextAlign.Center,
    bold: Boolean = false,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    Box(
        modifier = Modifier
            .width(width)
            .padding(horizontal = 8.dp),
        contentAlignment = when (textAlign) {
            TextAlign.Start -> Alignment.CenterStart
            TextAlign.End -> Alignment.CenterEnd
            else -> Alignment.Center
        },
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = color,
            textAlign = textAlign,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun EditableAmountCell(
    text: String,
    width: Dp,
    isZero: Boolean,
    onClick: () -> Unit,
    testTag: String? = null,
) {
    Box(
        modifier = Modifier
            .width(width)
            .height(54.dp)
            .clickable(onClick = onClick)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .padding(horizontal = 4.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(7.dp),
            color = if (isZero) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            },
            border = BorderStroke(
                1.dp,
                if (isZero) {
                    MaterialTheme.colorScheme.outlineVariant
                } else {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                },
            ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (isZero) FontWeight.Normal else FontWeight.SemiBold,
                    color = if (isZero) {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                )
            }
        }
    }
}
