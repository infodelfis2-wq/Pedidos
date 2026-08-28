package com.delfim.tikebar.mercadopago

import com.google.gson.annotations.SerializedName

data class MpPayerRequest(val email: String)

data class MpPaymentRequest(
    @SerializedName("transaction_amount") val transactionAmount: Double,
    val description: String,
    @SerializedName("payment_method_id") val paymentMethodId: String = "pix",
    val payer: MpPayerRequest
)

data class MpTransactionData(
    @SerializedName("qr_code") val qrCode: String?,
    @SerializedName("qr_code_base64") val qrCodeBase64: String?
)

data class MpPointOfInteraction(
    @SerializedName("transaction_data") val transactionData: MpTransactionData?
)

data class MpPaymentResponse(
    val id: Long,
    val status: String?, // pending, approved, rejected, cancelled...
    @SerializedName("point_of_interaction") val pointOfInteraction: MpPointOfInteraction?
)

/** Status considerados como pagamento confirmado no Mercado Pago. */
val MP_STATUS_PAGOS = setOf("approved")
