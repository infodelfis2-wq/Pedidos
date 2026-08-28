package com.delfim.tikebar.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.delfim.tikebar.data.Comanda
import com.delfim.tikebar.databinding.ItemComandaAbertaBinding
import java.text.SimpleDateFormat
import java.util.*

class ComandaAbertaAdapter(
    private val onClique: (Comanda) -> Unit
) : ListAdapter<Comanda, ComandaAbertaAdapter.ViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemComandaAbertaBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemComandaAbertaBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(comanda: Comanda) {
            binding.txtIdentificacao.text = comanda.identificacao
            val sdf = SimpleDateFormat("dd/MM HH:mm", Locale("pt", "BR"))
            binding.txtHoraAbertura.text = "Aberta às ${sdf.format(Date(comanda.abertaEm))}"
            binding.containerComanda.setOnClickListener { onClique(comanda) }
        }
    }

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<Comanda>() {
            override fun areItemsTheSame(oldItem: Comanda, newItem: Comanda) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: Comanda, newItem: Comanda) = oldItem == newItem
        }
    }
}
