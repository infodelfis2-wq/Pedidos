package com.delfim.tikebar.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "comanda_itens")
data class ComandaItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val comandaId: Long,
    val produtoId: Long,
    val nomeProduto: String, // guardado no momento da venda (histórico não muda se produto for editado)
    val precoUnitario: Double,
    val quantidade: Int,
    val lancadoEm: Long = System.currentTimeMillis()
)
