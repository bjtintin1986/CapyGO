package com.capy.android

import android.content.Context

class Prefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("capy_prefs", Context.MODE_PRIVATE)

    var apiKey: String?
        get() = sp.getString("api_key", null)?.takeIf { it.isNotBlank() }
        set(value) = sp.edit().putString("api_key", value).apply()

    var email: String
        get() = sp.getString("email", "") ?: ""
        set(value) = sp.edit().putString("email", value).apply()

    var selectedProjectId: String?
        get() = sp.getString("selected_project", null)
        set(value) = sp.edit().putString("selected_project", value).apply()
}
