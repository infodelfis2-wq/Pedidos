package com.delfim.tikebar.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "comandas")
data class Comanda(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val identificacao: String, // ex: "Mesa 3", nome do cliente, ou "Retirada"
    val retirada: Boolean = false, // true = venda avulsa/balcão, sem mesa; false = comanda de mesa
    val abertaEm: Long = System.currentTimeMillis(),
    val fechadaEm: Long? = null,
    val status: String = "ABERTA", // ABERTA, FECHADA
    val formaPagamento: String? = null, // DINHEIRO, CARTAO, PIX
    val gatewayPix: String? = null, // ASAAS ou MERCADOPAGO, quando formaPagamento = PIX
    val statusPagamento: String = "PENDENTE", // PENDENTE, PAGO
    val idCobrancaExterna: String? = null, // id da cobrança no gateway, quando PIX
    val taxaServicoPercentual: Double = 0.0, // % aplicado nesta comanda (0 = sem taxa, ex: em retiradas)
    val usuarioId: Long? = null, // atendente que abriu a comanda
    val nomeUsuario: String? = null // snapshot do nome, pra manter no histórico mesmo se o usuário for excluído
)
