package com.delfim.tikebar.mercadopago

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

object MercadoPagoConfig {

    private const val PREFS_NAME = "mp_prefs_seguro"
    private const val KEY_ACCESS_TOKEN = "access_token"

    private fun prefs(context: Context) = EncryptedSharedPreferences.create(
        context,
        PREFS_NAME,
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun salvarAccessToken(context: Context, token: String) {
        prefs(context).edit().putString(KEY_ACCESS_TOKEN, token).apply()
    }

    fun accessToken(context: Context): String? = prefs(context).getString(KEY_ACCESS_TOKEN, null)

    fun estaConfigurado(context: Context): Boolean = !accessToken(context).isNullOrBlank()

    /** O token do MP indica o ambiente pelo prefixo: TEST-... (sandbox) ou APP_USR-... (produção). */
    fun ehAmbienteTeste(context: Context): Boolean = accessToken(context)?.startsWith("TEST-") == true

    fun limparConfiguracao(context: Context) {
        prefs(context).edit().clear().apply()
    }
}
