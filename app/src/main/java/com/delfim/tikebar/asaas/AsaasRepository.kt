package com.delfim.tikebar.asaas

import android.content.Context
import com.delfim.tikebar.pagamento.CobrancaPixGerada
import com.delfim.tikebar.pagamento.GatewayPagamentoPix
import java.text.SimpleDateFormat
import java.util.*

class AsaasRepository(private val context: Context) : GatewayPagamentoPix {

    override val nomeGateway = "ASAAS"

    private val api by lazy { AsaasClient.criarApi(context) }

    /**
     * Garante que exista um "cliente avulso" no Asaas para lançar as cobranças
     * do bar (não pedimos CPF do cliente final na comanda). Reaproveita o
     * mesmo cliente entre vendas, cacheado localmente por ambiente.
     */
    private suspend fun obterOuCriarClienteAvulso(): String {
        AsaasConfig.clienteAvulsoId(context)?.let { return it }

        val resposta = api.criarCliente(AsaasCustomerRequest(name = "Cliente Tike Bar"))
        if (!resposta.isSuccessful) {
            throw IllegalStateException("Erro ao criar cliente no Asaas: ${resposta.code()} ${resposta.errorBody()?.string()}")
        }
        val cliente = resposta.body() ?: throw IllegalStateException("Resposta vazia ao criar cliente no Asaas.")
        AsaasConfig.salvarClienteAvulsoId(context, cliente.id)
        return cliente.id
    }

    override suspend fun gerarCobrancaPix(valor: Double, descricao: String): CobrancaPixGerada {
        val clienteId = obterOuCriarClienteAvulso()
        val hoje = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        val respostaPagamento = api.criarCobranca(
            AsaasPaymentRequest(
                customer = clienteId,
                billingType = "PIX",
                value = valor,
                dueDate = hoje,
                description = descricao
            )
        )
        if (!respostaPagamento.isSuccessful) {
            throw IllegalStateException("Erro ao gerar cobrança PIX (Asaas): ${respostaPagamento.code()} ${respostaPagamento.errorBody()?.string()}")
        }
        val pagamento = respostaPagamento.body() ?: throw IllegalStateException("Resposta vazia ao gerar cobrança.")

        val respostaQr = api.buscarQrCodePix(pagamento.id)
        if (!respostaQr.isSuccessful) {
            throw IllegalStateException("Cobrança criada, mas falhou ao buscar QR code: ${respostaQr.code()}")
        }
        val qr = respostaQr.body()

        return CobrancaPixGerada(
            paymentId = pagamento.id,
            qrCodeBase64 = qr?.encodedImage,
            copiaECola = qr?.payload
        )
    }

    override suspend fun statusPago(paymentId: String): Boolean {
        val resposta = api.consultarCobranca(paymentId)
        if (!resposta.isSuccessful) return false
        val status = resposta.body()?.status ?: return false
        return status in STATUS_PAGOS
    }
}
