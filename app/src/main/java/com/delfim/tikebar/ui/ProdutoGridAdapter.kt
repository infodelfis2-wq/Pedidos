package com.delfim.tikebar.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.delfim.tikebar.data.Produto
import com.delfim.tikebar.databinding.ItemProdutoBinding
import java.io.File
import java.text.NumberFormat
import java.util.*

class ProdutoGridAdapter(
    private val onProdutoClicado: (Produto) -> Unit
) : ListAdapter<Produto, ProdutoGridAdapter.ViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemProdutoBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemProdutoBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(produto: Produto) {
            binding.txtNome.text = produto.nome
            binding.txtPreco.text = formatarMoeda(produto.preco)

            if (produto.fotoPath != null && File(produto.fotoPath).exists()) {
                binding.imgFoto.load(File(produto.fotoPath))
            } else {
                binding.imgFoto.setImageDrawable(null)
            }

            binding.containerProduto.setOnClickListener {
                onProdutoClicado(produto)
            }
        }
    }

    companion object {
        private fun formatarMoeda(valor: Double): String {
            val nf = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
            return nf.format(valor)
        }

        val DIFF = object : DiffUtil.ItemCallback<Produto>() {
            override fun areItemsTheSame(oldItem: Produto, newItem: Produto) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: Produto, newItem: Produto) = oldItem == newItem
        }
    }
}
