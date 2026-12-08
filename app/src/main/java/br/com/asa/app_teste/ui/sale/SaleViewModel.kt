package br.com.asa.app_teste.ui.sale

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import br.com.asa.app_teste.R
import br.com.asa.app_teste.domain.Sale
import br.com.asa.app_teste.domain.SaleProcessor
import br.com.asa.network.model.PaymentType
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class SaleViewModel(private val processor: SaleProcessor) : ViewModel() {

    private val _state = MutableStateFlow(SaleUiState())
    val state: StateFlow<SaleUiState> = _state
    private val _finished = MutableSharedFlow<Sale>(extraBufferCapacity = 16)
    val finished: SharedFlow<Sale> = _finished

    fun startSale(amountText: String, paymentType: PaymentType) {
        val amount = parseCents(amountText)
        if (amount == null) {
            _state.update { it.copy(amountError = R.string.sale_invalid_amount) }
            return
        }

        val sale = Sale(
            transactionId = UUID.randomUUID().toString(),
            amount = amount,
            paymentType = paymentType
        )
        _state.update { it.copy(amountError = null, sales = listOf(sale) + it.sales) }

        viewModelScope.launch {
            val result = processor.process(sale)
            _state.update { s ->
                s.copy(sales = s.sales.map { if (it.transactionId == result.transactionId) result else it })
            }
            _finished.emit(result)
        }
    }

    private fun parseCents(text: String): Long? {
        val cents = text.filter(Char::isDigit).take(12).toLongOrNull() ?: return null
        return if (cents > 0) cents else null
    }

    class Factory(private val processor: SaleProcessor) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = SaleViewModel(processor) as T
    }
}