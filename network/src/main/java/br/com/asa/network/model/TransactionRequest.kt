package br.com.asa.network.model

import org.json.JSONObject


data class TransactionRequest(
    val paymentType: PaymentType,
    val transactionId: String,
    val amount: Long,
    val merchantId: String,
    val terminalId: String
) {
    init {
        require(transactionId.isNotBlank()) { "transactionId is blank" }
        require(amount > 0) { "amount must be greater than zero" }
        require(merchantId.matches(Regex("\\d{15}"))) { "merchantId must have 15 digits" }
        require(terminalId.matches(Regex("\\d{8}"))) { "terminalId must have 8 digits" }
    }

    fun toJson(): String = JSONObject()
        .put("paymentType", paymentType.data)
        .put("transactionId", transactionId)
        .put("amount", amount)
        .put("merchantId", merchantId)
        .put("terminalId", terminalId)
        .toString()
}
