package com.example.karyawan.data.model

// Semua field dibuat nullable karena Gson mengisi null saat field tidak ada di JSON.

data class LoginResult(
    val token: String? = null,
    val nip: String? = null,
    val name: String? = null,
    val role: String? = null,
    val sites: List<String>? = null
)

data class Shift(
    val shift_id: String? = null,
    val shift_name: String? = null,
    val start_time: String? = null,
    val end_time: String? = null,
    val is_overnight: Boolean? = null,
    val grace_period_minutes: Double? = null,
    val max_checkout_window_hours: Double? = null
)

data class CheckInResult(
    val attendance_id: String? = null,
    val status: String? = null,
    val shift_date: String? = null,
    val distance_m: Double? = null
)

data class CheckOutResult(
    val attendance_id: String? = null,
    val shift_date: String? = null,
    val duration_minutes: String? = null
)

data class Attendance(
    val attendance_id: String? = null,
    val nip: String? = null,
    val site_id: String? = null,
    val shift_id: String? = null,
    val shift_date: String? = null,
    val check_in_time: String? = null,
    val check_out_time: String? = null,
    val duration_minutes: String? = null,
    val check_in_status: String? = null,
    val review_status: String? = null,
    val need_review: Boolean? = null
)

data class LeaveRequest(
    val request_id: String? = null,
    val nip: String? = null,
    val site_id: String? = null,
    val type: String? = null,
    val start_date: String? = null,
    val end_date: String? = null,
    val reason: String? = null,
    val attachment_url: String? = null,
    val status: String? = null,
    val decision_note: String? = null,
    val created_at: String? = null
)

data class Checkpoint(
    val checkpoint_id: String? = null,
    val site_id: String? = null,
    val checkpoint_name: String? = null,
    val qr_code: String? = null
)

data class PatrolLog(
    val log_id: String? = null,
    val nip: String? = null,
    val site_id: String? = null,
    val checkpoint_id: String? = null,
    val photo_url: String? = null,
    val note: String? = null,
    val urgency: String? = null,
    val created_time: String? = null,
    val verify_status: String? = null
)

data class Payslip(
    val payslip_id: String? = null,
    val nip: String? = null,
    val period: String? = null,
    val basic: Double? = null,
    val allowance: Double? = null,
    val shift_incentive: Double? = null,
    val deduction: Double? = null,
    val net: Double? = null,
    val pdf_url: String? = null
)

data class PendingApprovals(
    val attendance: List<Attendance>? = null,
    val leave: List<LeaveRequest>? = null,
    val patrol: List<PatrolLog>? = null
)
