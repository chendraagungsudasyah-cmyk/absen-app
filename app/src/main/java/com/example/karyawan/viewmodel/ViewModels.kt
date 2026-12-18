package com.example.karyawan.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.karyawan.data.model.*
import com.example.karyawan.data.repository.AppRepository
import com.example.karyawan.util.DeviceFix
import com.example.karyawan.util.ImageUtils
import com.example.karyawan.util.LocationHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.YearMonth
import java.time.ZoneId

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

/** Jalankan blok dan bungkus hasilnya ke UiState. CancellationException dilempar ulang. */
suspend fun <T> safeCall(block: suspend () -> T): UiState<T> = try {
    UiState.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    UiState.Error(e.message ?: "Terjadi kesalahan")
}

private fun currentMonth(): String = YearMonth.now(ZoneId.of("Asia/Jakarta")).toString()

private suspend fun encodePhoto(context: Context, uri: Uri): String =
    withContext(Dispatchers.IO) { ImageUtils.compressToBase64(context, uri) }

// ============================ AUTH ============================

class AuthViewModel(private val repo: AppRepository) : ViewModel() {
    private val _state = MutableStateFlow<UiState<Unit>>(UiState.Idle)
    val state: StateFlow<UiState<Unit>> = _state.asStateFlow()

    fun login(nip: String, pin: String) {
        if (nip.isBlank() || pin.isBlank()) {
            _state.value = UiState.Error("NIP dan PIN wajib diisi.")
            return
        }
        viewModelScope.launch {
            _state.value = UiState.Loading
            _state.value = safeCall { repo.login(nip.trim(), pin); Unit }
        }
    }

    fun clearError() {
        if (_state.value is UiState.Error) {
            _state.value = UiState.Idle
        }
    }
}

// ============================ ABSENSI ============================

data class AbsensiUi(
    val shifts: List<Shift> = emptyList(),
    val history: List<Attendance> = emptyList(),
    val loading: Boolean = false,
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null
)

class AttendanceViewModel(
    private val repo: AppRepository,
    private val location: LocationHelper,
    private val appContext: Context
) : ViewModel() {
    private val _ui = MutableStateFlow(AbsensiUi())
    val ui: StateFlow<AbsensiUi> = _ui.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _ui.update { it.copy(loading = true) }
            val shifts = safeCall { repo.shifts() }
            val history = safeCall { repo.myAttendance(currentMonth()) }
            _ui.update {
                it.copy(
                    loading = false,
                    shifts = (shifts as? UiState.Success)?.data ?: it.shifts,
                    history = (history as? UiState.Success)?.data ?: it.history,
                    error = (shifts as? UiState.Error)?.message ?: (history as? UiState.Error)?.message ?: it.error
                )
            }
        }
    }

    fun setPermissionError(message: String) {
        _ui.update { it.copy(error = message, message = null) }
    }

    fun checkIn(siteId: String, shiftId: String, photoUri: Uri?, onComplete: () -> Unit = {}) =
        act("Check-in", onComplete) { fix ->
            val photo = photoUri?.let { encodePhoto(appContext, it) }
            repo.checkIn(siteId, shiftId, fix, photo).status
        }

    fun checkOut(siteId: String, photoUri: Uri?, onComplete: () -> Unit = {}) =
        act("Check-out", onComplete) { fix ->
            val photo = photoUri?.let { encodePhoto(appContext, it) }
            repo.checkOut(siteId, fix, photo).duration_minutes?.let { "$it menit" }
        }

    private fun act(label: String, onComplete: () -> Unit, block: suspend (DeviceFix) -> String?) {
        viewModelScope.launch {
            _ui.update { it.copy(busy = true, message = null, error = null) }
            val result = safeCall { block(location.current()) }
            _ui.update {
                when (result) {
                    is UiState.Success -> {
                        onComplete()
                        it.copy(
                            busy = false,
                            message = "$label berhasil" + (result.data?.let { d -> ": $d" } ?: "")
                        )
                    }
                    is UiState.Error -> it.copy(busy = false, error = result.message)
                    else -> it.copy(busy = false)
                }
            }
            refresh()
        }
    }
}

// ============================ CUTI & KOREKSI ============================

data class CutiUi(
    val items: List<LeaveRequest> = emptyList(),
    val loading: Boolean = false,
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null
)

