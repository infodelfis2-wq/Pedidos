package com.delfim.tikebar.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.delfim.tikebar.data.ComandaItem
import com.delfim.tikebar.databinding.ItemComandaItemBinding
import java.text.NumberFormat
import java.util.*

class ComandaItemAdapter(
    private val onRemover: (ComandaItem) -> Unit
) : ListAdapter<ComandaItem, ComandaItemAdapter.ViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemComandaItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemComandaItemBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ComandaItem) {
            binding.txtQuantidade.text = "${item.quantidade}x"
            binding.txtNomeItem.text = item.nomeProduto
            binding.txtSubtotal.text = formatarMoeda(item.precoUnitario * item.quantidade)
            binding.btnRemover.setOnClickListener { onRemover(item) }
        }
    }

    companion object {
        private fun formatarMoeda(valor: Double): String {
            val nf = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
            return nf.format(valor)
        }

        val DIFF = object : DiffUtil.ItemCallback<ComandaItem>() {
            override fun areItemsTheSame(oldItem: ComandaItem, newItem: ComandaItem) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: ComandaItem, newItem: ComandaItem) = oldItem == newItem
        }
    }
}
