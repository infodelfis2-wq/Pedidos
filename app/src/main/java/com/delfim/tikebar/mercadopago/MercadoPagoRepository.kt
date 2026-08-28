package com.delfim.tikebar.mercadopago

import android.content.Context
import com.delfim.tikebar.pagamento.CobrancaPixGerada
import com.delfim.tikebar.pagamento.GatewayPagamentoPix
import java.util.*

class MercadoPagoRepository(private val context: Context) : GatewayPagamentoPix {

    override val nomeGateway = "MERCADOPAGO"

    private val api by lazy { MercadoPagoClient.criarApi(context) }

    override suspend fun gerarCobrancaPix(valor: Double, descricao: String): CobrancaPixGerada {
        val chaveIdempotencia = UUID.randomUUID().toString()

        val resposta = api.criarPagamento(
            chaveIdempotencia,
            MpPaymentRequest(
                transactionAmount = valor,
                description = descricao,
                payer = MpPayerRequest(email = "cliente@tikebar.local")
            )
        )
        if (!resposta.isSuccessful) {
            throw IllegalStateException("Erro ao gerar cobrança PIX (Mercado Pago): ${resposta.code()} ${resposta.errorBody()?.string()}")
        }
        val pagamento = resposta.body() ?: throw IllegalStateException("Resposta vazia ao gerar cobrança.")
        val dadosTransacao = pagamento.pointOfInteraction?.transactionData

        return CobrancaPixGerada(
            paymentId = pagamento.id.toString(),
            qrCodeBase64 = dadosTransacao?.qrCodeBase64,
            copiaECola = dadosTransacao?.qrCode
        )
    }

    override suspend fun statusPago(paymentId: String): Boolean {
        val resposta = api.consultarPagamento(paymentId.toLong())
        if (!resposta.isSuccessful) return false
        val status = resposta.body()?.status ?: return false
        return status in MP_STATUS_PAGOS
    }
}
