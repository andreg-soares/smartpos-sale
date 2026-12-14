package br.com.asa.app_teste.ui.sale

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import br.com.asa.app_teste.R
import br.com.asa.app_teste.domain.Sale
import br.com.asa.app_teste.domain.SaleProcessor
import br.com.asa.app_teste.domain.SaleRepository
import br.com.asa.network.model.PaymentType
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class SaleViewModel(private val repository: SaleRepository) : ViewModel() {

    private val amountError = MutableStateFlow<Int?>(null)

    val state: StateFlow<SaleUiState> = combine(
        repository.sales,
        repository.pendingResults,
        amountError
    ) { sales, pending, error ->
        val result = pending.firstOrNull()?.let { p ->
            sales.firstOrNull { it.transactionId == p.transactionId } ?: p
        }
        SaleUiState(sales = sales, amountError = error, resultToShow = result)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SaleUiState())

    fun startSale(amountText: String, paymentType: PaymentType) {
        val amount = parseCents(amountText)
        if (amount == null) {
            amountError.value = R.string.sale_invalid_amount
            return
        }

        amountError.value = null
        repository.start(amount, paymentType)
    }

    fun resultShow(transactionId: String) = repository.resultShow(transactionId)

    fun reprint(transactionId: String) = repository.reprint(transactionId)

    private fun parseCents(text: String): Long? {
        val cents = text.filter(Char::isDigit).take(12).toLongOrNull() ?: return null
        return if (cents > 0) cents else null
    }

    class Factory(private val repository: SaleRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SaleViewModel(repository) as T
    }
}