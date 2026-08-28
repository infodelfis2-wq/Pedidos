package com.delfim.tikebar

import android.Manifest
import android.app.AlertDialog
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import coil.load
import com.delfim.tikebar.data.AppDatabase
import com.delfim.tikebar.data.Produto
import com.delfim.tikebar.databinding.ActivityCadastroProdutoBinding
import com.delfim.tikebar.databinding.DialogProdutoBinding
import com.delfim.tikebar.ui.ProdutoCadastroAdapter
import com.delfim.tikebar.util.FotoUtils
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import java.io.File

class CadastroProdutoActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCadastroProdutoBinding
    private val db by lazy { AppDatabase.getInstance(this) }
    private lateinit var adapter: ProdutoCadastroAdapter

    // estado do diálogo aberto no momento (para receber foto de volta)
    private var dialogBindingAtual: DialogProdutoBinding? = null
    private var caminhoFotoAtual: String? = null
    private var arquivoFotoCameraTemp: File? = null

    private val launcherCamera = registerForActivityResult(ActivityResultContracts.TakePicture()) { sucesso ->
        if (sucesso) {
            caminhoFotoAtual = arquivoFotoCameraTemp?.absolutePath
            dialogBindingAtual?.imgPreview?.load(arquivoFotoCameraTemp)
        }
    }

    private val launcherGaleria = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val caminho = FotoUtils.copiarDaGaleria(this, uri)
            if (caminho != null) {
                caminhoFotoAtual = caminho
                dialogBindingAtual?.imgPreview?.load(File(caminho))
            }
        }
    }

    private val launcherPermissaoCamera = registerForActivityResult(ActivityResultContracts.RequestPermission()) { concedida ->
        if (concedida) abrirCamera()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!com.delfim.tikebar.sessao.Sessao.ehAdmin()) {
            finish()
            return
        }

        binding = ActivityCadastroProdutoBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "Produtos"

        adapter = ProdutoCadastroAdapter(
            onEditar = { produto -> mostrarDialogoProduto(produto) },
            onExcluir = { produto -> confirmarExclusao(produto) }
        )
        binding.recyclerProdutos.layoutManager = LinearLayoutManager(this)
        binding.recyclerProdutos.adapter = adapter

        binding.fabNovoProduto.setOnClickListener { mostrarDialogoProduto(null) }

        lifecycleScope.launch {
            db.produtoDao().listarTodos().collect { lista -> adapter.submitList(lista) }
        }
    }

    private fun mostrarDialogoProduto(produtoExistente: Produto?) {
        val dialogBinding = DialogProdutoBinding.inflate(layoutInflater)
        dialogBindingAtual = dialogBinding
        caminhoFotoAtual = produtoExistente?.fotoPath

        if (produtoExistente != null) {
            dialogBinding.edtNome.setText(produtoExistente.nome)
            dialogBinding.edtPreco.setText(produtoExistente.preco.toString())
            dialogBinding.edtCategoria.setText(produtoExistente.categoria)
            dialogBinding.switchAtivo.isChecked = produtoExistente.ativo
            if (produtoExistente.fotoPath != null && File(produtoExistente.fotoPath).exists()) {
                dialogBinding.imgPreview.load(File(produtoExistente.fotoPath))
            }
        }

        dialogBinding.btnCamera.setOnClickListener { solicitarCamera() }
        dialogBinding.btnGaleria.setOnClickListener { launcherGaleria.launch("image/*") }

        AlertDialog.Builder(this)
            .setTitle(if (produtoExistente == null) "Novo produto" else "Editar produto")
            .setView(dialogBinding.root)
            .setPositiveButton("Salvar") { _, _ ->
                salvarProduto(produtoExistente, dialogBinding)
            }
            .setNegativeButton("Cancelar", null)
            .setOnDismissListener { dialogBindingAtual = null }
            .show()
    }

    private fun salvarProduto(produtoExistente: Produto?, dialogBinding: DialogProdutoBinding) {
        val nome = dialogBinding.edtNome.text.toString().trim()
        val preco = dialogBinding.edtPreco.text.toString().replace(",", ".").toDoubleOrNull()
        val categoria = dialogBinding.edtCategoria.text.toString().trim().ifEmpty { "Geral" }

        if (nome.isEmpty() || preco == null) {
            Toast.makeText(this, "Preencha nome e preço corretamente.", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            if (produtoExistente == null) {
                db.produtoDao().inserir(
                    Produto(nome = nome, preco = preco, categoria = categoria, fotoPath = caminhoFotoAtual, ativo = dialogBinding.switchAtivo.isChecked)
                )
            } else {
                db.produtoDao().atualizar(
                    produtoExistente.copy(nome = nome, preco = preco, categoria = categoria, fotoPath = caminhoFotoAtual, ativo = dialogBinding.switchAtivo.isChecked)
                )
            }
        }
    }

    private fun confirmarExclusao(produto: Produto) {
        AlertDialog.Builder(this)
            .setTitle("Excluir produto")
            .setMessage("Excluir \"${produto.nome}\"? Isso não afeta comandas já lançadas.")
            .setPositiveButton("Excluir") { _, _ ->
                lifecycleScope.launch { db.produtoDao().excluir(produto) }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun solicitarCamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED
        ) {
            abrirCamera()
        } else {
            launcherPermissaoCamera.launch(Manifest.permission.CAMERA)
        }
    }

    private fun abrirCamera() {
        val (arquivo, uri) = FotoUtils.criarArquivoFoto(this)
        arquivoFotoCameraTemp = arquivo
        launcherCamera.launch(uri)
    }
}
