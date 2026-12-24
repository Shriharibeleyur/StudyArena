package com.example.ui.admin.pdf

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.PdfImportJobRecord
import com.example.model.PdfImportLogic
import com.example.ui.admin.AdminCard
import com.example.ui.admin.AdminEmptyState
import com.example.ui.admin.AdminStatusBadge
import com.example.ui.theme.BgMain
import com.example.ui.theme.CorrectEmerald
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminPdfHistoryScreen(
    imports: List<PdfImportJobRecord>,
    onUploadNew: () -> Unit,
    onContinueReview: (String) -> Unit,
    onRetryFailed: (PdfImportJobRecord) -> Unit,
    onResumeImport: (PdfImportJobRecord) -> Unit,
    onArchive: (PdfImportJobRecord, Boolean) -> Unit,
    onRemoveTempPdf: (PdfImportJobRecord) -> Unit
) {
    var errorDialogJob by remember { mutableStateOf<PdfImportJobRecord?>(null) }
    var removeConfirmJob by remember { mutableStateOf<PdfImportJobRecord?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BgMain),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "PDF Import History",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimaryDark
                    )
                    Text(
                        "Track uploads, checkpoints, failed pages, reviews, and published questions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryDark
                    )
                }
                Button(
                    onClick = onUploadNew,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet),
                    modifier = Modifier.testTag("pdf_history_upload_btn")
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Upload PDF")
                }
            }
        }

        if (imports.isEmpty()) {
            item {
                AdminEmptyState(
                    title = "No PDF imports yet",
                    description = "Upload a KCET, JEE, NEET, or PUC question paper PDF to extract and review questions with Gemini AI.",
                    icon = Icons.Rounded.History,
                    actionLabel = "Upload Question Paper",
                    onAction = onUploadNew
                )
            }
        } else {
            items(imports, key = { it.id }) { job ->
                val statusColor = when (job.status) {
                    "COMPLETED" -> CorrectEmerald
                    "REVIEW_READY" -> SecondaryCyan
                    "PROCESSING" -> PrimaryViolet
                    "FAILED" -> ErrorRed
                    "CANCELLED" -> WarningAmber
                    else -> TextSecondaryDark
                }
                AdminCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    job.paperTitle.ifBlank { job.fileName },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimaryDark
                                )
                                Text(
                                    "${job.fileName} · ${PdfImportLogic.formatFileSize(job.fileSizeBytes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondaryDark
                                )
                            }
                            AdminStatusBadge(job.status, statusColor)
                        }

                        Text(
                            "${job.exam} · ${job.subject} · ${job.examYear} · Mode: ${job.importMode}",
                            style = MaterialTheme.typography.labelMedium,
                            color = SecondaryCyan
                        )

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Pages: ${job.pagesProcessed}/${job.totalPages}", style = MaterialTheme.typography.bodySmall, color = TextPrimaryDark)
                            Text("Extracted: ${job.extractedCount}", style = MaterialTheme.typography.bodySmall, color = CorrectEmerald)
                            Text("Published: ${job.publishedCount}", style = MaterialTheme.typography.bodySmall, color = PrimaryViolet)
                            Text("Needs Review: ${job.needsReviewCount}", style = MaterialTheme.typography.bodySmall, color = WarningAmber)
                            if (job.failedPages.isNotEmpty()) {
                                Text("Failed: p${job.failedPages.joinToString(",")}", style = MaterialTheme.typography.bodySmall, color = ErrorRed)
                            }
                        }

                        if (job.sourceRemovedFlag) {
                            Text(
                                "Temporary source PDF removed (published questions preserved).",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondaryDark
                            )
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { onContinueReview(job.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet)
                            ) {
                                Icon(Icons.Rounded.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Review")
                            }
                            if (job.failedPages.isNotEmpty() && !job.sourceRemovedFlag) {
                                OutlinedButton(onClick = { onRetryFailed(job) }, border = BorderStroke(1.dp, WarningAmber)) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Retry Failed", color = WarningAmber)
                                }
                            }
                            if (job.status == "CANCELLED" && !job.sourceRemovedFlag) {
                                OutlinedButton(onClick = { onResumeImport(job) }, border = BorderStroke(1.dp, SecondaryCyan)) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = SecondaryCyan, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Resume", color = SecondaryCyan)
                                }
                            }
                            if (job.errorMessages.isNotEmpty()) {
                                OutlinedButton(onClick = { errorDialogJob = job }, border = BorderStroke(1.dp, ErrorRed)) {
                                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Errors (${job.errorMessages.size})", color = ErrorRed)
                                }
                            }
                            OutlinedButton(onClick = { onArchive(job, !job.archivedFlag) }) {
                                Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (job.archivedFlag) "Restore" else "Archive")
                            }
                            if (!job.sourceRemovedFlag) {
                                OutlinedButton(
                                    onClick = { removeConfirmJob = job },
                                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.7f))
                                ) {
                                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Remove Temp PDF", color = ErrorRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    errorDialogJob?.let { job ->
        AlertDialog(
            onDismissRequest = { errorDialogJob = null },
            title = { Text("Import Errors & Notices") },
            text = {
                Text(job.errorMessages.joinToString("\n\n"))
            },
            confirmButton = {
                TextButton(onClick = { errorDialogJob = null }) { Text("Close") }
            }
        )
    }

    removeConfirmJob?.let { job ->
        AlertDialog(
            onDismissRequest = { removeConfirmJob = null },
            title = { Text("Remove Temporary Source PDF?") },
            text = {
                Text("This deletes the local PDF files for '${job.fileName}' to free device storage. All extracted drafts and published student questions remain completely intact.")
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                    onClick = {
                        onRemoveTempPdf(job)
                        removeConfirmJob = null
                    }
                ) { Text("Remove PDF") }
            },
            dismissButton = {
                TextButton(onClick = { removeConfirmJob = null }) { Text("Cancel") }
            }
        )
    }
}
