package com.delfim.tikebar.pagamento

data class CobrancaPixGerada(
    val paymentId: String,
    val qrCodeBase64: String?, // pronto para decodificar e mostrar como imagem PNG
    val copiaECola: String?
)

interface GatewayPagamentoPix {
    val nomeGateway: String // "ASAAS" ou "MERCADOPAGO", salvo na comanda

    suspend fun gerarCobrancaPix(valor: Double, descricao: String): CobrancaPixGerada
    suspend fun statusPago(paymentId: String): Boolean

    suspend fun aguardarPagamento(
        paymentId: String,
        intervaloMs: Long = 4000,
        tentativasMaximas: Int = 90 // ~6 minutos
    ): Boolean {
        repeat(tentativasMaximas) {
            if (statusPago(paymentId)) return true
            kotlinx.coroutines.delay(intervaloMs)
        }
        return false
    }
}
