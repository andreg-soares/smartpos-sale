package br.com.asa.app_teste.domain

import br.com.asa.network.PaymentAPI
import br.com.asa.network.model.TransactionRequest
import java.io.IOException

const val TEST_MERCHANT_ID = "123456789012345"
const val TEST_TERMINAL_ID = "12345678"

class FakePrinter : Printer {
    val printed = mutableListOf<Sale>()
    var failing = false

    override suspend fun print(sale: Sale) {
        if (failing) throw IOException("papel out")
        printed += sale
    }
}

class RecordingApi(
    private val inner: PaymentAPI,
    private val undoFails: Boolean = false
) : PaymentAPI by inner {
    var undoCalls = 0
        private set

    override suspend fun undo(request: TransactionRequest) {
        undoCalls++
        if (undoFails) throw IOException("undo unavailable")
        inner.undo(request)
    }
}