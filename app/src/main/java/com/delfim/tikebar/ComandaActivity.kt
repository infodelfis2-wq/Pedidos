package com.delfim.tikebar

import android.Manifest
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Bundle
import android.util.Base64
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.delfim.tikebar.data.AppDatabase
import com.delfim.tikebar.data.Comanda
import com.delfim.tikebar.data.ComandaItem
import com.delfim.tikebar.data.Produto
import com.delfim.tikebar.databinding.ActivityComandaBinding
import com.delfim.tikebar.databinding.DialogPagamentoPixBinding
import com.delfim.tikebar.pagamento.GatewayFactory
import com.delfim.tikebar.print.ImpressoraHelper
import com.delfim.tikebar.ui.ComandaItemAdapter
import com.delfim.tikebar.ui.ProdutoGridAdapter
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import java.text.NumberFormat
import java.util.*

class ComandaActivity : AppCompatActivity() {

    private lateinit var binding: ActivityComandaBinding
    private val db by lazy { AppDatabase.getInstance(this) }
    private var comandaId: Long = -1
    private var comandaAtual: Comanda? = null

    private lateinit var produtoAdapter: ProdutoGridAdapter
    private lateinit var itemAdapter: ComandaItemAdapter
    private var subtotalAtual: Double = 0.0
    private var totalAtual: Double = 0.0

    private var formaPagamentoPendente: String? = null
    private var gatewayPendente: String? = null
    private var idCobrancaPendente: String? = null
    private var jobPolling: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityComandaBinding.inflate(layoutInflater)
        setContentView(binding.root)

        comandaId = intent.getLongExtra(EXTRA_COMANDA_ID, -1)
        if (comandaId == -1L) {
            finish()
            return
        }

        setSupportActionBar(binding.toolbar)

        produtoAdapter = ProdutoGridAdapter { produto -> mostrarDialogoQuantidade(produto) }
        binding.recyclerProdutos.layoutManager = GridLayoutManager(this, 3)
        binding.recyclerProdutos.adapter = produtoAdapter

        itemAdapter = ComandaItemAdapter { item -> removerItem(item) }
        binding.recyclerItens.layoutManager = LinearLayoutManager(this)
        binding.recyclerItens.adapter = itemAdapter

        binding.btnFecharImprimir.setOnClickListener { escolherFormaPagamento() }

