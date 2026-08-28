package com.delfim.tikebar.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ProdutoDao {

    @Query("SELECT * FROM produtos WHERE ativo = 1 ORDER BY categoria, nome")
    fun listarAtivos(): Flow<List<Produto>>

    @Query("SELECT * FROM produtos ORDER BY categoria, nome")
    fun listarTodos(): Flow<List<Produto>>

    @Query("SELECT * FROM produtos WHERE id = :id")
    suspend fun buscarPorId(id: Long): Produto?

    @Insert
    suspend fun inserir(produto: Produto): Long

    @Update
    suspend fun atualizar(produto: Produto)

    @Delete
    suspend fun excluir(produto: Produto)
}
