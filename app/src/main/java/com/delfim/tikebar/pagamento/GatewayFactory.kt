package com.delfim.tikebar.pagamento

import android.content.Context
import com.delfim.tikebar.asaas.AsaasConfig
import com.delfim.tikebar.asaas.AsaasRepository
import com.delfim.tikebar.mercadopago.MercadoPagoConfig
import com.delfim.tikebar.mercadopago.MercadoPagoRepository
import com.delfim.tikebar.util.AppConfig
import com.delfim.tikebar.util.GatewayPix

object GatewayFactory {

    /** Retorna o gateway padrão configurado, já pronto pra uso. */
    fun obterGatewayPadrao(context: Context): GatewayPagamentoPix {
        return when (AppConfig.gatewayPadrao(context)) {
            GatewayPix.ASAAS -> AsaasRepository(context.applicationContext)
            GatewayPix.MERCADOPAGO -> MercadoPagoRepository(context.applicationContext)
        }
    }

    fun gatewayPadraoEstaConfigurado(context: Context): Boolean {
        return when (AppConfig.gatewayPadrao(context)) {
            GatewayPix.ASAAS -> AsaasConfig.estaConfigurado(context)
            GatewayPix.MERCADOPAGO -> MercadoPagoConfig.estaConfigurado(context)
        }
    }

    fun nomeGatewayPadraoExibicao(context: Context): String = when (AppConfig.gatewayPadrao(context)) {
        GatewayPix.ASAAS -> "Asaas"
        GatewayPix.MERCADOPAGO -> "Mercado Pago"
    }
}
