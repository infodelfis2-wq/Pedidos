package com.delfim.tikebar.asaas

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Guarda a API Key do Asaas de forma criptografada no dispositivo.
 * Nunca coloque a chave direto no código-fonte.
 */
object AsaasConfig {

    private const val PREFS_NAME = "asaas_prefs_seguro"
    private const val KEY_API_KEY = "api_key"
    private const val KEY_AMBIENTE = "ambiente" // "sandbox" ou "producao"
    private const val KEY_WALLET_ID = "wallet_id" // opcional, para split/recebimento
    private const val KEY_CLIENTE_AVULSO_ID = "cliente_avulso_id"

    private fun prefs(context: Context) = EncryptedSharedPreferences.create(
        context,
        PREFS_NAME,
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun salvarApiKey(context: Context, apiKey: String, ambienteProducao: Boolean) {
        prefs(context).edit()
            .putString(KEY_API_KEY, apiKey)
            .putString(KEY_AMBIENTE, if (ambienteProducao) "producao" else "sandbox")
            .apply()
    }

    fun apiKey(context: Context): String? = prefs(context).getString(KEY_API_KEY, null)

    fun ambienteProducao(context: Context): Boolean =
        prefs(context).getString(KEY_AMBIENTE, "sandbox") == "producao"

    fun estaConfigurado(context: Context): Boolean = !apiKey(context).isNullOrBlank()

    fun baseUrl(context: Context): String =
        if (ambienteProducao(context)) "https://api.asaas.com/v3/" else "https://sandbox.asaas.com/api/v3/"

    fun clienteAvulsoId(context: Context): String? =
        prefs(context).getString("$KEY_CLIENTE_AVULSO_ID:${ambienteChave(context)}", null)

    fun salvarClienteAvulsoId(context: Context, id: String) {
        prefs(context).edit()
            .putString("$KEY_CLIENTE_AVULSO_ID:${ambienteChave(context)}", id)
            .apply()
    }

    private fun ambienteChave(context: Context) = if (ambienteProducao(context)) "producao" else "sandbox"

    fun limparConfiguracao(context: Context) {
        prefs(context).edit().clear().apply()
    }
}
