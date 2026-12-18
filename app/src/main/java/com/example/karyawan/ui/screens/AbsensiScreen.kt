package com.example.karyawan.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.History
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
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.karyawan.R
import com.example.karyawan.ui.components.*
import com.example.karyawan.util.ImageUtils
import com.example.karyawan.viewmodel.AttendanceViewModel

@Composable
fun AbsensiScreen(vm: AttendanceViewModel, sites: List<String>) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var site by rememberSaveable { mutableStateOf(sites.firstOrNull().orEmpty()) }
    var shiftId by rememberSaveable { mutableStateOf<String?>(null) }
    var photo by remember { mutableStateOf<Uri?>(null) }
    var cameraTarget by remember { mutableStateOf<Uri?>(null) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val permissionDeniedMessage = stringResource(R.string.location_permission_rationale)

    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) photo = cameraTarget
    }
    val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            pendingAction?.invoke()
        } else {
            vm.setPermissionError(permissionDeniedMessage)
        }
        pendingAction = null
    }

    fun withLocation(action: () -> Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            action()
        } else {
            pendingAction = action
            askLocation.launch(Manifest.permission.ACCESS_FINE_LOCATION)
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
                        text = stringResource(R.string.absensi_title),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    IconButton(
                        onClick = { vm.refresh() },
                        enabled = !ui.busy && !ui.loading,
                        modifier = Modifier.testTag("absensi_refresh_button")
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
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SiteSelector(sites = sites, selected = site, onSelect = { site = it })

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.label_shift),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (ui.shifts.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.empty_shifts),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ui.shifts.forEach { s ->
                                        FilterChip(
                                            selected = shiftId == s.shift_id,
                                            onClick = { shiftId = s.shift_id },
                                            label = {
                                                Text("${s.shift_name.orEmpty()} (${s.start_time.orEmpty()}–${s.end_time.orEmpty()})")
                                            },
                                            modifier = Modifier.testTag("shift_chip_${s.shift_id.orEmpty()}")
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        if (photo != null) {
                            AsyncImage(
                                model = photo,
                                contentDescription = "Pratinjau foto selfie",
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
                                .testTag("absensi_take_photo_button")
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (photo == null) stringResource(R.string.action_take_selfie)
                                else stringResource(R.string.action_retake_selfie)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                enabled = !ui.busy && shiftId != null && site.isNotBlank() && photo != null,
                                onClick = {
                                    val s = shiftId ?: return@Button
                                    withLocation { vm.checkIn(site, s, photo) { photo = null } }
                                },
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("absensi_checkin_button")
                            ) {
                                Icon(Icons.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.action_check_in))
                            }
                            OutlinedButton(
                                enabled = !ui.busy && site.isNotBlank() && photo != null,
                                onClick = {
                                    withLocation { vm.checkOut(site, photo) { photo = null } }
                                },
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("absensi_checkout_button")
                            ) {
                                Icon(Icons.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.action_check_out))
                            }
                        }

                        if (ui.busy || ui.loading) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        StatusFeedbackBanner(error = ui.error, message = ui.message)
                    }
                }
            }

            item {
                SectionHeader(title = stringResource(R.string.absensi_history_title))
            }

            if (ui.history.isEmpty() && !ui.loading) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.History,
                        message = stringResource(R.string.empty_attendance)
                    )
                }
            } else {
                items(ui.history) { a ->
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
                                    text = "${a.shift_date.orEmpty()} · ${a.shift_id.orEmpty()}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                StatusPill(
                                    text = a.check_in_status ?: "-",
                                    tone = statusToneOf(a.check_in_status)
                                )
                            }
                            Text(
                                text = "Masuk ${a.check_in_time ?: "-"} · Pulang ${a.check_out_time ?: "-"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            a.review_status?.takeIf { it.isNotBlank() }?.let { review ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Review:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    StatusPill(text = review, tone = statusToneOf(review))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
