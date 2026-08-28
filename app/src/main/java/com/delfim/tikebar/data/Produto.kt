package com.delfim.tikebar.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "produtos")
data class Produto(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val nome: String,
    val preco: Double,
    val categoria: String = "Geral",
    val fotoPath: String? = null, // caminho do arquivo local da foto
    val ativo: Boolean = true
)
