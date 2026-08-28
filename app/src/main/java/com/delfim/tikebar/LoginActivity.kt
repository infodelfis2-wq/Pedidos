package com.delfim.tikebar

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import com.delfim.tikebar.data.AppDatabase
import com.delfim.tikebar.data.Papel
import com.delfim.tikebar.data.Usuario
import com.delfim.tikebar.databinding.ActivityLoginBinding
import com.delfim.tikebar.databinding.ItemUsuarioLoginBinding
import com.delfim.tikebar.sessao.Sessao
import com.delfim.tikebar.util.SegurancaUtil
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val db by lazy { AppDatabase.getInstance(this) }
    private lateinit var adapter: UsuarioLoginAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = UsuarioLoginAdapter { usuario -> pedirPin(usuario) }
        binding.recyclerUsuarios.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(this)
        binding.recyclerUsuarios.adapter = adapter

        binding.btnCriarAdmin.setOnClickListener { criarAdministrador() }

        verificarSessaoOuMostrarLogin()
    }

    private fun verificarSessaoOuMostrarLogin() {
        lifecycleScope.launch {
            // login automático se já havia sessão salva neste aparelho
            val idSalvo = Sessao.idUsuarioSalvo(this@LoginActivity)
            if (idSalvo != null) {
                val usuario = db.usuarioDao().buscarPorId(idSalvo)
                if (usuario != null && usuario.ativo) {
                    Sessao.logar(this@LoginActivity, usuario)
                    irParaMain()
                    return@launch
                }
            }

            val total = db.usuarioDao().contar()
            if (total == 0) {
                binding.containerLogin.visibility = View.GONE
                binding.containerPrimeiroAcesso.visibility = View.VISIBLE
            } else {
                binding.containerLogin.visibility = View.VISIBLE
                binding.containerPrimeiroAcesso.visibility = View.GONE
                db.usuarioDao().listarAtivos().collect { lista -> adapter.submeter(lista) }
            }
        }
    }

    private fun criarAdministrador() {
        val nome = binding.edtNomeAdmin.text.toString().trim()
        val pin = binding.edtPinAdmin.text.toString().trim()

        if (nome.isEmpty() || pin.length < 4) {
            Toast.makeText(this, "Informe seu nome e um PIN de pelo menos 4 números.", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            val id = db.usuarioDao().inserir(
                Usuario(nome = nome, pin = SegurancaUtil.hashPin(pin), papel = Papel.ADMIN.name)
            )
            val usuario = db.usuarioDao().buscarPorId(id) ?: return@launch
            Sessao.logar(this@LoginActivity, usuario)
            irParaMain()
        }
    }

    private fun pedirPin(usuario: Usuario) {
        val edt = EditText(this)
        edt.hint = "PIN"
        edt.inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD

        AlertDialog.Builder(this)
            .setTitle(usuario.nome)
            .setView(edt)
            .setPositiveButton("Entrar") { _, _ ->
                val pin = edt.text.toString()
                lifecycleScope.launch {
                    val autenticado = db.usuarioDao().autenticar(usuario.nome, SegurancaUtil.hashPin(pin))
                    if (autenticado != null) {
                        Sessao.logar(this@LoginActivity, autenticado)
                        irParaMain()
                    } else {
                        Toast.makeText(this@LoginActivity, "PIN incorreto.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun irParaMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    class UsuarioLoginAdapter(
        private val onClique: (Usuario) -> Unit
    ) : RecyclerView.Adapter<UsuarioLoginAdapter.VH>() {

        private var lista: List<Usuario> = emptyList()

        fun submeter(nova: List<Usuario>) {
            lista = nova
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val binding = ItemUsuarioLoginBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return VH(binding)
        }

        override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(lista[position])
        override fun getItemCount() = lista.size

        inner class VH(private val binding: ItemUsuarioLoginBinding) : RecyclerView.ViewHolder(binding.root) {
            fun bind(usuario: Usuario) {
                binding.txtNome.text = usuario.nome
                binding.txtPapel.text = if (usuario.papel == Papel.ADMIN.name) "Administrador" else "Garçom"
                binding.root.setOnClickListener { onClique(usuario) }
            }
        }
    }
}
