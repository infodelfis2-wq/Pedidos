package com.delfim.tikebar.util

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

object FotoUtils {

    /** Cria um novo arquivo vazio na pasta de fotos de produtos e retorna seu Uri (para a câmera gravar). */
    fun criarArquivoFoto(context: Context): Pair<File, Uri> {
        val pasta = File(context.getExternalFilesDir(null), "fotos_produtos")
        if (!pasta.exists()) pasta.mkdirs()

        val nomeArquivo = "produto_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.jpg"
        val arquivo = File(pasta, nomeArquivo)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            arquivo
        )
        return arquivo to uri
    }

    /** Copia uma imagem escolhida da galeria para a pasta interna do app. */
    fun copiarDaGaleria(context: Context, origem: Uri): String? {
        return try {
            val pasta = File(context.getExternalFilesDir(null), "fotos_produtos")
            if (!pasta.exists()) pasta.mkdirs()

            val nomeArquivo = "produto_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.jpg"
            val destino = File(pasta, nomeArquivo)

            context.contentResolver.openInputStream(origem)?.use { input ->
                destino.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            destino.absolutePath
        } catch (e: Exception) {
            null
        }
    }
}
