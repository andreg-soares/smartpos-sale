package br.com.asa.network.model

enum class PaymentType(val data: String) {
    CREDIT("Credito"),
    DEBIT("Debito")
}

fun PaymentType.label() = when (this) {
    PaymentType.DEBIT -> "Débito"
    PaymentType.CREDIT -> "Crédito à vista"
}