package com.example.karyawan.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.karyawan.util.ImageUtils
import com.example.karyawan.viewmodel.*
import com.example.karyawan.data.model.*
import java.text.NumberFormat
import java.util.Locale

// ---------- Komponen bersama ----------

@Composable
fun SiteChips(sites: List<String>, selected: String, onSelect: (String) -> Unit) {
    if (sites.isEmpty()) {
        Text("Anda belum ditugaskan ke site manapun.", color = MaterialTheme.colorScheme.error)
        return
    }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        sites.forEach { s ->
            FilterChip(selected = s == selected, onClick = { onSelect(s) }, label = { Text(s) })
        }
    }
}

@Composable
fun ErrorOrMessage(error: String?, message: String?) {
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
}

fun rupiah(v: Double?): String =
    "Rp " + NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID")).format(v ?: 0.0)

// ---------- Login ----------

@Composable
fun LoginScreen(vm: AuthViewModel) {
    var nip by rememberSaveable { mutableStateOf("") }
    var pin by rememberSaveable { mutableStateOf("") }
    val state by vm.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("Aplikasi Karyawan", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = nip, onValueChange = { nip = it }, label = { Text("NIP / Email") },
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = pin, onValueChange = { pin = it }, label = { Text("PIN / Password") },
            singleLine = true, visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        ErrorOrMessage(error = (state as? UiState.Error)?.message, message = null)
        Button(
            onClick = { vm.login(nip.trim(), pin) },
            enabled = state !is UiState.Loading,
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (state is UiState.Loading) "Memproses…" else "Masuk") }
    }
}

// ---------- Absensi ----------

@Composable
fun AbsensiScreen(vm: AttendanceViewModel, sites: List<String>) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var site by rememberSaveable { mutableStateOf(sites.firstOrNull().orEmpty()) }
    var shiftId by rememberSaveable { mutableStateOf<String?>(null) }
    var photo by remember { mutableStateOf<Uri?>(null) }
    var cameraTarget by remember { mutableStateOf<Uri?>(null) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) photo = cameraTarget
    }
    val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) pendingAction?.invoke()
        pendingAction = null
    }
    fun withLocation(action: () -> Unit) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        if (granted) action() else {
            pendingAction = action
            askLocation.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("Absensi", style = MaterialTheme.typography.titleLarge) }
        item { SiteChips(sites, site) { site = it } }
        item { Text("Shift", style = MaterialTheme.typography.titleSmall) }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ui.shifts.forEach { s ->
                    FilterChip(
                        selected = shiftId == s.shift_id,
                        onClick = { shiftId = s.shift_id },
                        label = { Text("${s.shift_name.orEmpty()} (${s.start_time.orEmpty()}–${s.end_time.orEmpty()})") }
                    )
                }
            }
        }
        item {
            OutlinedButton(onClick = {
                val uri = ImageUtils.newPhotoUri(context)
                cameraTarget = uri
                takePhoto.launch(uri)
            }) { Text(if (photo == null) "Ambil foto selfie" else "Foto siap (ambil ulang)") }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = !ui.busy && shiftId != null && site.isNotBlank() && photo != null,
                    onClick = { val s = shiftId ?: return@Button; withLocation { vm.checkIn(site, s, photo) } }
                ) { Text("Check-in") }
                OutlinedButton(
                    enabled = !ui.busy && site.isNotBlank() && photo != null,
                    onClick = { withLocation { vm.checkOut(site, photo) } }
                ) { Text("Check-out") }
            }
        }
        item { if (ui.busy) LinearProgressIndicator(Modifier.fillMaxWidth()) }
        item { ErrorOrMessage(ui.error, ui.message) }
        item { Text("Riwayat bulan ini", style = MaterialTheme.typography.titleSmall) }
        items(ui.history) { a ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("${a.shift_date.orEmpty()} · ${a.shift_id.orEmpty()}")
                    Text("Masuk ${a.check_in_time ?: "-"} · Pulang ${a.check_out_time ?: "-"}")
                    Text("Status: ${a.check_in_status ?: "-"}" + (a.review_status?.let { " · review: $it" } ?: ""))
                }
            }
        }
    }
}

