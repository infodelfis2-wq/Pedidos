package com.delfim.tikebar.mercadopago

import android.content.Context
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object MercadoPagoClient {

    fun criarApi(context: Context): MercadoPagoApi {
        val token = MercadoPagoConfig.accessToken(context)
            ?: throw IllegalStateException("Configure o Access Token do Mercado Pago em Configurações.")

        val interceptorAuth = Interceptor { chain ->
            val requisicao = chain.request().newBuilder()
                .addHeader("Authorization", "Bearer $token")
                .build()
            chain.proceed(requisicao)
        }

        val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }

        val cliente = OkHttpClient.Builder()
            .addInterceptor(interceptorAuth)
            .addInterceptor(logging)
            .build()

        return Retrofit.Builder()
            .baseUrl("https://api.mercadopago.com/")
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(MercadoPagoApi::class.java)
    }
}
