package com.example.karyawan.util

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.os.Build
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class DeviceFix(val lat: Double, val lng: Double, val accuracy: Double, val mock: Boolean)

class LocationHelper(context: Context) {
    private val client = LocationServices.getFusedLocationProviderClient(context)

    /** Ambil lokasi sekarang. Izin ACCESS_FINE_LOCATION harus sudah diberikan sebelum dipanggil. */
    @SuppressLint("MissingPermission")
    suspend fun current(): DeviceFix = suspendCancellableCoroutine { cont ->
        val cts = CancellationTokenSource()
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
            .addOnSuccessListener { loc: Location? ->
                if (loc == null) cont.resumeWithException(IllegalStateException("Lokasi tidak tersedia. Aktifkan GPS."))
                else cont.resume(DeviceFix(loc.latitude, loc.longitude, loc.accuracy.toDouble(), isMock(loc)))
            }
            .addOnFailureListener { cont.resumeWithException(it) }
        cont.invokeOnCancellation { cts.cancel() }
    }

    @Suppress("DEPRECATION")
    private fun isMock(loc: Location): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) loc.isMock else loc.isFromMockProvider
}