// ---------- Cuti & koreksi ----------

@Composable
fun CutiScreen(vm: LeaveViewModel, sites: List<String>) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    var site by rememberSaveable { mutableStateOf(sites.firstOrNull().orEmpty()) }
    var type by rememberSaveable { mutableStateOf("SAKIT") }
    var start by rememberSaveable { mutableStateOf("") }
    var end by rememberSaveable { mutableStateOf("") }
    var reason by rememberSaveable { mutableStateOf("") }
    var attachment by remember { mutableStateOf<Uri?>(null) }
    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { attachment = it }
    val types = listOf("CUTI_TAHUNAN", "SAKIT", "IZIN", "KOREKSI_ABSEN")

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("Cuti & Koreksi Absen", style = MaterialTheme.typography.titleLarge) }
        item { SiteChips(sites, site) { site = it } }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                types.forEach { t -> FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) }) }
            }
        }
        item {
            // TODO: ganti dengan DatePicker agar format tanggal tidak salah ketik.
            OutlinedTextField(start, { start = it }, label = { Text("Mulai (yyyy-MM-dd)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        item { OutlinedTextField(end, { end = it }, label = { Text("Selesai (kosongkan jika sehari)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(reason, { reason = it }, label = { Text("Alasan") }, modifier = Modifier.fillMaxWidth()) }
        item {
            OutlinedButton(onClick = { pickFile.launch("image/*") }) {
                Text(if (attachment == null) "Lampiran (opsional, mis. surat dokter)" else "Lampiran dipilih")
            }
        }
        item {
            Button(
                enabled = !ui.busy && start.isNotBlank() && reason.isNotBlank() && site.isNotBlank(),
                onClick = {
                    vm.submit(site, type, start.trim(), end.trim().ifBlank { start.trim() }, reason.trim(), attachment)
                    reason = ""; attachment = null
                }
            ) { Text("Kirim pengajuan") }
        }
        item { if (ui.busy) LinearProgressIndicator(Modifier.fillMaxWidth()) }
        item { ErrorOrMessage(ui.error, ui.message) }
        item { Text("Riwayat pengajuan", style = MaterialTheme.typography.titleSmall) }
        items(ui.items) { r ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("${r.type.orEmpty()} · ${r.start_date.orEmpty()} – ${r.end_date.orEmpty()}")
                    Text("Status: ${r.status.orEmpty()}")
                    r.decision_note?.takeIf { it.isNotBlank() }?.let { Text("Catatan: $it") }
                }
            }
        }
    }
}

// ---------- Patroli ----------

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

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("Patroli Lapangan", style = MaterialTheme.typography.titleLarge) }
        item { SiteChips(sites, site) { site = it; checkpointId = null } }
        item { Text("Titik patroli", style = MaterialTheme.typography.titleSmall) }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ui.checkpoints.forEach { c ->
                    FilterChip(
                        selected = checkpointId == c.checkpoint_id,
                        onClick = { checkpointId = c.checkpoint_id },
                        label = { Text(c.checkpoint_name ?: c.checkpoint_id.orEmpty()) }
                    )
                }
            }
        }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                urgencies.forEach { u -> FilterChip(selected = urgency == u, onClick = { urgency = u }, label = { Text(u) }) }
            }
        }
        item { OutlinedTextField(note, { note = it }, label = { Text("Catatan temuan") }, modifier = Modifier.fillMaxWidth()) }
        item {
            OutlinedButton(onClick = {
                val uri = ImageUtils.newPhotoUri(context)
                cameraTarget = uri
                takePhoto.launch(uri)
            }) { Text(if (photo == null) "Ambil foto bukti" else "Foto siap (ambil ulang)") }
        }
        item {
            Button(
                enabled = !ui.busy && site.isNotBlank(),
                onClick = { vm.submit(site, checkpointId, note.trim(), urgency, photo); note = ""; photo = null }
            ) { Text("Kirim laporan") }
        }
        item { if (ui.busy) LinearProgressIndicator(Modifier.fillMaxWidth()) }
        item { ErrorOrMessage(ui.error, ui.message) }
    }
}

