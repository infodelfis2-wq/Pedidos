package com.delfim.tikebar.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface UsuarioDao {

    @Query("SELECT * FROM usuarios ORDER BY nome")
    fun listarTodos(): Flow<List<Usuario>>

    @Query("SELECT * FROM usuarios WHERE ativo = 1 ORDER BY nome")
    fun listarAtivos(): Flow<List<Usuario>>

    @Query("SELECT COUNT(*) FROM usuarios")
    suspend fun contar(): Int

    @Query("SELECT * FROM usuarios WHERE id = :id")
    suspend fun buscarPorId(id: Long): Usuario?

    @Query("SELECT * FROM usuarios WHERE nome = :nome AND pin = :pinHash AND ativo = 1 LIMIT 1")
    suspend fun autenticar(nome: String, pinHash: String): Usuario?

    @Insert
    suspend fun inserir(usuario: Usuario): Long

    @Update
    suspend fun atualizar(usuario: Usuario)

    @Delete
    suspend fun excluir(usuario: Usuario)
}
