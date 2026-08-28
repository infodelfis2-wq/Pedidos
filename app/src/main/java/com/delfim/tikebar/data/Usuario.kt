package com.delfim.tikebar.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class Papel { ADMIN, GARCOM }

@Entity(tableName = "usuarios")
data class Usuario(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val nome: String,
    val pin: String, // PIN numérico simples (4-6 dígitos), guardado como hash — ver UsuarioDao/SegurancaUtil
    val papel: String = Papel.GARCOM.name, // ADMIN ou GARCOM
    val ativo: Boolean = true
)
