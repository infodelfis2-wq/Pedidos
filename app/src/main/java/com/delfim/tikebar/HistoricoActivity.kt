package com.delfim.tikebar

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.delfim.tikebar.data.AppDatabase
import com.delfim.tikebar.data.Comanda
import com.delfim.tikebar.databinding.ActivityHistoricoBinding
import com.delfim.tikebar.databinding.ItemComandaAbertaBinding
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

class HistoricoActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHistoricoBinding
    private val db by lazy { AppDatabase.getInstance(this) }
    private lateinit var adapter: HistoricoAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoricoBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "Histórico"

        adapter = HistoricoAdapter()
        binding.recyclerHistorico.layoutManager = LinearLayoutManager(this)
        binding.recyclerHistorico.adapter = adapter

        lifecycleScope.launch {
            db.comandaDao().listarFechadasRecentes().collect { lista ->
                val comTotais = lista.map { comanda ->
                    val subtotal = db.comandaDao().subtotalComanda(comanda.id)
                    val total = subtotal * (1 + comanda.taxaServicoPercentual / 100.0)
                    comanda to total
                }
                adapter.submeter(comTotais)
                binding.txtVazio.visibility = if (lista.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    class HistoricoAdapter : RecyclerView.Adapter<HistoricoAdapter.VH>() {
        private var lista: List<Pair<Comanda, Double>> = emptyList()

        fun submeter(nova: List<Pair<Comanda, Double>>) {
            lista = nova
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val binding = ItemComandaAbertaBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return VH(binding)
        }

        override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(lista[position])
        override fun getItemCount() = lista.size

        class VH(private val binding: ItemComandaAbertaBinding) : RecyclerView.ViewHolder(binding.root) {
            fun bind(par: Pair<Comanda, Double>) {
                val (comanda, total) = par
                val nf = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
                val sdf = SimpleDateFormat("dd/MM HH:mm", Locale("pt", "BR"))
                binding.txtIdentificacao.text = if (comanda.retirada) "🥡 ${comanda.identificacao}" else comanda.identificacao
                val horaFechamento = comanda.fechadaEm?.let { sdf.format(Date(it)) } ?: "-"
                val forma = when (comanda.formaPagamento) {
                    "DINHEIRO" -> "Dinheiro"
                    "CARTAO" -> "Cartão"
                    "PIX" -> "PIX"
                    else -> "-"
                }
                binding.txtHoraAbertura.text = "Fechada às $horaFechamento · ${nf.format(total)} · $forma"
            }
        }
    }
}
