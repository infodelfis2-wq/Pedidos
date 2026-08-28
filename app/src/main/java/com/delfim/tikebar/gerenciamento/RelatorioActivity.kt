package com.delfim.tikebar.gerenciamento

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.delfim.tikebar.data.AppDatabase
import com.delfim.tikebar.databinding.ActivityRelatorioBinding
import com.delfim.tikebar.sessao.Sessao
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.*

class RelatorioActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRelatorioBinding
    private val db by lazy { AppDatabase.getInstance(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!Sessao.ehAdmin()) {
            finish()
            return
        }

        binding = ActivityRelatorioBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "Relatório de vendas"

        binding.btnHoje.setOnClickListener { carregarRelatorio(dias = 1) }
        binding.btn7Dias.setOnClickListener { carregarRelatorio(dias = 7) }
        binding.btn30Dias.setOnClickListener { carregarRelatorio(dias = 30) }

        carregarRelatorio(dias = 1)
    }

    private fun carregarRelatorio(dias: Int) {
        val fim = System.currentTimeMillis()
        val inicio: Long = if (dias == 1) {
            val calendario = Calendar.getInstance()
            calendario.set(Calendar.HOUR_OF_DAY, 0)
            calendario.set(Calendar.MINUTE, 0)
            calendario.set(Calendar.SECOND, 0)
            calendario.set(Calendar.MILLISECOND, 0)
            calendario.timeInMillis
        } else {
            fim - dias.toLong() * 24 * 60 * 60 * 1000
        }

        lifecycleScope.launch {
            val porForma = db.comandaDao().totaisPorFormaPagamento(inicio, fim)
            val porAtendente = db.comandaDao().totaisPorAtendente(inicio, fim)
            val totalTaxa = db.comandaDao().totalTaxaServico(inicio, fim)
            val totalGeral = porForma.sumOf { it.total }

            val nf = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
            binding.txtTotalGeral.text = "Total vendido: ${nf.format(totalGeral)}"
            binding.txtTotalTaxaServico.text = "Incluindo ${nf.format(totalTaxa)} de taxa de serviço"

            binding.containerFormaPagamento.removeAllViews()
            if (porForma.isEmpty()) {
                binding.containerFormaPagamento.addView(criarLinha("Nenhuma venda no período."))
            }
            for (item in porForma) {
                val nomeForma = when (item.formaPagamento) {
                    "DINHEIRO" -> "Dinheiro"
                    "CARTAO" -> "Cartão"
                    "PIX" -> "PIX"
                    else -> "Não informado"
                }
                binding.containerFormaPagamento.addView(
                    criarLinha("$nomeForma (${item.quantidade}) — ${nf.format(item.total)}")
                )
            }

            binding.containerAtendente.removeAllViews()
            if (porAtendente.isEmpty()) {
                binding.containerAtendente.addView(criarLinha("Nenhuma venda no período."))
            }
            for (item in porAtendente) {
                val nome = item.nomeUsuario ?: "Não informado"
                binding.containerAtendente.addView(
                    criarLinha("$nome (${item.quantidade}) — ${nf.format(item.total)}")
                )
            }
        }
    }

    private fun criarLinha(texto: String): TextView {
        return TextView(this).apply {
            text = texto
            setPadding(0, 8, 0, 8)
        }
    }
}
