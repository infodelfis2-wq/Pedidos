package com.delfim.tikebar.sessao

import android.content.Context
import com.delfim.tikebar.data.Papel
import com.delfim.tikebar.data.Usuario

object Sessao {

    private const val PREFS = "sessao_prefs"
    private const val KEY_USUARIO_ID = "usuario_id"

    var usuarioAtual: Usuario? = null
        private set

    fun logar(context: Context, usuario: Usuario) {
        usuarioAtual = usuario
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putLong(KEY_USUARIO_ID, usuario.id).apply()
    }

    fun sair(context: Context) {
        usuarioAtual = null
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }

    fun idUsuarioSalvo(context: Context): Long? {
        val id = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_USUARIO_ID, -1)
        return if (id == -1L) null else id
    }

    fun ehAdmin(): Boolean = usuarioAtual?.papel == Papel.ADMIN.name
}
