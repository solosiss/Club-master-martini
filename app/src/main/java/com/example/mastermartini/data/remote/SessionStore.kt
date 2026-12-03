package com.example.mastermartini.data.remote

import android.content.Context

class SessionStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("mm_session", Context.MODE_PRIVATE)

    var token: String?
        get() = prefs.getString("token", null)
        set(value) { prefs.edit().putString("token", value).apply() }

    var rol: String?
        get() = prefs.getString("rol", null)
        set(value) { prefs.edit().putString("rol", value).apply() }

    var negocioId: Long?
        get() = if (prefs.contains("negocioId")) prefs.getLong("negocioId", -1L).takeIf { it >= 0 } else null
        set(value) {
            prefs.edit().apply {
                if (value == null) remove("negocioId") else putLong("negocioId", value)
            }.apply()
        }

    var verificado: Boolean
        get() = prefs.getBoolean("verificado", false)
        set(value) { prefs.edit().putBoolean("verificado", value).apply() }

    fun save(res: TokenResponse) {
        prefs.edit()
            .putString("token", res.token)
            .putString("rol", res.rol)
            .putBoolean("verificado", res.verificado)
            .apply {
                if (res.negocioId == null) remove("negocioId") else putLong("negocioId", res.negocioId)
            }
            .apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }
}