package com.delfim.tikebar.asaas

import com.google.gson.annotations.SerializedName

// ---- Cliente avulso (necessário para criar uma cobrança) ----

data class AsaasCustomerRequest(
    val name: String,
    @SerializedName("cpfCnpj") val cpfCnpj: String? = null
)

data class AsaasCustomerResponse(
    val id: String,
    val name: String?
)

// ---- Cobrança (payment) ----

data class AsaasPaymentRequest(
    val customer: String,
    val billingType: String = "PIX",
    val value: Double,
    val dueDate: String, // formato yyyy-MM-dd
    val description: String? = null
)

data class AsaasPaymentResponse(
    val id: String,
    val status: String, // PENDING, RECEIVED, CONFIRMED, OVERDUE, etc.
    val value: Double?
)

// ---- QR Code do PIX ----

data class AsaasPixQrCodeResponse(
    val encodedImage: String?, // imagem do QR code em base64 (PNG)
    val payload: String?,      // código "copia e cola"
    val expirationDate: String?
)

/** Status considerados como pagamento confirmado. */
val STATUS_PAGOS = setOf("RECEIVED", "CONFIRMED", "RECEIVED_IN_CASH")
