package com.delfim.tikebar.util

import android.content.Context

enum class GatewayPix { ASAAS, MERCADOPAGO }

object AppConfig {

    private const val PREFS = "app_config_prefs"
    private const val KEY_TAXA_SERVICO = "taxa_servico_percentual"
    private const val KEY_GATEWAY_PADRAO = "gateway_padrao"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun taxaServicoPercentual(context: Context): Double =
        prefs(context).getFloat(KEY_TAXA_SERVICO, 0f).toDouble()

    fun salvarTaxaServico(context: Context, percentual: Double) {
        prefs(context).edit().putFloat(KEY_TAXA_SERVICO, percentual.toFloat()).apply()
    }

    fun gatewayPadrao(context: Context): GatewayPix {
        val nome = prefs(context).getString(KEY_GATEWAY_PADRAO, GatewayPix.ASAAS.name)
        return runCatching { GatewayPix.valueOf(nome ?: GatewayPix.ASAAS.name) }.getOrDefault(GatewayPix.ASAAS)
    }

    fun salvarGatewayPadrao(context: Context, gateway: GatewayPix) {
        prefs(context).edit().putString(KEY_GATEWAY_PADRAO, gateway.name).apply()
    }
}
