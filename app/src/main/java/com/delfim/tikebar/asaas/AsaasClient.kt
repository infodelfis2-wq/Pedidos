package com.delfim.tikebar.asaas

import android.content.Context
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object AsaasClient {

    /**
     * Cria uma instância da API do Asaas usando a chave e o ambiente
     * configurados no dispositivo. Lança IllegalStateException se não
     * houver chave configurada (trate isso no chamador).
     */
    fun criarApi(context: Context): AsaasApi {
        val apiKey = AsaasConfig.apiKey(context)
            ?: throw IllegalStateException("Configure a chave de API do Asaas em Configurações.")

        val interceptorAuth = Interceptor { chain ->
            val requisicao = chain.request().newBuilder()
                .addHeader("access_token", apiKey)
                .addHeader("User-Agent", "TikeBar-App")
                .build()
            chain.proceed(requisicao)
        }

        val logging = HttpLoggingInterceptor().apply {
            // NUNCA logar o header de autenticação em produção
            level = HttpLoggingInterceptor.Level.BASIC
        }

        val cliente = OkHttpClient.Builder()
            .addInterceptor(interceptorAuth)
            .addInterceptor(logging)
            .build()

        return Retrofit.Builder()
            .baseUrl(AsaasConfig.baseUrl(context))
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AsaasApi::class.java)
    }
}