// ---------- Slip gaji ----------

@Composable
fun SlipGajiScreen(vm: PayslipViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("Slip Gaji", style = MaterialTheme.typography.titleLarge) }
        item { ui.error?.let { Text(it, color = MaterialTheme.colorScheme.error) } }
        if (ui.items.isEmpty() && ui.error == null) item { Text("Belum ada slip gaji.") }
        items(ui.items) { p ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("Periode ${p.period.orEmpty()}", style = MaterialTheme.typography.titleSmall)
                    Text("Gaji pokok: ${rupiah(p.basic)}")
                    Text("Tunjangan: ${rupiah(p.allowance)}")
                    Text("Insentif shift: ${rupiah(p.shift_incentive)}")
                    Text("Potongan: ${rupiah(p.deduction)}")
                    Text("Total bersih: ${rupiah(p.net)}", style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

// ---------- Approval Center ----------

@Composable
fun ApprovalScreen(vm: ApprovalViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    var note by rememberSaveable { mutableStateOf("") }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("Approval Center", style = MaterialTheme.typography.titleLarge) }
        item { OutlinedTextField(note, { note = it }, label = { Text("Catatan keputusan (opsional)") }, modifier = Modifier.fillMaxWidth()) }
        item { if (ui.busy) LinearProgressIndicator(Modifier.fillMaxWidth()) }
        item { ErrorOrMessage(ui.error, ui.message) }

        val att = ui.pending.attendance.orEmpty()
        item { Text("Absensi perlu review (${att.size})", style = MaterialTheme.typography.titleSmall) }
        items(att) { a ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("${a.nip.orEmpty()} · ${a.shift_date.orEmpty()} · ${a.shift_id.orEmpty()}")
                    Text("Masuk ${a.check_in_time ?: "-"} · Pulang ${a.check_out_time ?: "-"}")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(enabled = !ui.busy, onClick = { vm.decideAttendance(a.attendance_id.orEmpty(), true, note) }) { Text("Approve") }
                        OutlinedButton(enabled = !ui.busy, onClick = { vm.decideAttendance(a.attendance_id.orEmpty(), false, note) }) { Text("Reject") }
                    }
                }
            }
        }

        val leave = ui.pending.leave.orEmpty()
        item { Text("Cuti / izin pending (${leave.size})", style = MaterialTheme.typography.titleSmall) }
        items(leave) { r ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("${r.nip.orEmpty()} · ${r.type.orEmpty()} · ${r.start_date.orEmpty()} – ${r.end_date.orEmpty()}")
                    Text("Alasan: ${r.reason.orEmpty()}")
                    r.attachment_url?.let { Text("Lampiran tersedia di Drive") }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(enabled = !ui.busy, onClick = { vm.decideLeave(r.request_id.orEmpty(), true, note) }) { Text("Approve") }
                        OutlinedButton(enabled = !ui.busy, onClick = { vm.decideLeave(r.request_id.orEmpty(), false, note) }) { Text("Reject") }
                    }
                }
            }
        }

        val patrol = ui.pending.patrol.orEmpty()
        item { Text("Temuan patroli perlu tindakan / darurat (${patrol.size})", style = MaterialTheme.typography.titleSmall) }
        items(patrol) { p ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("${p.urgency.orEmpty()} · ${p.site_id.orEmpty()} · ${p.created_time.orEmpty()}")
                    Text(p.note.orEmpty())
                }
            }
        }
    }
}