class LeaveViewModel(private val repo: AppRepository, private val appContext: Context) : ViewModel() {
    private val _ui = MutableStateFlow(CutiUi())
    val ui: StateFlow<CutiUi> = _ui.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _ui.update { it.copy(loading = true) }
            when (val r = safeCall { repo.myLeave() }) {
                is UiState.Success -> _ui.update { it.copy(loading = false, items = r.data) }
                is UiState.Error -> _ui.update { it.copy(loading = false, error = r.message) }
                else -> _ui.update { it.copy(loading = false) }
            }
        }
    }

    fun submit(
        siteId: String,
        type: String,
        start: String,
        end: String,
        reason: String,
        attachmentUri: Uri?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _ui.update { it.copy(busy = true, message = null, error = null) }
            val r = safeCall {
                val att = attachmentUri?.let { encodePhoto(appContext, it) }
                repo.submitLeave(siteId, type, start, end, reason, att)
            }
            _ui.update {
                when (r) {
                    is UiState.Success -> {
                        onSuccess()
                        it.copy(busy = false, message = "Pengajuan terkirim")
                    }
                    is UiState.Error -> it.copy(busy = false, error = r.message)
                    else -> it.copy(busy = false)
                }
            }
            refresh()
        }
    }
}

// ============================ PATROLI ============================

data class PatrolUi(
    val checkpoints: List<Checkpoint> = emptyList(),
    val loadingCheckpoints: Boolean = false,
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null
)

class PatrolViewModel(
    private val repo: AppRepository,
    private val location: LocationHelper,
    private val appContext: Context
) : ViewModel() {
    private val _ui = MutableStateFlow(PatrolUi())
    val ui: StateFlow<PatrolUi> = _ui.asStateFlow()

    fun loadCheckpoints(siteId: String) {
        viewModelScope.launch {
            _ui.update { it.copy(loadingCheckpoints = true) }
            when (val r = safeCall { repo.checkpoints(siteId) }) {
                is UiState.Success -> _ui.update {
                    it.copy(loadingCheckpoints = false, checkpoints = r.data, error = null)
                }
                is UiState.Error -> _ui.update {
                    it.copy(loadingCheckpoints = false, checkpoints = emptyList(), error = r.message)
                }
                else -> _ui.update { it.copy(loadingCheckpoints = false) }
            }
        }
    }

    fun submit(
        siteId: String,
        checkpointId: String?,
        note: String,
        urgency: String,
        photoUri: Uri?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _ui.update { it.copy(busy = true, message = null, error = null) }
            val r = safeCall {
                val fix = runCatching { location.current() }.getOrNull()
                val photo = photoUri?.let { encodePhoto(appContext, it) }
                repo.submitPatrol(siteId, checkpointId, note, urgency, fix, photo)
            }
            _ui.update {
                when (r) {
                    is UiState.Success -> {
                        onSuccess()
                        it.copy(busy = false, message = "Laporan patroli terkirim")
                    }
                    is UiState.Error -> it.copy(busy = false, error = r.message)
                    else -> it.copy(busy = false)
                }
            }
        }
    }
}

// ============================ SLIP GAJI ============================

data class PayslipUi(
    val items: List<Payslip> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null
)

class PayslipViewModel(private val repo: AppRepository) : ViewModel() {
    private val _ui = MutableStateFlow(PayslipUi())
    val ui: StateFlow<PayslipUi> = _ui.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _ui.update { it.copy(loading = true, error = null) }
            when (val r = safeCall { repo.myPayslips() }) {
                is UiState.Success -> _ui.update { it.copy(loading = false, items = r.data) }
                is UiState.Error -> _ui.update { it.copy(loading = false, error = r.message) }
                else -> _ui.update { it.copy(loading = false) }
            }
        }
    }
}

// ============================ APPROVAL (SUPERVISOR & ADMIN) ============================

data class ApprovalUi(
    val pending: PendingApprovals = PendingApprovals(),
    val loading: Boolean = false,
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null
)

class ApprovalViewModel(private val repo: AppRepository) : ViewModel() {
    private val _ui = MutableStateFlow(ApprovalUi())
    val ui: StateFlow<ApprovalUi> = _ui.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _ui.update { it.copy(loading = true) }
            when (val r = safeCall { repo.pendingApprovals() }) {
                is UiState.Success -> _ui.update { it.copy(loading = false, pending = r.data, error = null) }
                is UiState.Error -> _ui.update { it.copy(loading = false, error = r.message) }
                else -> _ui.update { it.copy(loading = false) }
            }
        }
    }

    fun decideAttendance(id: String, approve: Boolean, note: String) = decide("Absensi") {
        repo.decideAttendance(id, approve, note)
    }

    fun decideLeave(id: String, approve: Boolean, note: String) = decide("Cuti/izin") {
        repo.decideLeave(id, approve, note)
    }

    private fun decide(label: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            _ui.update { it.copy(busy = true, message = null, error = null) }
            val r = safeCall { block() }
            _ui.update {
                when (r) {
                    is UiState.Success -> it.copy(busy = false, message = "$label diperbarui")
                    is UiState.Error -> it.copy(busy = false, error = r.message)
                    else -> it.copy(busy = false)
                }
            }
            refresh()
        }
    }
}
