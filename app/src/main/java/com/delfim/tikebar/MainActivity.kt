package com.delfim.tikebar

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.delfim.tikebar.data.AppDatabase
import com.delfim.tikebar.data.Comanda
import com.delfim.tikebar.databinding.ActivityMainBinding
import com.delfim.tikebar.databinding.DialogNovaComandaBinding
import com.delfim.tikebar.gerenciamento.GerenciamentoActivity
import com.delfim.tikebar.sessao.Sessao
import com.delfim.tikebar.ui.ComandaAbertaAdapter
import com.delfim.tikebar.util.AppConfig
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: ComandaAbertaAdapter
    private val db by lazy { AppDatabase.getInstance(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Sessao.usuarioAtual == null) {
            // sessão perdida (ex: processo recriado) — manda de volta pro login
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "${getString(R.string.app_name)} — ${Sessao.usuarioAtual?.nome}"

        adapter = ComandaAbertaAdapter { comanda -> abrirComanda(comanda.id) }
        binding.recyclerComandas.layoutManager = GridLayoutManager(this, 2)
        binding.recyclerComandas.adapter = adapter

        binding.fabNovaComanda.setOnClickListener { mostrarDialogoNovaComanda() }

        lifecycleScope.launch {
            db.comandaDao().listarAbertas().collect { lista ->
                adapter.submitList(lista)
                binding.txtVazio.visibility = if (lista.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    private fun mostrarDialogoNovaComanda() {
        val dialogBinding = DialogNovaComandaBinding.inflate(LayoutInflater.from(this))

        dialogBinding.checkRetirada.setOnCheckedChangeListener { _, marcado ->
            dialogBinding.edtIdentificacao.hint = if (marcado) {
                "Nome do cliente (opcional)"
            } else {
                "Mesa 3, João, Comanda 12..."
            }
        }

        AlertDialog.Builder(this)
            .setTitle("Nova venda")
            .setView(dialogBinding.root)
            .setPositiveButton("Abrir") { _, _ ->
                val retirada = dialogBinding.checkRetirada.isChecked
                var identificacao = dialogBinding.edtIdentificacao.text.toString().trim()
                if (identificacao.isEmpty()) {
                    identificacao = if (retirada) "Retirada" else return@setPositiveButton
                }

                val usuario = Sessao.usuarioAtual
                lifecycleScope.launch {
                    val taxa = if (retirada) 0.0 else AppConfig.taxaServicoPercentual(this@MainActivity)
                    val id = db.comandaDao().abrir(
                        Comanda(
                            identificacao = identificacao,
                            retirada = retirada,
                            taxaServicoPercentual = taxa,
                            usuarioId = usuario?.id,
                            nomeUsuario = usuario?.nome
                        )
                    )
                    abrirComanda(id)
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun abrirComanda(comandaId: Long) {
        val intent = Intent(this, ComandaActivity::class.java)
        intent.putExtra(ComandaActivity.EXTRA_COMANDA_ID, comandaId)
        startActivity(intent)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        val admin = Sessao.ehAdmin()
        menu.findItem(R.id.menu_produtos)?.isVisible = admin
        menu.findItem(R.id.menu_configuracoes)?.isVisible = admin
        menu.findItem(R.id.menu_gerenciamento)?.isVisible = admin
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.menu_produtos -> startActivity(Intent(this, CadastroProdutoActivity::class.java))
            R.id.menu_impressoras -> startActivity(Intent(this, ImpressorasActivity::class.java))
            R.id.menu_historico -> startActivity(Intent(this, HistoricoActivity::class.java))
            R.id.menu_configuracoes -> startActivity(Intent(this, ConfiguracoesActivity::class.java))
            R.id.menu_gerenciamento -> startActivity(Intent(this, GerenciamentoActivity::class.java))
            R.id.menu_sair -> {
                Sessao.sair(this)
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }
        }
        return true
    }
}
