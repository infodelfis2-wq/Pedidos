package com.delfim.tikebar.gerenciamento

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.delfim.tikebar.data.AppDatabase
import com.delfim.tikebar.data.Papel
import com.delfim.tikebar.data.Usuario
import com.delfim.tikebar.databinding.ActivityUsuariosBinding
import com.delfim.tikebar.databinding.DialogUsuarioBinding
import com.delfim.tikebar.databinding.ItemUsuarioGerenciamentoBinding
import com.delfim.tikebar.sessao.Sessao
import com.delfim.tikebar.util.SegurancaUtil
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect

class UsuariosActivity : AppCompatActivity() {

    private lateinit var binding: ActivityUsuariosBinding
    private val db by lazy { AppDatabase.getInstance(this) }
    private lateinit var adapter: UsuarioAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!Sessao.ehAdmin()) {
            finish()
            return
        }

        binding = ActivityUsuariosBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "Usuários e permissões"

        adapter = UsuarioAdapter(
            onEditar = { usuario -> mostrarDialogoUsuario(usuario) },
            onExcluir = { usuario -> confirmarExclusao(usuario) }
        )
        binding.recyclerUsuarios.layoutManager = LinearLayoutManager(this)
        binding.recyclerUsuarios.adapter = adapter

        binding.fabNovoUsuario.setOnClickListener { mostrarDialogoUsuario(null) }

        lifecycleScope.launch {
            db.usuarioDao().listarTodos().collect { lista -> adapter.submitLista(lista) }
        }
    }

    private fun mostrarDialogoUsuario(usuarioExistente: Usuario?) {
        val dialogBinding = DialogUsuarioBinding.inflate(layoutInflater)

        if (usuarioExistente != null) {
            dialogBinding.edtNome.setText(usuarioExistente.nome)
            dialogBinding.switchAdmin.isChecked = usuarioExistente.papel == Papel.ADMIN.name
            dialogBinding.switchAtivo.isChecked = usuarioExistente.ativo
        }

        AlertDialog.Builder(this)
            .setTitle(if (usuarioExistente == null) "Novo usuário" else "Editar usuário")
            .setView(dialogBinding.root)
            .setPositiveButton("Salvar") { _, _ ->
                salvarUsuario(usuarioExistente, dialogBinding)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun salvarUsuario(usuarioExistente: Usuario?, dialogBinding: DialogUsuarioBinding) {
        val nome = dialogBinding.edtNome.text.toString().trim()
        val pinDigitado = dialogBinding.edtPin.text.toString().trim()
        val papel = if (dialogBinding.switchAdmin.isChecked) Papel.ADMIN.name else Papel.GARCOM.name
        val ativo = dialogBinding.switchAtivo.isChecked

        if (nome.isEmpty()) {
            Toast.makeText(this, "Informe o nome.", Toast.LENGTH_SHORT).show()
            return
        }
        if (usuarioExistente == null && pinDigitado.length < 4) {
            Toast.makeText(this, "Defina um PIN de pelo menos 4 números.", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            if (usuarioExistente == null) {
                db.usuarioDao().inserir(
                    Usuario(nome = nome, pin = SegurancaUtil.hashPin(pinDigitado), papel = papel, ativo = ativo)
                )
            } else {
                val pinFinal = if (pinDigitado.isNotEmpty()) SegurancaUtil.hashPin(pinDigitado) else usuarioExistente.pin
                db.usuarioDao().atualizar(
                    usuarioExistente.copy(nome = nome, pin = pinFinal, papel = papel, ativo = ativo)
                )
            }
        }
    }

    private fun confirmarExclusao(usuario: Usuario) {
        if (usuario.id == Sessao.usuarioAtual?.id) {
            Toast.makeText(this, "Você não pode excluir o usuário com o qual está logado.", Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Excluir usuário")
            .setMessage("Excluir \"${usuario.nome}\"? As vendas já feitas por ele continuam no histórico.")
            .setPositiveButton("Excluir") { _, _ ->
                lifecycleScope.launch { db.usuarioDao().excluir(usuario) }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    class UsuarioAdapter(
        private val onEditar: (Usuario) -> Unit,
        private val onExcluir: (Usuario) -> Unit
    ) : RecyclerView.Adapter<UsuarioAdapter.VH>() {

        private var lista: List<Usuario> = emptyList()

        fun submitLista(nova: List<Usuario>) {
            lista = nova
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val binding = ItemUsuarioGerenciamentoBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return VH(binding)
        }

        override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(lista[position])
        override fun getItemCount() = lista.size

        inner class VH(private val binding: ItemUsuarioGerenciamentoBinding) : RecyclerView.ViewHolder(binding.root) {
            fun bind(usuario: Usuario) {
                binding.txtNome.text = usuario.nome
                val papel = if (usuario.papel == Papel.ADMIN.name) "Administrador" else "Garçom"
                val status = if (!usuario.ativo) " · INATIVO" else ""
                binding.txtPapel.text = "$papel$status"
                binding.root.alpha = if (usuario.ativo) 1.0f else 0.5f
                binding.btnEditar.setOnClickListener { onEditar(usuario) }
                binding.btnExcluir.setOnClickListener { onExcluir(usuario) }
            }
        }
    }
}
