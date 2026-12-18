package com.example.karyawan.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.karyawan.R
import com.example.karyawan.ui.components.*
import com.example.karyawan.viewmodel.ApprovalViewModel

@Composable
fun ApprovalScreen(vm: ApprovalViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    var note by rememberSaveable { mutableStateOf("") }

    val att = ui.pending.attendance.orEmpty()
    val leave = ui.pending.leave.orEmpty()
    val patrol = ui.pending.patrol.orEmpty()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.approval_title),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    IconButton(
                        onClick = { vm.refresh() },
                        enabled = !ui.busy && !ui.loading,
                        modifier = Modifier.testTag("approval_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.action_refresh)
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.label_decision_note)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("approval_note_input")
                )
            }

            if (ui.busy || ui.loading) {
                item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
            }

            item {
                StatusFeedbackBanner(error = ui.error, message = ui.message)
            }

            if (att.isEmpty() && leave.isEmpty() && patrol.isEmpty() && !ui.loading && ui.error == null) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.TaskAlt,
                        message = stringResource(R.string.empty_approvals)
                    )
                }
            }

            item {
                SectionHeader(
                    title = "${stringResource(R.string.approval_attendance_section)} (${att.size})"
                )
            }
            items(att) { a ->
                val id = a.attendance_id.orEmpty()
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
                        Text(
                            text = "${a.nip.orEmpty()} · ${a.shift_date.orEmpty()} · ${a.shift_id.orEmpty()}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Masuk ${a.check_in_time ?: "-"} · Pulang ${a.check_out_time ?: "-"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                enabled = !ui.busy,
                                onClick = { vm.decideAttendance(id, true, note) },
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("approve_attendance_$id")
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.action_approve))
                            }
                            OutlinedButton(
                                enabled = !ui.busy,
                                onClick = { vm.decideAttendance(id, false, note) },
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("reject_attendance_$id")
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.action_reject))
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "${stringResource(R.string.approval_leave_section)} (${leave.size})"
                )
            }
            items(leave) { r ->
                val id = r.request_id.orEmpty()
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
                        Text(
                            text = "${r.nip.orEmpty()} · ${r.type.orEmpty().replace('_', ' ')}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "${r.start_date.orEmpty()} – ${r.end_date.orEmpty()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Alasan: ${r.reason.orEmpty()}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        r.attachment_url?.takeIf { it.isNotBlank() }?.let {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AttachFile,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Lampiran tersedia di Drive",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                enabled = !ui.busy,
                                onClick = { vm.decideLeave(id, true, note) },
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("approve_leave_$id")
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.action_approve))
                            }
                            OutlinedButton(
                                enabled = !ui.busy,
                                onClick = { vm.decideLeave(id, false, note) },
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("reject_leave_$id")
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.action_reject))
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "${stringResource(R.string.approval_patrol_section)} (${patrol.size})"
                )
            }
            items(patrol) { p ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${p.site_id.orEmpty()} · ${p.created_time.orEmpty()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            StatusPill(
                                text = p.urgency.orEmpty().ifBlank { "-" },
                                tone = statusToneOf(p.urgency)
                            )
                        }
                        Text(
                            text = p.note.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}
