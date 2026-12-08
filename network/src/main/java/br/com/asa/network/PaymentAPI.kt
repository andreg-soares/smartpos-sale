package br.com.asa.network

import br.com.asa.network.model.PollingResponse
import br.com.asa.network.model.TransactionRequest

interface PaymentAPI {

    suspend fun authorize(request: TransactionRequest)
    suspend fun undo(request: TransactionRequest)
    suspend fun poll(transactionId: String): PollingResponse?
}