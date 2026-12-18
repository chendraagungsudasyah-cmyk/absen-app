package com.example.karyawan.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.karyawan.R
import com.example.karyawan.ui.components.SiteSelector
import com.example.karyawan.ui.components.StatusFeedbackBanner
import com.example.karyawan.util.ImageUtils
import com.example.karyawan.viewmodel.PatrolViewModel

@Composable
fun PatroliScreen(vm: PatrolViewModel, sites: List<String>) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var site by rememberSaveable { mutableStateOf(sites.firstOrNull().orEmpty()) }
    var checkpointId by rememberSaveable { mutableStateOf<String?>(null) }
    var urgency by rememberSaveable { mutableStateOf("NORMAL") }
    var note by rememberSaveable { mutableStateOf("") }
    var photo by remember { mutableStateOf<Uri?>(null) }
    var cameraTarget by remember { mutableStateOf<Uri?>(null) }

    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) photo = cameraTarget
    }

    val urgencies = listOf("NORMAL", "PERLU_TINDAKAN", "DARURAT")

    LaunchedEffect(site) {
        if (site.isNotBlank()) vm.loadCheckpoints(site)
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
                Text(
                    text = stringResource(R.string.patroli_title),
                    style = MaterialTheme.typography.headlineSmall
                )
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
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SiteSelector(
                            sites = sites,
                            selected = site,
                            onSelect = {
                                site = it
                                checkpointId = null
                            }
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MyLocation,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.label_checkpoints),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (ui.loadingCheckpoints) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            } else if (ui.checkpoints.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.empty_checkpoints),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ui.checkpoints.forEach { c ->
                                        FilterChip(
                                            selected = checkpointId == c.checkpoint_id,
                                            onClick = { checkpointId = c.checkpoint_id },
                                            label = { Text(c.checkpoint_name ?: c.checkpoint_id.orEmpty()) },
                                            modifier = Modifier.testTag("checkpoint_chip_${c.checkpoint_id.orEmpty()}")
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.label_urgency),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                urgencies.forEach { u ->
                                    val colors = if (u == "DARURAT") {
                                        FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    } else {
                                        FilterChipDefaults.filterChipColors()
                                    }
                                    FilterChip(
                                        selected = urgency == u,
                                        onClick = { urgency = u },
                                        label = { Text(u.replace('_', ' ')) },
                                        colors = colors,
                                        modifier = Modifier.testTag("urgency_chip_$u")
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = { Text(stringResource(R.string.label_patrol_note)) },
                            minLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("patrol_note_input")
                        )

                        if (photo != null) {
                            AsyncImage(
                                model = photo,
                                contentDescription = "Pratinjau foto bukti patroli",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(MaterialTheme.shapes.small)
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val uri = ImageUtils.newPhotoUri(context)
                                cameraTarget = uri
                                takePhoto.launch(uri)
                            },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("patrol_photo_button")
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (photo == null) stringResource(R.string.action_take_evidence)
                                else stringResource(R.string.action_retake_evidence)
                            )
                        }

                        Button(
                            enabled = !ui.busy && site.isNotBlank(),
                            onClick = {
                                vm.submit(
                                    siteId = site,
                                    checkpointId = checkpointId,
                                    note = note.trim(),
                                    urgency = urgency,
                                    photoUri = photo
                                ) {
                                    note = ""
                                    photo = null
                                }
                            },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("patrol_submit_button")
                        ) {
                            Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.action_submit_patrol))
                        }

                        if (ui.busy) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        StatusFeedbackBanner(error = ui.error, message = ui.message)
                    }
                }
            }
        }
    }
}
