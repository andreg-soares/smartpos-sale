package br.com.asa.network.model

import org.json.JSONObject

data class PollingResponse(
    val paymentType: PaymentType,
    val transactionId: String,
    val amount: Long,
    val merchantId: String,
    val terminalId: String,
    val status: TransactionStatus
) {
    companion object {
        fun fromJson(json: String): PollingResponse {
            val o = JSONObject(json)
            return PollingResponse(
                paymentType = PaymentType.entries.first { it.data == o.getString("paymentType") },
                transactionId = o.getString("transactionId"),
                amount = o.getLong("amount"),
                merchantId = o.getString("merchantId"),
                terminalId = o.getString("terminalId"),
                status = TransactionStatus.fromData(o.getString("status"))
            )
        }
    }
}
