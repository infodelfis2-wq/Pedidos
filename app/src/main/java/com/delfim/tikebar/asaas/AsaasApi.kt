package com.delfim.tikebar.asaas

import retrofit2.Response
import retrofit2.http.*

interface AsaasApi {

    @POST("customers")
    suspend fun criarCliente(@Body cliente: AsaasCustomerRequest): Response<AsaasCustomerResponse>

    @POST("payments")
    suspend fun criarCobranca(@Body pagamento: AsaasPaymentRequest): Response<AsaasPaymentResponse>

    @GET("payments/{id}/pixQrCode")
    suspend fun buscarQrCodePix(@Path("id") paymentId: String): Response<AsaasPixQrCodeResponse>

    @GET("payments/{id}")
    suspend fun consultarCobranca(@Path("id") paymentId: String): Response<AsaasPaymentResponse>
}