        carregarComanda()
        carregarProdutos()
        carregarItens()
    }

    private fun carregarComanda() {
        lifecycleScope.launch {
            val comanda = db.comandaDao().buscarPorId(comandaId)
            comandaAtual = comanda
            val rotulo = if (comanda?.retirada == true) "Retirada — ${comanda.identificacao}" else comanda?.identificacao
            supportActionBar?.title = rotulo ?: "Comanda"
            recalcularTotais()
        }
    }

    private fun carregarProdutos() {
        lifecycleScope.launch {
            db.produtoDao().listarAtivos().collect { lista -> produtoAdapter.submitList(lista) }
        }
    }

    private fun carregarItens() {
        lifecycleScope.launch {
            db.comandaDao().listarItens(comandaId).collect { lista ->
                itemAdapter.submitList(lista)
                subtotalAtual = lista.sumOf { it.precoUnitario * it.quantidade }
                recalcularTotais()
            }
        }
    }

    private fun recalcularTotais() {
        val taxa = comandaAtual?.taxaServicoPercentual ?: 0.0
        totalAtual = subtotalAtual * (1 + taxa / 100.0)

        val nf = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
        binding.txtTotal.text = if (taxa > 0.0) {
            "Subtotal: ${nf.format(subtotalAtual)}\nTaxa de serviço (${formatarPercentual(taxa)}%): ${nf.format(totalAtual - subtotalAtual)}\nTotal: ${nf.format(totalAtual)}"
        } else {
            "Total: ${nf.format(totalAtual)}"
        }
    }

    private fun formatarPercentual(valor: Double): String =
        if (valor == valor.toLong().toDouble()) valor.toLong().toString() else valor.toString()

    private fun mostrarDialogoQuantidade(produto: Produto) {
        val edt = EditText(this)
        edt.setText("1")
        edt.inputType = android.text.InputType.TYPE_CLASS_NUMBER

        AlertDialog.Builder(this)
            .setTitle(produto.nome)
            .setMessage("Quantidade:")
            .setView(edt)
            .setPositiveButton("Adicionar") { _, _ ->
                val qtd = edt.text.toString().toIntOrNull() ?: 1
                if (qtd > 0) adicionarItem(produto, qtd)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun adicionarItem(produto: Produto, quantidade: Int) {
        lifecycleScope.launch {
            db.comandaDao().inserirItem(
                ComandaItem(
                    comandaId = comandaId,
                    produtoId = produto.id,
                    nomeProduto = produto.nome,
                    precoUnitario = produto.preco,
                    quantidade = quantidade
                )
            )
        }
    }

    private fun removerItem(item: ComandaItem) {
        lifecycleScope.launch { db.comandaDao().excluirItem(item) }
    }

    // ---------------- Fechamento / pagamento ----------------

    private fun escolherFormaPagamento() {
        if (totalAtual <= 0.0) {
            Toast.makeText(this, "Adicione ao menos um item antes de fechar.", Toast.LENGTH_SHORT).show()
            return
        }

        val nf = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
        val nomeGateway = GatewayFactory.nomeGatewayPadraoExibicao(this)
        val opcoes = arrayOf("Dinheiro", "Cartão", "PIX ($nomeGateway)")

        AlertDialog.Builder(this)
            .setTitle("Forma de pagamento — Total: ${nf.format(totalAtual)}")
            .setItems(opcoes) { _, indice ->
                when (indice) {
                    0 -> confirmarPagamentoManual("DINHEIRO")
                    1 -> confirmarPagamentoManual("CARTAO")
                    2 -> iniciarPagamentoPix()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun confirmarPagamentoManual(forma: String) {
        val nf = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
        val nomeExibicao = if (forma == "DINHEIRO") "dinheiro" else "cartão"
        AlertDialog.Builder(this)
            .setTitle("Confirmar recebimento")
            .setMessage("Confirma que recebeu ${nf.format(totalAtual)} em $nomeExibicao?")
            .setPositiveButton("Confirmar") { _, _ ->
                formaPagamentoPendente = forma
                gatewayPendente = null
                idCobrancaPendente = null
                prosseguirParaImpressao()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun iniciarPagamentoPix() {
        if (!GatewayFactory.gatewayPadraoEstaConfigurado(this)) {
            Toast.makeText(
                this,
                "Configure a chave do gateway (${GatewayFactory.nomeGatewayPadraoExibicao(this)}) em Configurações.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val dialogBinding = DialogPagamentoPixBinding.inflate(layoutInflater)
        val nf = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
        dialogBinding.txtValor.text = nf.format(totalAtual)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Cobrança PIX — ${GatewayFactory.nomeGatewayPadraoExibicao(this)}")
            .setView(dialogBinding.root)
            .setNegativeButton("Cancelar") { _, _ -> jobPolling?.cancel() }
            .setCancelable(false)
            .create()
        dialog.show()

        val gateway = GatewayFactory.obterGatewayPadrao(applicationContext)

        jobPolling = lifecycleScope.launch {
            try {
                val comanda = comandaAtual
                val cobranca = gateway.gerarCobrancaPix(
                    valor = totalAtual,
                    descricao = "Tike Bar — ${comanda?.identificacao ?: "Comanda"}"
                )

                dialogBinding.progressGerando.visibility = View.GONE

                if (cobranca.qrCodeBase64 != null) {
                    val bytes = Base64.decode(cobranca.qrCodeBase64, Base64.DEFAULT)
                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    dialogBinding.imgQrCode.setImageBitmap(bitmap)
                    dialogBinding.imgQrCode.visibility = View.VISIBLE
                }

                if (cobranca.copiaECola != null) {
                    dialogBinding.btnCopiarCodigo.visibility = View.VISIBLE
                    dialogBinding.btnCopiarCodigo.setOnClickListener {
                        copiarParaAreaDeTransferencia(cobranca.copiaECola)
                    }
                }

                dialogBinding.txtStatus.text = "Aguardando pagamento..."

                val pago = gateway.aguardarPagamento(cobranca.paymentId)

                if (pago) {
                    dialogBinding.txtStatus.text = "Pagamento confirmado!"
                    formaPagamentoPendente = "PIX"
                    gatewayPendente = gateway.nomeGateway
                    idCobrancaPendente = cobranca.paymentId
                    dialog.dismiss()
                    prosseguirParaImpressao()
                } else {
                    dialogBinding.txtStatus.text = "Tempo esgotado sem confirmação. Confira depois no painel do gateway."
                }
            } catch (e: Exception) {
                dialogBinding.progressGerando.visibility = View.GONE
                dialogBinding.txtStatus.text = "Erro: ${e.message}"
            }
        }
    }

    private fun copiarParaAreaDeTransferencia(codigo: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Código Pix", codigo))
        Toast.makeText(this, "Código Pix copiado.", Toast.LENGTH_SHORT).show()
    }

    private fun prosseguirParaImpressao() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.BLUETOOTH_CONNECT), REQ_BLUETOOTH
            )
            return
        }
        executarFechamento()
    }

    private fun executarFechamento() {
        val forma = formaPagamentoPendente ?: return
        lifecycleScope.launch {
            val comanda = db.comandaDao().buscarPorId(comandaId) ?: return@launch
            val itens = db.comandaDao().listarItensSnapshot(comandaId)

            db.comandaDao().atualizarPagamento(
                comandaId = comandaId,
                formaPagamento = forma,
                statusPagamento = "PAGO",
                gatewayPix = gatewayPendente,
                idCobrancaExterna = idCobrancaPendente
            )

            try {
                ImpressoraHelper.imprimirTique(this@ComandaActivity, comanda, itens, subtotalAtual, totalAtual, forma)
            } catch (e: Exception) {
                Toast.makeText(
                    this@ComandaActivity,
                    "Não foi possível imprimir: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }

            db.comandaDao().fechar(comandaId)
            Toast.makeText(this@ComandaActivity, "Venda fechada.", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_BLUETOOTH && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            executarFechamento()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        jobPolling?.cancel()
    }

    companion object {
        const val EXTRA_COMANDA_ID = "extra_comanda_id"
        private const val REQ_BLUETOOTH = 501
    }
}
