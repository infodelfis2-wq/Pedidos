package com.delfim.tikebar.print

import android.content.Context
import com.dantsu.escposprinter.EscPosPrinter
import com.dantsu.escposprinter.connection.bluetooth.BluetoothConnection
import com.dantsu.escposprinter.connection.bluetooth.BluetoothPrintersConnections
import com.delfim.tikebar.data.Comanda
import com.delfim.tikebar.data.ComandaItem
import java.text.SimpleDateFormat
import java.util.*

/**
 * Encapsula a impressão do tique em impressora térmica ESC/POS via Bluetooth.
 * Usa a lib DantSu/ESCPOS-ThermalPrinter-Android.
 */
object ImpressoraHelper {

    private const val PREFS = "tikebar_prefs"
    private const val KEY_IMPRESSORA_MAC = "impressora_mac"

    fun salvarImpressoraSelecionada(context: Context, mac: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_IMPRESSORA_MAC, mac).apply()
    }

    fun impressoraSelecionada(context: Context): String? {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_IMPRESSORA_MAC, null)
    }

    /** Lista os dispositivos Bluetooth pareados que podem ser impressoras. */
    fun listarImpressorasPareadas(context: Context): List<BluetoothConnection> {
        return BluetoothPrintersConnections(context).list?.toList() ?: emptyList()
    }

    private fun conexaoSalva(context: Context): BluetoothConnection? {
        val mac = impressoraSelecionada(context) ?: return null
        return listarImpressorasPareadas(context).firstOrNull { it.device?.address == mac }
    }

    /**
     * Imprime o tique de fechamento da comanda (ou de retirada, se comanda.retirada).
     * Lança exceção se nenhuma impressora estiver configurada/conectada — trate no chamador.
     */
    fun imprimirTique(
        context: Context,
        comanda: Comanda,
        itens: List<ComandaItem>,
        subtotal: Double,
        total: Double,
        formaPagamento: String? = null
    ) {
        val conexao = conexaoSalva(context)
            ?: throw IllegalStateException("Nenhuma impressora configurada. Vá em Impressoras e selecione uma.")

        val impressora = EscPosPrinter(conexao, 203, 48f, 32)

        val sb = StringBuilder()
        sb.append("[C]<font size='big'>TIKE BAR</font>\n")

        if (comanda.retirada) {
            sb.append("[C]<font size='big'>*** RETIRADA NO BALCAO ***</font>\n")
            sb.append("[C]Numero do pedido: <b>#${comanda.id}</b>\n")
        }

        sb.append("[C]--------------------------------\n")
        sb.append("[L]${if (comanda.retirada) "Cliente" else "Comanda"}: <b>${comanda.identificacao}</b>\n")
        sb.append("[L]${formatarData(System.currentTimeMillis())}\n")
        sb.append("[C]--------------------------------\n")

        for (item in itens) {
            val subtotalItem = item.precoUnitario * item.quantidade
            sb.append("[L]${item.quantidade}x ${item.nomeProduto}[R]${formatarMoeda(subtotalItem)}\n")
        }

        sb.append("[C]--------------------------------\n")

        if (comanda.taxaServicoPercentual > 0.0) {
            sb.append("[L]Subtotal[R]${formatarMoeda(subtotal)}\n")
            sb.append("[L]Taxa de servico (${formatarPercentual(comanda.taxaServicoPercentual)}%)[R]${formatarMoeda(total - subtotal)}\n")
        }

        sb.append("[L]<b>TOTAL</b>[R]<b>${formatarMoeda(total)}</b>\n")
        if (formaPagamento != null) {
            sb.append("[L]Pagamento: <b>${nomeExibicaoPagamento(formaPagamento)}</b>\n")
        }
        sb.append("[C]--------------------------------\n")

        if (comanda.retirada) {
            sb.append("[C]Apresente este tique no balcao\n")
            sb.append("[C]para retirar seu pedido.\n")
        } else {
            sb.append("[C]Obrigado pela preferencia!\n")
        }
        sb.append("\n\n")

        impressora.printFormattedText(sb.toString())
    }

    private fun nomeExibicaoPagamento(forma: String): String = when (forma) {
        "DINHEIRO" -> "Dinheiro"
        "CARTAO" -> "Cartão"
        "PIX" -> "PIX"
        else -> forma
    }

    private fun formatarPercentual(valor: Double): String =
        if (valor == valor.toLong().toDouble()) valor.toLong().toString() else valor.toString()

    private fun formatarMoeda(valor: Double): String {
        return String.format(Locale("pt", "BR"), "R$ %.2f", valor)
    }

    private fun formatarData(millis: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR"))
        return sdf.format(Date(millis))
    }
}
