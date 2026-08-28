package com.delfim.tikebar.mercadopago

import retrofit2.Response
import retrofit2.http.*

interface MercadoPagoApi {

    @POST("v1/payments")
    suspend fun criarPagamento(
        @Header("X-Idempotency-Key") chaveIdempotencia: String,
        @Body pagamento: MpPaymentRequest
    ): Response<MpPaymentResponse>

    @GET("v1/payments/{id}")
    suspend fun consultarPagamento(@Path("id") paymentId: Long): Response<MpPaymentResponse>
}
