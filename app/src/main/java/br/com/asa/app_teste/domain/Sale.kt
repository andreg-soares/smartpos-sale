package br.com.asa.app_teste.domain

import br.com.asa.network.model.PaymentType

data class Sale(
    val transactionId: String,
    val amount: Long,
    val paymentType: PaymentType,
    val status: SaleStatus = SaleStatus.PROCESSING,
    val createdAt: Long = System.currentTimeMillis(),
    val printed: Boolean = false
)

fun Long.toReais() = "R$ ${this / 100},${(this % 100).toString().padStart(2, '0')}"