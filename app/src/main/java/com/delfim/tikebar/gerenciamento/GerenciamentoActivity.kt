package com.delfim.tikebar.gerenciamento

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.delfim.tikebar.databinding.ActivityGerenciamentoBinding
import com.delfim.tikebar.sessao.Sessao

class GerenciamentoActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGerenciamentoBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!Sessao.ehAdmin()) {
            Toast.makeText(this, "Acesso restrito a administradores.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding = ActivityGerenciamentoBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "Gerenciamento"

        binding.btnRelatorios.setOnClickListener { startActivity(Intent(this, RelatorioActivity::class.java)) }
        binding.btnUsuarios.setOnClickListener { startActivity(Intent(this, UsuariosActivity::class.java)) }
    }
}
