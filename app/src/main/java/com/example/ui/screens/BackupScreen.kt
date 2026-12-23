package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LedgerSnapshot
import com.example.ui.components.BrandHeader
import com.example.util.BengaliFormat

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackupScreen(
    snapshot: LedgerSnapshot,
    onSaveMeta: (title: String, dateFrom: String, dateTo: String) -> Unit,
    onAddDateClick: () -> Unit,
    onDeleteDateClick: (String) -> Unit,
    onExportCsvClick: () -> Unit,
    onShareCsvClick: () -> Unit,
    onPrintPdfClick: () -> Unit,
    onBackupJsonClick: () -> Unit,
    onRestoreJsonClick: () -> Unit,
    onResetAllClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var title by remember { mutableStateOf(snapshot.title) }
    var dateFrom by remember { mutableStateOf(snapshot.dateFrom) }
    var dateTo by remember { mutableStateOf(snapshot.dateTo) }

    LaunchedEffect(snapshot.title, snapshot.dateFrom, snapshot.dateTo) {
        title = snapshot.title
        dateFrom = snapshot.dateFrom
        dateTo = snapshot.dateTo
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Report Metadata Settings
            item(key = "report_meta") {
                SectionCard(
                    title = "রিপোর্টের তথ্য",
                    icon = { Icon(Icons.Rounded.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("রিপোর্টের শিরোনাম") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("meta_title_input"),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = dateFrom,
                            onValueChange = { dateFrom = it },
                            label = { Text("হিসাব শুরুর তারিখ") },
                            placeholder = { Text("দিন/মাস/বছর") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("meta_from_input"),
                        )
                        OutlinedTextField(
                            value = dateTo,
                            onValueChange = { dateTo = it },
                            label = { Text("হিসাব শেষের তারিখ") },
                            placeholder = { Text("দিন/মাস/বছর") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("meta_to_input"),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onSaveMeta(title, dateFrom, dateTo) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("meta_save_btn"),
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("শিরোনাম ও তারিখ সংরক্ষণ")
                    }
                }
            }

            // Date Column Manager
            item(key = "dates_manager") {
                SectionCard(
                    title = "তারিখের কলাম (${BengaliFormat.toBengaliDigits(snapshot.dates.size.toString())}টি)",
                    icon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                ) {
                    if (snapshot.dates.isEmpty()) {
                        Text(
                            text = "কোনো তারিখের কলাম যুক্ত নেই।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            snapshot.dates.forEach { dateIso ->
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
                                            modifier = Modifier.testTag("backup_del_date_$dateIso"),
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
                    }
                    Spacer(Modifier.height(10.dp))
                    FilledTonalButton(
                        onClick = onAddDateClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("backup_add_date_btn"),
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("নতুন তারিখ যোগ করুন")
                    }
                }
            }

            // Export & Print Actions
            item(key = "export_print") {
                SectionCard(
                    title = "রিপোর্ট ডাউনলোড ও প্রিন্ট",
                    icon = { Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                ) {
                    Button(
                        onClick = onPrintPdfClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("backup_print_pdf_btn"),
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_print_pdf))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            onClick = onExportCsvClick,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("backup_export_csv_btn"),
                        ) {
                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Excel/CSV", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onShareCsvClick,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("backup_share_csv_btn"),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("শেয়ার", maxLines = 1)
                        }
                    }
                }
            }

            // Backup & Restore JSON (100% compatible with HTML version)
            item(key = "backup_restore") {
                SectionCard(
                    title = "ব্যাকআপ ও পুনরুদ্ধার (JSON)",
                    icon = { Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                ) {
                    Text(
                        text = "ওয়েব ভার্সনের JSON ব্যাকআপ ফাইল সরাসরি এই অ্যাপে ফেরত নেওয়া যাবে এবং এই অ্যাপের ব্যাকআপ ওয়েব ভার্সনেও কাজ করবে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onBackupJsonClick,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("backup_save_json_btn"),
                        ) {
                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_backup), maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = onRestoreJsonClick,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("backup_restore_json_btn"),
                        ) {
                            Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ফেরত নিন", maxLines = 1)
                        }
                    }
                }
            }

            // Reset Zone
            item(key = "danger_zone") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.25f)),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "রিসেট ও নতুন শুরু",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error,
                        )
                        Text(
                            text = "সব সংরক্ষিত হিসাব মুছে প্রাথমিক ৫ জন কর্মী ও তারিখে ফিরে যেতে নিচের বাটনে চাপ দিন। আগে অবশ্যই ব্যাকআপ নিন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        OutlinedButton(
                            onClick = onResetAllClick,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("backup_reset_all_btn"),
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.action_reset_all))
                        }
                    }
                }
            }

            item(key = "note") {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.local_storage_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    icon: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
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
                icon()
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}
