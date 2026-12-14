package br.com.asa.app_teste.domain

import br.com.asa.network.model.PaymentType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class SaleRepository(
    private val processor: SaleProcessor,
    private val scope: CoroutineScope
) {
    private val _sales = MutableStateFlow<List<Sale>>(emptyList())
    val sales: StateFlow<List<Sale>> = _sales.asStateFlow()

    private val _pendingResults = MutableStateFlow<List<Sale>>(emptyList())
    val pendingResults: StateFlow<List<Sale>> = _pendingResults.asStateFlow()

    fun start(amount: Long, paymentType: PaymentType): Sale {
        val sale = Sale(
            transactionId = UUID.randomUUID().toString(),
            amount = amount,
            paymentType = paymentType
        )

        _sales.update { listOf(sale) + it }

        scope.launch {
            val result = processor.process(sale)
            replace(result)
            _pendingResults.update { it + result }
        }
        return sale
    }

    fun reprint(transactionId: String) {
        val sale = _sales.value.firstOrNull { it.transactionId == transactionId } ?: return
        scope.launch { replace(sale.copy(printed = processor.print(sale))) }
    }

    fun resultShow(transactionId: String) {
        _pendingResults.update { list -> list.filterNot { it.transactionId == transactionId } }
    }

    private fun replace(result: Sale) {
        _sales.update { list -> list.map { if (it.transactionId == result.transactionId) result else it } }
    }
}