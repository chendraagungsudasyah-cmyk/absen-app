package com.example.karyawan.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.karyawan.R
import com.example.karyawan.ui.components.*
import com.example.karyawan.viewmodel.LeaveViewModel
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CutiScreen(vm: LeaveViewModel, sites: List<String>) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    var site by rememberSaveable { mutableStateOf(sites.firstOrNull().orEmpty()) }
    var type by rememberSaveable { mutableStateOf("SAKIT") }
    var start by rememberSaveable { mutableStateOf("") }
    var end by rememberSaveable { mutableStateOf("") }
    var reason by rememberSaveable { mutableStateOf("") }
    var attachment by remember { mutableStateOf<Uri?>(null) }

    // DatePicker dialog target: "start" or "end"
    var pickingFor by remember { mutableStateOf<String?>(null) }

    val pickMedia = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) attachment = uri
    }

    val types = listOf("CUTI_TAHUNAN", "SAKIT", "IZIN", "KOREKSI_ABSEN")

    if (pickingFor != null) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { pickingFor = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val formatted = Instant.ofEpochMilli(millis)
                                .atZone(ZoneId.of("UTC"))
                                .toLocalDate()
                                .toString()
                            if (pickingFor == "start") start = formatted else end = formatted
                        }
                        pickingFor = null
                    }
                ) {
                    Text("Pilih")
                }
            },
            dismissButton = {
                TextButton(onClick = { pickingFor = null }) {
                    Text("Batal")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.cuti_title),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    IconButton(
                        onClick = { vm.refresh() },
                        enabled = !ui.busy && !ui.loading,
                        modifier = Modifier.testTag("cuti_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.action_refresh)
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SiteSelector(sites = sites, selected = site, onSelect = { site = it })

                        Text(
                            text = stringResource(R.string.label_leave_type),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            types.forEach { t ->
                                FilterChip(
                                    selected = type == t,
                                    onClick = { type = t },
                                    label = { Text(t.replace('_', ' ')) },
                                    modifier = Modifier.testTag("leave_type_$t")
                                )
                            }
                        }

                        OutlinedTextField(
                            value = start,
                            onValueChange = { start = it },
                            label = { Text(stringResource(R.string.label_start_date)) },
                            singleLine = true,
                            trailingIcon = {
                                IconButton(
                                    onClick = { pickingFor = "start" },
                                    modifier = Modifier.testTag("cuti_pick_start_date")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CalendarMonth,
                                        contentDescription = stringResource(R.string.action_pick_date)
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cuti_start_input")
                        )

                        OutlinedTextField(
                            value = end,
                            onValueChange = { end = it },
                            label = { Text(stringResource(R.string.label_end_date)) },
                            singleLine = true,
                            trailingIcon = {
                                IconButton(
                                    onClick = { pickingFor = "end" },
                                    modifier = Modifier.testTag("cuti_pick_end_date")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CalendarMonth,
                                        contentDescription = stringResource(R.string.action_pick_date)
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cuti_end_input")
                        )

                        OutlinedTextField(
                            value = reason,
                            onValueChange = { reason = it },
                            label = { Text(stringResource(R.string.label_reason)) },
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cuti_reason_input")
                        )

                        if (attachment != null) {
                            AsyncImage(
                                model = attachment,
                                contentDescription = "Pratinjau lampiran",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(MaterialTheme.shapes.small)
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                pickMedia.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("cuti_attachment_button")
                        ) {
                            Icon(Icons.Filled.AttachFile, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (attachment == null) stringResource(R.string.action_pick_attachment)
                                else stringResource(R.string.action_attachment_ready)
                            )
                        }

                        Button(
                            enabled = !ui.busy && start.isNotBlank() && reason.isNotBlank() && site.isNotBlank(),
                            onClick = {
                                vm.submit(
                                    siteId = site,
                                    type = type,
                                    start = start.trim(),
                                    end = end.trim().ifBlank { start.trim() },
                                    reason = reason.trim(),
                                    attachmentUri = attachment
                                ) {
                                    reason = ""
                                    attachment = null
                                }
                            },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("cuti_submit_button")
                        ) {
                            Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.action_submit_leave))
                        }

                        if (ui.busy || ui.loading) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        StatusFeedbackBanner(error = ui.error, message = ui.message)
                    }
                }
            }

            item {
                SectionHeader(title = stringResource(R.string.cuti_history_title))
            }

            if (ui.items.isEmpty() && !ui.loading) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.EventNote,
                        message = stringResource(R.string.empty_leave)
                    )
                }
            } else {
                items(ui.items) { r ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = r.type.orEmpty().replace('_', ' '),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                StatusPill(
                                    text = r.status.orEmpty().ifBlank { "-" },
                                    tone = statusToneOf(r.status)
                                )
                            }
                            Text(
                                text = "${r.start_date.orEmpty()} – ${r.end_date.orEmpty()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            r.reason?.takeIf { it.isNotBlank() }?.let {
                                Text(text = it, style = MaterialTheme.typography.bodyMedium)
                            }
                            r.decision_note?.takeIf { it.isNotBlank() }?.let { note ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = MaterialTheme.shapes.extraSmall,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Catatan: $note",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
