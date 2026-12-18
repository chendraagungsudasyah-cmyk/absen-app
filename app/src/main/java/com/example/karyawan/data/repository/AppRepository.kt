package com.example.karyawan.data.repository

import com.example.karyawan.BuildConfig
import com.example.karyawan.data.local.Session
import com.example.karyawan.data.local.SessionStore
import com.example.karyawan.data.model.*
import com.example.karyawan.data.remote.ApiService
import com.example.karyawan.util.DeviceFix
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import com.google.gson.JsonParseException
import com.google.gson.reflect.TypeToken
import retrofit2.HttpException
import java.io.IOException

class ApiException(message: String) : Exception(message)

class AppRepository(
    private val api: ApiService,
    private val session: SessionStore
) {
    private val gson = Gson()

    private fun validateConfig() {
        val url = BuildConfig.API_BASE_URL
        val key = BuildConfig.API_KEY
        if (url.isBlank() || url.contains("GANTI_DEPLOYMENT_ID") ||
            key.isBlank() || key == "GANTI_API_KEY"
        ) {
            throw ApiException(
                "Konfigurasi GAS belum diatur. Isi API_BASE_URL dan API_KEY di panel Secrets AI Studio."
            )
        }
    }

    /** Kirim satu action ke GAS. Melempar ApiException jika ok = false. */
    suspend fun call(action: String, params: Map<String, Any?> = emptyMap()): JsonElement {
        validateConfig()
        val body = JsonObject().apply {
            addProperty("apiKey", BuildConfig.API_KEY)
            addProperty("action", action)
            session.token()?.let { addProperty("token", it) }
            params.forEach { (k, v) ->
                when (v) {
                    null -> Unit
                    is Number -> addProperty(k, v)
                    is Boolean -> addProperty(k, v)
                    else -> addProperty(k, v.toString())
                }
            }
        }
        val env = try {
            api.call(body)
        } catch (e: HttpException) {
            throw ApiException("Server GAS mengembalikan HTTP ${e.code()}. Periksa URL deployment.")
        } catch (e: JsonParseException) {
            throw ApiException("Respons server bukan JSON yang valid. Pastikan Web App GAS aktif.")
        } catch (e: IOException) {
            throw ApiException("Gagal terhubung ke server. Periksa koneksi internet Anda.")
        }
        if (!env.ok) throw ApiException(env.error ?: "Permintaan gagal")
        return env.data ?: JsonNull.INSTANCE
    }

    fun <T> parse(json: JsonElement, type: TypeToken<T>): T = gson.fromJson(json, type.type)

    suspend inline fun <reified T> request(action: String, params: Map<String, Any?> = emptyMap()): T =
        parse(call(action, params), object : TypeToken<T>() {})

    // ---- Auth ----
    suspend fun login(nip: String, pin: String): LoginResult {
        val r: LoginResult = request("login", mapOf("nip" to nip, "pin" to pin))
        session.save(
            Session(
                token = r.token.orEmpty(),
                nip = r.nip.orEmpty(),
                name = r.name.orEmpty(),
                role = r.role.orEmpty(),
                sites = r.sites.orEmpty()
            )
        )
        return r
    }

    suspend fun logout() = session.clear()

    // ---- Absensi ----
    suspend fun shifts(): List<Shift> = request("listShifts")

    suspend fun myAttendance(month: String): List<Attendance> =
        request("myAttendance", mapOf("month" to month))

    suspend fun checkIn(siteId: String, shiftId: String, fix: DeviceFix, photoBase64: String?): CheckInResult =
        request(
            "checkIn", mapOf(
                "site_id" to siteId,
                "shift_id" to shiftId,
                "lat" to fix.lat,
                "lng" to fix.lng,
                "accuracy" to fix.accuracy,
                "mock_flag" to fix.mock,
                "photoBase64" to photoBase64
            )
        )

    suspend fun checkOut(siteId: String, fix: DeviceFix, photoBase64: String?): CheckOutResult =
        request(
            "checkOut", mapOf(
                "site_id" to siteId,
                "lat" to fix.lat,
                "lng" to fix.lng,
                "photoBase64" to photoBase64
            )
        )

    // ---- Cuti & koreksi ----
    suspend fun myLeave(): List<LeaveRequest> = request("myLeave")

    suspend fun submitLeave(
        siteId: String, type: String, start: String, end: String, reason: String, attachmentBase64: String?
    ): LeaveRequest = request(
        "submitLeave", mapOf(
            "site_id" to siteId,
            "type" to type,
            "start_date" to start,
            "end_date" to end,
            "reason" to reason,
            "attachmentBase64" to attachmentBase64
        )
    )

    // ---- Patroli ----
    suspend fun checkpoints(siteId: String): List<Checkpoint> =
        request("listCheckpoints", mapOf("site_id" to siteId))

    suspend fun submitPatrol(
        siteId: String, checkpointId: String?, note: String, urgency: String, fix: DeviceFix?, photoBase64: String?
    ): PatrolLog = request(
        "submitPatrol", mapOf(
            "site_id" to siteId,
            "checkpoint_id" to checkpointId,
            "note" to note,
            "urgency" to urgency,
            "lat" to fix?.lat,
            "lng" to fix?.lng,
            "photoBase64" to photoBase64
        )
    )

    // ---- Slip gaji ----
    suspend fun myPayslips(): List<Payslip> = request("myPayslips")

    // ---- Approval (Supervisor & Admin) ----
    suspend fun pendingApprovals(): PendingApprovals = request("pendingApprovals")

    suspend fun decideAttendance(id: String, approve: Boolean, note: String): JsonObject =
        request(
            "decideAttendance", mapOf(
                "attendance_id" to id,
                "decision" to if (approve) "APPROVE" else "REJECT",
                "note" to note
            )
        )

    suspend fun decideLeave(id: String, approve: Boolean, note: String): JsonObject =
        request(
            "decideLeave", mapOf(
                "request_id" to id,
                "decision" to if (approve) "APPROVE" else "REJECT",
                "note" to note
            )
        )
}
