package com.delfim.tikebar.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.delfim.tikebar.data.Produto
import com.delfim.tikebar.databinding.ItemProdutoCadastroBinding
import java.io.File
import java.text.NumberFormat
import java.util.*

class ProdutoCadastroAdapter(
    private val onEditar: (Produto) -> Unit,
    private val onExcluir: (Produto) -> Unit
) : ListAdapter<Produto, ProdutoCadastroAdapter.ViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemProdutoCadastroBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemProdutoCadastroBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(produto: Produto) {
            binding.txtNome.text = produto.nome
            val nf = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
            val sufixoStatus = if (!produto.ativo) " · INATIVO" else ""
            binding.txtPrecoCategoria.text = "${nf.format(produto.preco)} · ${produto.categoria}$sufixoStatus"

            val alpha = if (produto.ativo) 1.0f else 0.4f
            binding.root.alpha = alpha

            if (produto.fotoPath != null && File(produto.fotoPath).exists()) {
                binding.imgFoto.load(File(produto.fotoPath))
            } else {
                binding.imgFoto.setImageDrawable(null)
            }

            binding.btnEditar.setOnClickListener { onEditar(produto) }
            binding.btnExcluir.setOnClickListener { onExcluir(produto) }
        }
    }

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<Produto>() {
            override fun areItemsTheSame(oldItem: Produto, newItem: Produto) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: Produto, newItem: Produto) = oldItem == newItem
        }
    }
}
