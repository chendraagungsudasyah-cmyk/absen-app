package com.example.karyawan

import android.app.Application
import android.content.Context
import com.example.karyawan.data.local.SessionStore
import com.example.karyawan.data.remote.ApiClient
import com.example.karyawan.data.repository.AppRepository
import com.example.karyawan.util.LocationHelper

class KaryawanApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** Dependency sederhana tanpa Hilt, cukup untuk skala aplikasi ini. */
class AppContainer(context: Context) {
    val session = SessionStore(context)
    val repository = AppRepository(ApiClient.service, session)
    val location = LocationHelper(context)
}
