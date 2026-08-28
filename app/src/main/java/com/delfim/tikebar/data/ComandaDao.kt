package com.delfim.tikebar.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

data class TotalPorFormaPagamento(
    val formaPagamento: String?,
    val total: Double,
    val quantidade: Int
)

data class TotalPorAtendente(
    val nomeUsuario: String?,
    val total: Double,
    val quantidade: Int
)

@Dao
interface ComandaDao {

    @Query("SELECT * FROM comandas WHERE status = 'ABERTA' ORDER BY abertaEm DESC")
    fun listarAbertas(): Flow<List<Comanda>>

    @Query("SELECT * FROM comandas WHERE status = 'FECHADA' ORDER BY fechadaEm DESC LIMIT 100")
    fun listarFechadasRecentes(): Flow<List<Comanda>>

    @Query("SELECT * FROM comandas WHERE id = :id")
    suspend fun buscarPorId(id: Long): Comanda?

    @Insert
    suspend fun abrir(comanda: Comanda): Long

    @Update
    suspend fun atualizar(comanda: Comanda)

    @Query("UPDATE comandas SET status = 'FECHADA', fechadaEm = :fechadaEm WHERE id = :comandaId")
    suspend fun fechar(comandaId: Long, fechadaEm: Long = System.currentTimeMillis())

    @Query("""
        UPDATE comandas SET formaPagamento = :formaPagamento, statusPagamento = :statusPagamento,
        gatewayPix = :gatewayPix, idCobrancaExterna = :idCobrancaExterna WHERE id = :comandaId
    """)
    suspend fun atualizarPagamento(
        comandaId: Long,
        formaPagamento: String,
        statusPagamento: String,
        gatewayPix: String? = null,
        idCobrancaExterna: String? = null
    )

    // ---- itens ----

    @Query("SELECT * FROM comanda_itens WHERE comandaId = :comandaId ORDER BY lancadoEm")
    fun listarItens(comandaId: Long): Flow<List<ComandaItem>>

    @Insert
    suspend fun inserirItem(item: ComandaItem): Long

    @Delete
    suspend fun excluirItem(item: ComandaItem)

    @Query("SELECT COALESCE(SUM(precoUnitario * quantidade), 0.0) FROM comanda_itens WHERE comandaId = :comandaId")
    suspend fun subtotalComanda(comandaId: Long): Double

    @Query("SELECT * FROM comanda_itens WHERE comandaId = :comandaId ORDER BY lancadoEm")
    suspend fun listarItensSnapshot(comandaId: Long): List<ComandaItem>

    // ---- relatórios ----

    @Query("""
        SELECT c.formaPagamento as formaPagamento,
               COALESCE(SUM((SELECT COALESCE(SUM(precoUnitario * quantidade), 0.0) FROM comanda_itens WHERE comandaId = c.id) * (1 + c.taxaServicoPercentual / 100.0)), 0.0) as total,
               COUNT(*) as quantidade
        FROM comandas c
        WHERE c.status = 'FECHADA' AND c.fechadaEm BETWEEN :inicio AND :fim
        GROUP BY c.formaPagamento
    """)
    suspend fun totaisPorFormaPagamento(inicio: Long, fim: Long): List<TotalPorFormaPagamento>

    @Query("""
        SELECT c.nomeUsuario as nomeUsuario,
               COALESCE(SUM((SELECT COALESCE(SUM(precoUnitario * quantidade), 0.0) FROM comanda_itens WHERE comandaId = c.id) * (1 + c.taxaServicoPercentual / 100.0)), 0.0) as total,
               COUNT(*) as quantidade
        FROM comandas c
        WHERE c.status = 'FECHADA' AND c.fechadaEm BETWEEN :inicio AND :fim
        GROUP BY c.nomeUsuario
    """)
    suspend fun totaisPorAtendente(inicio: Long, fim: Long): List<TotalPorAtendente>

    @Query("""
        SELECT COALESCE(SUM((SELECT COALESCE(SUM(precoUnitario * quantidade), 0.0) FROM comanda_itens WHERE comandaId = c.id) * (c.taxaServicoPercentual / 100.0)), 0.0)
        FROM comandas c
        WHERE c.status = 'FECHADA' AND c.fechadaEm BETWEEN :inicio AND :fim
    """)
    suspend fun totalTaxaServico(inicio: Long, fim: Long): Double
}
