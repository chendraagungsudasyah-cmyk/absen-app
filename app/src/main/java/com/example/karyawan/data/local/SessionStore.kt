package com.example.karyawan.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "session")

data class Session(
    val token: String,
    val nip: String,
    val name: String,
    val role: String,
    val sites: List<String>
)

sealed interface SessionState {
    data object Loading : SessionState
    data object Unauthenticated : SessionState
    data class Authenticated(val session: Session) : SessionState
}

/**
 * Menyimpan token sesi di DataStore Preferences.
 */
class SessionStore(private val context: Context) {
    private object Keys {
        val TOKEN = stringPreferencesKey("token")
        val NIP = stringPreferencesKey("nip")
        val NAME = stringPreferencesKey("name")
        val ROLE = stringPreferencesKey("role")
        val SITES = stringPreferencesKey("sites")
    }

    val session: Flow<Session?> = context.sessionDataStore.data.map { p ->
        p[Keys.TOKEN]?.takeIf { it.isNotBlank() }?.let {
            Session(
                token = it,
                nip = p[Keys.NIP].orEmpty(),
                name = p[Keys.NAME].orEmpty(),
                role = p[Keys.ROLE].orEmpty(),
                sites = p[Keys.SITES].orEmpty().split(',').filter { s -> s.isNotBlank() }
            )
        }
    }

    val sessionState: Flow<SessionState> = session.map { s ->
        if (s == null) SessionState.Unauthenticated else SessionState.Authenticated(s)
    }

    suspend fun save(s: Session) {
        context.sessionDataStore.edit { p ->
            p[Keys.TOKEN] = s.token
            p[Keys.NIP] = s.nip
            p[Keys.NAME] = s.name
            p[Keys.ROLE] = s.role
            p[Keys.SITES] = s.sites.joinToString(",")
        }
    }

    suspend fun clear() {
        context.sessionDataStore.edit { it.clear() }
    }

    suspend fun token(): String? = session.first()?.token
}
